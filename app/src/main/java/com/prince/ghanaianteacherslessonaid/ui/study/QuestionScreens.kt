@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.prince.ghanaianteacherslessonaid.ui.study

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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import com.prince.ghanaianteacherslessonaid.ads.NativeAdRow
import com.prince.ghanaianteacherslessonaid.ads.NativeAdState
import com.prince.ghanaianteacherslessonaid.ads.rememberNativeAd
import com.prince.ghanaianteacherslessonaid.data.local.QuestionEntity
import com.prince.ghanaianteacherslessonaid.ui.components.EmptyState
import com.prince.ghanaianteacherslessonaid.ui.theme.BrandBlue
import com.prince.ghanaianteacherslessonaid.ui.theme.BrandGreen
import com.prince.ghanaianteacherslessonaid.ui.theme.PdfRed
import com.prince.ghanaianteacherslessonaid.ui.tools.*
import com.prince.ghanaianteacherslessonaid.util.AppSettings
import com.prince.ghanaianteacherslessonaid.util.Dates
import com.prince.ghanaianteacherslessonaid.util.PdfComposer
import com.prince.ghanaianteacherslessonaid.util.PrintUtil
import com.prince.ghanaianteacherslessonaid.util.ShareUtil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val letters = listOf("A", "B", "C", "D")
private fun QuestionEntity.options() = listOf(optA, optB, optC, optD)

// ---------------------------------------------------------------------------------------------
// Question bank
// ---------------------------------------------------------------------------------------------

@Composable
fun QuestionBankScreen(onBack: () -> Unit, onPractice: (String) -> Unit, onWorksheet: (String) -> Unit) {
    val vm = appViewModel("study") { StudyViewModel(it) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val questions by vm.questions.collectAsState()
    val banks = questions.groupBy { it.bank }
    var expanded by rememberSaveable { mutableStateOf<String?>(null) }
    var editing by remember { mutableStateOf<QuestionEntity?>(null) }
    var adding by remember { mutableStateOf(false) }
    var deletingBank by remember { mutableStateOf<String?>(null) }
    val adState = rememberNativeAd()

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            val n = vm.importQuestionsFrom(uri)
            Toast.makeText(context, if (n > 0) "Imported $n questions" else "That file is not a valid question file", Toast.LENGTH_LONG).show()
        }
    }

    ToolScaffold(
        title = "Question bank",
        subtitle = "Practice, quizzes and worksheets",
        onBack = onBack,
        actions = {
            IconButton(onClick = { picker.launch(arrayOf("application/json", "text/plain", "application/octet-stream")) }) {
                Icon(Icons.Filled.FileUpload, "Import questions from a file", tint = Color.White)
            }
        },
        fab = { AddFab(onClick = { adding = true }, description = "Add question") }
    ) {
        if (banks.isEmpty()) {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                EmptyState(Icons.Filled.Quiz, "No questions yet",
                    "Tap + to type a question, import a question file, or start with a few sample questions (Maths, English, Science, teacher licensure).")
                Button(onClick = {
                    scope.launch {
                        val n = vm.addSampleQuestions()
                        Toast.makeText(context, if (n > 0) "Added $n sample questions" else "Could not add samples", Toast.LENGTH_SHORT).show()
                    }
                }) { Text("Add sample questions") }
            }
        } else {
            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (adState !is NativeAdState.Failed) {
                    item(key = "native-ad") { NativeAdRow(adState) }
                }
                banks.forEach { (bank, list) ->
                    item(key = "bank:$bank") {
                        RowCard(onClick = { expanded = if (expanded == bank) null else bank }) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconBadge(Icons.Filled.Quiz, BrandBlue)
                                HSpace(12)
                                Column(Modifier.weight(1f)) {
                                    Text(bank, style = MaterialTheme.typography.titleSmall)
                                    SmallLabel("${list.size} questions")
                                }
                                IconButton(onClick = { deletingBank = bank }) { Icon(Icons.Filled.Delete, "Delete bank") }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = { onPractice(bank) }) { Text("Practice") }
                                OutlinedButton(onClick = { onWorksheet(bank) }) { Text("Worksheet") }
                            }
                        }
                    }
                    if (expanded == bank) {
                        items(list, key = { "q${it.id}" }) { q ->
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .clickable { editing = q }
                                    .padding(start = 12.dp, top = 4.dp, bottom = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(q.text, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    if (q.topic.isNotBlank()) SmallLabel(q.topic)
                                }
                                IconButton(onClick = { vm.deleteQuestion(q.id) }) { Icon(Icons.Filled.Close, "Delete question") }
                            }
                            HorizontalDivider()
                        }
                    }
                }
                item { Spacer(Modifier.height(72.dp)) }
            }
        }
    }

    if (adding) QuestionDialog(null, banks.keys.toList(), expanded, { vm.saveQuestion(it) }) { adding = false }
    editing?.let { q -> QuestionDialog(q, banks.keys.toList(), q.bank, { vm.saveQuestion(it) }) { editing = null } }
    deletingBank?.let { b -> ConfirmDialog("Delete \"$b\"?", "All questions in this bank are removed.", onConfirm = { vm.deleteBank(b) }, onDismiss = { deletingBank = null }) }
}

@Composable
private fun QuestionDialog(existing: QuestionEntity?, banks: List<String>, defaultBank: String?, onSave: (QuestionEntity) -> Unit, onDismiss: () -> Unit) {
    var bank by remember { mutableStateOf(existing?.bank ?: defaultBank ?: "") }
    var topic by remember { mutableStateOf(existing?.topic.orEmpty()) }
    var text by remember { mutableStateOf(existing?.text.orEmpty()) }
    val opts = remember { mutableStateListOf(*(existing?.options() ?: listOf("", "", "", "")).toTypedArray()) }
    var correct by remember { mutableIntStateOf(existing?.correct ?: 0) }
    var explanation by remember { mutableStateOf(existing?.explanation.orEmpty()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "New question" else "Edit question") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                FormField("Bank (e.g. BECE Maths 2019)", bank, { bank = it })
                if (banks.isNotEmpty()) {
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        banks.forEach { b -> AssistChip(onClick = { bank = b }, label = { Text(b, maxLines = 1) }) }
                    }
                }
                FormField("Topic (optional)", topic, { topic = it })
                FormField("Question", text, { text = it }, singleLine = false, minLines = 2)
                letters.forEachIndexed { i, l -> FormField("Option $l", opts[i], { opts[i] = it }) }
                DropdownField("Correct answer", letters, letters[correct], { correct = letters.indexOf(it) })
                FormField("Explanation (optional)", explanation, { explanation = it }, singleLine = false, minLines = 2)
            }
        },
        confirmButton = {
            TextButton(enabled = bank.isNotBlank() && text.isNotBlank() && opts.count { it.isNotBlank() } >= 2 && opts[correct].isNotBlank(), onClick = {
                onSave(QuestionEntity(existing?.id ?: 0L, bank.trim(), topic.trim(), text.trim(), opts[0].trim(), opts[1].trim(), opts[2].trim(), opts[3].trim(), correct, explanation.trim()))
                onDismiss()
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

// ---------------------------------------------------------------------------------------------
// Practice quiz
// ---------------------------------------------------------------------------------------------

@Composable
fun QuizScreen(bank: String, onBack: () -> Unit) {
    val vm = appViewModel("study") { StudyViewModel(it) }
    val all by vm.questions.collectAsState()
    val pool = all.filter { it.bank == bank }
    var count by rememberSaveable { mutableIntStateOf(10) }
    var started by rememberSaveable { mutableStateOf(false) }
    var seed by rememberSaveable { mutableIntStateOf(0) }
    var index by rememberSaveable { mutableIntStateOf(0) }
    var picked by rememberSaveable { mutableIntStateOf(-1) }
    var score by rememberSaveable { mutableIntStateOf(0) }
    // ids answered wrongly (saved as text so it survives rotation)
    var wrongIds by rememberSaveable { mutableStateOf("") }

    val quiz = remember(pool.size, seed, count) { pool.shuffled(java.util.Random(seed.toLong())).take(count) }

    ToolScaffold(title = "Practice", subtitle = bank, onBack = onBack) {
        if (pool.isEmpty()) {
            EmptyState(Icons.Filled.Quiz, "No questions", "This bank is empty.")
            return@ToolScaffold
        }
        if (!started) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text("${pool.size} questions in this bank.", style = MaterialTheme.typography.bodyLarge)
                DropdownField("Number of questions", listOf("5", "10", "20", "All"), if (count >= pool.size && count > 20) "All" else "$count", { v ->
                    count = if (v == "All") 10_000 else v.toInt()
                })
                Button(onClick = { seed = (System.currentTimeMillis() % 100000).toInt(); index = 0; picked = -1; score = 0; wrongIds = ""; started = true }, modifier = Modifier.fillMaxWidth()) {
                    Text("Start")
                }
            }
            return@ToolScaffold
        }
        if (index >= quiz.size) {
            Column(Modifier.padding(16.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                val pct = if (quiz.isEmpty()) 0 else score * 100 / quiz.size
                Text("You scored $score of ${quiz.size}  ($pct%)", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = if (pct >= 50) BrandGreen else PdfRed)
                val wrong = wrongIds.split(",").mapNotNull { it.toLongOrNull() }.mapNotNull { id -> quiz.firstOrNull { it.id == id } }
                if (wrong.isNotEmpty()) {
                    SectionLabel("Review these")
                    wrong.forEach { q ->
                        RowCard {
                            Text(q.text, fontWeight = FontWeight.SemiBold)
                            Text("Answer: ${letters[q.correct]}. ${q.options()[q.correct]}", color = BrandGreen)
                            if (q.explanation.isNotBlank()) SmallLabel(q.explanation)
                        }
                    }
                }
                Button(onClick = { started = false }, modifier = Modifier.fillMaxWidth()) { Text("Try again") }
            }
            return@ToolScaffold
        }

        val q = quiz[index]
        Column(Modifier.padding(16.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            LinearProgressIndicator(progress = { (index + 1f) / quiz.size }, modifier = Modifier.fillMaxWidth(), color = BrandGreen)
            SmallLabel("Question ${index + 1} of ${quiz.size}" + if (q.topic.isNotBlank()) "  •  ${q.topic}" else "")
            Text(q.text, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
            q.options().forEachIndexed { i, opt ->
                if (opt.isBlank()) return@forEachIndexed
                val answered = picked >= 0
                val bg = when {
                    answered && i == q.correct -> BrandGreen.copy(alpha = 0.25f)
                    answered && i == picked -> PdfRed.copy(alpha = 0.25f)
                    else -> MaterialTheme.colorScheme.surface
                }
                Row(
                    Modifier
                        .fillMaxWidth()
                        .background(bg, RoundedCornerShape(14.dp))
                        .clickable(enabled = !answered) {
                            picked = i
                            if (i == q.correct) score++ else wrongIds += "${q.id},"
                        }
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("${letters[i]}.", fontWeight = FontWeight.Bold, modifier = Modifier.width(28.dp))
                    Text(opt, Modifier.weight(1f))
                }
            }
            if (picked >= 0) {
                if (q.explanation.isNotBlank()) Text(q.explanation, style = MaterialTheme.typography.bodyMedium)
                Button(onClick = { index++; picked = -1 }, modifier = Modifier.fillMaxWidth()) {
                    Text(if (index == quiz.size - 1) "See result" else "Next question")
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Worksheet / exam paper builder
// ---------------------------------------------------------------------------------------------

@Composable
fun WorksheetScreen(bank: String, onBack: () -> Unit) {
    val vm = appViewModel("study") { StudyViewModel(it) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val settings = remember { AppSettings(context) }
    val all by vm.questions.collectAsState()
    val pool = all.filter { it.bank == bank }
    val selected = remember { mutableStateListOf<Long>() }
    var title by rememberSaveable { mutableStateOf(bank) }
    var subject by rememberSaveable { mutableStateOf("") }
    var time by rememberSaveable { mutableStateOf("") }
    var withKey by rememberSaveable { mutableStateOf(true) }
    var initialised by remember { mutableStateOf(false) }
    LaunchedEffect(pool.size) {
        if (!initialised && pool.isNotEmpty()) { selected.addAll(pool.map { it.id }); initialised = true }
    }

    fun build(): ByteArray {
        val chosen = pool.filter { it.id in selected }
        val pdf = PdfComposer()
        if (settings.schoolName.isNotBlank()) pdf.title(settings.schoolName.uppercase(), 15f)
        pdf.title(title.uppercase(), 16f)
        if (subject.isNotBlank() || time.isNotBlank()) pdf.title(listOf(subject, time).filter { it.isNotBlank() }.joinToString("   -   "), 12f)
        pdf.space(4f)
        pdf.paragraph("Name: ______________________________      Class: __________      Date: ______________", 11f)
        pdf.paragraph("Answer all ${chosen.size} questions. Circle the letter of the correct answer.", 10f)
        pdf.line()
        chosen.forEachIndexed { i, q ->
            pdf.paragraph("${i + 1}. ${q.text}", 11f, bold = true)
            q.options().forEachIndexed { j, o -> if (o.isNotBlank()) pdf.paragraph("${letters[j]}.  $o", 11f, indent = 18f) }
            pdf.space(4f)
        }
        if (withKey) {
            pdf.newPage()
            pdf.title("MARKING SCHEME", 15f)
            pdf.line()
            chosen.forEachIndexed { i, q ->
                pdf.paragraph("${i + 1}.  ${letters[q.correct]}   ${q.options()[q.correct]}", 11f)
            }
        }
        return pdf.finish()
    }

    fun output(print: Boolean) {
        scope.launch {
            try {
                val bytes = withContext(Dispatchers.Default) { build() }
                val name = "Worksheet - ${title}".replace(Regex("[\\\\/:*?\"<>|]"), "_") + ".pdf"
                if (print) PrintUtil.printPdf(context, name) { bytes.inputStream() }
                else ShareUtil.shareFile(context, ShareUtil.textFileUri(context, name, bytes), "application/pdf", "Share worksheet")
            } catch (e: Exception) {
                Toast.makeText(context, "Could not create the worksheet", Toast.LENGTH_SHORT).show()
            }
        }
    }

    ToolScaffold(title = "Worksheet", subtitle = bank, onBack = onBack) {
        if (pool.isEmpty()) { EmptyState(Icons.Filled.Quiz, "No questions", "This bank is empty."); return@ToolScaffold }
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    FormField("Title", title, { title = it })
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(Modifier.weight(1f)) { FormField("Subject", subject, { subject = it }) }
                        Box(Modifier.weight(1f)) { FormField("Time allowed", time, { time = it }, placeholder = "1 hour") }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Switch(checked = withKey, onCheckedChange = { withKey = it }); HSpace(8); Text("Add marking scheme on the last page")
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = { selected.clear(); selected.addAll(pool.map { it.id }) }) { Text("Select all") }
                        TextButton(onClick = { selected.clear() }) { Text("Clear") }
                        Spacer(Modifier.weight(1f))
                        Text("${selected.size} chosen", fontWeight = FontWeight.SemiBold)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(enabled = selected.isNotEmpty(), onClick = { output(false) }) { Icon(Icons.Filled.Share, null); HSpace(6); Text("Share PDF") }
                        OutlinedButton(enabled = selected.isNotEmpty(), onClick = { output(true) }) { Icon(Icons.Filled.Print, null); HSpace(6); Text("Print") }
                    }
                }
            }
            items(pool, key = { it.id }) { q ->
                Row(verticalAlignment = Alignment.Top) {
                    Checkbox(checked = q.id in selected, onCheckedChange = { if (it) selected.add(q.id) else selected.remove(q.id) })
                    Column(Modifier.weight(1f).padding(top = 12.dp)) {
                        Text(q.text)
                        if (q.topic.isNotBlank()) SmallLabel(q.topic)
                    }
                }
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}
