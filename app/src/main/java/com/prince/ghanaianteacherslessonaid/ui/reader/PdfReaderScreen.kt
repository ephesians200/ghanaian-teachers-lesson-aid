package com.prince.ghanaianteacherslessonaid.ui.reader

import android.app.Application
import android.graphics.Bitmap
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.NoteAlt
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.prince.ghanaianteacherslessonaid.ads.AdGate
import com.prince.ghanaianteacherslessonaid.ads.AdGateDialog
import com.prince.ghanaianteacherslessonaid.ads.Ads
import com.prince.ghanaianteacherslessonaid.data.local.AppDatabase
import com.prince.ghanaianteacherslessonaid.data.repository.PdfSource
import com.prince.ghanaianteacherslessonaid.ui.theme.BrandBlue
import com.prince.ghanaianteacherslessonaid.ui.theme.BrandBlueDark
import com.prince.ghanaianteacherslessonaid.ui.theme.BrandGreen
import com.prince.ghanaianteacherslessonaid.ui.theme.PdfRed
import com.prince.ghanaianteacherslessonaid.util.PrintUtil
import com.prince.ghanaianteacherslessonaid.util.ShareUtil
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers

@Composable
fun PdfReaderScreen(
    pdfPath: String,
    onNavigateBack: () -> Unit,
    onMakeLessonNote: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val vm: ReaderViewModel = viewModel(
        key = "reader:$pdfPath",
        factory = ReaderViewModel.Factory(context.applicationContext as Application, pdfPath)
    )
    val db = remember { AppDatabase.getDatabase(context) }

    val state by vm.state.collectAsState()
    val bookmarks by vm.bookmarks.collectAsState()
    val notes by vm.notes.collectAsState()
    val isFavorite by remember(db, pdfPath) { db.favoriteDao().isFavorite(pdfPath) }
        .collectAsState(initial = false)

    var currentPage by rememberSaveable { mutableIntStateOf(0) }
    var jumpRequest by remember { mutableStateOf<Int?>(null) }
    var menuOpen by remember { mutableStateOf(false) }
    var showList by rememberSaveable { mutableStateOf(false) }
    var showNote by rememberSaveable { mutableStateOf(false) }
    var showGoTo by rememberSaveable { mutableStateOf(false) }

    val title = pdfPath.substringAfterLast("/").removeSuffix(".pdf")
    val totalPages = (state as? ReaderState.Ready)?.pageSizes?.size ?: 0

    // Save the page (a moment after the teacher stops scrolling, and again when leaving).
    LaunchedEffect(currentPage, totalPages) {
        if (totalPages > 0) {
            delay(600)
            vm.saveProgress(currentPage)
        }
    }
    DisposableEffect(Unit) {
        onDispose { if (totalPages > 0) vm.saveProgress(currentPage) }
    }

    val saveCopy = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri ->
        if (uri != null) {
            scope.launch {
                val ok = withContext(Dispatchers.IO) {
                    try {
                        PdfSource.open(context, pdfPath).use { input ->
                            context.contentResolver.openOutputStream(uri)?.use { out -> input.copyTo(out) } != null
                        }
                    } catch (e: Exception) {
                        false
                    }
                }
                Toast.makeText(context, if (ok) "Saved a copy" else "Could not save the file", Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun share(whatsApp: Boolean) {
        scope.launch {
            try {
                val uri = withContext(Dispatchers.IO) { ShareUtil.pdfAssetUri(context, pdfPath) }
                ShareUtil.shareFile(context, uri, "application/pdf", "Share PDF", whatsApp)
            } catch (e: Exception) {
                Toast.makeText(context, "Error sharing file", Toast.LENGTH_SHORT).show()
            }
        }
    }

    // Share to WhatsApp, Share, Print and Save a copy first ask the teacher to watch a short rewarded ad.
    // When no ad can be shown (offline, none available) the action just runs, so nothing is ever locked.
    val canRequestAds by Ads.canRequestAds.collectAsState()
    LaunchedEffect(canRequestAds) { if (canRequestAds) Ads.preloadRewarded(context) }
    var adGate by remember { mutableStateOf<AdGate?>(null) }
    fun gated(actionName: String, action: () -> Unit) {
        if (Ads.rewardedLikely()) {
            adGate = AdGate(actionName, action)
        } else {
            Ads.preloadRewarded(context)
            action()
        }
    }

    val hasBookmark = bookmarks.any { it.page == currentPage }
    val noteForPage = notes.firstOrNull { it.page == currentPage }

    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // ---- Top bar -------------------------------------------------------------------------
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.horizontalGradient(listOf(BrandBlueDark, BrandBlue)))
                .statusBarsPadding()
                .padding(horizontal = 4.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onNavigateBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
            }
            Column(Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val folder = pdfPath.substringBeforeLast("/", "").substringAfterLast("/")
                if (folder.isNotEmpty()) {
                    Text(
                        text = folder,
                        color = Color.White.copy(alpha = 0.8f),
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // The heart bounces whenever its state changes
            val heartScale = remember { Animatable(1f) }
            LaunchedEffect(isFavorite) {
                heartScale.snapTo(0.5f)
                heartScale.animateTo(1f, spring(dampingRatio = Spring.DampingRatioHighBouncy, stiffness = Spring.StiffnessMedium))
            }
            IconButton(onClick = { vm.toggleFavorite(isFavorite) }) {
                Icon(
                    if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                    contentDescription = if (isFavorite) "Remove from favorites" else "Add to favorites",
                    tint = if (isFavorite) Color(0xFFFF6B8B) else Color.White,
                    modifier = Modifier.graphicsLayer {
                        scaleX = heartScale.value
                        scaleY = heartScale.value
                    }
                )
            }
            Box {
                IconButton(onClick = { menuOpen = true }) {
                    Icon(Icons.Filled.MoreVert, contentDescription = "More", tint = Color.White)
                }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    DropdownMenuItem(
                        text = { Text("Bookmarks and notes") },
                        leadingIcon = { Icon(Icons.Filled.Bookmark, null) },
                        onClick = { menuOpen = false; showList = true }
                    )
                    DropdownMenuItem(
                        text = { Text("Make a lesson note from this") },
                        leadingIcon = { Icon(Icons.Filled.EditNote, null) },
                        onClick = { menuOpen = false; onMakeLessonNote() }
                    )
                    DropdownMenuItem(
                        text = { Text("Share to WhatsApp") },
                        leadingIcon = { Icon(Icons.Filled.Chat, null) },
                        onClick = { menuOpen = false; gated("Share to WhatsApp") { share(true) } }
                    )
                    DropdownMenuItem(
                        text = { Text("Share...") },
                        leadingIcon = { Icon(Icons.Filled.Share, null) },
                        onClick = { menuOpen = false; gated("Share") { share(false) } }
                    )
                    DropdownMenuItem(
                        text = { Text("Print") },
                        leadingIcon = { Icon(Icons.Filled.Print, null) },
                        onClick = {
                            menuOpen = false
                            gated("Print") { PrintUtil.printPdf(context, title) { PdfSource.open(context, pdfPath) } }
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Save a copy to a folder") },
                        leadingIcon = { Icon(Icons.Filled.Save, null) },
                        onClick = { menuOpen = false; gated("Save a copy to a folder") { saveCopy.launch("$title.pdf") } }
                    )
                }
            }
        }

        // ---- Pages ---------------------------------------------------------------------------
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            when (val s = state) {
                is ReaderState.Loading -> CircularProgressIndicator(color = BrandBlue)
                is ReaderState.Error -> Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(32.dp)
                ) {
                    Icon(Icons.Filled.ErrorOutline, contentDescription = null, tint = PdfRed)
                    Spacer(Modifier.height(8.dp))
                    Text(s.message, color = MaterialTheme.colorScheme.error)
                }
                is ReaderState.Ready -> ReaderPages(
                    vm = vm,
                    pageSizes = s.pageSizes,
                    startPage = s.startPage,
                    jumpRequest = jumpRequest,
                    onJumpHandled = { jumpRequest = null },
                    onPageChanged = { currentPage = it }
                )
            }
        }

        // ---- Bottom page controls ------------------------------------------------------------
        if (totalPages > 0) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .navigationBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                LinearProgressIndicator(
                    progress = { ((currentPage + 1f) / totalPages).coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(50)),
                    color = BrandGreen,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { vm.toggleBookmark(currentPage) }) {
                        Icon(
                            if (hasBookmark) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                            contentDescription = if (hasBookmark) "Remove bookmark" else "Bookmark this page",
                            tint = if (hasBookmark) BrandGreen else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = { if (currentPage > 0) jumpRequest = currentPage - 1 }, enabled = currentPage > 0) {
                        Icon(Icons.Filled.ChevronLeft, contentDescription = "Previous page")
                    }
                    Text(
                        "Page ${currentPage + 1} of $totalPages",
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { showGoTo = true }
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                    )
                    IconButton(
                        onClick = { if (currentPage < totalPages - 1) jumpRequest = currentPage + 1 },
                        enabled = currentPage < totalPages - 1
                    ) {
                        Icon(Icons.Filled.ChevronRight, contentDescription = "Next page")
                    }
                    IconButton(onClick = { showNote = true }) {
                        Icon(
                            Icons.Filled.NoteAlt,
                            contentDescription = "Note for this page",
                            tint = if (noteForPage != null) BrandGreen else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }

    // ---- Dialogs -----------------------------------------------------------------------------
    AdGateDialog(adGate) { adGate = null }

    if (showGoTo) {
        var text by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showGoTo = false },
            title = { Text("Go to page") },
            text = {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it.filter(Char::isDigit).take(5) },
                    label = { Text("1 - $totalPages") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    text.toIntOrNull()?.let { jumpRequest = (it - 1).coerceIn(0, (totalPages - 1).coerceAtLeast(0)) }
                    showGoTo = false
                }) { Text("Go") }
            },
            dismissButton = { TextButton(onClick = { showGoTo = false }) { Text("Cancel") } }
        )
    }

    if (showNote) {
        var text by remember(currentPage, noteForPage?.text) { mutableStateOf(noteForPage?.text.orEmpty()) }
        AlertDialog(
            onDismissRequest = { showNote = false },
            title = { Text("Note for page ${currentPage + 1}") },
            text = {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 3,
                    placeholder = { Text("Write a reminder for this page") }
                )
            },
            confirmButton = {
                TextButton(onClick = { vm.saveNote(currentPage, text); showNote = false }) { Text("Save") }
            },
            dismissButton = {
                Row {
                    if (noteForPage != null) {
                        TextButton(onClick = { vm.deleteNote(currentPage); showNote = false }) { Text("Delete") }
                    }
                    TextButton(onClick = { showNote = false }) { Text("Cancel") }
                }
            }
        )
    }

    if (showList) {
        AlertDialog(
            onDismissRequest = { showList = false },
            title = { Text("Bookmarks and notes") },
            text = {
                if (bookmarks.isEmpty() && notes.isEmpty()) {
                    Text("Nothing saved yet. Use the bookmark and note buttons at the bottom of the page.")
                } else {
                    LazyColumn(Modifier.fillMaxWidth()) {
                        items(bookmarks, key = { "b${it.id}" }) { b ->
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .clickable { jumpRequest = b.page; showList = false }
                                    .padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Filled.Bookmark, null, tint = BrandGreen)
                                Spacer(Modifier.width(10.dp))
                                Text("Page ${b.page + 1}", Modifier.weight(1f))
                                IconButton(onClick = { vm.deleteBookmark(b.id) }) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Delete bookmark")
                                }
                            }
                        }
                        items(notes, key = { "n${it.page}" }) { n ->
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .clickable { jumpRequest = n.page; showList = false }
                                    .padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Filled.NoteAlt, null, tint = BrandBlue)
                                Spacer(Modifier.width(10.dp))
                                Column(Modifier.weight(1f)) {
                                    Text("Page ${n.page + 1}", fontWeight = FontWeight.SemiBold)
                                    Text(n.text, maxLines = 2, overflow = TextOverflow.Ellipsis, fontSize = 13.sp)
                                }
                                IconButton(onClick = { vm.deleteNote(n.page) }) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Delete note")
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showList = false }) { Text("Close") } }
        )
    }
}

/**
 * Continuous vertical scrolling through every page, with pinch / double-tap zoom.
 *
 * Zoom works by making the pages wider (and the list scroll sideways), not by magnifying a small
 * picture, so after zooming each page is re-rendered at the new size and stays sharp.
 * While the fingers are still moving the list is just stretched (cheap); when they lift, the real
 * zoom is applied.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ReaderPages(
    vm: ReaderViewModel,
    pageSizes: List<IntArray>,
    startPage: Int,
    jumpRequest: Int?,
    onJumpHandled: () -> Unit,
    onPageChanged: (Int) -> Unit
) {
    val count = pageSizes.size
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = startPage.coerceIn(0, count - 1))
    val hScroll = rememberScrollState()
    var zoom by rememberSaveable { mutableFloatStateOf(1f) }
    var gestureZoom by remember { mutableFloatStateOf(1f) }
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .background(Color(0xFF9AA3B5))
    ) {
        val viewportPx = constraints.maxWidth
        val pageWidthPx = (viewportPx * zoom).toInt().coerceAtLeast(1)
        // Rendering width is rounded up to a multiple of 256px, so small zoom changes re-use cached pages.
        val renderWidth = ((pageWidthPx + 255) / 256) * 256

        fun applyZoom(newZoom: Float) {
            val target = newZoom.coerceIn(1f, 4f)
            val ratio = target / zoom
            if (ratio == 1f && gestureZoom == 1f) return
            val index = listState.firstVisibleItemIndex
            val offset = listState.firstVisibleItemScrollOffset
            val hValue = hScroll.value
            scope.launch {
                zoom = target
                gestureZoom = 1f
                // wait for the new layout, then keep the same spot of the document on screen
                androidx.compose.runtime.withFrameNanos { }
                androidx.compose.runtime.withFrameNanos { }
                hScroll.scrollTo(((hValue + viewportPx / 2f) * ratio - viewportPx / 2f).toInt().coerceAtLeast(0))
                listState.scrollToItem(index, (offset * ratio).toInt())
            }
        }

        // Jump requests from the page buttons, bookmarks and "go to page".
        LaunchedEffect(jumpRequest) {
            jumpRequest?.let {
                listState.animateScrollToItem(it.coerceIn(0, count - 1))
                onJumpHandled()
            }
        }

        // Which page is in the middle of the screen = the current page.
        LaunchedEffect(listState) {
            snapshotFlow {
                val info = listState.layoutInfo
                val center = (info.viewportStartOffset + info.viewportEndOffset) / 2
                info.visibleItemsInfo.firstOrNull { it.offset <= center && it.offset + it.size >= center }?.index
                    ?: listState.firstVisibleItemIndex
            }.collect { onPageChanged(it) }
        }

        // Get the next pages ready before the teacher scrolls to them.
        LaunchedEffect(listState, renderWidth) {
            snapshotFlow { listState.firstVisibleItemIndex }.collect { first ->
                for (p in (first - 1)..(first + 3)) {
                    if (p in 0 until count) launch { vm.pageBitmap(p, renderWidth) }
                }
            }
        }

        Box(
            Modifier
                .fillMaxSize()
                // Two-finger pinch. One-finger drags are left alone so the list still scrolls.
                .pointerInput(Unit) {
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                        var pinched = false
                        do {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            if (event.changes.count { it.pressed } >= 2) {
                                pinched = true
                                val z = event.calculateZoom()
                                if (z != 1f) {
                                    gestureZoom = (gestureZoom * z).coerceIn(1f / zoom, 4f / zoom)
                                }
                                event.changes.forEach { if (it.positionChanged()) it.consume() }
                            }
                        } while (event.changes.any { it.pressed })
                        if (pinched) applyZoom(zoom * gestureZoom)
                    }
                }
                .pointerInput(Unit) {
                    detectTapGestures(onDoubleTap = { applyZoom(if (zoom > 1.05f) 1f else 2.5f) })
                }
                .graphicsLayer {
                    scaleX = gestureZoom
                    scaleY = gestureZoom
                }
        ) {
            Box(
                Modifier
                    .fillMaxSize()
                    .horizontalScroll(hScroll)
            ) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .width(with(density) { pageWidthPx.toDp() })
                        .fillMaxHeight(),
                    contentPadding = PaddingValues(vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(count = count, key = { it }) { page ->
                        PageItem(vm, page, pageSizes[page], renderWidth)
                    }
                }
            }
        }
    }
}

@Composable
private fun PageItem(vm: ReaderViewModel, page: Int, size: IntArray, renderWidth: Int) {
    // Keep showing the previous (blurrier) version while a sharper one is being drawn.
    var bitmap by remember(page) { mutableStateOf<Bitmap?>(vm.anyCached(page)) }
    LaunchedEffect(page, renderWidth) {
        vm.pageBitmap(page, renderWidth)?.let { bitmap = it }
    }
    Box(
        Modifier
            .fillMaxWidth()
            .aspectRatio(size[0].toFloat() / size[1].toFloat())
            .background(Color.White),
        contentAlignment = Alignment.Center
    ) {
        val b = bitmap
        if (b != null) {
            Image(
                bitmap = b.asImageBitmap(),
                contentDescription = "Page ${page + 1}",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.FillBounds
            )
        } else {
            CircularProgressIndicator(modifier = Modifier.size(28.dp), color = BrandBlue, strokeWidth = 3.dp)
        }
    }
}
