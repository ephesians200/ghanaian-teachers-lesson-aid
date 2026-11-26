package com.prince.ghanaianteacherslessonaid.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/**
 * Date helpers on java.util.Calendar. (java.time needs API 26; this app supports API 24.)
 * Dates are stored as "yyyy-MM-dd" text so they sort correctly in SQL.
 */
object Dates {
    private val storeFormat get() = SimpleDateFormat("yyyy-MM-dd", Locale.US)

    fun format(cal: Calendar): String = storeFormat.format(cal.time)

    fun today(): String = format(Calendar.getInstance())

    fun parse(date: String): Calendar? = try {
        val f = storeFormat
        f.isLenient = false
        Calendar.getInstance().apply {
            time = f.parse(date)!!
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }
    } catch (e: Exception) {
        null
    }

    fun isValid(date: String): Boolean = parse(date) != null

    fun addDays(date: String, days: Int): String {
        val c = parse(date) ?: Calendar.getInstance()
        c.add(Calendar.DAY_OF_MONTH, days)
        return format(c)
    }

    /** "Mon, 07 Oct 2026" in the phone's language. */
    fun pretty(date: String): String {
        val c = parse(date) ?: return date
        return SimpleDateFormat("EEE, dd MMM yyyy", Locale.getDefault()).format(c.time)
    }

    /** 1 = Monday ... 7 = Sunday. */
    fun dayOfWeekMonFirst(date: String): Int {
        val c = parse(date) ?: return 1
        return ((c.get(Calendar.DAY_OF_WEEK) + 5) % 7) + 1
    }

    fun dayName(monFirst: Int): String =
        listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday")[(monFirst - 1).coerceIn(0, 6)]

    /** Monday of the week containing [date]. */
    fun weekStart(date: String): String = addDays(date, -(dayOfWeekMonFirst(date) - 1))

    fun monthStart(date: String): String = date.substring(0, 7) + "-01"

    fun monthEnd(date: String): String {
        val c = parse(monthStart(date)) ?: Calendar.getInstance()
        c.set(Calendar.DAY_OF_MONTH, c.getActualMaximum(Calendar.DAY_OF_MONTH))
        return format(c)
    }

    fun monthLabel(date: String): String {
        val c = parse(date) ?: return date
        return SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(c.time)
    }

    /** Epoch millis of [date] at [minutes] after midnight (all-day -> 07:00). */
    fun millis(date: String, minutes: Int): Long? {
        val c = parse(date) ?: return null
        val m = if (minutes < 0) 7 * 60 else minutes
        c.set(Calendar.HOUR_OF_DAY, m / 60)
        c.set(Calendar.MINUTE, m % 60)
        return c.timeInMillis
    }

    /** 510 -> "08:30" */
    fun timeLabel(minutes: Int): String =
        if (minutes < 0) "All day" else "%02d:%02d".format(minutes / 60, minutes % 60)

    /** "08:30" -> 510, or null if it is not a valid time. */
    fun parseTime(text: String): Int? {
        val m = Regex("^\\s*(\\d{1,2})[:.h]?(\\d{2})\\s*$").find(text) ?: return null
        val h = m.groupValues[1].toInt()
        val min = m.groupValues[2].toInt()
        return if (h in 0..23 && min in 0..59) h * 60 + min else null
    }

    /** Current school year label like "2025/2026" (the school year starts in September). */
    fun schoolYear(date: String = today()): String {
        val c = parse(date) ?: Calendar.getInstance()
        val y = c.get(Calendar.YEAR)
        val start = if (c.get(Calendar.MONTH) >= Calendar.SEPTEMBER) y else y - 1
        return "$start/${start + 1}"
    }

    /**
     * Approximate calendar range of a school term for a year label like "2025/2026":
     * Term 1 Sep-Dec, Term 2 Jan-Apr, Term 3 May-Aug. Used for attendance totals on report cards.
     */
    fun termRange(year: String, term: Int): Pair<String, String> {
        val start = year.substringBefore('/').toIntOrNull() ?: Calendar.getInstance().get(Calendar.YEAR)
        return when (term) {
            1 -> "$start-09-01" to "$start-12-31"
            2 -> "${start + 1}-01-01" to "${start + 1}-04-30"
            else -> "${start + 1}-05-01" to "${start + 1}-08-31"
        }
    }
}
