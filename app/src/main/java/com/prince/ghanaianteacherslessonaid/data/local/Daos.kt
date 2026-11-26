package com.prince.ghanaianteacherslessonaid.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

// ---------------------------------------------------------------------------------------------
// Reader: progress, bookmarks, page notes
// ---------------------------------------------------------------------------------------------

@Dao
interface ReaderDao {
    @Query("SELECT * FROM reading_progress WHERE pdfId = :pdfId")
    suspend fun progressFor(pdfId: String): ReadingProgressEntity?

    @Query("SELECT * FROM reading_progress")
    fun allProgress(): Flow<List<ReadingProgressEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveProgress(progress: ReadingProgressEntity)

    @Query("SELECT * FROM bookmarks WHERE pdfId = :pdfId ORDER BY page")
    fun bookmarksFor(pdfId: String): Flow<List<BookmarkEntity>>

    @Query("SELECT * FROM bookmarks ORDER BY createdAt DESC")
    fun allBookmarks(): Flow<List<BookmarkEntity>>

    @Insert
    suspend fun addBookmark(bookmark: BookmarkEntity): Long

    @Query("DELETE FROM bookmarks WHERE id = :id")
    suspend fun deleteBookmark(id: Long)

    @Query("SELECT * FROM page_notes WHERE pdfId = :pdfId ORDER BY page")
    fun notesFor(pdfId: String): Flow<List<PageNoteEntity>>

    @Query("SELECT * FROM page_notes ORDER BY updatedAt DESC")
    fun allNotes(): Flow<List<PageNoteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveNote(note: PageNoteEntity)

    @Query("DELETE FROM page_notes WHERE pdfId = :pdfId AND page = :page")
    suspend fun deleteNote(pdfId: String, page: Int)
}

// ---------------------------------------------------------------------------------------------
// Classes, students, attendance, marks
// ---------------------------------------------------------------------------------------------

@Dao
abstract class ClassDao {
    // ---- classes
    @Query("SELECT * FROM classes ORDER BY year DESC, name")
    abstract fun classes(): Flow<List<SchoolClassEntity>>

    @Query("SELECT * FROM classes WHERE id = :id")
    abstract suspend fun classById(id: Long): SchoolClassEntity?

    @Query("SELECT * FROM classes WHERE id = :id")
    abstract fun classFlow(id: Long): Flow<SchoolClassEntity?>

    @Insert
    abstract suspend fun insertClass(c: SchoolClassEntity): Long

    @Update
    abstract suspend fun updateClass(c: SchoolClassEntity)

    @Transaction
    open suspend fun deleteClassCascade(classId: Long) {
        deleteScoresOfClass(classId)
        deleteAssessmentsOfClass(classId)
        deleteReportInfoOfClass(classId)
        deleteAttendanceOfClass(classId)
        deleteStudentsOfClass(classId)
        deleteClassRow(classId)
    }

    @Query("DELETE FROM scores WHERE assessmentId IN (SELECT id FROM assessments WHERE classId = :classId) OR studentId IN (SELECT id FROM students WHERE classId = :classId)")
    abstract suspend fun deleteScoresOfClass(classId: Long)

    @Query("DELETE FROM assessments WHERE classId = :classId")
    abstract suspend fun deleteAssessmentsOfClass(classId: Long)

    @Query("DELETE FROM report_info WHERE studentId IN (SELECT id FROM students WHERE classId = :classId)")
    abstract suspend fun deleteReportInfoOfClass(classId: Long)

    @Query("DELETE FROM attendance WHERE classId = :classId")
    abstract suspend fun deleteAttendanceOfClass(classId: Long)

    @Query("DELETE FROM students WHERE classId = :classId")
    abstract suspend fun deleteStudentsOfClass(classId: Long)

    @Query("DELETE FROM classes WHERE id = :classId")
    abstract suspend fun deleteClassRow(classId: Long)

    // ---- students
    @Query("SELECT * FROM students WHERE classId = :classId ORDER BY name COLLATE NOCASE")
    abstract fun students(classId: Long): Flow<List<StudentEntity>>

    @Query("SELECT * FROM students ORDER BY name COLLATE NOCASE")
    abstract fun allStudents(): Flow<List<StudentEntity>>

    @Insert
    abstract suspend fun insertStudent(s: StudentEntity): Long

    @Insert
    abstract suspend fun insertStudents(list: List<StudentEntity>)

    @Update
    abstract suspend fun updateStudent(s: StudentEntity)

    @Transaction
    open suspend fun deleteStudentCascade(studentId: Long) {
        deleteStudentScores(studentId)
        deleteStudentAttendance(studentId)
        deleteStudentReportInfo(studentId)
        deleteStudentRow(studentId)
    }

    @Query("DELETE FROM scores WHERE studentId = :studentId")
    abstract suspend fun deleteStudentScores(studentId: Long)

    @Query("DELETE FROM attendance WHERE studentId = :studentId")
    abstract suspend fun deleteStudentAttendance(studentId: Long)

    @Query("DELETE FROM report_info WHERE studentId = :studentId")
    abstract suspend fun deleteStudentReportInfo(studentId: Long)

    @Query("DELETE FROM students WHERE id = :studentId")
    abstract suspend fun deleteStudentRow(studentId: Long)

    // ---- attendance
    @Query("SELECT * FROM attendance WHERE classId = :classId AND date = :date")
    abstract fun attendanceOn(classId: Long, date: String): Flow<List<AttendanceEntity>>

    @Query("SELECT * FROM attendance WHERE classId = :classId AND date >= :from AND date <= :to")
    abstract fun attendanceBetween(classId: Long, from: String, to: String): Flow<List<AttendanceEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun setAttendance(record: AttendanceEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun setAttendanceBulk(records: List<AttendanceEntity>)

    @Query("DELETE FROM attendance WHERE studentId = :studentId AND date = :date")
    abstract suspend fun clearAttendance(studentId: Long, date: String)

    // ---- assessments & scores
    @Query("SELECT * FROM assessments WHERE classId = :classId ORDER BY term, subject, date, id")
    abstract fun assessments(classId: Long): Flow<List<AssessmentEntity>>

    @Query("SELECT * FROM assessments WHERE id = :id")
    abstract suspend fun assessmentById(id: Long): AssessmentEntity?

    @Insert
    abstract suspend fun insertAssessment(a: AssessmentEntity): Long

    @Update
    abstract suspend fun updateAssessment(a: AssessmentEntity)

    @Transaction
    open suspend fun deleteAssessmentCascade(id: Long) {
        deleteScoresOfAssessment(id)
        deleteAssessmentRow(id)
    }

    @Query("DELETE FROM scores WHERE assessmentId = :id")
    abstract suspend fun deleteScoresOfAssessment(id: Long)

    @Query("DELETE FROM assessments WHERE id = :id")
    abstract suspend fun deleteAssessmentRow(id: Long)

    @Query("SELECT s.* FROM scores s INNER JOIN assessments a ON a.id = s.assessmentId WHERE a.classId = :classId")
    abstract fun scoresOfClass(classId: Long): Flow<List<ScoreEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun setScore(score: ScoreEntity)

    @Query("DELETE FROM scores WHERE assessmentId = :assessmentId AND studentId = :studentId")
    abstract suspend fun clearScore(assessmentId: Long, studentId: Long)

    // ---- report cards
    @Query("SELECT r.* FROM report_info r INNER JOIN students s ON s.id = r.studentId WHERE s.classId = :classId AND r.term = :term AND r.year = :year")
    abstract fun reportInfo(classId: Long, term: Int, year: String): Flow<List<ReportInfoEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun saveReportInfo(info: ReportInfoEntity)
}

// ---------------------------------------------------------------------------------------------
// Planning: lesson notes, TLM, calendar, timetable, scheme of learning, diary
// ---------------------------------------------------------------------------------------------

@Dao
abstract class PlannerDao {
    // ---- lesson notes
    @Query("SELECT * FROM lesson_notes ORDER BY updatedAt DESC")
    abstract fun lessonNotes(): Flow<List<LessonNoteEntity>>

    @Query("SELECT * FROM lesson_notes WHERE id = :id")
    abstract suspend fun lessonNoteById(id: Long): LessonNoteEntity?

    @Insert
    abstract suspend fun insertLessonNote(n: LessonNoteEntity): Long

    @Update
    abstract suspend fun updateLessonNote(n: LessonNoteEntity)

    @Transaction
    open suspend fun deleteLessonNoteCascade(id: Long) {
        deleteTlmOfNote(id)
        deleteLessonNoteRow(id)
    }

    @Query("DELETE FROM tlm_items WHERE noteId = :id")
    abstract suspend fun deleteTlmOfNote(id: Long)

    @Query("DELETE FROM lesson_notes WHERE id = :id")
    abstract suspend fun deleteLessonNoteRow(id: Long)

    // ---- TLM checklist
    @Query("SELECT * FROM tlm_items WHERE noteId = :noteId ORDER BY id")
    abstract fun tlmFor(noteId: Long): Flow<List<TlmItemEntity>>

    @Query("SELECT * FROM tlm_items ORDER BY noteId, id")
    abstract fun allTlm(): Flow<List<TlmItemEntity>>

    @Insert
    abstract suspend fun insertTlm(item: TlmItemEntity): Long

    @Update
    abstract suspend fun updateTlm(item: TlmItemEntity)

    @Query("DELETE FROM tlm_items WHERE id = :id")
    abstract suspend fun deleteTlm(id: Long)

    // ---- calendar
    @Query("SELECT * FROM events ORDER BY date, timeMinutes")
    abstract fun events(): Flow<List<EventEntity>>

    @Query("SELECT * FROM events WHERE remind = 1")
    abstract suspend fun eventsWithReminders(): List<EventEntity>

    @Query("SELECT * FROM events WHERE id = :id")
    abstract suspend fun eventById(id: Long): EventEntity?

    @Insert
    abstract suspend fun insertEvent(e: EventEntity): Long

    @Update
    abstract suspend fun updateEvent(e: EventEntity)

    @Query("DELETE FROM events WHERE id = :id")
    abstract suspend fun deleteEvent(id: Long)

    // ---- timetable
    @Query("SELECT * FROM timetable ORDER BY day, startMin")
    abstract fun timetable(): Flow<List<TimetableEntity>>

    @Insert
    abstract suspend fun insertSlot(slot: TimetableEntity): Long

    @Update
    abstract suspend fun updateSlot(slot: TimetableEntity)

    @Query("DELETE FROM timetable WHERE id = :id")
    abstract suspend fun deleteSlot(id: Long)

    // ---- scheme of learning tracker
    @Query("SELECT * FROM scheme_topics ORDER BY className, subject, term, week, id")
    abstract fun schemeTopics(): Flow<List<SchemeTopicEntity>>

    @Insert
    abstract suspend fun insertTopic(t: SchemeTopicEntity): Long

    @Insert
    abstract suspend fun insertTopics(list: List<SchemeTopicEntity>)

    @Update
    abstract suspend fun updateTopic(t: SchemeTopicEntity)

    @Query("DELETE FROM scheme_topics WHERE id = :id")
    abstract suspend fun deleteTopic(id: Long)

    // ---- diary
    @Query("SELECT * FROM diary ORDER BY date DESC, createdAt DESC")
    abstract fun diary(): Flow<List<DiaryEntity>>

    @Insert
    abstract suspend fun insertDiary(d: DiaryEntity): Long

    @Update
    abstract suspend fun updateDiary(d: DiaryEntity)

    @Query("DELETE FROM diary WHERE id = :id")
    abstract suspend fun deleteDiary(id: Long)
}

// ---------------------------------------------------------------------------------------------
// Study tools: flashcards, question bank, CPD
// ---------------------------------------------------------------------------------------------

@Dao
interface StudyDao {
    @Query("SELECT * FROM flashcards ORDER BY deck, id")
    fun flashcards(): Flow<List<FlashcardEntity>>

    @Insert
    suspend fun insertFlashcard(card: FlashcardEntity): Long

    @Insert
    suspend fun insertFlashcards(cards: List<FlashcardEntity>)

    @Update
    suspend fun updateFlashcard(card: FlashcardEntity)

    @Query("DELETE FROM flashcards WHERE id = :id")
    suspend fun deleteFlashcard(id: Long)

    @Query("DELETE FROM flashcards WHERE deck = :deck")
    suspend fun deleteDeck(deck: String)

    @Query("SELECT * FROM questions ORDER BY bank, topic, id")
    fun questions(): Flow<List<QuestionEntity>>

    @Insert
    suspend fun insertQuestion(q: QuestionEntity): Long

    @Insert
    suspend fun insertQuestions(list: List<QuestionEntity>)

    @Update
    suspend fun updateQuestion(q: QuestionEntity)

    @Query("DELETE FROM questions WHERE id = :id")
    suspend fun deleteQuestion(id: Long)

    @Query("DELETE FROM questions WHERE bank = :bank")
    suspend fun deleteBank(bank: String)

    @Query("SELECT COUNT(*) FROM questions")
    suspend fun questionCount(): Int

    @Query("SELECT * FROM glossary ORDER BY language, term COLLATE NOCASE")
    fun glossary(): Flow<List<GlossaryEntity>>

    @Insert
    suspend fun insertGlossary(entry: GlossaryEntity): Long

    @Insert
    suspend fun insertGlossaryEntries(entries: List<GlossaryEntity>)

    @Update
    suspend fun updateGlossary(entry: GlossaryEntity)

    @Query("DELETE FROM glossary WHERE id = :id")
    suspend fun deleteGlossary(id: Long)

    @Query("SELECT COUNT(*) FROM glossary WHERE language = :language")
    suspend fun glossaryCount(language: String): Int

    @Query("SELECT * FROM cpd_items ORDER BY date DESC")
    fun cpdItems(): Flow<List<CpdEntity>>

    @Insert
    suspend fun insertCpd(item: CpdEntity): Long

    @Update
    suspend fun updateCpd(item: CpdEntity)

    @Query("DELETE FROM cpd_items WHERE id = :id")
    suspend fun deleteCpd(id: Long)
}
