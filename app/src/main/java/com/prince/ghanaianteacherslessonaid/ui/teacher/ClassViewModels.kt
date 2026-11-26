package com.prince.ghanaianteacherslessonaid.ui.teacher

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.prince.ghanaianteacherslessonaid.data.local.AppDatabase
import com.prince.ghanaianteacherslessonaid.data.local.AssessmentEntity
import com.prince.ghanaianteacherslessonaid.data.local.AttendanceEntity
import com.prince.ghanaianteacherslessonaid.data.local.AttendanceStatus
import com.prince.ghanaianteacherslessonaid.data.local.ReportInfoEntity
import com.prince.ghanaianteacherslessonaid.data.local.SchoolClassEntity
import com.prince.ghanaianteacherslessonaid.data.local.ScoreEntity
import com.prince.ghanaianteacherslessonaid.data.local.StudentEntity
import com.prince.ghanaianteacherslessonaid.domain.logic.AssessmentInfo
import com.prince.ghanaianteacherslessonaid.domain.logic.AttendanceSummary
import com.prince.ghanaianteacherslessonaid.domain.logic.ReportCalculator
import com.prince.ghanaianteacherslessonaid.domain.logic.ScoreInput
import com.prince.ghanaianteacherslessonaid.domain.logic.StudentRef
import com.prince.ghanaianteacherslessonaid.domain.logic.StudentReport
import com.prince.ghanaianteacherslessonaid.util.AppSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ClassesViewModel(app: Application) : AndroidViewModel(app) {
    private val dao = AppDatabase.getDatabase(app).classDao()
    val classes: StateFlow<List<SchoolClassEntity>> =
        dao.classes().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val allStudents: StateFlow<List<StudentEntity>> =
        dao.allStudents().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun addClass(name: String, year: String) {
        if (name.isBlank()) return
        viewModelScope.launch { dao.insertClass(SchoolClassEntity(name = name.trim(), year = year.trim())) }
    }

    fun renameClass(c: SchoolClassEntity, name: String, year: String) {
        viewModelScope.launch { dao.updateClass(c.copy(name = name.trim(), year = year.trim())) }
    }

    fun deleteClass(id: Long) {
        viewModelScope.launch { dao.deleteClassCascade(id) }
    }
}

/** Everything about one class: students, register, marks, report cards. */
class ClassViewModel(private val app: Application, val classId: Long) : AndroidViewModel(app) {
    private val dao = AppDatabase.getDatabase(app).classDao()
    private val settings = AppSettings(app)

    val schoolClass: StateFlow<SchoolClassEntity?> =
        dao.classFlow(classId).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    val students: StateFlow<List<StudentEntity>> =
        dao.students(classId).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val assessments: StateFlow<List<AssessmentEntity>> =
        dao.assessments(classId).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val scores: StateFlow<List<ScoreEntity>> =
        dao.scoresOfClass(classId).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    // ---- students
    fun addStudent(name: String, gender: String, guardian: String, phone: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            dao.insertStudent(StudentEntity(classId = classId, name = name.trim(), gender = gender, guardianName = guardian.trim(), guardianPhone = phone.trim()))
        }
    }

    /** One name per line (optionally "name, M" or "name, F"). Returns how many were added. */
    fun addStudentsBulk(text: String): Int {
        val list = text.lines().map { it.trim() }.filter { it.isNotEmpty() }.map { line ->
            val parts = line.split(',', ';', '\t').map { it.trim() }
            val g = parts.getOrNull(1)?.uppercase()?.take(1)?.takeIf { it == "M" || it == "F" } ?: ""
            StudentEntity(classId = classId, name = parts[0], gender = g)
        }.filter { it.name.isNotEmpty() }
        if (list.isNotEmpty()) viewModelScope.launch { dao.insertStudents(list) }
        return list.size
    }

    fun updateStudent(s: StudentEntity) { viewModelScope.launch { dao.updateStudent(s) } }
    fun deleteStudent(id: Long) { viewModelScope.launch { dao.deleteStudentCascade(id) } }

    // ---- attendance
    fun attendanceOn(date: String): Flow<List<AttendanceEntity>> = dao.attendanceOn(classId, date)
    fun attendanceBetween(from: String, to: String): Flow<List<AttendanceEntity>> = dao.attendanceBetween(classId, from, to)

    fun setAttendance(studentId: Long, date: String, status: Int?) {
        viewModelScope.launch {
            if (status == null) dao.clearAttendance(studentId, date)
            else dao.setAttendance(AttendanceEntity(studentId, date, classId, status))
        }
    }

    fun markAllPresent(date: String) {
        val list = students.value.map { AttendanceEntity(it.id, date, classId, AttendanceStatus.PRESENT) }
        viewModelScope.launch { dao.setAttendanceBulk(list) }
    }

    // ---- assessments and scores
    fun addAssessment(subject: String, term: Int, name: String, max: Double, weight: Double, date: String) {
        if (subject.isBlank() || name.isBlank() || max <= 0.0) return
        viewModelScope.launch {
            dao.insertAssessment(AssessmentEntity(classId = classId, subject = subject.trim(), term = term, name = name.trim(), maxScore = max, weight = weight, date = date))
        }
    }

    fun updateAssessment(a: AssessmentEntity) { viewModelScope.launch { dao.updateAssessment(a) } }
    fun deleteAssessment(id: Long) { viewModelScope.launch { dao.deleteAssessmentCascade(id) } }

    fun setScore(assessmentId: Long, studentId: Long, value: Double?) {
        viewModelScope.launch {
            if (value == null) dao.clearScore(assessmentId, studentId)
            else dao.setScore(ScoreEntity(assessmentId, studentId, value))
        }
    }

    // ---- report cards
    fun reportInfo(term: Int, year: String): Flow<List<ReportInfoEntity>> = dao.reportInfo(classId, term, year)

    fun saveReportInfo(info: ReportInfoEntity) { viewModelScope.launch { dao.saveReportInfo(info) } }

    /** Totals, grades and positions for one term. */
    fun computeReports(term: Int): List<StudentReport> {
        val st = students.value.map { StudentRef(it.id, it.name) }
        val termAssessments = assessments.value.filter { it.term == term }
        val infos = termAssessments.map { AssessmentInfo(it.id, it.subject, it.term, it.maxScore, it.weight) }
        val ids = termAssessments.map { it.id }.toSet()
        val sc = scores.value.filter { it.assessmentId in ids }.map { ScoreInput(it.assessmentId, it.studentId, it.value) }
        return ReportCalculator.compute(st, infos, sc, settings.gradeScale)
    }

    /** Attendance totals for the term (approximate calendar range, see Dates.termRange). */
    suspend fun attendanceSummary(term: Int, year: String): Map<Long, AttendanceSummary> {
        val (from, to) = com.prince.ghanaianteacherslessonaid.util.Dates.termRange(year, term)
        val rows = dao.attendanceBetween(classId, from, to).first()
        return rows.groupBy { it.studentId }.mapValues { (_, list) ->
            AttendanceSummary(
                present = list.count { it.status == AttendanceStatus.PRESENT },
                absent = list.count { it.status == AttendanceStatus.ABSENT },
                late = list.count { it.status == AttendanceStatus.LATE },
                excused = list.count { it.status == AttendanceStatus.EXCUSED }
            )
        }
    }
}
