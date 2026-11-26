package com.prince.ghanaianteacherslessonaid.ui.home

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.FolderOff
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.prince.ghanaianteacherslessonaid.ads.NativeAdState
import com.prince.ghanaianteacherslessonaid.ads.NativeAdTile
import com.prince.ghanaianteacherslessonaid.ads.rememberNativeAd
import com.prince.ghanaianteacherslessonaid.data.local.AppDatabase
import com.prince.ghanaianteacherslessonaid.data.repository.FolderNode
import com.prince.ghanaianteacherslessonaid.ui.components.BouncyButton
import com.prince.ghanaianteacherslessonaid.ui.components.CountUpText
import com.prince.ghanaianteacherslessonaid.ui.components.EmptyState
import com.prince.ghanaianteacherslessonaid.ui.components.FolderTile
import com.prince.ghanaianteacherslessonaid.ui.components.GradientHeader
import com.prince.ghanaianteacherslessonaid.ui.components.SectionTitle
import com.prince.ghanaianteacherslessonaid.ui.components.entrance
import com.prince.ghanaianteacherslessonaid.ui.components.folderStyle
import com.prince.ghanaianteacherslessonaid.ui.components.folderSubtitle
import com.prince.ghanaianteacherslessonaid.ui.components.pulseAlpha
import com.prince.ghanaianteacherslessonaid.ui.components.rememberCatalogIndex
import com.prince.ghanaianteacherslessonaid.ui.theme.BrandBlue
import com.prince.ghanaianteacherslessonaid.ui.theme.BrandGreen
import com.prince.ghanaianteacherslessonaid.ui.theme.TextMuted
import com.prince.ghanaianteacherslessonaid.ui.theme.TileOrange
import com.prince.ghanaianteacherslessonaid.ui.theme.TilePurple

@Composable
fun HomeScreen(
    onOpenFolder: (String) -> Unit,
    onOpenLibrary: (String?) -> Unit,
    onOpenPdf: (String) -> Unit,
    onOpenTools: () -> Unit = {},
    onOpenTool: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val db = remember { AppDatabase.getDatabase(context) }
    val index = rememberCatalogIndex()
    val recents by remember(db) { db.recentDao().getRecents() }.collectAsState(initial = emptyList())
    val favorites by remember(db) { db.favoriteDao().getAllFavorites() }.collectAsState(initial = emptyList())

    val lastOpened = remember(index, recents) {
        recents.firstNotNullOfOrNull { index?.byId?.get(it.id) }
    }
    val collections = remember(index) { index?.displayRoot?.sortedFolders ?: emptyList() }

    // The video ad that takes the first slot of the Library grid. If no ad can be loaded
    // (offline, no fill) the slot is simply left out and the four collections fill the grid.
    val adState = rememberNativeAd()
    val showAdTile = adState !is NativeAdState.Failed

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // ---- Hero header -------------------------------------------------------------------
        item {
            GradientHeader {
                HeaderTitleRow()
                Spacer(Modifier.height(20.dp))
                // Fake search field: tapping it opens the global search
                BouncyButton(
                    onClick = { onOpenLibrary(null) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    containerColor = Color.White,
                    elevation = 6.dp
                ) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 15.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.Search, contentDescription = null, tint = BrandBlue)
                        Spacer(Modifier.width(12.dp))
                        Text(
                            "Search lessons, subjects, BECE…",
                            color = TextMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(Modifier.height(18.dp))
                StatsRow(
                    pdfCount = index?.items?.size ?: 0,
                    collectionCount = collections.size,
                    favoriteCount = favorites.size
                )
            }
        }

        // ---- Continue reading --------------------------------------------------------------
        if (lastOpened != null) {
            item(key = "continue") {
                Column(Modifier.entrance(0)) {
                    SectionTitle("Continue reading")
                    Spacer(Modifier.height(10.dp))
                    BouncyButton(
                        onClick = { onOpenPdf(lastOpened.relativePath) },
                        modifier = Modifier
                            .padding(horizontal = 20.dp)
                            .fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        elevation = 6.dp
                    ) {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                Modifier
                                    .size(52.dp)
                                    .background(
                                        androidx.compose.ui.graphics.Brush.linearGradient(
                                            listOf(TileOrange.first, TileOrange.second)
                                        ),
                                        RoundedCornerShape(16.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Filled.PictureAsPdf,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                            Spacer(Modifier.width(14.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    lastOpened.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    lastOpened.breadcrumb,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            Box(
                                Modifier
                                    .background(BrandGreen, RoundedCornerShape(50))
                                    .padding(horizontal = 16.dp, vertical = 9.dp)
                            ) {
                                Text("Resume", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                            }
                        }
                    }
                }
            }
        }

        // ---- Library collections -----------------------------------------------------------
        item {
            SectionTitle("Library", Modifier.entrance(1))
        }

        when {
            index == null -> {
                items2(listOf(0, 1)) { _ -> LoadingTiles() }
            }
            collections.isEmpty() -> {
                item {
                    EmptyState(
                        icon = Icons.Filled.FolderOff,
                        title = "No PDFs found",
                        message = "Copy your folders (BECE PAST QUESTIONS, Curriculum, Lesson Plan, " +
                            "Scheme of Learning) into  app/src/main/assets/pdfs/  and rebuild the app."
                    )
                }
            }
            else -> {
                // (this is LazyColumn builder code, not composable code, so no remember here)
                val cells = buildList<HomeCell> {
                    if (showAdTile) add(HomeCell.Ad)
                    collections.forEachIndexed { i, folder -> add(HomeCell.Folder(folder, i)) }
                }
                val rows = cells.chunked(2)
                items2(rows.indices.toList()) { rowIndex ->
                    val row = rows[rowIndex]
                    Row(
                        Modifier
                            .padding(horizontal = 20.dp)
                            .fillMaxWidth()
                            .entrance(rowIndex + 2),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        row.forEach { cell ->
                            when (cell) {
                                is HomeCell.Ad -> NativeAdTile(
                                    state = adState,
                                    modifier = Modifier.weight(1f),
                                    height = 150.dp
                                )
                                is HomeCell.Folder -> FolderTile(
                                    name = cell.node.name,
                                    subtitle = folderSubtitle(cell.node),
                                    style = folderStyle(cell.node.name, cell.position),
                                    onClick = { onOpenFolder(cell.node.path) },
                                    modifier = Modifier.weight(1f),
                                    height = 150.dp
                                )
                            }
                        }
                        if (row.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }

        // ---- Teacher tools -----------------------------------------------------------------
        item {
            Column(Modifier.entrance(4)) {
                SectionTitle("Teacher tools")
                Spacer(Modifier.height(10.dp))
                Column(
                    Modifier.padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        QuickAccessButton("Classes", "Register and marks", Icons.Filled.Groups, BrandBlue, { onOpenTool("classes") }, Modifier.weight(1f))
                        QuickAccessButton("Lesson notes", "Write and export", Icons.Filled.EditNote, BrandGreen, { onOpenTool("lessonnotes") }, Modifier.weight(1f))
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        QuickAccessButton("Calendar", "Events, reminders", Icons.Filled.CalendarMonth, TileOrange.second, { onOpenTool("calendar") }, Modifier.weight(1f))
                        QuickAccessButton("All tools", "Quiz, timer, backup...", Icons.Filled.Apps, TilePurple.second, onOpenTools, Modifier.weight(1f))
                    }
                }
            }
        }

        // ---- Quick access ------------------------------------------------------------------
        item {
            Column(Modifier.entrance(5)) {
                SectionTitle("Quick access")
                Spacer(Modifier.height(10.dp))
                Row(
                    Modifier
                        .padding(horizontal = 20.dp)
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    QuickAccessButton(
                        title = "Favorites",
                        subtitle = "${favorites.size} saved",
                        icon = Icons.Filled.Bookmark,
                        color = TilePurple.second,
                        onClick = { onOpenLibrary("favorites") },
                        modifier = Modifier.weight(1f)
                    )
                    QuickAccessButton(
                        title = "Recent",
                        subtitle = "${recents.size} opened",
                        icon = Icons.Filled.History,
                        color = BrandGreen,
                        onClick = { onOpenLibrary("recent") },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        item { Spacer(Modifier.navigationBarsPadding().height(24.dp)) }
    }
}

/** One slot in the Library grid: the video ad (always first) or a collection folder. */
private sealed class HomeCell {
    object Ad : HomeCell()
    class Folder(val node: FolderNode, val position: Int) : HomeCell()
}

/** LazyListScope.items for a plain list, written out so no extra imports are needed. */
private fun <T> androidx.compose.foundation.lazy.LazyListScope.items2(
    list: List<T>,
    content: @Composable (T) -> Unit
) {
    items(list.size) { i -> content(list[i]) }
}

@Composable
private fun HeaderTitleRow() {
    // Logo pops in with a little bounce
    val pop = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        pop.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow))
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .graphicsLayer {
                    scaleX = pop.value
                    scaleY = pop.value
                    rotationZ = (1f - pop.value) * -30f
                }
                .size(52.dp)
                .background(Color.White, RoundedCornerShape(16.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Filled.School, contentDescription = null, tint = BrandBlue, modifier = Modifier.size(30.dp))
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.entrance(0)) {
            Text("Ghanaian Teachers Aid", color = Color.White.copy(alpha = 0.85f), fontSize = 13.sp)
            Text(
                "Welcome, Teacher",
                color = Color.White,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun StatsRow(pdfCount: Int, collectionCount: Int, favoriteCount: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        StatChip(pdfCount, "PDFs", Modifier.weight(1f))
        StatChip(collectionCount, "Collections", Modifier.weight(1f))
        StatChip(favoriteCount, "Favorites", Modifier.weight(1f))
    }
}

@Composable
private fun StatChip(value: Int, label: String, modifier: Modifier = Modifier) {
    Column(
        modifier
            .background(Color.White.copy(alpha = 0.16f), RoundedCornerShape(16.dp))
            .padding(vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        CountUpText(target = value, color = Color.White, fontSize = 20.sp)
        Text(label, color = Color.White.copy(alpha = 0.85f), fontSize = 12.sp)
    }
}

@Composable
private fun LoadingTiles() {
    val alpha = pulseAlpha()
    Row(
        Modifier
            .padding(horizontal = 20.dp)
            .fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        repeat(2) {
            Box(
                Modifier
                    .weight(1f)
                    .height(150.dp)
                    .graphicsLayer { this.alpha = alpha }
                    .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(24.dp))
            )
        }
    }
}

@Composable
private fun QuickAccessButton(
    title: String,
    subtitle: String,
    icon: ImageVector,
    color: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    BouncyButton(onClick = onClick, modifier = modifier, shape = RoundedCornerShape(20.dp)) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier
                    .size(44.dp)
                    .background(color.copy(alpha = 0.16f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = color)
            }
            Spacer(Modifier.width(10.dp))
            Column {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
