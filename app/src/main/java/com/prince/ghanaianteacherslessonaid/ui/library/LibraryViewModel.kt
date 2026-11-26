package com.prince.ghanaianteacherslessonaid.ui.library

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.prince.ghanaianteacherslessonaid.data.local.AppDatabase
import com.prince.ghanaianteacherslessonaid.data.repository.CatalogIndex
import com.prince.ghanaianteacherslessonaid.data.repository.CatalogRepository
import com.prince.ghanaianteacherslessonaid.domain.model.CatalogItem
import com.prince.ghanaianteacherslessonaid.domain.model.LibraryFilter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

const val COLLECTION_FAVORITES = "favorites"
const val COLLECTION_RECENT = "recent"

data class LibraryUi(
    val loading: Boolean = true,
    val results: List<CatalogItem> = emptyList(),
    /** Saved ids that no longer exist in the library (a PDF was renamed or removed). */
    val missingIds: List<String> = emptyList(),
    val totalDocuments: Int = 0
)

/** Search / favorites / recent. All matching and sorting happens off the main thread. */
@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
class LibraryViewModel(app: Application, val collection: String?) : AndroidViewModel(app) {

    private val db = AppDatabase.getDatabase(app)

    val query = MutableStateFlow("")
    val filter = MutableStateFlow(LibraryFilter())
    val index: StateFlow<CatalogIndex?> = CatalogRepository.flow

    val isSearch: Boolean get() = collection != COLLECTION_FAVORITES && collection != COLLECTION_RECENT

    private val savedIds = when (collection) {
        COLLECTION_FAVORITES -> db.favoriteDao().getAllFavorites().map { list -> list.map { it.id } }
        COLLECTION_RECENT -> db.recentDao().getRecents().map { list -> list.map { it.id } }
        else -> flowOf(emptyList<String>())
    }

    init {
        viewModelScope.launch { CatalogRepository(app).getIndex() }
    }

    val ui: StateFlow<LibraryUi> = combine(
        index,
        query.debounce(150),
        filter,
        savedIds
    ) { index, q, f, ids ->
        if (index == null) return@combine LibraryUi(loading = true)
        when (collection) {
            COLLECTION_FAVORITES, COLLECTION_RECENT -> {
                val found = ids.mapNotNull { index.byId[it] }
                val missing = ids.filter { it !in index.byId }
                val narrowed = if (q.isBlank()) found else found.filter { index.matches(it, q) }
                LibraryUi(false, narrowed, missing, index.items.size)
            }
            else -> LibraryUi(false, index.search(q, f), emptyList(), index.items.size)
        }
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LibraryUi())

    fun setQuery(text: String) { query.value = text }
    fun setFilter(f: LibraryFilter) { filter.value = f }

    /** Forgets favorites / recents whose PDF is no longer in the app. */
    fun removeMissing(ids: List<String>) {
        viewModelScope.launch(Dispatchers.IO) {
            ids.forEach {
                if (collection == COLLECTION_FAVORITES) db.favoriteDao().removeById(it)
                else db.recentDao().delete(it)
            }
        }
    }

    class Factory(private val app: Application, private val collection: String?) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = LibraryViewModel(app, collection) as T
    }
}
