package com.prince.ghanaianteacherslessonaid.data.repository

import com.prince.ghanaianteacherslessonaid.domain.logic.MetaParser
import com.prince.ghanaianteacherslessonaid.domain.logic.NameOrder
import com.prince.ghanaianteacherslessonaid.domain.logic.SearchDoc
import com.prince.ghanaianteacherslessonaid.domain.logic.SearchQuery
import com.prince.ghanaianteacherslessonaid.domain.model.CatalogItem
import com.prince.ghanaianteacherslessonaid.domain.model.ItemMeta
import com.prince.ghanaianteacherslessonaid.domain.model.LibraryFilter

/** A folder in the PDF library. [path] is relative to assets/pdfs (no leading slash). */
class FolderNode(val path: String, val name: String) {
    val folders = LinkedHashMap<String, FolderNode>()
    val files = mutableListOf<CatalogItem>()

    /** Number of PDFs in this folder and everything below it. */
    var pdfCount = 0
        internal set

    val sortedFolders: List<FolderNode> by lazy {
        folders.values.sortedWith { a, b -> NameOrder.compare(a.name, b.name) }
    }
    val sortedFiles: List<CatalogItem> by lazy {
        files.sortedWith { a, b -> NameOrder.compare(a.title, b.title) }
    }
}

/** The whole library: a flat list for search plus a folder tree for browsing. */
class CatalogIndex(val items: List<CatalogItem>) {
    val root = FolderNode("", "Library")
    val byId: Map<String, CatalogItem> = items.associateBy { it.id }

    init {
        for (item in items) {
            val dirs = item.relativePath.split('/').dropLast(1)
            var node = root
            node.pdfCount++
            var path = ""
            for (dir in dirs) {
                path = if (path.isEmpty()) dir else "$path/$dir"
                node = node.folders.getOrPut(dir) { FolderNode(path, dir) }
                node.pdfCount++
            }
            node.files.add(item)
        }
    }

    /**
     * What the home screen shows as the top-level buttons. If the PDFs were bundled with an
     * extra wrapper folder (e.g. "output/"), it is skipped automatically.
     */
    val displayRoot: FolderNode = run {
        var r = root
        while (r.files.isEmpty() && r.folders.size == 1) r = r.folders.values.first()
        r
    }

    fun find(path: String): FolderNode? {
        if (path.isEmpty()) return root
        var node = root
        for (segment in path.split('/')) node = node.folders[segment] ?: return null
        return node
    }

    // Prepared once (the index is built off the main thread), so typing is cheap.
    private val docs: List<SearchDoc> = items.map { SearchDoc.forPath(it.relativePath) }
    private val indexOfId: Map<String, Int> = items.withIndex().associate { it.value.id to it.index }
    val metaById: Map<String, ItemMeta> = items.associate { it.id to MetaParser.parse(it.relativePath) }

    /**
     * Search + optional filters. Ranked best-match first (title hits beat folder hits), then in
     * natural folder order. The limit is applied AFTER ranking, so the best hits are never cut.
     * With an empty query and an active filter, everything matching the filter is listed.
     */
    fun search(query: String, filter: LibraryFilter = LibraryFilter(), limit: Int = 300): List<CatalogItem> {
        val q = SearchQuery.parse(query)
        if (q.isEmpty && !filter.isActive) return emptyList()
        val hits = ArrayList<Pair<CatalogItem, Int>>()
        for (i in items.indices) {
            val item = items[i]
            if (filter.isActive && !filter.matches(metaById.getValue(item.id))) continue
            if (q.isEmpty) {
                hits.add(item to 0)
            } else {
                val score = q.score(docs[i])
                if (score >= 0) hits.add(item to score)
            }
        }
        return hits
            .sortedWith { a, b ->
                if (a.second != b.second) b.second.compareTo(a.second)
                else NameOrder.compare(a.first.relativePath, b.first.relativePath)
            }
            .take(limit)
            .map { it.first }
    }

    /** Does [item] match the words in [query]? (used to narrow Favorites / Recent) */
    fun matches(item: CatalogItem, query: String): Boolean {
        val q = SearchQuery.parse(query)
        if (q.isEmpty) return true
        val i = indexOfId[item.id] ?: return false
        return q.score(docs[i]) >= 0
    }

    private fun facet(pick: (ItemMeta) -> String?): List<String> =
        metaById.values.mapNotNull(pick).distinct().sortedWith { a, b -> NameOrder.compare(a, b) }

    val collections: List<String> by lazy { facet { it.collection } }
    val classLevels: List<String> by lazy { facet { it.classLevel } }
    val terms: List<String> by lazy { facet { it.term } }
}
