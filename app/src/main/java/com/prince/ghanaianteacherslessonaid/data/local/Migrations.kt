package com.prince.ghanaianteacherslessonaid.data.local

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Version 1 had only `favorites` and `recents`. Version 2 adds every teacher-tool table.
 * Column names/types/nullability must match Entities.kt exactly, or Room refuses to open the
 * database. (Kotlin Long/Int/Boolean -> INTEGER NOT NULL, Double -> REAL NOT NULL,
 * String -> TEXT NOT NULL.)
 *
 * Existing teachers keep their favorites and recents; nothing is ever dropped.
 */
val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        V2_TABLES.forEach { db.execSQL(it) }
    }
}

internal val V2_TABLES = listOf(
    "CREATE TABLE IF NOT EXISTS `reading_progress` (`pdfId` TEXT NOT NULL, `page` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`pdfId`))",
    "CREATE TABLE IF NOT EXISTS `bookmarks` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `pdfId` TEXT NOT NULL, `page` INTEGER NOT NULL, `label` TEXT NOT NULL, `createdAt` INTEGER NOT NULL)",
    "CREATE TABLE IF NOT EXISTS `page_notes` (`pdfId` TEXT NOT NULL, `page` INTEGER NOT NULL, `text` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`pdfId`, `page`))",
    "CREATE TABLE IF NOT EXISTS `classes` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `year` TEXT NOT NULL)",
    "CREATE TABLE IF NOT EXISTS `students` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `classId` INTEGER NOT NULL, `name` TEXT NOT NULL, `gender` TEXT NOT NULL, `guardianName` TEXT NOT NULL, `guardianPhone` TEXT NOT NULL)",
    "CREATE TABLE IF NOT EXISTS `attendance` (`studentId` INTEGER NOT NULL, `date` TEXT NOT NULL, `classId` INTEGER NOT NULL, `status` INTEGER NOT NULL, PRIMARY KEY(`studentId`, `date`))",
    "CREATE TABLE IF NOT EXISTS `assessments` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `classId` INTEGER NOT NULL, `subject` TEXT NOT NULL, `term` INTEGER NOT NULL, `name` TEXT NOT NULL, `maxScore` REAL NOT NULL, `weight` REAL NOT NULL, `date` TEXT NOT NULL)",
    "CREATE TABLE IF NOT EXISTS `scores` (`assessmentId` INTEGER NOT NULL, `studentId` INTEGER NOT NULL, `value` REAL NOT NULL, PRIMARY KEY(`assessmentId`, `studentId`))",
    "CREATE TABLE IF NOT EXISTS `report_info` (`studentId` INTEGER NOT NULL, `term` INTEGER NOT NULL, `year` TEXT NOT NULL, `remark` TEXT NOT NULL, `conduct` TEXT NOT NULL, `attitude` TEXT NOT NULL, `promotedTo` TEXT NOT NULL, PRIMARY KEY(`studentId`, `term`, `year`))",
    "CREATE TABLE IF NOT EXISTS `lesson_notes` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `title` TEXT NOT NULL, `classLevel` TEXT NOT NULL, `subject` TEXT NOT NULL, `week` TEXT NOT NULL, `date` TEXT NOT NULL, `duration` TEXT NOT NULL, `strand` TEXT NOT NULL, `subStrand` TEXT NOT NULL, `contentStandard` TEXT NOT NULL, `indicator` TEXT NOT NULL, `competencies` TEXT NOT NULL, `tlm` TEXT NOT NULL, `starter` TEXT NOT NULL, `mainActivities` TEXT NOT NULL, `plenary` TEXT NOT NULL, `evaluation` TEXT NOT NULL, `reference` TEXT NOT NULL, `sourcePdfId` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL)",
    "CREATE TABLE IF NOT EXISTS `tlm_items` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `noteId` INTEGER NOT NULL, `text` TEXT NOT NULL, `done` INTEGER NOT NULL)",
    "CREATE TABLE IF NOT EXISTS `events` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `title` TEXT NOT NULL, `date` TEXT NOT NULL, `timeMinutes` INTEGER NOT NULL, `type` TEXT NOT NULL, `note` TEXT NOT NULL, `remind` INTEGER NOT NULL, `remindMinutesBefore` INTEGER NOT NULL)",
    "CREATE TABLE IF NOT EXISTS `timetable` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `day` INTEGER NOT NULL, `startMin` INTEGER NOT NULL, `endMin` INTEGER NOT NULL, `className` TEXT NOT NULL, `subject` TEXT NOT NULL, `room` TEXT NOT NULL)",
    "CREATE TABLE IF NOT EXISTS `scheme_topics` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `className` TEXT NOT NULL, `subject` TEXT NOT NULL, `term` INTEGER NOT NULL, `week` INTEGER NOT NULL, `topic` TEXT NOT NULL, `done` INTEGER NOT NULL, `doneDate` TEXT NOT NULL)",
    "CREATE TABLE IF NOT EXISTS `diary` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `date` TEXT NOT NULL, `text` TEXT NOT NULL, `audioFile` TEXT NOT NULL, `createdAt` INTEGER NOT NULL)",
    "CREATE TABLE IF NOT EXISTS `flashcards` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `deck` TEXT NOT NULL, `front` TEXT NOT NULL, `back` TEXT NOT NULL)",
    "CREATE TABLE IF NOT EXISTS `questions` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `bank` TEXT NOT NULL, `topic` TEXT NOT NULL, `text` TEXT NOT NULL, `optA` TEXT NOT NULL, `optB` TEXT NOT NULL, `optC` TEXT NOT NULL, `optD` TEXT NOT NULL, `correct` INTEGER NOT NULL, `explanation` TEXT NOT NULL)",
    "CREATE TABLE IF NOT EXISTS `glossary` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `language` TEXT NOT NULL, `term` TEXT NOT NULL, `meaning` TEXT NOT NULL, `note` TEXT NOT NULL)",
    "CREATE TABLE IF NOT EXISTS `cpd_items` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `title` TEXT NOT NULL, `provider` TEXT NOT NULL, `date` TEXT NOT NULL, `hours` REAL NOT NULL, `note` TEXT NOT NULL)"
)
