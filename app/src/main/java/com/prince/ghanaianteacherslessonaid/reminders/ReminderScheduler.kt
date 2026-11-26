package com.prince.ghanaianteacherslessonaid.reminders

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import com.prince.ghanaianteacherslessonaid.data.local.AppDatabase
import com.prince.ghanaianteacherslessonaid.data.local.EventEntity
import com.prince.ghanaianteacherslessonaid.util.Dates
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Local notifications for calendar events ("lesson notes due Friday"). Works fully offline.
 * Uses inexact alarms (setAndAllowWhileIdle) so no special "exact alarm" permission is needed;
 * Android may deliver a reminder a few minutes late to save battery.
 */
object ReminderScheduler {
    const val CHANNEL_ID = "reminders"
    const val EXTRA_ID = "event_id"
    const val EXTRA_TITLE = "title"
    const val EXTRA_TEXT = "text"
    private const val TAG = "ReminderScheduler"

    fun createChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(CHANNEL_ID, "Reminders", NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "Calendar reminders such as exams and deadlines"
            }
            context.getSystemService(NotificationManager::class.java)?.createNotificationChannel(channel)
        }
    }

    private fun pendingIntent(context: Context, event: EventEntity?, id: Long, flags: Int): PendingIntent? {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = "com.prince.ghanaianteacherslessonaid.REMINDER_$id"
            putExtra(EXTRA_ID, id)
            if (event != null) {
                putExtra(EXTRA_TITLE, event.title)
                putExtra(
                    EXTRA_TEXT,
                    buildString {
                        append(event.type)
                        if (event.timeMinutes >= 0) append(" at ").append(Dates.timeLabel(event.timeMinutes))
                        if (event.note.isNotBlank()) append(" - ").append(event.note)
                    }
                )
            }
        }
        return PendingIntent.getBroadcast(context, id.toInt(), intent, flags or PendingIntent.FLAG_IMMUTABLE)
    }

    fun schedule(context: Context, event: EventEntity) {
        cancel(context, event.id)
        if (!event.remind) return
        val whenMillis = (Dates.millis(event.date, event.timeMinutes) ?: return) - event.remindMinutesBefore * 60_000L
        if (whenMillis <= System.currentTimeMillis()) return
        try {
            val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val pi = pendingIntent(context, event, event.id, PendingIntent.FLAG_UPDATE_CURRENT) ?: return
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, whenMillis, pi)
        } catch (e: Exception) {
            Log.w(TAG, "Could not schedule reminder", e)
        }
    }

    fun cancel(context: Context, eventId: Long) {
        try {
            val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val pi = pendingIntent(context, null, eventId, PendingIntent.FLAG_NO_CREATE) ?: return
            am.cancel(pi)
            pi.cancel()
        } catch (e: Exception) {
            Log.w(TAG, "Could not cancel reminder", e)
        }
    }

    /** After a reboot or app update the system forgets alarms, so set them all again. */
    suspend fun rescheduleAll(context: Context) = withContext(Dispatchers.IO) {
        try {
            AppDatabase.getDatabase(context).plannerDao().eventsWithReminders().forEach { schedule(context, it) }
        } catch (e: Exception) {
            Log.w(TAG, "Could not reschedule reminders", e)
        }
    }
}
