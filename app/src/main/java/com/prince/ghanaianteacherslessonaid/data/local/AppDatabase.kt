package com.prince.ghanaianteacherslessonaid.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        FavoriteEntity::class, RecentEntity::class,
        ReadingProgressEntity::class, BookmarkEntity::class, PageNoteEntity::class,
        SchoolClassEntity::class, StudentEntity::class, AttendanceEntity::class,
        AssessmentEntity::class, ScoreEntity::class, ReportInfoEntity::class,
        LessonNoteEntity::class, TlmItemEntity::class, EventEntity::class,
        TimetableEntity::class, SchemeTopicEntity::class, DiaryEntity::class,
        FlashcardEntity::class, QuestionEntity::class, GlossaryEntity::class, CpdEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun favoriteDao(): FavoriteDao
    abstract fun recentDao(): RecentDao
    abstract fun readerDao(): ReaderDao
    abstract fun classDao(): ClassDao
    abstract fun plannerDao(): PlannerDao
    abstract fun studyDao(): StudyDao

    companion object {
        const val NAME = "lesson_aid_database"

        /** Tables that hold the teacher's own data (used by backup / restore). */
        val USER_TABLES = listOf(
            "favorites", "recents", "reading_progress", "bookmarks", "page_notes",
            "classes", "students", "attendance", "assessments", "scores", "report_info",
            "lesson_notes", "tlm_items", "events", "timetable", "scheme_topics", "diary",
            "flashcards", "questions", "glossary", "cpd_items"
        )

        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    NAME
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
