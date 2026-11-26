package com.prince.ghanaianteacherslessonaid.ui.reader

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import android.util.Log
import com.prince.ghanaianteacherslessonaid.data.repository.PdfSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

class PdfRendererWrapper(private val context: Context) {

    // PdfRenderer allows only ONE open page at a time and is not thread-safe, so every
    // access (open / render / close) is serialised through this lock.
    private val lock = Mutex()

    private var fileDescriptor: ParcelFileDescriptor? = null
    private var pdfRenderer: PdfRenderer? = null
    private var tempFile: File? = null

    @Volatile
    var pageCount: Int = 0
        private set

    /** Width and height (in points) of every page; filled by [openPdf]. */
    @Volatile
    var pageSizes: List<IntArray> = emptyList()
        private set

    suspend fun openPdf(pdfPath: String) = withContext(Dispatchers.IO) {
        lock.withLock {
            closeInternal()
            try {
                // PdfRenderer needs a seekable file descriptor starting at byte 0, so the asset
                // is copied to the cache (removed again on close and on the next app start).
                val file = File.createTempFile("reader_", ".pdf", context.cacheDir)
                tempFile = file
                PdfSource.open(context, pdfPath).use { input ->
                    FileOutputStream(file).use { output -> input.copyTo(output) }
                }

                val fd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
                fileDescriptor = fd
                val renderer = PdfRenderer(fd)
                pdfRenderer = renderer
                pageCount = renderer.pageCount

                // Page sizes are needed up front so the scrolling list can reserve the right
                // height for every page before it is drawn.
                pageSizes = List(renderer.pageCount) { i ->
                    renderer.openPage(i).use { p -> intArrayOf(p.width.coerceAtLeast(1), p.height.coerceAtLeast(1)) }
                }
            } catch (e: Exception) {
                Log.e("PdfRendererWrapper", "Error opening PDF", e)
                closeInternal()
                throw e
            }
        }
    }

    /**
     * Renders a page [targetWidth] pixels wide (height follows the page's shape).
     * The bitmap is capped at ~8 megapixels so low-RAM phones do not run out of memory; at very
     * high zoom the page is then slightly softer rather than crashing the app.
     */
    suspend fun renderPageToWidth(pageIndex: Int, targetWidth: Int): Bitmap? =
        withContext(Dispatchers.IO) {
            lock.withLock {
                val renderer = pdfRenderer
                if (renderer == null || pageIndex < 0 || pageIndex >= pageCount) {
                    return@withLock null
                }
                try {
                    renderer.openPage(pageIndex).use { page ->
                        var scale = targetWidth.coerceAtLeast(1).toFloat() / page.width
                        val pixels = page.width.toFloat() * page.height * scale * scale
                        if (pixels > MAX_PIXELS) scale *= kotlin.math.sqrt(MAX_PIXELS / pixels)

                        val w = (page.width * scale).toInt().coerceAtLeast(1)
                        val h = (page.height * scale).toInt().coerceAtLeast(1)

                        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                        bitmap.eraseColor(Color.WHITE)
                        page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        bitmap
                    }
                } catch (e: Exception) {
                    Log.e("PdfRendererWrapper", "Error rendering page $pageIndex", e)
                    null
                } catch (e: OutOfMemoryError) {
                    Log.e("PdfRendererWrapper", "Out of memory rendering page $pageIndex", e)
                    null
                }
            }
        }

    /** Safe to call from the UI thread; the actual cleanup waits for any render in progress. */
    suspend fun close() = withContext(Dispatchers.IO) {
        lock.withLock { closeInternal() }
    }

    private fun closeInternal() {
        try { pdfRenderer?.close() } catch (_: Exception) {}
        try { fileDescriptor?.close() } catch (_: Exception) {}
        try { tempFile?.delete() } catch (_: Exception) {}
        pdfRenderer = null
        fileDescriptor = null
        tempFile = null
        pageCount = 0
        pageSizes = emptyList()
    }

    private companion object {
        const val MAX_PIXELS = 8_000_000f
    }
}
