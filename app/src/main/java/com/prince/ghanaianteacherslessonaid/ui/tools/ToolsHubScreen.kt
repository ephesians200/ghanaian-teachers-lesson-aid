package com.prince.ghanaianteacherslessonaid.ui.tools

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.prince.ghanaianteacherslessonaid.ads.NativeAdState
import com.prince.ghanaianteacherslessonaid.ads.NativeAdTile
import com.prince.ghanaianteacherslessonaid.ads.rememberNativeAds
import com.prince.ghanaianteacherslessonaid.ui.theme.BrandBlue
import com.prince.ghanaianteacherslessonaid.ui.theme.BrandGreen

data class ToolEntry(val title: String, val subtitle: String, val icon: ImageVector, val color: Color, val route: String)

private val orange = Color(0xFFF58A1F)
private val purple = Color(0xFF8E5CF6)
private val teal = Color(0xFF14A6A6)
private val pink = Color(0xFFE5528B)

val toolGroups: List<Pair<String, List<ToolEntry>>> = listOf(
    "My classes" to listOf(
        ToolEntry("Classes & register", "Students and daily attendance", Icons.Filled.Groups, BrandBlue, "classes"),
        ToolEntry("Report cards", "Marks, positions, PDF reports", Icons.Filled.Assessment, BrandGreen, "classes")
    ),
    "Planning" to listOf(
        ToolEntry("Lesson notes", "Write and export lesson notes", Icons.Filled.EditNote, BrandBlue, "lessonnotes"),
        ToolEntry("TLM checklist", "Materials to prepare", Icons.Filled.Checklist, teal, "tlm"),
        ToolEntry("Calendar", "Events and reminders", Icons.Filled.CalendarMonth, orange, "calendar"),
        ToolEntry("Timetable", "Your weekly lessons", Icons.Filled.Schedule, purple, "timetable"),
        ToolEntry("Scheme tracker", "Weeks covered so far", Icons.Filled.FactCheck, BrandGreen, "scheme"),
        ToolEntry("Diary", "Notes and voice memos", Icons.Filled.MenuBook, pink, "diary")
    ),
    "In the classroom" to listOf(
        ToolEntry("Timer", "Countdown and stopwatch", Icons.Filled.Timer, orange, "timer"),
        ToolEntry("Pick a student", "Random picker, groups", Icons.Filled.Shuffle, purple, "picker"),
        ToolEntry("Calculator", "With history", Icons.Filled.Calculate, BrandBlue, "calculator"),
        ToolEntry("Converter", "Length, mass, volume, more", Icons.Filled.SwapHoriz, teal, "converter"),
        ToolEntry("Scratchpad", "Draw on screen", Icons.Filled.Brush, pink, "scratchpad")
    ),
    "Study and exams" to listOf(
        ToolEntry("Question bank", "Practice, quizzes, worksheets", Icons.Filled.Quiz, BrandBlue, "questions"),
        ToolEntry("Flashcards", "Revision decks", Icons.Filled.Style, BrandGreen, "flashcards"),
        ToolEntry("Word lists", "Twi, Ga, Ewe and more", Icons.Filled.Translate, orange, "glossary"),
        ToolEntry("CPD tracker", "Training hours", Icons.Filled.School, purple, "cpd")
    ),
    "Share and keep safe" to listOf(
        ToolEntry("Imported PDFs", "Packs from colleagues", Icons.Filled.FolderZip, teal, "packs"),
        ToolEntry("Backup & restore", "Save all your records", Icons.Filled.Backup, BrandBlue, "backup"),
        ToolEntry("Settings", "School name, grading scale", Icons.Filled.Settings, pink, "settings")
    )
)

/** The groups that end with a video ad tile (the last tile of the group, same size as the others). */
private val groupsWithAd = listOf("Planning", "In the classroom", "Study and exams")

private sealed interface HubCell {
    class Tool(val entry: ToolEntry) : HubCell
    object Ad : HubCell
}

@Composable
fun ToolsHubScreen(onBack: () -> Unit, onOpen: (String) -> Unit) {
    // One request for the three ads of this screen.
    val ads = rememberNativeAds(groupsWithAd.size)

    ToolScaffold(title = "Teacher tools", subtitle = "All work offline", onBack = onBack) {
        Column(Modifier.padding(16.dp).verticalScroll(rememberScrollState())) {
            toolGroups.forEach { (group, tools) ->
                SectionLabel(group)
                val adIndex = groupsWithAd.indexOf(group)
                val adState = if (adIndex >= 0) ads[adIndex] else null
                val cells: List<HubCell> = tools.map { HubCell.Tool(it) } +
                    (if (adState != null && adState !is NativeAdState.Failed) listOf(HubCell.Ad) else emptyList())
                TwoColumnGrid(cells) { cell ->
                    when (cell) {
                        is HubCell.Tool -> {
                            val t = cell.entry
                            ToolTile(t.title, t.subtitle, t.icon, t.color, { onOpen(t.route) })
                        }
                        HubCell.Ad -> NativeAdTile(adState ?: NativeAdState.Failed, Modifier.fillMaxWidth(), height = 150.dp)
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
            Spacer(Modifier.navigationBarsPadding().height(16.dp))
        }
    }
}
