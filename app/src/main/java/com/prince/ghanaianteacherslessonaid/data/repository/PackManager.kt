package com.prince.ghanaianteacherslessonaid.data.repository

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.zip.ZipInputStream

/** Imports PDFs (or ZIPs of PDFs) that a colleague shared, into files/imported. */
object PackManager {
    private const val MAX_ZIP_ENTRY_BYTES = 200L * 1024 * 1024
    private const val MAX_ZIP_ENTRIES = 2000

    data class Result(val added: Int, val skipped: Int)

    suspend fun importFiles(context: Context, uris: List<Uri>): Result = withContext(Dispatchers.IO) {
        val root = PdfSource.importedRoot(context)
        var added = 0
        var skipped = 0
        for (uri in uris) {
            try {
                val name = displayName(context, uri) ?: "file"
                val isZip = name.endsWith(".zip", true) || context.contentResolver.getType(uri) == "application/zip"
                if (isZip) {
                    val folder = safeName(name.removeSuffix(".zip").removeSuffix(".ZIP"))
                    val (a, s) = unzip(context, uri, File(root, folder))
                    added += a; skipped += s
                } else if (name.endsWith(".pdf", true)) {
                    val target = uniqueFile(File(root, safeName(name)))
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        target.outputStream().use { input.copyTo(it) }
                    } ?: throw java.io.IOException("cannot open")
                    if (looksLikePdf(target)) added++ else { target.delete(); skipped++ }
                } else skipped++
            } catch (e: Exception) {
                skipped++
            }
        }
        if (added > 0) CatalogRepository(context).reload()
        Result(added, skipped)
    }

    private fun unzip(context: Context, uri: Uri, destRoot: File): Pair<Int, Int> {
        var added = 0
        var skipped = 0
        var entries = 0
        val canonicalRoot = destRoot.apply { mkdirs() }.canonicalPath + File.separator
        context.contentResolver.openInputStream(uri)?.use { raw ->
            ZipInputStream(raw.buffered()).use { zip ->
                while (true) {
                    val e = zip.nextEntry ?: break
                    if (++entries > MAX_ZIP_ENTRIES) break
                    if (e.isDirectory || !e.name.endsWith(".pdf", true) || e.name.startsWith("__MACOSX")) { skipped++; continue }
                    val parts = e.name.replace('\\', '/').split('/').filter { it.isNotBlank() && it != "." && it != ".." }.map { safeName(it) }
                    if (parts.isEmpty()) { skipped++; continue }
                    val target = uniqueFile(File(destRoot, parts.joinToString(File.separator)))
                    // zip-slip guard: the final path must stay inside destRoot
                    if (!target.canonicalPath.startsWith(canonicalRoot)) { skipped++; continue }
                    target.parentFile?.mkdirs()
                    var written = 0L
                    var tooBig = false
                    target.outputStream().use { out ->
                        val buf = ByteArray(16 * 1024)
                        while (true) {
                            val n = zip.read(buf)
                            if (n < 0) break
                            written += n
                            if (written > MAX_ZIP_ENTRY_BYTES) { tooBig = true; break }
                            out.write(buf, 0, n)
                        }
                    }
                    if (tooBig || !looksLikePdf(target)) { target.delete(); skipped++ } else added++
                }
            }
        }
        return added to skipped
    }

    private fun looksLikePdf(f: File): Boolean = try {
        f.inputStream().use { val b = ByteArray(5); it.read(b) == 5 && String(b, Charsets.ISO_8859_1) == "%PDF-" }
    } catch (e: Exception) { false }

    private fun displayName(context: Context, uri: Uri): String? =
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getString(0) else null
        } ?: uri.lastPathSegment?.substringAfterLast('/')

    private fun safeName(n: String): String =
        n.replace(Regex("[\\\\/:*?\"<>|\\p{Cntrl}]"), "_").trim().trimStart('.').ifEmpty { "file" }

    private fun uniqueFile(f: File): File {
        if (!f.exists()) return f
        val base = f.nameWithoutExtension
        val ext = f.extension
        var i = 2
        while (true) {
            val c = File(f.parentFile, "$base ($i)" + if (ext.isEmpty()) "" else ".$ext")
            if (!c.exists()) return c
            i++
        }
    }

    fun list(context: Context): List<File> =
        PdfSource.importedRoot(context).walkTopDown().filter { it.isFile && it.name.endsWith(".pdf", true) }
            .sortedBy { it.path }.toList()

    suspend fun delete(context: Context, file: File) = withContext(Dispatchers.IO) {
        val root = PdfSource.importedRoot(context)
        if (file.canonicalPath.startsWith(root.canonicalPath + File.separator)) file.delete()
        // drop empty folders
        root.walkBottomUp().filter { it.isDirectory && it != root && it.list().isNullOrEmpty() }.forEach { it.delete() }
        CatalogRepository(context).reload()
    }
}
