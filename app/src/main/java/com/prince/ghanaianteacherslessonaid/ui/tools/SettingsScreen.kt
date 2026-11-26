@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.prince.ghanaianteacherslessonaid.ui.tools

import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.prince.ghanaianteacherslessonaid.domain.logic.GradeBand
import com.prince.ghanaianteacherslessonaid.domain.logic.GradeScale
import com.prince.ghanaianteacherslessonaid.util.AppSettings

@Composable
fun SettingsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val settings = remember { AppSettings(context) }
    var school by remember { mutableStateOf(settings.schoolName) }
    var teacher by remember { mutableStateOf(settings.teacherName) }
    var head by remember { mutableStateOf(settings.headteacherName) }

    val bands = remember { mutableStateListOf<MutableState<Triple<String, String, String>>>() }
    fun load(list: List<GradeBand>) {
        bands.clear()
        list.forEach { bands.add(mutableStateOf(Triple(fmt(it.min), it.grade, it.label))) }
    }
    LaunchedEffect(Unit) { load(settings.gradeScale) }

    ToolScaffold(title = "Settings", subtitle = "School details and grading", onBack = onBack) {
        Column(Modifier.padding(16.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionLabel("Printed on reports and worksheets")
            FormField("School name", school, { school = it })
            FormField("Teacher name", teacher, { teacher = it })
            FormField("Head teacher name", head, { head = it })

            SectionLabel("Grading scale")
            SmallLabel("A mark at or above \"From\" gets that grade. Schools differ, so change it to match yours.")
            bands.forEachIndexed { i, state ->
                val (min, grade, label) = state.value
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(0.8f)) { FormField("From", min, { state.value = state.value.copy(first = it) }, number = true) }
                    Box(Modifier.weight(0.8f)) { FormField("Grade", grade, { state.value = state.value.copy(second = it) }) }
                    Box(Modifier.weight(1.6f)) { FormField("Meaning", label, { state.value = state.value.copy(third = it) }) }
                    IconButton(onClick = { bands.removeAt(i) }) { Icon(Icons.Filled.Close, "Remove grade") }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { bands.add(mutableStateOf(Triple("0", "", ""))) }) { Text("Add grade") }
                OutlinedButton(onClick = { load(GradeScale.default) }) { Text("Use default") }
            }

            Button(modifier = Modifier.fillMaxWidth(), onClick = {
                val parsed = bands.map { Triple(it.value.first.toDoubleOrNull(), it.value.second.trim(), it.value.third.trim()) }
                val ok = parsed.isNotEmpty() && parsed.all { it.first != null && it.second.isNotEmpty() } &&
                    parsed.any { it.first == 0.0 } && parsed.map { it.first }.distinct().size == parsed.size
                if (!ok) {
                    Toast.makeText(context, "Every grade needs a number and a name, the numbers must differ, and one grade must start from 0.", Toast.LENGTH_LONG).show()
                } else {
                    settings.schoolName = school.trim()
                    settings.teacherName = teacher.trim()
                    settings.headteacherName = head.trim()
                    settings.gradeScale = parsed.map { GradeBand(it.first!!, it.second, it.third) }.sortedByDescending { it.min }
                    Toast.makeText(context, "Saved", Toast.LENGTH_SHORT).show()
                    onBack()
                }
            }) { Text("Save") }
        }
    }
}

private fun fmt(d: Double) = if (d % 1.0 == 0.0) d.toLong().toString() else d.toString()
