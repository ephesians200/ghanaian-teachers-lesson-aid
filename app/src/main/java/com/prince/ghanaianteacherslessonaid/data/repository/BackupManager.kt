package com.prince.ghanaianteacherslessonaid.data.repository

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import com.prince.ghanaianteacherslessonaid.data.local.AppDatabase
import com.prince.ghanaianteacherslessonaid.util.AppSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/**
 * Backup and restore of everything the teacher typed in (classes, marks, notes, favourites...)
 * as one JSON file. PDFs are not included: they are bundled in the app or imported separately.
 * Voice memos are also not included (they are large); the diary text is.
 */
object BackupManager {
    private const val FORMAT = 1

    suspend fun export(context: Context): String = withContext(Dispatchers.IO) {
        val db = AppDatabase.getDatabase(context).openHelper.readableDatabase
        val tables = JSONObject()
        for (table in AppDatabase.USER_TABLES) {
            db.query("SELECT * FROM `$table`").use { c ->
                val cols = JSONArray().also { a -> c.columnNames.forEach { a.put(it) } }
                val rows = JSONArray()
                while (c.moveToNext()) {
                    val row = JSONArray()
                    for (i in 0 until c.columnCount) row.put(value(c, i))
                    rows.put(row)
                }
                tables.put(table, JSONObject().put("cols", cols).put("rows", rows))
            }
        }
        val s = AppSettings(context)
        JSONObject()
            .put("app", "ghanaian-teachers-lesson-aid")
            .put("format", FORMAT)
            .put("exportedAt", System.currentTimeMillis())
            .put("settings", JSONObject().put("school", s.schoolName).put("teacher", s.teacherName).put("head", s.headteacherName))
            .put("tables", tables)
            .toString()
    }

    private fun value(c: Cursor, i: Int): Any = when (c.getType(i)) {
        Cursor.FIELD_TYPE_NULL -> JSONObject.NULL
        Cursor.FIELD_TYPE_INTEGER -> c.getLong(i)
        Cursor.FIELD_TYPE_FLOAT -> c.getDouble(i)
        else -> c.getString(i)
    }

    /** Number of rows restored, or -1 if [json] is not one of our backups (nothing is changed then). */
    suspend fun restore(context: Context, json: String): Int = withContext(Dispatchers.IO) {
        val root = try {
            JSONObject(json).also {
                require(it.optString("app") == "ghanaian-teachers-lesson-aid")
                require(it.getInt("format") <= FORMAT)
                require(it.getJSONObject("tables").length() > 0)
            }
        } catch (e: Exception) {
            return@withContext -1
        }
        val database = AppDatabase.getDatabase(context)
        val db = database.openHelper.writableDatabase
        var count = 0
        try {
            db.beginTransaction()
            try {
                val tables = root.getJSONObject("tables")
                for (table in AppDatabase.USER_TABLES) {
                    val t = tables.optJSONObject(table) ?: continue
                    db.execSQL("DELETE FROM `$table`")
                    val known = HashSet<String>()
                    db.query("PRAGMA table_info(`$table`)").use { c ->
                        val ni = c.getColumnIndex("name")
                        while (c.moveToNext()) known.add(c.getString(ni))
                    }
                    val cols = t.getJSONArray("cols")
                    val rows = t.getJSONArray("rows")
                    for (r in 0 until rows.length()) {
                        val row = rows.getJSONArray(r)
                        val cv = ContentValues()
                        for (i in 0 until cols.length()) {
                            val name = cols.getString(i)
                            if (name !in known || row.isNull(i)) continue
                            when (val v = row.get(i)) {
                                is Int -> cv.put(name, v.toLong())
                                is Long -> cv.put(name, v)
                                is Double -> cv.put(name, v)
                                is Boolean -> cv.put(name, if (v) 1L else 0L)
                                else -> cv.put(name, v.toString())
                            }
                        }
                        db.insert(table, android.database.sqlite.SQLiteDatabase.CONFLICT_REPLACE, cv)
                        count++
                    }
                }
                db.setTransactionSuccessful()
            } finally {
                db.endTransaction()
            }
        } catch (e: Exception) {
            return@withContext -1
        }
        root.optJSONObject("settings")?.let {
            val s = AppSettings(context)
            s.schoolName = it.optString("school")
            s.teacherName = it.optString("teacher")
            s.headteacherName = it.optString("head")
        }
        database.invalidationTracker.refreshVersionsAsync()
        com.prince.ghanaianteacherslessonaid.reminders.ReminderScheduler.rescheduleAll(context)
        count
    }
}
