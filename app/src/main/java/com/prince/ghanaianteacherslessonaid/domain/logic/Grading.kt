package com.prince.ghanaianteacherslessonaid.domain.logic

/** One band of a grading scale, e.g. 80..100 -> grade "1", "Highest". */
data class GradeBand(val min: Double, val grade: String, val label: String)

/**
 * Grading scale. The default is the common nine-point scale used in Ghanaian basic schools
 * (1 = highest ... 9 = lowest). Schools differ, so the teacher can edit it in the app.
 */
object GradeScale {
    val default: List<GradeBand> = listOf(
        GradeBand(80.0, "1", "Highest"),
        GradeBand(70.0, "2", "Higher"),
        GradeBand(60.0, "3", "High"),
        GradeBand(50.0, "4", "High average"),
        GradeBand(45.0, "5", "Average"),
        GradeBand(40.0, "6", "Low average"),
        GradeBand(35.0, "7", "Low"),
        GradeBand(30.0, "8", "Lower"),
        GradeBand(0.0, "9", "Lowest")
    )

    fun gradeFor(total: Double, scale: List<GradeBand> = default): GradeBand {
        val sorted = scale.sortedByDescending { it.min }
        return sorted.firstOrNull { total + 1e-9 >= it.min } ?: sorted.last()
    }

    /** "80:1:Highest;70:2:Higher;..." <-> list, for saving the teacher's own scale. */
    fun encode(scale: List<GradeBand>): String =
        scale.joinToString(";") { "${it.min}:${it.grade}:${it.label.replace(";", ",").replace(":", " ")}" }

    fun decode(text: String?): List<GradeBand> {
        if (text.isNullOrBlank()) return default
        return try {
            val bands = text.split(";").filter { it.isNotBlank() }.map {
                val p = it.split(":")
                GradeBand(p[0].toDouble(), p[1], p.getOrElse(2) { "" })
            }
            if (bands.isEmpty()) default else bands
        } catch (e: Exception) {
            default
        }
    }
}

/** A student's raw score on one assessment. */
data class ScoreInput(val assessmentId: Long, val studentId: Long, val value: Double)

/** The facts about an assessment that marking needs. */
data class AssessmentInfo(
    val id: Long,
    val subject: String,
    val term: Int,
    val maxScore: Double,
    val weight: Double
)

data class SubjectResult(
    val subject: String,
    val total: Double,       // out of the sum of weights entered so far, scaled to 100
    val band: GradeBand
)

object Marking {

    /**
     * Total for one student in one subject, scaled to 100.
     *
     * Each assessment contributes (score / max) * weight. If the teacher has only entered
     * assessments worth 60 of the 100 weight so far, the total is scaled to those 60 so a student
     * is not marked down for tests that have not happened yet. Missing scores count as 0 for
     * assessments that have happened (at least one student has a score) and are skipped for
     * assessments nobody has been marked on.
     */
    fun subjectTotal(
        assessments: List<AssessmentInfo>,
        scoresByAssessment: Map<Long, Map<Long, Double>>,
        studentId: Long
    ): Double? {
        var earned = 0.0
        var possible = 0.0
        for (a in assessments) {
            val marks = scoresByAssessment[a.id] ?: continue
            if (marks.isEmpty() || a.maxScore <= 0.0) continue
            possible += a.weight
            val mine = marks[studentId] ?: 0.0
            earned += (mine / a.maxScore) * a.weight
        }
        if (possible <= 0.0) return null
        return earned / possible * 100.0
    }

    /** Standard competition ranking: 95, 90, 90, 80 -> positions 1, 2, 2, 4. */
    fun positions(totals: Map<Long, Double>): Map<Long, Int> {
        val sorted = totals.entries.sortedByDescending { it.value }
        val out = HashMap<Long, Int>()
        var lastValue = Double.NaN
        var lastPos = 0
        sorted.forEachIndexed { i, e ->
            val pos = if (i > 0 && Math.abs(e.value - lastValue) < 1e-9) lastPos else i + 1
            out[e.key] = pos
            lastValue = e.value
            lastPos = pos
        }
        return out
    }

    fun ordinal(n: Int): String {
        val mod100 = n % 100
        val suffix = if (mod100 in 11..13) "th" else when (n % 10) {
            1 -> "st"; 2 -> "nd"; 3 -> "rd"; else -> "th"
        }
        return "$n$suffix"
    }

    /** A starting remark the teacher can edit. */
    fun suggestedRemark(average: Double): String = when {
        average >= 80 -> "Excellent performance. Keep it up."
        average >= 70 -> "Very good work. Aim even higher."
        average >= 60 -> "Good effort. Can do better with more practice."
        average >= 50 -> "Fair performance. More effort is needed."
        average >= 40 -> "Needs to put in more work and ask for help."
        else -> "Weak performance. Requires serious attention and extra support."
    }
}

/** Attendance totals for a student over a period. */
data class AttendanceSummary(val present: Int, val absent: Int, val late: Int, val excused: Int) {
    val marked: Int get() = present + absent + late + excused
    /** Late counts as attended; excused is not counted against the student. */
    val percent: Int get() {
        val denom = present + late + absent
        return if (denom == 0) 0 else Math.round((present + late) * 100.0 / denom).toInt()
    }
}
