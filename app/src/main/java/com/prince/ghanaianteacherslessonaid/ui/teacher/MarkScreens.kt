@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.prince.ghanaianteacherslessonaid.ui.teacher

import android.widget.Toast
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import androidx.compose.foundation.text.KeyboardOptions
import com.prince.ghanaianteacherslessonaid.data.local.AssessmentEntity
import com.prince.ghanaianteacherslessonaid.data.local.ReportInfoEntity
import com.prince.ghanaianteacherslessonaid.domain.logic.AttendanceSummary
import com.prince.ghanaianteacherslessonaid.domain.logic.Marking
import com.prince.ghanaianteacherslessonaid.domain.logic.StudentReport
import com.prince.ghanaianteacherslessonaid.ui.components.EmptyState
import com.prince.ghanaianteacherslessonaid.ui.theme.BrandBlue
import com.prince.ghanaianteacherslessonaid.ui.theme.BrandGreen
import com.prince.ghanaianteacherslessonaid.ui.theme.PdfRed
import com.prince.ghanaianteacherslessonaid.ui.tools.*
import com.prince.ghanaianteacherslessonaid.util.AppSettings
import com.prince.ghanaianteacherslessonaid.util.Dates
import com.prince.ghanaianteacherslessonaid.util.PrintUtil
import com.prince.ghanaianteacherslessonaid.util.ShareUtil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

private val termOptions = listOf("Term 1", "Term 2", "Term 3")
private fun termNumber(label: String) = label.removePrefix("Term ").toIntOrNull() ?: 1

private fun fmt(v: Double): String =
    if (v == Math.floor(v)) String.format(Locale.US, "%.0f", v) else String.format(Locale.US, "%.1f", v)

// ---------------------------------------------------------------------------------------------
// Mark book: tests and exams for a subject
// ---------------------------------------------------------------------------------------------

@Composable
fun MarksScreen(classId: Long, onBack: () -> Unit, onOpenScores: (Long) -> Unit) {
    val vm = appViewModel("class:$classId") { ClassViewModel(it, classId) }
    val c by vm.schoolClass.collectAsState()
    val assessments by vm.assessments.collectAsState()
    val scores by vm.scores.collectAsState()
    val students by vm.students.collectAsState()

    var term by rememberSaveable { mutableIntStateOf(1) }
    var subject by rememberSaveable { mutableStateOf("") }
    var dialog by remember { mutableStateOf<AssessmentEntity?>(null) }
    var adding by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<AssessmentEntity?>(null) }

    val subjects = assessments.filter { it.term == term }.map { it.subject }.distinct().sorted()
    val activeSubject = if (subject in subjects) subject else subjects.firstOrNull().orEmpty()
    val shown = assessments.filter { it.term == term && it.subject == activeSubject }

    ToolScaffold(
        title = "Mark book",
        subtitle = c?.name,
        onBack = onBack,
        fab = { AddFab(onClick = { adding = true }, description = "Add test or exam") }
    ) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
            DropdownField("Term", termOptions, "Term $term", { term = termNumber(it) })
        }
        if (subjects.isNotEmpty()) {
            Row(
                Modifier
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                subjects.forEach { s ->
                    FilterChip(selected = s == activeSubject, onClick = { subject = s }, label = { Text(s) })
                }
            }
        }
        if (assessments.none { it.term == term }) {
            EmptyState(Icons.Filled.Edit, "No tests yet for Term $term", "Tap + to add a class test, exercise or exam. Each one has a maximum score and a weight out of 100.")
        } else {
            val totalWeight = shown.sumOf { it.weight }
            Text(
                "Weights add up to ${fmt(totalWeight)} of 100" + if (Math.abs(totalWeight - 100.0) > 0.01) "  (a full subject is 100)" else "",
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                color = if (Math.abs(totalWeight - 100.0) > 0.01) PdfRed else BrandGreen,
                fontSize = 13.sp
            )
            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(shown, key = { it.id }) { a ->
                    val entered = scores.count { it.assessmentId == a.id }
                    RowCard(onClick = { onOpenScores(a.id) }) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(a.name, style = MaterialTheme.typography.titleSmall)
                                SmallLabel("Out of ${fmt(a.maxScore)}  •  weight ${fmt(a.weight)}  •  ${Dates.pretty(a.date)}")
                                SmallLabel("$entered of ${students.size} scores entered")
                            }
                            IconButton(onClick = { dialog = a }) { Icon(Icons.Filled.Edit, "Edit") }
                            IconButton(onClick = { deleting = a }) { Icon(Icons.Filled.Delete, "Delete") }
                        }
                    }
                }
                item { Spacer(Modifier.height(72.dp)) }
            }
        }
    }

    if (adding) {
        AssessmentDialog(null, activeSubject, subjects, term, onSave = { s, n, m, w, d ->
            vm.addAssessment(s, term, n, m, w, d)
            subject = s
        }, onDismiss = { adding = false })
    }
    dialog?.let { a ->
        AssessmentDialog(a, a.subject, subjects, a.term, onSave = { s, n, m, w, d ->
            vm.updateAssessment(a.copy(subject = s.trim(), name = n.trim(), maxScore = m, weight = w, date = d))
        }, onDismiss = { dialog = null })
    }
    deleting?.let { a ->
        ConfirmDialog("Delete \"${a.name}\"?", "All scores entered for it are deleted too.", onConfirm = { vm.deleteAssessment(a.id) }, onDismiss = { deleting = null })
    }
}

@Composable
private fun AssessmentDialog(
    existing: AssessmentEntity?,
    defaultSubject: String,
    knownSubjects: List<String>,
    term: Int,
    onSave: (String, String, Double, Double, String) -> Unit,
    onDismiss: () -> Unit
) {
    var subject by remember { mutableStateOf(existing?.subject ?: defaultSubject) }
    var name by remember { mutableStateOf(existing?.name.orEmpty()) }
    var max by remember { mutableStateOf(existing?.let { fmt(it.maxScore) } ?: "") }
    var weight by remember { mutableStateOf(existing?.let { fmt(it.weight) } ?: "") }
    var date by remember { mutableStateOf(existing?.date ?: Dates.today()) }
    val maxV = max.toDoubleOrNull()
    val weightV = weight.toDoubleOrNull()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "New test or exam (Term $term)" else "Edit test or exam") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                FormField("Subject", subject, { subject = it }, placeholder = "e.g. Mathematics")
                if (knownSubjects.isNotEmpty()) {
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        knownSubjects.forEach { s -> AssistChip(onClick = { subject = s }, label = { Text(s) }) }
                    }
                }
                FormField("Name", name, { name = it }, placeholder = "e.g. Class test 1")
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    AssistChip(onClick = { name = "Class score"; max = "40"; weight = "40" }, label = { Text("Class score 40") })
                    AssistChip(onClick = { name = "End of term exam"; max = "100"; weight = "60" }, label = { Text("Exam 60") })
                }
                FormField("Maximum score", max, { max = it }, number = true)
                FormField("Weight (share of the 100 marks)", weight, { weight = it }, number = true)
                DateField("Date", date, { date = it })
            }
        },
        confirmButton = {
            TextButton(
                enabled = subject.isNotBlank() && name.isNotBlank() && (maxV ?: 0.0) > 0.0 && (weightV ?: -1.0) >= 0.0,
                onClick = { onSave(subject, name, maxV!!, weightV!!, date); onDismiss() }
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

// ---------------------------------------------------------------------------------------------
// Entering scores for one test
// ---------------------------------------------------------------------------------------------

@Composable
fun ScoreEntryScreen(classId: Long, assessmentId: Long, onBack: () -> Unit) {
    val vm = appViewModel("class:$classId") { ClassViewModel(it, classId) }
    val students by vm.students.collectAsState()
    val assessments by vm.assessments.collectAsState()
    val scores by vm.scores.collectAsState()
    val assessment = assessments.firstOrNull { it.id == assessmentId }
    val texts = remember(assessmentId) { mutableStateMapOf<Long, String>() }
    val saved = scores.filter { it.assessmentId == assessmentId }.associate { it.studentId to it.value }

    ToolScaffold(
        title = assessment?.name ?: "Scores",
        subtitle = assessment?.let { "${it.subject}  •  out of ${fmt(it.maxScore)}" },
        onBack = onBack
    ) {
        if (assessment == null) return@ToolScaffold
        if (students.isEmpty()) {
            EmptyState(Icons.Filled.Person, "No students yet", "Add students to the class first.")
            return@ToolScaffold
        }
        Text(
            "Scores save as you type. Leave a box empty for a student who was absent.",
            modifier = Modifier.padding(16.dp, 10.dp, 16.dp, 0.dp),
            style = MaterialTheme.typography.bodySmall
        )
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            itemsIndexed(students, key = { _, s -> s.id }) { i, s ->
                val text = texts[s.id] ?: saved[s.id]?.let { fmt(it) } ?: ""
                val parsed = text.toDoubleOrNull()
                val invalid = text.isNotBlank() && (parsed == null || parsed < 0.0 || parsed > assessment.maxScore)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("${i + 1}.", Modifier.width(32.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(s.name, Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    OutlinedTextField(
                        value = text,
                        onValueChange = { v ->
                            val clean = v.filter { it.isDigit() || it == '.' }.take(7)
                            texts[s.id] = clean
                            val d = clean.toDoubleOrNull()
                            when {
                                clean.isBlank() -> vm.setScore(assessmentId, s.id, null)
                                d != null && d >= 0.0 && d <= assessment.maxScore -> vm.setScore(assessmentId, s.id, d)
                            }
                        },
                        modifier = Modifier.width(110.dp),
                        singleLine = true,
                        isError = invalid,
                        supportingText = if (invalid) ({ Text("0 - ${fmt(assessment.maxScore)}") }) else null,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                    )
                }
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Results: totals, grades and positions
// ---------------------------------------------------------------------------------------------

@Composable
fun ResultsScreen(classId: Long, onBack: () -> Unit) {
    val vm = appViewModel("class:$classId") { ClassViewModel(it, classId) }
    val context = LocalContext.current
    val c by vm.schoolClass.collectAsState()
    val students by vm.students.collectAsState()
    val assessments by vm.assessments.collectAsState()
    val scores by vm.scores.collectAsState()
    var term by rememberSaveable { mutableIntStateOf(1) }
    var view by rememberSaveable { mutableStateOf("Overall") }

    val reports: List<StudentReport> = remember(term, students, assessments, scores) { vm.computeReports(term) }
    val subjects = reports.flatMap { r -> r.lines.map { it.subject } }.distinct().sorted()
    val activeView = if (view == "Overall" || view in subjects) view else "Overall"

    data class Row3(val position: Int, val name: String, val total: Double, val grade: String)
    val rows: List<Row3> = (if (activeView == "Overall") {
        reports.filter { it.average != null }.map { Row3(it.position ?: 0, it.student.name, it.average!!, it.averageBand?.grade ?: "") }
    } else {
        reports.mapNotNull { r -> r.lines.firstOrNull { it.subject == activeView }?.let { Row3(it.position, r.student.name, it.total, it.band.grade) } }
    }).sortedWith(compareBy({ it.position }, { it.name }))

    ToolScaffold(
        title = "Results",
        subtitle = c?.name,
        onBack = onBack,
        actions = {
            IconButton(onClick = {
                val text = buildString {
                    appendLine("${c?.name.orEmpty()} - Term $term - $activeView")
                    rows.forEach { appendLine("${Marking.ordinal(it.position)}  ${it.name}  ${fmt(it.total)}  (${it.grade})") }
                }
                ShareUtil.shareText(context, text, whatsApp = true)
            }) { Icon(Icons.Filled.Share, "Share results", tint = Color.White) }
        }
    ) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            DropdownField("Term", termOptions, "Term $term", { term = termNumber(it) })
            DropdownField("Show", listOf("Overall") + subjects, activeView, { view = it })
        }
        if (rows.isEmpty()) {
            EmptyState(Icons.Filled.Assessment, "No results yet", "Enter scores in the mark book and they will be ranked here.")
        } else {
            Row(Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                Text("Pos", Modifier.width(48.dp), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                Text("Student", Modifier.weight(1f), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                Text("Total", Modifier.width(56.dp), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                Text("Grade", Modifier.width(48.dp), fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
            LazyColumn(contentPadding = PaddingValues(horizontal = 16.dp)) {
                items(rows) { r ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(Marking.ordinal(r.position), Modifier.width(48.dp), fontWeight = FontWeight.SemiBold)
                        Text(r.name, Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(fmt(r.total), Modifier.width(56.dp))
                        Text(r.grade, Modifier.width(48.dp), fontWeight = FontWeight.Bold, color = BrandBlue)
                    }
                    HorizontalDivider()
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Report cards
// ---------------------------------------------------------------------------------------------

@Composable
fun ReportsScreen(classId: Long, onBack: () -> Unit) {
    val vm = appViewModel("class:$classId") { ClassViewModel(it, classId) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val settings = remember { AppSettings(context) }
    val c by vm.schoolClass.collectAsState()
    val students by vm.students.collectAsState()
    val assessments by vm.assessments.collectAsState()
    val scores by vm.scores.collectAsState()
    var term by rememberSaveable { mutableIntStateOf(1) }
    var year by rememberSaveable { mutableStateOf(c?.year ?: Dates.schoolYear()) }
    var editing by remember { mutableStateOf<StudentReport?>(null) }
    var busy by remember { mutableStateOf(false) }

    val infoList by remember(term, year) { vm.reportInfo(term, year) }.collectAsState(initial = emptyList())
    val infos = infoList.associateBy { it.studentId }
    val reports = remember(term, students, assessments, scores) { vm.computeReports(term) }

    // Builds the PDF for [only] (one student) or everyone, then runs [then] with the bytes.
    fun makePdf(only: StudentReport?, then: (ByteArray, String) -> Unit) {
        if (busy) return
        busy = true
        scope.launch {
            try {
                val attendance = vm.attendanceSummary(term, year)
                val list = if (only != null) listOf(only) else reports
                val bytes = withContext(Dispatchers.Default) {
                    ReportCardPdf.build(settings, c?.name.orEmpty(), year, term, list, infos, attendance, settings.gradeScale)
                }
                val name = if (only != null) "Report - ${only.student.name} - Term $term.pdf" else "Reports - ${c?.name.orEmpty()} - Term $term.pdf"
                then(bytes, name.replace(Regex("[\\\\/:*?\"<>|]"), "_"))
            } catch (e: Exception) {
                Toast.makeText(context, "Could not create the report: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
            } finally {
                busy = false
            }
        }
    }

    fun shareBytes(bytes: ByteArray, name: String) {
        val uri = ShareUtil.textFileUri(context, name, bytes)
        ShareUtil.shareFile(context, uri, "application/pdf", "Share report", whatsApp = false)
    }

    ToolScaffold(
        title = "Report cards",
        subtitle = c?.name,
        onBack = onBack,
        actions = {
            IconButton(enabled = !busy && reports.isNotEmpty(), onClick = { makePdf(null) { b, n -> shareBytes(b, n) } }) {
                Icon(Icons.Filled.Description, "All report cards as PDF", tint = Color.White)
            }
            IconButton(enabled = !busy && reports.isNotEmpty(), onClick = {
                makePdf(null) { b, n -> PrintUtil.printPdf(context, n) { b.inputStream() } }
            }) { Icon(Icons.Filled.Print, "Print all", tint = Color.White) }
        }
    ) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            DropdownField("Term", termOptions, "Term $term", { term = termNumber(it) })
            FormField("School year", year, { year = it })
        }
        if (students.isEmpty()) {
            EmptyState(Icons.Filled.Person, "No students yet", "Add students and enter marks first.")
        } else {
            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(reports, key = { it.student.id }) { r ->
                    val info = infos[r.student.id]
                    RowCard(onClick = { editing = r }) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(r.student.name, style = MaterialTheme.typography.titleSmall)
                                val summary = if (r.average != null)
                                    "Average ${fmt(r.average)}  •  grade ${r.averageBand?.grade}  •  ${Marking.ordinal(r.position ?: 0)} of ${r.classSize}"
                                else "No marks yet"
                                SmallLabel(summary)
                                SmallLabel(if (info?.remark.isNullOrBlank()) "No remark yet - tap to add" else info!!.remark)
                            }
                            IconButton(enabled = !busy, onClick = { makePdf(r) { b, n -> shareBytes(b, n) } }) {
                                Icon(Icons.Filled.Share, "Share this report card")
                            }
                        }
                    }
                }
                item { Spacer(Modifier.height(24.dp)) }
            }
        }
    }

    editing?.let { r ->
        val info = infos[r.student.id]
        var remark by remember(r.student.id) { mutableStateOf(info?.remark.orEmpty()) }
        var conduct by remember(r.student.id) { mutableStateOf(info?.conduct.orEmpty()) }
        var attitude by remember(r.student.id) { mutableStateOf(info?.attitude.orEmpty()) }
        var promoted by remember(r.student.id) { mutableStateOf(info?.promotedTo.orEmpty()) }
        AlertDialog(
            onDismissRequest = { editing = null },
            title = { Text(r.student.name) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    FormField("Teacher's remark", remark, { remark = it }, singleLine = false, minLines = 2)
                    if (r.average != null) {
                        TextButton(onClick = { remark = Marking.suggestedRemark(r.average) }) { Text("Suggest a remark") }
                    }
                    FormField("Conduct", conduct, { conduct = it }, placeholder = "e.g. Very good")
                    FormField("Attitude to work", attitude, { attitude = it }, placeholder = "e.g. Hardworking")
                    if (term == 3) FormField("Promoted to", promoted, { promoted = it }, placeholder = "e.g. Basic 5")
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    vm.saveReportInfo(ReportInfoEntity(r.student.id, term, year, remark.trim(), conduct.trim(), attitude.trim(), promoted.trim()))
                    editing = null
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { editing = null }) { Text("Cancel") } }
        )
    }
}
