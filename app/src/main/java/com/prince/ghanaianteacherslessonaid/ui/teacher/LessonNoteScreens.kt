@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.prince.ghanaianteacherslessonaid.ui.teacher

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import com.prince.ghanaianteacherslessonaid.ads.NativeAdRow
import com.prince.ghanaianteacherslessonaid.ads.NativeAdState
import com.prince.ghanaianteacherslessonaid.ads.rememberNativeAd
import com.prince.ghanaianteacherslessonaid.data.local.LessonNoteEntity
import com.prince.ghanaianteacherslessonaid.data.local.TlmItemEntity
import com.prince.ghanaianteacherslessonaid.ui.components.EmptyState
import com.prince.ghanaianteacherslessonaid.ui.theme.BrandBlue
import com.prince.ghanaianteacherslessonaid.ui.theme.BrandGreen
import com.prince.ghanaianteacherslessonaid.ui.tools.*
import com.prince.ghanaianteacherslessonaid.util.AppSettings
import com.prince.ghanaianteacherslessonaid.util.Dates
import com.prince.ghanaianteacherslessonaid.util.PrintUtil
import com.prince.ghanaianteacherslessonaid.util.ShareUtil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// ---------------------------------------------------------------------------------------------
// List of lesson notes
// ---------------------------------------------------------------------------------------------

@Composable
fun LessonNotesScreen(onBack: () -> Unit, onOpenNote: (Long) -> Unit) {
    val vm = appViewModel("planner") { PlannerViewModel(it) }
    val notes by vm.lessonNotes.collectAsState()
    var deleting by remember { mutableStateOf<LessonNoteEntity?>(null) }
    var query by remember { mutableStateOf("") }
    val adState = rememberNativeAd()
    val shown = notes.filter {
        query.isBlank() || (it.title + " " + it.subject + " " + it.classLevel).contains(query, ignoreCase = true)
    }

    ToolScaffold(
        title = "Lesson notes",
        subtitle = "Write, print and share",
        onBack = onBack,
        fab = { AddFab(onClick = { onOpenNote(0L) }, description = "New lesson note") }
    ) {
        if (notes.isEmpty()) {
            EmptyState(Icons.Filled.Description, "No lesson notes yet", "Tap + to write one. You can also start a note from any PDF in the library (reader menu).")
        } else {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                FormField("Search notes", query, { query = it })
            }
            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (adState !is NativeAdState.Failed) {
                    item(key = "native-ad") { NativeAdRow(adState) }
                }
                items(shown, key = { it.id }) { n ->
                    RowCard(onClick = { onOpenNote(n.id) }) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(n.title, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                SmallLabel(listOf(n.classLevel, n.subject, if (n.week.isNotBlank()) "Week ${n.week}" else "").filter { it.isNotBlank() }.joinToString("  •  "))
                                SmallLabel(Dates.pretty(n.date))
                            }
                            IconButton(onClick = { deleting = n }) { Icon(Icons.Filled.Delete, "Delete note") }
                        }
                    }
                }
                item { Spacer(Modifier.height(72.dp)) }
            }
        }
    }
    deleting?.let { n ->
        ConfirmDialog("Delete \"${n.title}\"?", "This lesson note and its checklist will be removed.", onConfirm = { vm.deleteNote(n.id) }, onDismiss = { deleting = null })
    }
}

// ---------------------------------------------------------------------------------------------
// Editor
// ---------------------------------------------------------------------------------------------

@Composable
fun LessonNoteEditorScreen(noteId: Long, fromPdf: String?, onBack: () -> Unit, onOpenPdf: (String) -> Unit) {
    val vm = appViewModel("note:$noteId:${fromPdf.orEmpty()}") { LessonNoteEditorViewModel(it, noteId, fromPdf) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val settings = remember { AppSettings(context) }
    val loaded by vm.loaded.collectAsState()
    val n by vm.draft.collectAsState()
    var menu by remember { mutableStateOf(false) }
    var tlmText by remember { mutableStateOf("") }
    val tlm by remember(n.id) { if (n.id == 0L) emptyFlow<List<TlmItemEntity>>() else vm.tlm() }.collectAsState(initial = emptyList())

    fun saveAndExit() {
        scope.launch {
            // an untouched blank note is not worth saving
            val blank = n.id == 0L && n.title.isBlank() && n.subject.isBlank() && n.starter.isBlank() && n.mainActivities.isBlank() && n.strand.isBlank()
            if (!blank) vm.save()
            onBack()
        }
    }
    BackHandler { saveAndExit() }

    fun export(whatsApp: Boolean?) {
        scope.launch {
            val id = vm.save()
            val note = vm.draft.value
            val items = if (id != 0L) tlm else emptyList()
            if (whatsApp == true) {
                ShareUtil.shareText(context, LessonNoteExport.toText(note, items), whatsApp = true)
            } else {
                try {
                    val bytes = withContext(Dispatchers.Default) { LessonNoteExport.toPdf(note, settings, items) }
                    val name = ("Lesson note - " + note.title).replace(Regex("[\\\\/:*?\"<>|]"), "_") + ".pdf"
                    if (whatsApp == null) PrintUtil.printPdf(context, name) { bytes.inputStream() }
                    else ShareUtil.shareFile(context, ShareUtil.textFileUri(context, name, bytes), "application/pdf", "Share lesson note")
                } catch (e: Exception) {
                    Toast.makeText(context, "Could not create the PDF", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    ToolScaffold(
        title = if (noteId == 0L && n.id == 0L) "New lesson note" else "Lesson note",
        subtitle = n.subject.ifBlank { null },
        onBack = { saveAndExit() },
        actions = {
            IconButton(onClick = { scope.launch { vm.save(); Toast.makeText(context, "Saved", Toast.LENGTH_SHORT).show() } }) {
                Icon(Icons.Filled.Save, "Save", tint = Color.White)
            }
            Box {
                IconButton(onClick = { menu = true }) { Icon(Icons.Filled.MoreVert, "More", tint = Color.White) }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    DropdownMenuItem(text = { Text("Share PDF") }, leadingIcon = { Icon(Icons.Filled.Share, null) }, onClick = { menu = false; export(false) })
                    DropdownMenuItem(text = { Text("Send text to WhatsApp") }, leadingIcon = { Icon(Icons.Filled.Chat, null) }, onClick = { menu = false; export(true) })
                    DropdownMenuItem(text = { Text("Print") }, leadingIcon = { Icon(Icons.Filled.Print, null) }, onClick = { menu = false; export(null) })
                    if (n.sourcePdfId.isNotBlank()) {
                        DropdownMenuItem(text = { Text("Open source PDF") }, leadingIcon = { Icon(Icons.Filled.PictureAsPdf, null) }, onClick = {
                            menu = false
                            scope.launch { vm.save(); onOpenPdf(n.sourcePdfId) }
                        })
                    }
                }
            }
        }
    ) {
        if (!loaded) return@ToolScaffold
        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            FormField("Topic / title", n.title, { v -> vm.update { it.copy(title = v) } })
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(Modifier.weight(1f)) { FormField("Class", n.classLevel, { v -> vm.update { it.copy(classLevel = v) } }, placeholder = "Basic 4") }
                Box(Modifier.weight(1f)) { FormField("Week", n.week, { v -> vm.update { it.copy(week = v) } }) }
            }
            FormField("Subject", n.subject, { v -> vm.update { it.copy(subject = v) } })
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(Modifier.weight(1f)) { DateField("Date", n.date, { v -> vm.update { it.copy(date = v) } }) }
                Box(Modifier.weight(1f)) { FormField("Duration", n.duration, { v -> vm.update { it.copy(duration = v) } }) }
            }
            FormField("Strand", n.strand, { v -> vm.update { it.copy(strand = v) } })
            FormField("Sub-strand", n.subStrand, { v -> vm.update { it.copy(subStrand = v) } })
            FormField("Content standard", n.contentStandard, { v -> vm.update { it.copy(contentStandard = v) } }, singleLine = false, minLines = 2)
            FormField("Indicator", n.indicator, { v -> vm.update { it.copy(indicator = v) } }, singleLine = false, minLines = 2)
            FormField("Core competencies", n.competencies, { v -> vm.update { it.copy(competencies = v) } }, singleLine = false, minLines = 2)
            FormField("Teaching / learning materials", n.tlm, { v -> vm.update { it.copy(tlm = v) } }, singleLine = false, minLines = 2)

            SectionLabel("Lesson phases")
            FormField("Phase 1: Starter", n.starter, { v -> vm.update { it.copy(starter = v) } }, singleLine = false, minLines = 3)
            FormField("Phase 2: Main activities (new learning)", n.mainActivities, { v -> vm.update { it.copy(mainActivities = v) } }, singleLine = false, minLines = 5)
            FormField("Phase 3: Plenary / reflection", n.plenary, { v -> vm.update { it.copy(plenary = v) } }, singleLine = false, minLines = 3)
            FormField("Evaluation / exercise", n.evaluation, { v -> vm.update { it.copy(evaluation = v) } }, singleLine = false, minLines = 3)
            FormField("Reference", n.reference, { v -> vm.update { it.copy(reference = v) } }, singleLine = false, minLines = 2)

            SectionLabel("Teaching aids checklist")
            if (n.id == 0L) {
                Text("Save the note (the disk button at the top) to add a checklist for it.", style = MaterialTheme.typography.bodySmall)
            } else {
                tlm.forEach { item ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = item.done, onCheckedChange = { vm.toggleTlm(item) })
                        Text(
                            item.text,
                            Modifier.weight(1f),
                            textDecoration = if (item.done) TextDecoration.LineThrough else null
                        )
                        IconButton(onClick = { vm.deleteTlm(item.id) }) { Icon(Icons.Filled.Close, "Remove") }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1f)) { FormField("Add item", tlmText, { tlmText = it }, placeholder = "e.g. Chart of the water cycle") }
                    IconButton(onClick = { vm.addTlm(tlmText); tlmText = "" }) { Icon(Icons.Filled.Add, "Add item") }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

// ---------------------------------------------------------------------------------------------
// All teaching-aid checklists in one place
// ---------------------------------------------------------------------------------------------

@Composable
fun TlmScreen(onBack: () -> Unit) {
    val vm = appViewModel("planner") { PlannerViewModel(it) }
    val items by vm.allTlm.collectAsState()
    val notes by vm.lessonNotes.collectAsState()
    var text by remember { mutableStateOf("") }
    val titles = notes.associate { it.id to it.title }
    val grouped = items.groupBy { it.noteId }
    val open = items.count { !it.done }

    ToolScaffold(title = "Teaching aids", subtitle = "$open still to prepare", onBack = onBack) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) { FormField("Add a general item", text, { text = it }, placeholder = "e.g. Bring flash cards") }
            IconButton(onClick = { vm.addTlm(0L, text); text = "" }) { Icon(Icons.Filled.Add, "Add") }
        }
        if (items.isEmpty()) {
            EmptyState(Icons.Filled.Checklist, "Nothing on the list", "Add items here, or inside a lesson note.")
        } else {
            LazyColumn(contentPadding = PaddingValues(horizontal = 16.dp)) {
                grouped.forEach { (noteId, list) ->
                    item(key = "h$noteId") { SectionLabel(if (noteId == 0L) "General" else titles[noteId] ?: "Lesson note") }
                    items(list, key = { it.id }) { item ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = item.done, onCheckedChange = { vm.toggleTlm(item) })
                            Text(item.text, Modifier.weight(1f), textDecoration = if (item.done) TextDecoration.LineThrough else null)
                            IconButton(onClick = { vm.deleteTlm(item.id) }) { Icon(Icons.Filled.Close, "Remove") }
                        }
                    }
                }
                item { Spacer(Modifier.height(24.dp)) }
            }
        }
    }
}
