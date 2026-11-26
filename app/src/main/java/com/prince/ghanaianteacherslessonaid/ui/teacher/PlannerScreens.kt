@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.prince.ghanaianteacherslessonaid.ui.teacher

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import androidx.core.content.ContextCompat
import com.prince.ghanaianteacherslessonaid.data.local.DiaryEntity
import com.prince.ghanaianteacherslessonaid.data.local.EventEntity
import com.prince.ghanaianteacherslessonaid.data.local.EventType
import com.prince.ghanaianteacherslessonaid.data.local.SchemeTopicEntity
import com.prince.ghanaianteacherslessonaid.data.local.TimetableEntity
import com.prince.ghanaianteacherslessonaid.ui.components.EmptyState
import com.prince.ghanaianteacherslessonaid.ui.theme.BrandBlue
import com.prince.ghanaianteacherslessonaid.ui.theme.BrandGreen
import com.prince.ghanaianteacherslessonaid.ui.theme.PdfRed
import com.prince.ghanaianteacherslessonaid.ui.theme.TileOrange
import com.prince.ghanaianteacherslessonaid.ui.theme.TilePurple
import com.prince.ghanaianteacherslessonaid.ui.theme.TileTeal
import com.prince.ghanaianteacherslessonaid.ui.theme.TileYellow
import com.prince.ghanaianteacherslessonaid.ui.tools.*
import com.prince.ghanaianteacherslessonaid.util.Dates
import com.prince.ghanaianteacherslessonaid.util.VoicePlayer
import com.prince.ghanaianteacherslessonaid.util.VoiceRecorder
import java.io.File

// ---------------------------------------------------------------------------------------------
// Calendar
// ---------------------------------------------------------------------------------------------

private val reminderOptions = listOf(
    "At the time" to 0, "10 minutes before" to 10, "30 minutes before" to 30,
    "1 hour before" to 60, "1 day before" to 1440
)

private fun eventColor(type: String): Color = when (type) {
    EventType.EXAM -> PdfRed
    EventType.DEADLINE -> TileOrange.second
    EventType.MEETING -> TilePurple.second
    EventType.HOLIDAY -> BrandGreen
    EventType.CLASS -> BrandBlue
    else -> TileTeal.second
}

@Composable
fun CalendarScreen(onBack: () -> Unit) {
    val vm = appViewModel("planner") { PlannerViewModel(it) }
    val events by vm.events.collectAsState()
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var month by rememberSaveable { mutableStateOf(Dates.monthStart(Dates.today())) }
    var editing by remember { mutableStateOf<EventEntity?>(null) }
    var adding by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<EventEntity?>(null) }
    val today = Dates.today()

    val shown = if (tab == 0) events.filter { it.date >= Dates.monthStart(month) && it.date <= Dates.monthEnd(month) }
    else events.filter { it.date >= today }.take(60)

    ToolScaffold(
        title = "Calendar",
        subtitle = "Exams, deadlines and reminders",
        onBack = onBack,
        fab = { AddFab(onClick = { adding = true }, description = "Add event") }
    ) {
        SimpleTabs(listOf("Month", "Upcoming"), tab) { tab = it }
        if (tab == 0) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { month = Dates.monthStart(Dates.addDays(month, -1)) }) { Icon(Icons.Filled.ChevronLeft, "Previous month") }
                Text(Dates.monthLabel(month), Modifier.weight(1f), fontWeight = FontWeight.SemiBold, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                IconButton(onClick = { month = Dates.addDays(Dates.monthEnd(month), 1) }) { Icon(Icons.Filled.ChevronRight, "Next month") }
            }
        }
        if (shown.isEmpty()) {
            EmptyState(Icons.Filled.CalendarMonth, "Nothing scheduled", "Tap + to add an exam, deadline, meeting or reminder.")
        } else {
            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(shown, key = { it.id }) { e ->
                    RowCard(onClick = { editing = e }) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.width(5.dp).height(44.dp).background(eventColor(e.type), RoundedCornerShape(3.dp)))
                            HSpace(12)
                            Column(Modifier.weight(1f)) {
                                Text(e.title, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                SmallLabel("${Dates.pretty(e.date)}  •  ${Dates.timeLabel(e.timeMinutes)}  •  ${e.type}")
                                if (e.remind) SmallLabel("Reminder on")
                            }
                            IconButton(onClick = { deleting = e }) { Icon(Icons.Filled.Delete, "Delete event") }
                        }
                    }
                }
                item { Spacer(Modifier.height(72.dp)) }
            }
        }
    }

    if (adding) EventDialog(null, if (tab == 0 && month > today) month else today, { vm.saveEvent(it) }) { adding = false }
    editing?.let { e -> EventDialog(e, e.date, { vm.saveEvent(it) }) { editing = null } }
    deleting?.let { e -> ConfirmDialog("Delete \"${e.title}\"?", "Its reminder is cancelled too.", onConfirm = { vm.deleteEvent(e.id) }, onDismiss = { deleting = null }) }
}

@Composable
private fun EventDialog(existing: EventEntity?, defaultDate: String, onSave: (EventEntity) -> Unit, onDismiss: () -> Unit) {
    val context = LocalContext.current
    var title by remember { mutableStateOf(existing?.title.orEmpty()) }
    var date by remember { mutableStateOf(existing?.date ?: defaultDate) }
    var time by remember { mutableIntStateOf(existing?.timeMinutes ?: -1) }
    var type by remember { mutableStateOf(existing?.type ?: EventType.OTHER) }
    var note by remember { mutableStateOf(existing?.note.orEmpty()) }
    var remind by remember { mutableStateOf(existing?.remind ?: false) }
    var before by remember { mutableIntStateOf(existing?.remindMinutesBefore ?: 60) }

    val askPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (!granted) Toast.makeText(context, "Allow notifications in Settings to get reminders.", Toast.LENGTH_LONG).show()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "New event" else "Edit event") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                FormField("Title", title, { title = it }, placeholder = "e.g. Mid-term exams begin")
                DateField("Date", date, { date = it })
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1f)) { TimeField("Time", time, { time = it }) }
                    if (time >= 0) TextButton(onClick = { time = -1 }) { Text("All day") }
                }
                DropdownField("Type", EventType.all, type, { type = it })
                FormField("Note", note, { note = it }, singleLine = false, minLines = 2)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Remind me", Modifier.weight(1f))
                    Switch(checked = remind, onCheckedChange = { on ->
                        remind = on
                        if (on && Build.VERSION.SDK_INT >= 33 &&
                            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                        ) askPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                    })
                }
                if (remind) {
                    DropdownField("When", reminderOptions.map { it.first }, reminderOptions.firstOrNull { it.second == before }?.first ?: reminderOptions[3].first,
                        { label -> before = reminderOptions.first { it.first == label }.second })
                    if (time < 0) Text("All-day events remind at 07:00.", style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            TextButton(enabled = title.isNotBlank(), onClick = {
                onSave(EventEntity(existing?.id ?: 0L, title.trim(), date, time, type, note.trim(), remind, before))
                onDismiss()
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

// ---------------------------------------------------------------------------------------------
// Timetable
// ---------------------------------------------------------------------------------------------

@Composable
fun TimetableScreen(onBack: () -> Unit) {
    val vm = appViewModel("planner") { PlannerViewModel(it) }
    val slots by vm.timetable.collectAsState()
    val todayIdx = Dates.dayOfWeekMonFirst(Dates.today()).coerceIn(1, 5)
    var day by rememberSaveable { mutableIntStateOf(todayIdx) }
    var editing by remember { mutableStateOf<TimetableEntity?>(null) }
    var adding by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<TimetableEntity?>(null) }
    val shown = slots.filter { it.day == day }

    ToolScaffold(
        title = "Timetable",
        subtitle = Dates.dayName(day),
        onBack = onBack,
        fab = { AddFab(onClick = { adding = true }, description = "Add lesson") }
    ) {
        SimpleTabs(listOf("Mon", "Tue", "Wed", "Thu", "Fri"), day - 1) { day = it + 1 }
        if (shown.isEmpty()) {
            EmptyState(Icons.Filled.Schedule, "No lessons on ${Dates.dayName(day)}", "Tap + to add a period.")
        } else {
            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(shown, key = { it.id }) { s ->
                    RowCard(onClick = { editing = s }) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.width(92.dp)) {
                                Text(Dates.timeLabel(s.startMin), fontWeight = FontWeight.Bold, color = BrandBlue)
                                SmallLabel("to ${Dates.timeLabel(s.endMin)}")
                            }
                            Column(Modifier.weight(1f)) {
                                Text(s.subject, style = MaterialTheme.typography.titleSmall)
                                SmallLabel(listOf(s.className, s.room).filter { it.isNotBlank() }.joinToString("  •  "))
                            }
                            IconButton(onClick = { deleting = s }) { Icon(Icons.Filled.Delete, "Delete lesson") }
                        }
                    }
                }
                item { Spacer(Modifier.height(72.dp)) }
            }
        }
    }
    if (adding) SlotDialog(null, day, { vm.saveSlot(it) }) { adding = false }
    editing?.let { s -> SlotDialog(s, s.day, { vm.saveSlot(it) }) { editing = null } }
    deleting?.let { s -> ConfirmDialog("Delete this lesson?", "${s.subject} at ${Dates.timeLabel(s.startMin)}", onConfirm = { vm.deleteSlot(s.id) }, onDismiss = { deleting = null }) }
}

@Composable
private fun SlotDialog(existing: TimetableEntity?, defaultDay: Int, onSave: (TimetableEntity) -> Unit, onDismiss: () -> Unit) {
    val days = (1..5).map { Dates.dayName(it) }
    var day by remember { mutableIntStateOf(existing?.day ?: defaultDay) }
    var start by remember { mutableIntStateOf(existing?.startMin ?: 8 * 60) }
    var end by remember { mutableIntStateOf(existing?.endMin ?: 9 * 60) }
    var cls by remember { mutableStateOf(existing?.className.orEmpty()) }
    var subject by remember { mutableStateOf(existing?.subject.orEmpty()) }
    var room by remember { mutableStateOf(existing?.room.orEmpty()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Add lesson" else "Edit lesson") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                DropdownField("Day", days, Dates.dayName(day), { day = days.indexOf(it) + 1 })
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.weight(1f)) { TimeField("Starts", start, { start = it }) }
                    Box(Modifier.weight(1f)) { TimeField("Ends", end, { end = it }) }
                }
                FormField("Subject", subject, { subject = it })
                FormField("Class", cls, { cls = it }, placeholder = "e.g. Basic 4A")
                FormField("Room (optional)", room, { room = it })
            }
        },
        confirmButton = {
            TextButton(enabled = subject.isNotBlank() && end > start, onClick = {
                onSave(TimetableEntity(existing?.id ?: 0L, day, start, end, cls.trim(), subject.trim(), room.trim()))
                onDismiss()
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

// ---------------------------------------------------------------------------------------------
// Scheme of learning tracker
// ---------------------------------------------------------------------------------------------

@Composable
fun SchemeScreen(onBack: () -> Unit) {
    val vm = appViewModel("planner") { PlannerViewModel(it) }
    val topics by vm.scheme.collectAsState()
    val combos = topics.map { it.className to it.subject }.distinct()
    var selected by rememberSaveable { mutableStateOf("") }
    val labels = combos.map { "${it.first} - ${it.second}" }
    val active = if (selected in labels) selected else labels.firstOrNull().orEmpty()
    val activeCombo = combos.getOrNull(labels.indexOf(active))
    val shown = topics.filter { activeCombo != null && it.className == activeCombo.first && it.subject == activeCombo.second }
    var adding by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<SchemeTopicEntity?>(null) }
    val done = shown.count { it.done }

    ToolScaffold(
        title = "Scheme of learning",
        subtitle = if (shown.isEmpty()) "Track what you have taught" else "$done of ${shown.size} topics taught",
        onBack = onBack,
        fab = { AddFab(onClick = { adding = true }, description = "Add topics") }
    ) {
        if (shown.isEmpty()) {
            EmptyState(Icons.Filled.Checklist, "No topics yet", "Tap + and paste your scheme: one topic per line. Tick each topic off as you teach it.")
        } else {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (labels.size > 1) DropdownField("Class and subject", labels, active, { selected = it })
                LinearProgressIndicator(
                    progress = { if (shown.isEmpty()) 0f else done.toFloat() / shown.size },
                    modifier = Modifier.fillMaxWidth().height(8.dp),
                    color = BrandGreen
                )
            }
            LazyColumn(contentPadding = PaddingValues(horizontal = 16.dp)) {
                shown.groupBy { it.term }.toSortedMap().forEach { (term, list) ->
                    item(key = "term$term") { SectionLabel("Term $term") }
                    items(list, key = { it.id }) { t ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = t.done, onCheckedChange = { vm.toggleTopic(t) })
                            Column(Modifier.weight(1f)) {
                                Text("Week ${t.week}: ${t.topic}", textDecoration = if (t.done) TextDecoration.LineThrough else null)
                                if (t.done && t.doneDate.isNotBlank()) SmallLabel("Taught ${Dates.pretty(t.doneDate)}")
                            }
                            IconButton(onClick = { deleting = t }) { Icon(Icons.Filled.Close, "Remove topic") }
                        }
                    }
                }
                item { Spacer(Modifier.height(72.dp)) }
            }
        }
    }

    if (adding) {
        var cls by remember { mutableStateOf(activeCombo?.first.orEmpty()) }
        var subject by remember { mutableStateOf(activeCombo?.second.orEmpty()) }
        var term by remember { mutableIntStateOf(1) }
        var week by remember { mutableStateOf("1") }
        var lines by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { adding = false },
            title = { Text("Add topics") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    FormField("Class", cls, { cls = it }, placeholder = "e.g. Basic 4")
                    FormField("Subject", subject, { subject = it })
                    DropdownField("Term", listOf("Term 1", "Term 2", "Term 3"), "Term $term", { term = it.removePrefix("Term ").toInt() })
                    FormField("First topic is in week", week, { week = it.filter(Char::isDigit).take(2) })
                    FormField("Topics (one per line, one week each)", lines, { lines = it }, singleLine = false, minLines = 5)
                }
            },
            confirmButton = {
                TextButton(enabled = cls.isNotBlank() && subject.isNotBlank() && lines.isNotBlank(), onClick = {
                    vm.addTopics(cls, subject, term, week.toIntOrNull() ?: 1, lines)
                    selected = "${cls.trim()} - ${subject.trim()}"
                    adding = false
                }) { Text("Add") }
            },
            dismissButton = { TextButton(onClick = { adding = false }) { Text("Cancel") } }
        )
    }
    deleting?.let { t -> ConfirmDialog("Remove this topic?", t.topic, "Remove", onConfirm = { vm.deleteTopic(t.id) }, onDismiss = { deleting = null }) }
}

// ---------------------------------------------------------------------------------------------
// Teaching diary with voice memos
// ---------------------------------------------------------------------------------------------

@Composable
fun DiaryScreen(onBack: () -> Unit) {
    val vm = appViewModel("planner") { PlannerViewModel(it) }
    val context = LocalContext.current
    val entries by vm.diary.collectAsState()
    var adding by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<DiaryEntity?>(null) }
    val player = remember { VoicePlayer() }
    var playing by remember { mutableStateOf<Long?>(null) }
    DisposableEffect(Unit) { onDispose { player.stop() } }

    ToolScaffold(
        title = "Teaching diary",
        subtitle = "Reflections and voice memos",
        onBack = onBack,
        fab = { AddFab(onClick = { adding = true }, description = "New entry") }
    ) {
        if (entries.isEmpty()) {
            EmptyState(Icons.Filled.Book, "Your diary is empty", "Note what worked, what did not, and what to change next time. You can also record a voice memo.")
        } else {
            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(entries, key = { it.id }) { d ->
                    RowCard {
                        Row(verticalAlignment = Alignment.Top) {
                            Column(Modifier.weight(1f)) {
                                SmallLabel(Dates.pretty(d.date))
                                if (d.text.isNotBlank()) Text(d.text)
                                if (d.audioFile.isNotBlank()) {
                                    val isPlaying = playing == d.id
                                    TextButton(onClick = {
                                        if (isPlaying) { player.stop(); playing = null }
                                        else {
                                            val f = File(File(context.filesDir, "diary_audio"), d.audioFile)
                                            if (f.exists()) { playing = d.id; player.play(f) { playing = null } }
                                            else Toast.makeText(context, "The recording is missing", Toast.LENGTH_SHORT).show()
                                        }
                                    }) {
                                        Icon(if (isPlaying) Icons.Filled.Stop else Icons.Filled.PlayArrow, null)
                                        HSpace(6)
                                        Text(if (isPlaying) "Stop" else "Play voice memo")
                                    }
                                }
                            }
                            IconButton(onClick = { deleting = d }) { Icon(Icons.Filled.Delete, "Delete entry") }
                        }
                    }
                }
                item { Spacer(Modifier.height(72.dp)) }
            }
        }
    }

    if (adding) DiaryDialog(onSave = { vm.saveDiary(it) }, onDismiss = { adding = false })
    deleting?.let { d -> ConfirmDialog("Delete this entry?", "The voice memo (if any) is deleted too.", onConfirm = { vm.deleteDiary(d) }, onDismiss = { deleting = null }) }
}

@Composable
private fun DiaryDialog(onSave: (DiaryEntity) -> Unit, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val recorder = remember { VoiceRecorder(context) }
    var date by remember { mutableStateOf(Dates.today()) }
    var text by remember { mutableStateOf("") }
    var recording by remember { mutableStateOf(false) }
    var audio by remember { mutableStateOf("") }

    fun startRecording() {
        if (recorder.start()) recording = true
        else Toast.makeText(context, "Could not start recording", Toast.LENGTH_SHORT).show()
    }
    val askMic = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) startRecording() else Toast.makeText(context, "Microphone permission is needed to record", Toast.LENGTH_LONG).show()
    }
    // Never leave the microphone running if the dialog goes away.
    DisposableEffect(Unit) { onDispose { recorder.stopQuietly() } }
    fun cancel() {
        recorder.stopQuietly()
        if (audio.isNotBlank()) File(File(context.filesDir, "diary_audio"), audio).delete() // unsaved recording
        onDismiss()
    }

    AlertDialog(
        onDismissRequest = { cancel() },
        title = { Text("New diary entry") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                DateField("Date", date, { date = it })
                FormField("What happened today?", text, { text = it }, singleLine = false, minLines = 4)
                if (recording) {
                    Button(onClick = { recorder.stop()?.let { audio = it }; recording = false }) {
                        Icon(Icons.Filled.Stop, null); HSpace(6); Text("Stop recording")
                    }
                } else {
                    OutlinedButton(onClick = {
                        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) startRecording()
                        else askMic.launch(Manifest.permission.RECORD_AUDIO)
                    }) {
                        Icon(Icons.Filled.Mic, null); HSpace(6); Text(if (audio.isBlank()) "Record a voice memo" else "Record again")
                    }
                    if (audio.isNotBlank()) Text("Voice memo saved with this entry.", style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            TextButton(enabled = (text.isNotBlank() || audio.isNotBlank()) && !recording, onClick = {
                onSave(DiaryEntity(date = date, text = text.trim(), audioFile = audio))
                onDismiss()
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = { cancel() }) { Text("Cancel") } }
    )
}
