@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.prince.ghanaianteacherslessonaid.ui.data

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.prince.ghanaianteacherslessonaid.ads.NativeAdRow
import com.prince.ghanaianteacherslessonaid.ads.NativeAdState
import com.prince.ghanaianteacherslessonaid.ads.rememberNativeAd
import com.prince.ghanaianteacherslessonaid.data.repository.BackupManager
import com.prince.ghanaianteacherslessonaid.data.repository.PackManager
import com.prince.ghanaianteacherslessonaid.data.repository.PdfSource
import com.prince.ghanaianteacherslessonaid.ui.components.EmptyState
import com.prince.ghanaianteacherslessonaid.ui.tools.*
import com.prince.ghanaianteacherslessonaid.util.Dates
import com.prince.ghanaianteacherslessonaid.util.ShareUtil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

// ---------------------------------------------------------------------------------------------
// Backup and restore
// ---------------------------------------------------------------------------------------------

@Composable
fun BackupScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var pendingRestore by remember { mutableStateOf<String?>(null) }
    val fileName = "LessonAid-backup-${Dates.today()}.json"

    fun toast(msg: String) = Toast.makeText(context, msg, Toast.LENGTH_LONG).show()

    val save = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) scope.launch {
            busy = true
            try {
                val json = BackupManager.export(context)
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri, "wt")?.use { it.write(json.toByteArray(Charsets.UTF_8)) }
                        ?: throw java.io.IOException("cannot write")
                }
                toast("Backup saved")
            } catch (e: Exception) {
                toast("Could not save the backup")
            }
            busy = false
        }
    }
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) scope.launch {
            val text = withContext(Dispatchers.IO) {
                try {
                    context.contentResolver.openInputStream(uri)?.use { s ->
                        // a backup is text; refuse anything absurdly large
                        val bytes = s.readNBytesCompat(64L * 1024 * 1024)
                        String(bytes, Charsets.UTF_8)
                    }
                } catch (e: Exception) { null }
            }
            if (text == null) toast("Could not read that file") else pendingRestore = text
        }
    }

    ToolScaffold(title = "Backup & restore", subtitle = "Keep your records safe", onBack = onBack) {
        Column(Modifier.padding(16.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            RowCard {
                Text("What is saved", style = MaterialTheme.typography.titleSmall)
                SmallLabel("Classes, students, attendance, marks, report comments, lesson notes, timetable, calendar, scheme tracker, diary text, flashcards, question banks, word lists, CPD, bookmarks, notes, favourites and school settings. PDFs and voice memos are not included.")
            }
            Button(enabled = !busy, modifier = Modifier.fillMaxWidth(), onClick = { save.launch(fileName) }) {
                Icon(Icons.Filled.Save, null); HSpace(8); Text("Save backup to a file")
            }
            OutlinedButton(enabled = !busy, modifier = Modifier.fillMaxWidth(), onClick = {
                scope.launch {
                    busy = true
                    try {
                        val json = BackupManager.export(context)
                        val uri = withContext(Dispatchers.IO) { ShareUtil.textFileUri(context, fileName, json.toByteArray(Charsets.UTF_8)) }
                        ShareUtil.shareFile(context, uri, "application/json", "Send backup", whatsApp = false)
                    } catch (e: Exception) { toast("Could not create the backup") }
                    busy = false
                }
            }) { Icon(Icons.Filled.Share, null); HSpace(8); Text("Send backup (WhatsApp, email, Drive)") }
            HorizontalDivider()
            OutlinedButton(enabled = !busy, modifier = Modifier.fillMaxWidth(), onClick = {
                pick.launch(arrayOf("application/json", "text/plain", "application/octet-stream"))
            }) { Icon(Icons.Filled.Restore, null); HSpace(8); Text("Restore from a backup file") }
            SmallLabel("Restoring replaces the records on this phone with the ones in the backup.")
            if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
        }
    }

    pendingRestore?.let { json ->
        ConfirmDialog(
            title = "Replace records on this phone?",
            message = "Everything you have saved here will be replaced by the backup. This cannot be undone.",
            confirmLabel = "Restore",
            onConfirm = {
                scope.launch {
                    busy = true
                    val n = BackupManager.restore(context, json)
                    busy = false
                    toast(if (n >= 0) "Restored $n records" else "That is not a valid backup. Nothing was changed.")
                }
            },
            onDismiss = { pendingRestore = null }
        )
    }
}

private fun java.io.InputStream.readNBytesCompat(limit: Long): ByteArray {
    val out = java.io.ByteArrayOutputStream()
    val buf = ByteArray(32 * 1024)
    var total = 0L
    while (true) {
        val n = read(buf)
        if (n < 0) break
        total += n
        if (total > limit) throw java.io.IOException("too large")
        out.write(buf, 0, n)
    }
    return out.toByteArray()
}

// ---------------------------------------------------------------------------------------------
// Imported packs
// ---------------------------------------------------------------------------------------------

@Composable
fun PacksScreen(onBack: () -> Unit, onOpenPdf: (String) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var files by remember { mutableStateOf<List<File>>(emptyList()) }
    var busy by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<File?>(null) }
    val root = remember { PdfSource.importedRoot(context) }
    val adState = rememberNativeAd()

    fun refresh() { scope.launch { files = withContext(Dispatchers.IO) { PackManager.list(context) } } }
    LaunchedEffect(Unit) { refresh() }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isNotEmpty()) scope.launch {
            busy = true
            val r = PackManager.importFiles(context, uris)
            busy = false
            Toast.makeText(context, "Added ${r.added} PDF(s)" + if (r.skipped > 0) ", skipped ${r.skipped}" else "", Toast.LENGTH_LONG).show()
            refresh()
        }
    }

    ToolScaffold(
        title = "Imported PDFs",
        subtitle = "Packs from colleagues",
        onBack = onBack,
        fab = { AddFab(onClick = { picker.launch(arrayOf("application/pdf", "application/zip", "application/x-zip-compressed")) }, icon = Icons.Filled.FileDownload, description = "Import PDFs") }
    ) {
        if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
        if (files.isEmpty()) {
            EmptyState(Icons.Filled.FolderZip, "Nothing imported yet",
                "When a colleague sends you PDFs or a ZIP of PDFs (WhatsApp, Bluetooth, Drive, a flash drive), tap the button and pick them. They appear in the library under \"Imported\" and work offline.")
        } else {
            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (adState !is NativeAdState.Failed) {
                    item(key = "native-ad") { NativeAdRow(adState) }
                }
                items(files, key = { it.path }) { f ->
                    val rel = PdfSource.IMPORTED_PREFIX + f.relativeTo(root).invariantSeparatorsPath
                    RowCard(onClick = { onOpenPdf(rel) }) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(f.nameWithoutExtension, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                SmallLabel(f.relativeTo(root).parent.orEmpty().ifEmpty { "Imported" } + "  •  ${f.length() / 1024} KB")
                            }
                            IconButton(onClick = { deleting = f }) { Icon(Icons.Filled.Delete, "Remove") }
                        }
                    }
                }
                item { Spacer(Modifier.height(72.dp)) }
            }
        }
    }
    deleting?.let { f ->
        ConfirmDialog("Remove \"${f.nameWithoutExtension}\"?", "The file is deleted from this phone.", confirmLabel = "Remove",
            onConfirm = { scope.launch { PackManager.delete(context, f); refresh() } }, onDismiss = { deleting = null })
    }
}
