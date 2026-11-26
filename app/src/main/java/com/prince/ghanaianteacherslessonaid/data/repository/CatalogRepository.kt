package com.prince.ghanaianteacherslessonaid.data.repository

import android.content.Context
import android.content.res.AssetManager
import android.util.Log
import com.prince.ghanaianteacherslessonaid.domain.model.CatalogItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONObject

/**
 * Loads the PDF library once and keeps it for the life of the process.
 *
 * Fast path: assets/catalog.json, written at build time by the `generate…Catalog` Gradle task.
 * Fallback: walk assets/pdfs (slow with thousands of files, but keeps the app working if the
 * catalog is missing, e.g. in an old build setup).
 * PDFs the teacher imported (files/imported) are added under an "Imported" collection.
 */
class CatalogRepository(context: Context) {

    private val appContext = context.applicationContext

    // Application context so the repository can never leak an Activity.
    private val assetManager = appContext.assets

    suspend fun getIndex(): CatalogIndex = withContext(Dispatchers.IO) {
        cacheLock.withLock {
            cached?.let { return@withLock it }
            build()
        }
    }

    /** Re-reads the library (after the teacher imported or deleted PDFs). */
    suspend fun reload(): CatalogIndex = withContext(Dispatchers.IO) {
        cacheLock.withLock { build() }
    }

    private fun build(): CatalogIndex {
        var items = readCatalogJson(assetManager)
        if (items.isNullOrEmpty()) {
            Log.w(TAG, "catalog.json missing or empty - scanning assets/$BASE_PATH instead")
            items = scanAssets(assetManager)
        }
        val all = items + scanImported(appContext)
        Log.d(TAG, "Loaded ${all.size} PDFs")
        if (all.isEmpty()) {
            Log.w(TAG, "No PDFs found under assets/$BASE_PATH - is the folder bundled in the app?")
        }
        val index = CatalogIndex(all)
        // Only cache a non-empty scan so a transient failure can be retried.
        if (all.isNotEmpty()) cached = index
        flow.value = index
        return index
    }

    companion object {
        private const val TAG = "CatalogRepository"
        const val BASE_PATH = "pdfs"
        private const val CATALOG_FILE = "catalog.json"

        private val cacheLock = Mutex()
        @Volatile
        private var cached: CatalogIndex? = null

        /** The current library; null until the first load has finished. */
        val flow = kotlinx.coroutines.flow.MutableStateFlow<CatalogIndex?>(null)

        private fun scanImported(context: Context): List<CatalogItem> {
            val root = PdfSource.importedRoot(context)
            return root.walkTopDown()
                .filter { it.isFile && it.name.endsWith(".pdf", ignoreCase = true) }
                .map { f ->
                    val rel = PdfSource.IMPORTED_PREFIX + f.relativeTo(root).invariantSeparatorsPath
                    item(rel, f.length())
                }
                .toList()
        }

        /** The already-loaded index, or null if the scan has not finished yet. */
        fun peek(): CatalogIndex? = cached ?: flow.value

        private fun item(relative: String, size: Long): CatalogItem {
            val name = relative.substringAfterLast('/')
            return CatalogItem(
                id = relative,
                title = name.substring(0, name.length - 4),
                relativePath = relative,
                sizeBytes = size
            )
        }

        private fun readCatalogJson(assets: AssetManager): List<CatalogItem>? = try {
            val text = assets.open(CATALOG_FILE).bufferedReader(Charsets.UTF_8).use { it.readText() }
            val files = JSONObject(text).getJSONArray("files")
            val list = ArrayList<CatalogItem>(files.length())
            for (i in 0 until files.length()) {
                val o = files.getJSONObject(i)
                list.add(item(o.getString("p"), o.optLong("s", 0L)))
            }
            list
        } catch (e: Exception) {
            null
        }

        private fun scanAssets(assets: AssetManager): List<CatalogItem> {
            val items = mutableListOf<CatalogItem>()

            fun traverse(currentPath: String) {
                val children = assets.list(currentPath) ?: return
                for (name in children) {
                    val fullPath = "$currentPath/$name"
                    if (name.endsWith(".pdf", ignoreCase = true)) {
                        items.add(item(fullPath.removePrefix("$BASE_PATH/"), 0L))
                    } else {
                        traverse(fullPath) // a sub-folder (other files simply have no children)
                    }
                }
            }
            try {
                traverse(BASE_PATH)
            } catch (e: Exception) {
                Log.e(TAG, "Error loading catalog", e)
            }
            return items
        }
    }
}
