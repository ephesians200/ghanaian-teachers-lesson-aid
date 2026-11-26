package com.prince.ghanaianteacherslessonaid.ui.reader

import android.app.Application
import android.graphics.Bitmap
import android.util.LruCache
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.prince.ghanaianteacherslessonaid.data.local.AppDatabase
import com.prince.ghanaianteacherslessonaid.data.local.BookmarkEntity
import com.prince.ghanaianteacherslessonaid.data.local.PageNoteEntity
import com.prince.ghanaianteacherslessonaid.data.local.ReadingProgressEntity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface ReaderState {
    object Loading : ReaderState
    class Error(val message: String) : ReaderState
    /** [startPage] is where the teacher stopped last time (0-based). */
    class Ready(val pageSizes: List<IntArray>, val startPage: Int) : ReaderState
}

/**
 * Holds the open PDF, the rendered-page cache and the reader's saved data. Because it is a
 * ViewModel, rotating the phone does not close and re-open the document.
 */
class ReaderViewModel(app: Application, private val pdfPath: String) : AndroidViewModel(app) {

    private val db = AppDatabase.getDatabase(app)
    private val renderer = PdfRendererWrapper(app)

    // Outlives the screen so the last page is still saved when the teacher leaves quickly.
    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _state = MutableStateFlow<ReaderState>(ReaderState.Loading)
    val state: StateFlow<ReaderState> = _state.asStateFlow()

    val bookmarks: StateFlow<List<BookmarkEntity>> = db.readerDao().bookmarksFor(pdfPath)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val notes: StateFlow<List<PageNoteEntity>> = db.readerDao().notesFor(pdfPath)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    // Rendered pages, limited by memory (about 1/6 of the app's heap), least-recently-used first out.
    private val cache = object : LruCache<String, Bitmap>(
        (Runtime.getRuntime().maxMemory() / 6).coerceIn(8L * 1024 * 1024, 96L * 1024 * 1024).toInt()
    ) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }

    init {
        viewModelScope.launch {
            try {
                renderer.openPdf(pdfPath)
                val sizes = renderer.pageSizes
                if (sizes.isEmpty()) {
                    _state.value = ReaderState.Error("This document has no pages.")
                    return@launch
                }
                val saved = db.readerDao().progressFor(pdfPath)?.page ?: 0
                _state.value = ReaderState.Ready(sizes, saved.coerceIn(0, sizes.size - 1))
                try {
                    db.recentDao().touch(pdfPath)
                } catch (e: Exception) {
                    // a failure here must never block reading
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.value = ReaderState.Error("Could not open this document: ${e.localizedMessage ?: "unknown error"}")
            }
        }
    }

    /** Any already-rendered version of [page] (used to show something while a sharper one loads). */
    fun anyCached(page: Int): Bitmap? {
        val prefix = "$page@"
        return cache.snapshot().entries
            .filter { it.key.startsWith(prefix) }
            .maxByOrNull { it.value.width }?.value
    }

    /** The page rendered about [widthPx] wide (cached). */
    suspend fun pageBitmap(page: Int, widthPx: Int): Bitmap? {
        val key = "$page@$widthPx"
        cache.get(key)?.let { return it }
        val bmp = renderer.renderPageToWidth(page, widthPx) ?: return null
        cache.put(key, bmp)
        return bmp
    }

    fun saveProgress(page: Int) {
        ioScope.launch {
            try {
                db.readerDao().saveProgress(ReadingProgressEntity(pdfPath, page))
            } catch (e: Exception) { /* not important enough to crash */ }
        }
    }

    fun toggleBookmark(page: Int) {
        ioScope.launch {
            val existing = bookmarks.value.firstOrNull { it.page == page }
            if (existing != null) db.readerDao().deleteBookmark(existing.id)
            else db.readerDao().addBookmark(BookmarkEntity(pdfId = pdfPath, page = page, label = "Page ${page + 1}"))
        }
    }

    fun deleteBookmark(id: Long) {
        ioScope.launch { db.readerDao().deleteBookmark(id) }
    }

    fun saveNote(page: Int, text: String) {
        ioScope.launch {
            if (text.isBlank()) db.readerDao().deleteNote(pdfPath, page)
            else db.readerDao().saveNote(PageNoteEntity(pdfPath, page, text.trim()))
        }
    }

    fun deleteNote(page: Int) {
        ioScope.launch { db.readerDao().deleteNote(pdfPath, page) }
    }

    fun toggleFavorite(isFavorite: Boolean) {
        ioScope.launch {
            try {
                if (isFavorite) db.favoriteDao().removeById(pdfPath)
                else db.favoriteDao().insertFavorite(com.prince.ghanaianteacherslessonaid.data.local.FavoriteEntity(id = pdfPath))
            } catch (e: Exception) { /* ignore */ }
        }
    }

    override fun onCleared() {
        // close() waits for any render in progress, so it must not run on the UI thread.
        ioScope.launch { renderer.close() }
        // The cached bitmaps are not recycled on purpose: Compose may still be drawing one
        // during the exit animation and a recycled bitmap makes drawing throw. The GC frees them.
        super.onCleared()
    }

    class Factory(private val app: Application, private val pdfPath: String) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = ReaderViewModel(app, pdfPath) as T
    }
}
