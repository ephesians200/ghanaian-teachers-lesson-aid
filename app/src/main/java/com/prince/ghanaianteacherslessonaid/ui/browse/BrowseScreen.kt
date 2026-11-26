package com.prince.ghanaianteacherslessonaid.ui.browse

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.FolderOff
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.prince.ghanaianteacherslessonaid.ads.NativeAdRow
import com.prince.ghanaianteacherslessonaid.ads.NativeAdState
import com.prince.ghanaianteacherslessonaid.ads.rememberNativeAd
import com.prince.ghanaianteacherslessonaid.data.repository.FolderNode
import com.prince.ghanaianteacherslessonaid.ui.components.BouncyButton
import com.prince.ghanaianteacherslessonaid.ui.components.EmptyState
import com.prince.ghanaianteacherslessonaid.ui.components.FolderRow
import com.prince.ghanaianteacherslessonaid.ui.components.FolderTile
import com.prince.ghanaianteacherslessonaid.ui.components.GradientHeader
import com.prince.ghanaianteacherslessonaid.ui.components.PdfCard
import com.prince.ghanaianteacherslessonaid.ui.components.SearchPill
import com.prince.ghanaianteacherslessonaid.ui.components.entrance
import com.prince.ghanaianteacherslessonaid.ui.components.folderStyle
import com.prince.ghanaianteacherslessonaid.ui.components.folderSubtitle
import com.prince.ghanaianteacherslessonaid.ui.components.rememberCatalogIndex

/** Shows one folder: its sub-folders as buttons, then the PDFs inside it. */
@Composable
fun BrowseScreen(
    path: String,
    onBack: () -> Unit,
    onGoHome: () -> Unit,
    onOpenFolder: (String) -> Unit,
    onOpenPdf: (String) -> Unit
) {
    val index = rememberCatalogIndex()
    val node = remember(index, path) { index?.find(path) }
    var query by rememberSaveable(path) { mutableStateOf("") }
    // One native video ad for this page (shown at the top of the list, shaped like the items below).
    val adState = rememberNativeAd()

    Column(Modifier.fillMaxSize()) {
        GradientHeader {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        text = node?.name ?: path.substringAfterLast('/'),
                        color = Color.White,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (node != null) {
                        Text(
                            folderSubtitle(node),
                            color = Color.White.copy(alpha = 0.85f),
                            fontSize = 13.sp
                        )
                    }
                }
                IconButton(onClick = onGoHome) {
                    Icon(Icons.Filled.Home, contentDescription = "Home", tint = Color.White)
                }
            }

            // Breadcrumb trail, e.g. Lesson Plan › Primary › Basic One
            val trail = path.split('/').filter { it.isNotBlank() }
            if (trail.size > 1) {
                Spacer(Modifier.height(8.dp))
                Row(Modifier.horizontalScroll(rememberScrollState())) {
                    trail.forEachIndexed { i, part ->
                        if (i > 0) Text("  ›  ", color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp)
                        Box(
                            Modifier
                                .background(
                                    Color.White.copy(alpha = if (i == trail.lastIndex) 0.28f else 0.14f),
                                    RoundedCornerShape(50)
                                )
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(part, color = Color.White, fontSize = 12.sp, maxLines = 1)
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            SearchPill(
                value = query,
                onValueChange = { query = it },
                placeholder = "Search in this folder"
            )
        }

        when {
            index == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            node == null -> EmptyState(
                icon = Icons.Filled.FolderOff,
                title = "Folder not found",
                message = "This folder is no longer in the library."
            )
            else -> FolderContent(node, query, adState, onOpenFolder, onOpenPdf)
        }
    }
}

@Composable
private fun FolderContent(
    node: FolderNode,
    query: String,
    adState: NativeAdState,
    onOpenFolder: (String) -> Unit,
    onOpenPdf: (String) -> Unit
) {
    val q = query.trim()
    val folders = remember(node, q) {
        node.sortedFolders.filter { q.isEmpty() || it.name.contains(q, ignoreCase = true) }
    }
    val files = remember(node, q) {
        node.sortedFiles.filter { q.isEmpty() || it.title.contains(q, ignoreCase = true) }
    }

    if (folders.isEmpty() && files.isEmpty()) {
        EmptyState(
            icon = Icons.Filled.SearchOff,
            title = if (q.isEmpty()) "This folder is empty" else "Nothing matches \"$q\"",
            message = if (q.isEmpty()) "There are no documents here yet." else "Try a different word."
        )
        return
    }

    // Many small folders (weeks, subjects, classes) look best as a two-column grid of tiles;
    // a few folders are shown as wide buttons.
    val useGrid = folders.size >= 4

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // The ad comes first so it is on screen as soon as the page opens.
        if (adState !is NativeAdState.Failed) {
            item(key = "native-ad") { NativeAdRow(adState) }
        }

        if (folders.isNotEmpty()) {
            if (useGrid) {
                val rows = folders.chunked(2)
                items(rows.size, key = { "grid-${rows[it].first().path}" }) { rowIndex ->
                    val row = rows[rowIndex]
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .entrance(rowIndex),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        row.forEachIndexed { i, folder ->
                            FolderTile(
                                name = folder.name,
                                subtitle = folderSubtitle(folder),
                                style = folderStyle(folder.name, rowIndex * 2 + i),
                                onClick = { onOpenFolder(folder.path) },
                                modifier = Modifier.weight(1f),
                                height = 124.dp
                            )
                        }
                        if (row.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            } else {
                items(folders.size, key = { "folder-${folders[it].path}" }) { i ->
                    val folder = folders[i]
                    FolderRow(
                        folder = folder,
                        style = folderStyle(folder.name, i),
                        onClick = { onOpenFolder(folder.path) },
                        modifier = Modifier.entrance(i)
                    )
                }
            }
        }

        if (files.isNotEmpty()) {
            sectionHeader("Documents  (${files.size})")
            items(files.size, key = { "file-${files[it].id}" }) { i ->
                PdfCard(
                    item = files[i],
                    onClick = { onOpenPdf(files[i].relativePath) },
                    modifier = Modifier.entrance(i)
                )
            }
        }

        item { Spacer(Modifier.navigationBarsPadding().height(16.dp)) }
    }
}

private fun LazyListScope.sectionHeader(text: String) {
    item(key = "header-$text") {
        Text(
            text,
            modifier = Modifier.padding(top = 8.dp),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
