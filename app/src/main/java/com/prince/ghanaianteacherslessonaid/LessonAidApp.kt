package com.prince.ghanaianteacherslessonaid

import android.app.Application
import com.prince.ghanaianteacherslessonaid.data.repository.RenameMigrator
import com.prince.ghanaianteacherslessonaid.reminders.ReminderScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.io.File

class LessonAidApp : Application() {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        ReminderScheduler.createChannel(this)
        appScope.launch {
            cleanTemporaryFiles()
            RenameMigrator.apply(this@LessonAidApp)
            ReminderScheduler.rescheduleAll(this@LessonAidApp)
        }
    }

    /**
     * The PDF reader copies each document to the cache while it is open and "share" makes copies
     * in cache/shared. A killed process can leave these behind, so clear them on every start
     * (nothing is open yet at this point).
     */
    private fun cleanTemporaryFiles() {
        try {
            cacheDir.listFiles { f -> f.isFile && f.name.startsWith("reader_") && f.name.endsWith(".pdf") }
                ?.forEach { it.delete() }
            File(cacheDir, "shared").deleteRecursively()
            File(cacheDir, "print").deleteRecursively()
        } catch (_: Exception) {
        }
    }
}
