package com.prince.ghanaianteacherslessonaid.util

import android.content.Context
import com.prince.ghanaianteacherslessonaid.domain.logic.GradeBand
import com.prince.ghanaianteacherslessonaid.domain.logic.GradeScale

/** Small teacher preferences (school name for report cards, grading scale). */
class AppSettings(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("settings", Context.MODE_PRIVATE)

    var schoolName: String
        get() = prefs.getString("school", "") ?: ""
        set(v) { prefs.edit().putString("school", v).apply() }

    var teacherName: String
        get() = prefs.getString("teacher", "") ?: ""
        set(v) { prefs.edit().putString("teacher", v).apply() }

    var headteacherName: String
        get() = prefs.getString("head", "") ?: ""
        set(v) { prefs.edit().putString("head", v).apply() }

    var gradeScale: List<GradeBand>
        get() = GradeScale.decode(prefs.getString("grades", null))
        set(v) { prefs.edit().putString("grades", GradeScale.encode(v)).apply() }

    fun resetGradeScale() { prefs.edit().remove("grades").apply() }
}
