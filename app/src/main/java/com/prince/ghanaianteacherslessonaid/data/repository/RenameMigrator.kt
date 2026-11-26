package com.prince.ghanaianteacherslessonaid.data.repository

import android.content.Context
import android.util.Log
import com.prince.ghanaianteacherslessonaid.data.local.AppDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

/**
 * Keeps favorites, recents, bookmarks, notes and reading progress attached to a PDF when you
 * rename or move it in a later app update.
 *
 * Put an optional file  assets/renames.json  next to the pdfs folder:
 *   { "Lesson Plan/Old name.pdf": "Lesson Plan/New name.pdf" }
 * On the next start every saved reference to the old path is rewritten to the new one.
 * Running it again is harmless.
 */
object RenameMigrator {
    private const val TAG = "RenameMigrator"

    suspend fun apply(context: Context) = withContext(Dispatchers.IO) {
        val map = try {
            val text = context.assets.open("renames.json").bufferedReader().use { it.readText() }
            val o = JSONObject(text)
            o.keys().asSequence().associateWith { o.getString(it) }
        } catch (e: Exception) {
            return@withContext // no renames file: nothing to do
        }
        if (map.isEmpty()) return@withContext

        try {
            val db = AppDatabase.getDatabase(context).openHelper.writableDatabase
            db.beginTransaction()
            try {
                for ((old, new) in map) {
                    val args = arrayOf<Any?>(new, old)
                    db.execSQL("UPDATE OR REPLACE favorites SET id = ? WHERE id = ?", args)
                    db.execSQL("UPDATE OR REPLACE recents SET id = ? WHERE id = ?", args)
                    db.execSQL("UPDATE OR REPLACE reading_progress SET pdfId = ? WHERE pdfId = ?", args)
                    db.execSQL("UPDATE OR REPLACE bookmarks SET pdfId = ? WHERE pdfId = ?", args)
                    db.execSQL("UPDATE OR REPLACE page_notes SET pdfId = ? WHERE pdfId = ?", args)
                    db.execSQL("UPDATE lesson_notes SET sourcePdfId = ? WHERE sourcePdfId = ?", args)
                }
                db.setTransactionSuccessful()
            } finally {
                db.endTransaction()
            }
        } catch (e: Exception) {
            Log.w(TAG, "Could not apply renames", e)
        }
    }
}
