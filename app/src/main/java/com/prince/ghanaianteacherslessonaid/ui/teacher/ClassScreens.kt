@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.prince.ghanaianteacherslessonaid.ui.teacher

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import com.prince.ghanaianteacherslessonaid.ads.NativeAdRow
import com.prince.ghanaianteacherslessonaid.ads.NativeAdState
import com.prince.ghanaianteacherslessonaid.ads.rememberNativeAd
import com.prince.ghanaianteacherslessonaid.data.local.AttendanceStatus
import com.prince.ghanaianteacherslessonaid.data.local.SchoolClassEntity
import com.prince.ghanaianteacherslessonaid.data.local.StudentEntity
import com.prince.ghanaianteacherslessonaid.domain.logic.AttendanceSummary
import com.prince.ghanaianteacherslessonaid.ui.components.EmptyState
import com.prince.ghanaianteacherslessonaid.ui.theme.BrandBlue
import com.prince.ghanaianteacherslessonaid.ui.theme.BrandGreen
import com.prince.ghanaianteacherslessonaid.ui.theme.PdfRed
import com.prince.ghanaianteacherslessonaid.ui.theme.TileBlue
import com.prince.ghanaianteacherslessonaid.ui.theme.TileOrange
import com.prince.ghanaianteacherslessonaid.ui.theme.TilePurple
import com.prince.ghanaianteacherslessonaid.ui.theme.TileTeal
import com.prince.ghanaianteacherslessonaid.ui.theme.TileYellow
import com.prince.ghanaianteacherslessonaid.ui.tools.*
import com.prince.ghanaianteacherslessonaid.util.Dates

// ---------------------------------------------------------------------------------------------
// Class list
// ---------------------------------------------------------------------------------------------

@Composable
fun ClassesScreen(onBack: () -> Unit, onOpenClass: (Long) -> Unit) {
    val vm = appViewModel("classes") { ClassesViewModel(it) }
    val classes by vm.classes.collectAsState()
    val students by vm.allStudents.collectAsState()
    var editing by remember { mutableStateOf<SchoolClassEntity?>(null) }
    var adding by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<SchoolClassEntity?>(null) }
    val adState = rememberNativeAd()

    ToolScaffold(
        title = "My classes",
        subtitle = "Register, marks and report cards",
        onBack = onBack,
        fab = { AddFab(onClick = { adding = true }, description = "Add class") }
    ) {
        if (classes.isEmpty()) {
            EmptyState(Icons.Filled.Groups, "No classes yet", "Tap + to add your first class, then add its students.")
        } else {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (adState !is NativeAdState.Failed) {
                    item(key = "native-ad") { NativeAdRow(adState) }
                }
                items(classes, key = { it.id }) { c ->
                    val count = students.count { it.classId == c.id }
                    RowCard(onClick = { onOpenClass(c.id) }) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconBadge(Icons.Filled.Groups, BrandBlue)
                            HSpace(12)
                            Column(Modifier.weight(1f)) {
                                Text(c.name, style = MaterialTheme.typography.titleMedium)
                                SmallLabel("${c.year}  •  $count ${if (count == 1) "student" else "students"}")
                            }
                            IconButton(onClick = { editing = c }) { Icon(Icons.Filled.Edit, contentDescription = "Edit class") }
                            IconButton(onClick = { deleting = c }) { Icon(Icons.Filled.Delete, contentDescription = "Delete class") }
                        }
                    }
                }
                item { Spacer(Modifier.height(72.dp)) }
            }
        }
    }

    if (adding) {
        ClassDialog(initialName = "", initialYear = Dates.schoolYear(), title = "New class",
            onSave = { n, y -> vm.addClass(n, y) }, onDismiss = { adding = false })
    }
    editing?.let { c ->
        ClassDialog(initialName = c.name, initialYear = c.year, title = "Edit class",
            onSave = { n, y -> vm.renameClass(c, n, y) }, onDismiss = { editing = null })
    }
    deleting?.let { c ->
        ConfirmDialog(
            title = "Delete ${c.name}?",
            message = "This also deletes its students, attendance, marks and report comments. This cannot be undone.",
            onConfirm = { vm.deleteClass(c.id) },
            onDismiss = { deleting = null }
        )
    }
}

@Composable
private fun ClassDialog(initialName: String, initialYear: String, title: String, onSave: (String, String) -> Unit, onDismiss: () -> Unit) {
    var name by remember { mutableStateOf(initialName) }
    var year by remember { mutableStateOf(initialYear) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                FormField("Class name", name, { name = it }, placeholder = "e.g. Basic 4A")
                FormField("School year", year, { year = it }, placeholder = "2025/2026")
            }
        },
        confirmButton = {
            TextButton(enabled = name.isNotBlank(), onClick = { onSave(name, year); onDismiss() }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

// ---------------------------------------------------------------------------------------------
// Class hub
// ---------------------------------------------------------------------------------------------

@Composable
fun ClassHubScreen(
    classId: Long,
    onBack: () -> Unit,
    onStudents: () -> Unit,
    onAttendance: () -> Unit,
    onMarks: () -> Unit,
    onResults: () -> Unit,
    onReports: () -> Unit
) {
    val vm = appViewModel("class:$classId") { ClassViewModel(it, classId) }
    val c by vm.schoolClass.collectAsState()
    val students by vm.students.collectAsState()
    val assessments by vm.assessments.collectAsState()
    val adState = rememberNativeAd()

    ToolScaffold(title = c?.name ?: "Class", subtitle = c?.year, onBack = onBack) {
        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            TwoColumnGrid(
                listOf(
                    HubItem("Students", "${students.size} in this class", Icons.Filled.Person, TileBlue.second, onStudents),
                    HubItem("Attendance", "Mark today's register", Icons.Filled.HowToReg, BrandGreen, onAttendance),
                    HubItem("Mark book", "${assessments.size} tests and exams", Icons.Filled.Edit, TileOrange.second, onMarks),
                    HubItem("Results", "Totals, grades, positions", Icons.Filled.Assessment, TilePurple.second, onResults),
                    HubItem("Report cards", "Print or share as PDF", Icons.Filled.Description, TileTeal.second, onReports)
                )
            ) { item ->
                ToolTile(item.title, item.subtitle, item.icon, item.color, item.onClick, Modifier.fillMaxWidth())
            }
            if (adState !is NativeAdState.Failed) {
                Spacer(Modifier.height(14.dp))
                NativeAdRow(adState)
            }
        }
    }
}

private class HubItem(val title: String, val subtitle: String, val icon: androidx.compose.ui.graphics.vector.ImageVector, val color: Color, val onClick: () -> Unit)

// ---------------------------------------------------------------------------------------------
// Students
// ---------------------------------------------------------------------------------------------

@Composable
fun StudentsScreen(classId: Long, onBack: () -> Unit) {
    val vm = appViewModel("class:$classId") { ClassViewModel(it, classId) }
    val c by vm.schoolClass.collectAsState()
    val students by vm.students.collectAsState()
    val context = LocalContext.current
    var editing by remember { mutableStateOf<StudentEntity?>(null) }
    var adding by remember { mutableStateOf(false) }
    var bulk by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<StudentEntity?>(null) }

    ToolScaffold(
        title = "Students",
        subtitle = c?.name,
        onBack = onBack,
        actions = {
            IconButton(onClick = { bulk = true }) {
                Icon(Icons.Filled.PlaylistAdd, contentDescription = "Add many students", tint = Color.White)
            }
        },
        fab = { AddFab(onClick = { adding = true }, description = "Add student") }
    ) {
        if (students.isEmpty()) {
            EmptyState(Icons.Filled.Person, "No students yet", "Tap + to add one, or use the list button at the top to paste a whole class list.")
        } else {
            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                itemsIndexed(students, key = { _, s -> s.id }) { i, s ->
                    RowCard(onClick = { editing = s }) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("${i + 1}.", modifier = Modifier.width(32.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Column(Modifier.weight(1f)) {
                                Text(s.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                val sub = listOf(s.gender, s.guardianName).filter { it.isNotBlank() }.joinToString("  •  ")
                                if (sub.isNotEmpty()) SmallLabel(sub)
                            }
                            if (s.guardianPhone.isNotBlank()) {
                                IconButton(onClick = {
                                    context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${s.guardianPhone}")))
                                }) { Icon(Icons.Filled.Call, contentDescription = "Call guardian", tint = BrandGreen) }
                            }
                            IconButton(onClick = { deleting = s }) { Icon(Icons.Filled.Delete, contentDescription = "Delete student") }
                        }
                    }
                }
                item { Spacer(Modifier.height(72.dp)) }
            }
        }
    }

    if (adding) StudentDialog(null, onSave = { n, g, gn, p -> vm.addStudent(n, g, gn, p) }, onDismiss = { adding = false })
    editing?.let { s ->
        StudentDialog(s, onSave = { n, g, gn, p -> vm.updateStudent(s.copy(name = n.trim(), gender = g, guardianName = gn.trim(), guardianPhone = p.trim())) }, onDismiss = { editing = null })
    }
    deleting?.let { s ->
        ConfirmDialog("Remove ${s.name}?", "Their attendance and marks are deleted too.", onConfirm = { vm.deleteStudent(s.id) }, onDismiss = { deleting = null })
    }
    if (bulk) {
        var text by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { bulk = false },
            title = { Text("Add many students") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Type or paste one name per line. Add \", M\" or \", F\" after a name to record gender.", style = MaterialTheme.typography.bodySmall)
                    FormField("Names", text, { text = it }, singleLine = false, minLines = 6)
                }
            },
            confirmButton = {
                TextButton(enabled = text.isNotBlank(), onClick = { vm.addStudentsBulk(text); bulk = false }) { Text("Add") }
            },
            dismissButton = { TextButton(onClick = { bulk = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun StudentDialog(existing: StudentEntity?, onSave: (String, String, String, String) -> Unit, onDismiss: () -> Unit) {
    var name by remember { mutableStateOf(existing?.name.orEmpty()) }
    var gender by remember { mutableStateOf(existing?.gender.orEmpty()) }
    var guardian by remember { mutableStateOf(existing?.guardianName.orEmpty()) }
    var phone by remember { mutableStateOf(existing?.guardianPhone.orEmpty()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Add student" else "Edit student") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                FormField("Full name", name, { name = it })
                DropdownField("Gender", listOf("", "M", "F"), gender, { gender = it })
                FormField("Parent / guardian", guardian, { guardian = it })
                FormField("Guardian phone", phone, { phone = it }, phone = true)
            }
        },
        confirmButton = {
            TextButton(enabled = name.isNotBlank(), onClick = { onSave(name, gender, guardian, phone); onDismiss() }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

// ---------------------------------------------------------------------------------------------
// Attendance
// ---------------------------------------------------------------------------------------------

private val statusLabels = listOf("P", "A", "L", "E")
private val statusNames = listOf("Present", "Absent", "Late", "Excused")
private val statusColors = listOf(BrandGreen, PdfRed, TileYellow.second, TileBlue.second)

@Composable
fun AttendanceScreen(classId: Long, onBack: () -> Unit) {
    val vm = appViewModel("class:$classId") { ClassViewModel(it, classId) }
    val c by vm.schoolClass.collectAsState()
    val students by vm.students.collectAsState()
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var date by rememberSaveable { mutableStateOf(Dates.today()) }

    ToolScaffold(title = "Attendance", subtitle = c?.name, onBack = onBack) {
        SimpleTabs(listOf("Register", "Month summary"), tab) { tab = it }
        if (students.isEmpty()) {
            EmptyState(Icons.Filled.Person, "No students yet", "Add students to the class first.")
            return@ToolScaffold
        }
        if (tab == 0) RegisterTab(vm, students, date, onDate = { date = it })
        else SummaryTab(vm, students, date, onDate = { date = it })
    }
}

@Composable
private fun RegisterTab(vm: ClassViewModel, students: List<StudentEntity>, date: String, onDate: (String) -> Unit) {
    val records by remember(date) { vm.attendanceOn(date) }.collectAsState(initial = emptyList())
    val byStudent = records.associate { it.studentId to it.status }
    Column(Modifier.fillMaxSize()) {
        DateStepper(date, onDate)
        Row(Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                val present = records.count { it.status == AttendanceStatus.PRESENT || it.status == AttendanceStatus.LATE }
                Text("$present of ${students.size} present", fontWeight = FontWeight.SemiBold)
                SmallLabel("P present   A absent   L late   E excused")
            }
            Button(onClick = { vm.markAllPresent(date) }) { Text("All present") }
        }
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            itemsIndexed(students, key = { _, s -> s.id }) { i, s ->
                RowCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("${i + 1}.", modifier = Modifier.width(30.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(s.name, Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        val current = byStudent[s.id]
                        statusLabels.forEachIndexed { status, label ->
                            val selected = current == status
                            Box(
                                Modifier
                                    .padding(start = 6.dp)
                                    .size(36.dp)
                                    .background(if (selected) statusColors[status] else MaterialTheme.colorScheme.surfaceVariant, CircleShape)
                                    .clickable { vm.setAttendance(s.id, date, if (selected) null else status) },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(label, color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}

@Composable
private fun SummaryTab(vm: ClassViewModel, students: List<StudentEntity>, date: String, onDate: (String) -> Unit) {
    val from = Dates.monthStart(date)
    val to = Dates.monthEnd(date)
    val records by remember(from) { vm.attendanceBetween(from, to) }.collectAsState(initial = emptyList())
    val summaries = records.groupBy { it.studentId }.mapValues { (_, l) ->
        AttendanceSummary(
            l.count { it.status == AttendanceStatus.PRESENT }, l.count { it.status == AttendanceStatus.ABSENT },
            l.count { it.status == AttendanceStatus.LATE }, l.count { it.status == AttendanceStatus.EXCUSED }
        )
    }
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { onDate(Dates.monthStart(Dates.addDays(from, -1))) }) { Icon(Icons.Filled.ChevronLeft, "Previous month") }
            Text(Dates.monthLabel(from), Modifier.weight(1f), fontWeight = FontWeight.SemiBold, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            IconButton(onClick = { onDate(Dates.addDays(to, 1)) }) { Icon(Icons.Filled.ChevronRight, "Next month") }
        }
        Row(Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
            Text("Student", Modifier.weight(1f), fontWeight = FontWeight.Bold, fontSize = 12.sp)
            listOf("P", "A", "L", "E", "%").forEach { Text(it, Modifier.width(38.dp), fontWeight = FontWeight.Bold, fontSize = 12.sp) }
        }
        LazyColumn(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp)) {
            items(students, key = { it.id }) { s ->
                val sum = summaries[s.id] ?: AttendanceSummary(0, 0, 0, 0)
                Row(Modifier.fillMaxWidth().padding(vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(s.name, Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    listOf(sum.present, sum.absent, sum.late, sum.excused).forEach { Text("$it", Modifier.width(38.dp)) }
                    Text(if (sum.marked == 0) "-" else "${sum.percent}", Modifier.width(38.dp), fontWeight = FontWeight.SemiBold)
                }
                HorizontalDivider()
            }
        }
    }
}
