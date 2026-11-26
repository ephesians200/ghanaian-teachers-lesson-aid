package com.prince.ghanaianteacherslessonaid.domain.logic

data class StudentRef(val id: Long, val name: String)

data class SubjectLine(
    val subject: String,
    val total: Double,
    val band: GradeBand,
    val position: Int
)

data class StudentReport(
    val student: StudentRef,
    val lines: List<SubjectLine>,
    val average: Double?,
    val averageBand: GradeBand?,
    val position: Int?,        // overall position in class
    val classSize: Int
)

/** Turns raw marks into subject totals, grades and class positions for one term. */
object ReportCalculator {

    fun compute(
        students: List<StudentRef>,
        assessments: List<AssessmentInfo>,          // already limited to one class and one term
        scores: List<ScoreInput>,
        scale: List<GradeBand> = GradeScale.default
    ): List<StudentReport> {
        val byAssessment: Map<Long, Map<Long, Double>> =
            scores.groupBy { it.assessmentId }.mapValues { (_, list) -> list.associate { it.studentId to it.value } }
        val subjects = assessments.map { it.subject }.distinct().sorted()

        // total per (subject, student)
        val totals = HashMap<String, MutableMap<Long, Double>>()
        for (subject in subjects) {
            val subjectAssessments = assessments.filter { it.subject == subject }
            for (s in students) {
                val t = Marking.subjectTotal(subjectAssessments, byAssessment, s.id) ?: continue
                totals.getOrPut(subject) { HashMap() }[s.id] = t
            }
        }
        val subjectPositions = totals.mapValues { (_, m) -> Marking.positions(m) }

        val averages = HashMap<Long, Double>()
        for (s in students) {
            val mine = subjects.mapNotNull { totals[it]?.get(s.id) }
            if (mine.isNotEmpty()) averages[s.id] = mine.average()
        }
        val overallPositions = Marking.positions(averages)

        return students.map { s ->
            val lines = subjects.mapNotNull { subject ->
                val t = totals[subject]?.get(s.id) ?: return@mapNotNull null
                SubjectLine(subject, t, GradeScale.gradeFor(t, scale), subjectPositions[subject]?.get(s.id) ?: 0)
            }
            val avg = averages[s.id]
            StudentReport(
                student = s,
                lines = lines,
                average = avg,
                averageBand = avg?.let { GradeScale.gradeFor(it, scale) },
                position = overallPositions[s.id],
                classSize = averages.size
            )
        }
    }
}
