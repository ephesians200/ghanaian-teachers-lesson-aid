package com.prince.ghanaianteacherslessonaid.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

// All teacher data lives in the single Room database. Rows reference each other by plain ids
// (no SQL foreign keys, so the hand-written migration in Migrations.kt stays simple); cascading
// deletes are done inside transactions in the DAOs.

// ---- Reader ---------------------------------------------------------------------------------

/** Last page the teacher read in a PDF, so "Resume" reopens where they stopped. */
@Entity(tableName = "reading_progress")
data class ReadingProgressEntity(
    @PrimaryKey val pdfId: String,
    val page: Int,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "bookmarks")
data class BookmarkEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val pdfId: String,
    val page: Int,
    val label: String,
    val createdAt: Long = System.currentTimeMillis()
)

/** A private note on one page of a PDF. */
@Entity(tableName = "page_notes", primaryKeys = ["pdfId", "page"])
data class PageNoteEntity(
    val pdfId: String,
    val page: Int,
    val text: String,
    val updatedAt: Long = System.currentTimeMillis()
)

// ---- Classes, register and marks ------------------------------------------------------------

@Entity(tableName = "classes")
data class SchoolClassEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val year: String
)

@Entity(tableName = "students")
data class StudentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val classId: Long,
    val name: String,
    val gender: String = "",
    val guardianName: String = "",
    val guardianPhone: String = ""
)

/** status: see [AttendanceStatus]. One row per student per day. */
@Entity(tableName = "attendance", primaryKeys = ["studentId", "date"])
data class AttendanceEntity(
    val studentId: Long,
    val date: String, // yyyy-MM-dd
    val classId: Long,
    val status: Int
)

/** One test / exercise / exam for a subject. [weight] is its share of the final 100 marks. */
@Entity(tableName = "assessments")
data class AssessmentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val classId: Long,
    val subject: String,
    val term: Int,
    val name: String,
    val maxScore: Double,
    val weight: Double,
    val date: String
)

/** A student's raw score on an assessment. No row means "not entered / absent". */
@Entity(tableName = "scores", primaryKeys = ["assessmentId", "studentId"])
data class ScoreEntity(
    val assessmentId: Long,
    val studentId: Long,
    val value: Double
)

/** Teacher comments printed on a student's report card for one term. */
@Entity(tableName = "report_info", primaryKeys = ["studentId", "term", "year"])
data class ReportInfoEntity(
    val studentId: Long,
    val term: Int,
    val year: String,
    val remark: String,
    val conduct: String,
    val attitude: String,
    val promotedTo: String
)

// ---- Planning -------------------------------------------------------------------------------

@Entity(tableName = "lesson_notes")
data class LessonNoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val classLevel: String,
    val subject: String,
    val week: String,
    val date: String,
    val duration: String,
    val strand: String,
    val subStrand: String,
    val contentStandard: String,
    val indicator: String,
    val competencies: String,
    val tlm: String,
    val starter: String,
    val mainActivities: String,
    val plenary: String,
    val evaluation: String,
    val reference: String,
    val sourcePdfId: String,
    val updatedAt: Long = System.currentTimeMillis()
)

/** Teaching/learning material checklist ("TLM"). noteId = 0 means a stand-alone item. */
@Entity(tableName = "tlm_items")
data class TlmItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val noteId: Long,
    val text: String,
    val done: Boolean
)

@Entity(tableName = "events")
data class EventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val date: String,        // yyyy-MM-dd
    val timeMinutes: Int,    // minutes after midnight, -1 = all day
    val type: String,        // see EventType
    val note: String,
    val remind: Boolean,
    val remindMinutesBefore: Int
)

@Entity(tableName = "timetable")
data class TimetableEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val day: Int,        // 1 = Monday ... 5 = Friday
    val startMin: Int,
    val endMin: Int,
    val className: String,
    val subject: String,
    val room: String
)

@Entity(tableName = "scheme_topics")
data class SchemeTopicEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val className: String,
    val subject: String,
    val term: Int,
    val week: Int,
    val topic: String,
    val done: Boolean,
    val doneDate: String
)

@Entity(tableName = "diary")
data class DiaryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val date: String,
    val text: String,
    val audioFile: String, // file name inside filesDir/diary_audio, "" if none
    val createdAt: Long = System.currentTimeMillis()
)

// ---- Study tools ----------------------------------------------------------------------------

@Entity(tableName = "flashcards")
data class FlashcardEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val deck: String,
    val front: String,
    val back: String
)

@Entity(tableName = "questions")
data class QuestionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bank: String,
    val topic: String,
    val text: String,
    val optA: String,
    val optB: String,
    val optC: String,
    val optD: String,
    val correct: Int, // 0..3
    val explanation: String
)

/** A word or phrase in a local language (Twi, Ga, Ewe...) with its meaning. */
@Entity(tableName = "glossary")
data class GlossaryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val language: String,
    val term: String,
    val meaning: String,
    val note: String
)

@Entity(tableName = "cpd_items")
data class CpdEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val provider: String,
    val date: String,
    val hours: Double,
    val note: String
)

// ---- Small shared constants -----------------------------------------------------------------

object AttendanceStatus {
    const val PRESENT = 0
    const val ABSENT = 1
    const val LATE = 2
    const val EXCUSED = 3
}

object EventType {
    const val CLASS = "Class"
    const val EXAM = "Exam"
    const val DEADLINE = "Deadline"
    const val MEETING = "Meeting"
    const val HOLIDAY = "Holiday"
    const val OTHER = "Other"
    val all = listOf(CLASS, EXAM, DEADLINE, MEETING, HOLIDAY, OTHER)
}
