package com.prince.ghanaianteacherslessonaid.ui.library

import android.app.Application
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.prince.ghanaianteacherslessonaid.ads.NativeAdRow
import com.prince.ghanaianteacherslessonaid.ads.NativeAdState
import com.prince.ghanaianteacherslessonaid.ads.rememberNativeAd
import com.prince.ghanaianteacherslessonaid.domain.model.LibraryFilter
import com.prince.ghanaianteacherslessonaid.ui.components.EmptyState
import com.prince.ghanaianteacherslessonaid.ui.components.GradientHeader
import com.prince.ghanaianteacherslessonaid.ui.components.PdfCard
import com.prince.ghanaianteacherslessonaid.ui.components.SearchPill
import com.prince.ghanaianteacherslessonaid.ui.components.entrance

/**
 * Three modes, chosen by [collection]:
 *  - null        -> search every PDF in the library (with class / term / collection filters)
 *  - "favorites" -> the PDFs the teacher saved
 *  - "recent"    -> the PDFs opened lately
 */
@Composable
fun LibraryScreen(
    collection: String?,
    onNavigateBack: () -> Unit,
    onNavigateToPdf: (String) -> Unit
) {
    val context = LocalContext.current
    val vm: LibraryViewModel = viewModel(
        key = "library:${collection ?: "search"}",
        factory = LibraryViewModel.Factory(context.applicationContext as Application, collection)
    )
    val ui by vm.ui.collectAsState()
    val query by vm.query.collectAsState()
    val filter by vm.filter.collectAsState()
    val index by vm.index.collectAsState()
    val focusRequester = remember { FocusRequester() }
    val isSearch = vm.isSearch
    // One native video ad at the top of the result list, shaped like the document cards.
    val adState = rememberNativeAd()

    LaunchedEffect(isSearch) {
        if (isSearch) {
            try { focusRequester.requestFocus() } catch (_: Exception) {}
        }
    }

    Column(Modifier.fillMaxSize()) {
        GradientHeader {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onNavigateBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                }
                Text(
                    text = when (collection) {
                        COLLECTION_FAVORITES -> "Favorites"
                        COLLECTION_RECENT -> "Recent"
                        else -> "Search"
                    },
                    color = Color.White,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(Modifier.height(12.dp))
            SearchPill(
                value = query,
                onValueChange = vm::setQuery,
                placeholder = if (isSearch) "Try: basic 4 science week 3" else "Filter these documents",
                focusRequester = if (isSearch) focusRequester else null
            )
        }

        if (isSearch && index != null) {
            FilterRow(
                filter = filter,
                collections = index!!.collections,
                classLevels = index!!.classLevels,
                terms = index!!.terms,
                onChange = vm::setFilter
            )
        }

        val canShowResults = ui.results.isNotEmpty() || ui.missingIds.isNotEmpty()
        when {
            ui.loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            !canShowResults -> {
                val noInput = query.isBlank() && !filter.isActive
                val (icon, title, message) = when {
                    collection == COLLECTION_FAVORITES && query.isBlank() ->
                        Triple(Icons.Filled.Bookmark, "No favorites yet", "Tap the heart while reading a document to save it here.")
                    collection == COLLECTION_RECENT && query.isBlank() ->
                        Triple(Icons.Filled.History, "Nothing opened yet", "Documents you open will show up here.")
                    isSearch && noInput ->
                        Triple(Icons.Filled.Search, "Search ${ui.totalDocuments} documents", "Type a subject, class, term or week (\"p4 maths term 2\"), or pick a class or term above.")
                    else ->
                        Triple(Icons.Filled.SearchOff, "No documents found", "Try fewer or different words, or clear a filter.")
                }
                EmptyState(icon = icon, title = title, message = message)
            }
            else -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (adState !is NativeAdState.Failed) {
                    item(key = "native-ad") { NativeAdRow(adState) }
                }
                if (ui.missingIds.isNotEmpty()) {
                    item(key = "missing") {
                        Card(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(14.dp)) {
                                Text(
                                    "${ui.missingIds.size} saved ${if (ui.missingIds.size == 1) "document is" else "documents are"} no longer in the library.",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                TextButton(onClick = { vm.removeMissing(ui.missingIds) }) { Text("Remove from this list") }
                            }
                        }
                    }
                }
                itemsIndexed(ui.results, key = { _, it -> it.id }) { position, item ->
                    PdfCard(
                        item = item,
                        onClick = { onNavigateToPdf(item.relativePath) },
                        modifier = Modifier.entrance(position),
                        showPath = true
                    )
                }
                item { Spacer(Modifier.navigationBarsPadding().height(16.dp)) }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FilterRow(
    filter: LibraryFilter,
    collections: List<String>,
    classLevels: List<String>,
    terms: List<String>,
    onChange: (LibraryFilter) -> Unit
) {
    if (collections.size <= 1 && classLevels.isEmpty() && terms.isEmpty()) return
    Row(
        Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (collections.size > 1) {
            FilterDropdown("Collection", collections, filter.collection) { onChange(filter.copy(collection = it)) }
        }
        if (classLevels.isNotEmpty()) {
            FilterDropdown("Class", classLevels, filter.classLevel) { onChange(filter.copy(classLevel = it)) }
        }
        if (terms.isNotEmpty()) {
            FilterDropdown("Term", terms, filter.term) { onChange(filter.copy(term = it)) }
        }
        if (filter.isActive) {
            TextButton(onClick = { onChange(LibraryFilter()) }) { Text("Clear") }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FilterDropdown(label: String, options: List<String>, selected: String?, onSelect: (String?) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        FilterChip(
            selected = selected != null,
            onClick = { open = true },
            label = { Text(selected ?: label) },
            trailingIcon = { Icon(Icons.Filled.ArrowDropDown, contentDescription = null) },
            shape = RoundedCornerShape(50)
        )
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            DropdownMenuItem(text = { Text("Any ${label.lowercase()}") }, onClick = { open = false; onSelect(null) })
            options.forEach { option ->
                DropdownMenuItem(text = { Text(option) }, onClick = { open = false; onSelect(option) })
            }
        }
    }
}
