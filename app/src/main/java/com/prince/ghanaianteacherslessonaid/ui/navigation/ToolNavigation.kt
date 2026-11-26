package com.prince.ghanaianteacherslessonaid.ui.navigation

import android.net.Uri
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.prince.ghanaianteacherslessonaid.ui.classroom.*
import com.prince.ghanaianteacherslessonaid.ui.data.BackupScreen
import com.prince.ghanaianteacherslessonaid.ui.data.PacksScreen
import com.prince.ghanaianteacherslessonaid.ui.study.*
import com.prince.ghanaianteacherslessonaid.ui.teacher.*
import com.prince.ghanaianteacherslessonaid.ui.tools.SettingsScreen
import com.prince.ghanaianteacherslessonaid.ui.tools.ToolsHubScreen

/** Route helpers for the teacher tools. Path arguments are URI-encoded. */
object ToolRoutes {
    const val TOOLS = "tools"
    fun classHub(id: Long) = "class/$id"
    fun students(id: Long) = "class/$id/students"
    fun attendance(id: Long) = "class/$id/attendance"
    fun marks(id: Long) = "class/$id/marks"
    fun scores(classId: Long, assessmentId: Long) = "class/$classId/scores/$assessmentId"
    fun results(id: Long) = "class/$id/results"
    fun reports(id: Long) = "class/$id/reports"
    fun lessonNote(id: Long, fromPdf: String? = null) =
        if (fromPdf != null) "lessonnote/$id?pdf=${Uri.encode(fromPdf)}" else "lessonnote/$id"
    fun quiz(bank: String) = "quiz/${Uri.encode(bank)}"
    fun worksheet(bank: String) = "worksheet/${Uri.encode(bank)}"
}

private val longArg = { name: String -> navArgument(name) { type = NavType.LongType } }

/** All the teacher-tool destinations. Called from [AppNavigation]. */
fun NavGraphBuilder.toolGraph(nav: NavHostController) {
    val back: () -> Unit = { nav.popBackStack() }
    val openPdf: (String) -> Unit = { nav.navigate(Screen.PdfReader.createRoute(it)) }

    composable(ToolRoutes.TOOLS) { ToolsHubScreen(onBack = back, onOpen = { nav.navigate(it) }) }

    // ---- classes ----
    composable("classes") { ClassesScreen(onBack = back, onOpenClass = { nav.navigate(ToolRoutes.classHub(it)) }) }
    composable("class/{id}", listOf(longArg("id"))) { e ->
        val id = e.arguments?.getLong("id") ?: 0L
        ClassHubScreen(
            classId = id, onBack = back,
            onStudents = { nav.navigate(ToolRoutes.students(id)) },
            onAttendance = { nav.navigate(ToolRoutes.attendance(id)) },
            onMarks = { nav.navigate(ToolRoutes.marks(id)) },
            onResults = { nav.navigate(ToolRoutes.results(id)) },
            onReports = { nav.navigate(ToolRoutes.reports(id)) }
        )
    }
    composable("class/{id}/students", listOf(longArg("id"))) { StudentsScreen(it.arguments?.getLong("id") ?: 0L, back) }
    composable("class/{id}/attendance", listOf(longArg("id"))) { AttendanceScreen(it.arguments?.getLong("id") ?: 0L, back) }
    composable("class/{id}/marks", listOf(longArg("id"))) { e ->
        val id = e.arguments?.getLong("id") ?: 0L
        MarksScreen(id, back) { a -> nav.navigate(ToolRoutes.scores(id, a)) }
    }
    composable("class/{id}/scores/{aid}", listOf(longArg("id"), longArg("aid"))) { e ->
        ScoreEntryScreen(e.arguments?.getLong("id") ?: 0L, e.arguments?.getLong("aid") ?: 0L, back)
    }
    composable("class/{id}/results", listOf(longArg("id"))) { ResultsScreen(it.arguments?.getLong("id") ?: 0L, back) }
    composable("class/{id}/reports", listOf(longArg("id"))) { ReportsScreen(it.arguments?.getLong("id") ?: 0L, back) }

    // ---- planning ----
    composable("lessonnotes") { LessonNotesScreen(back) { nav.navigate(ToolRoutes.lessonNote(it)) } }
    composable(
        "lessonnote/{id}?pdf={pdf}",
        listOf(longArg("id"), navArgument("pdf") { type = NavType.StringType; nullable = true; defaultValue = null })
    ) { e ->
        LessonNoteEditorScreen(
            noteId = e.arguments?.getLong("id") ?: 0L,
            fromPdf = e.arguments?.getString("pdf"),
            onBack = back,
            onOpenPdf = openPdf
        )
    }
    composable("tlm") { TlmScreen(back) }
    composable("calendar") { CalendarScreen(back) }
    composable("timetable") { TimetableScreen(back) }
    composable("scheme") { SchemeScreen(back) }
    composable("diary") { DiaryScreen(back) }

    // ---- classroom ----
    composable("timer") { TimerScreen(back) }
    composable("picker") { PickerScreen(back) }
    composable("calculator") { CalculatorScreen(back) }
    composable("converter") { ConverterScreen(back) }
    composable("scratchpad") { ScratchpadScreen(back) }

    // ---- study ----
    composable("questions") {
        QuestionBankScreen(back, onPractice = { nav.navigate(ToolRoutes.quiz(it)) }, onWorksheet = { nav.navigate(ToolRoutes.worksheet(it)) })
    }
    composable("quiz/{bank}", listOf(navArgument("bank") { type = NavType.StringType })) {
        QuizScreen(it.arguments?.getString("bank").orEmpty(), back)
    }
    composable("worksheet/{bank}", listOf(navArgument("bank") { type = NavType.StringType })) {
        WorksheetScreen(it.arguments?.getString("bank").orEmpty(), back)
    }
    composable("flashcards") { FlashcardsScreen(back) }
    composable("glossary") { GlossaryScreen(back) }
    composable("cpd") { CpdScreen(back) }

    // ---- data ----
    composable("packs") { PacksScreen(back, openPdf) }
    composable("backup") { BackupScreen(back) }
    composable("settings") { SettingsScreen(back) }
}
