package com.prince.ghanaianteacherslessonaid.logic

import com.prince.ghanaianteacherslessonaid.domain.logic.AssessmentInfo
import com.prince.ghanaianteacherslessonaid.domain.logic.AttendanceSummary
import com.prince.ghanaianteacherslessonaid.domain.logic.GradeScale
import com.prince.ghanaianteacherslessonaid.domain.logic.Marking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class GradingTest {
    @Test fun defaultScaleBoundaries() {
        assertEquals("1", GradeScale.gradeFor(100.0).grade)
        assertEquals("1", GradeScale.gradeFor(80.0).grade)
        assertEquals("2", GradeScale.gradeFor(79.9).grade)
        assertEquals("4", GradeScale.gradeFor(50.0).grade)
        assertEquals("9", GradeScale.gradeFor(29.9).grade)
        assertEquals("9", GradeScale.gradeFor(0.0).grade)
    }

    @Test fun scaleSurvivesSaveAndLoad() {
        val back = GradeScale.decode(GradeScale.encode(GradeScale.default))
        assertEquals(GradeScale.default, back)
        assertEquals(GradeScale.default, GradeScale.decode("garbage"))
        assertEquals(GradeScale.default, GradeScale.decode(null))
    }

    private val test1 = AssessmentInfo(1, "Math", 1, maxScore = 20.0, weight = 20.0)
    private val exam = AssessmentInfo(2, "Math", 1, maxScore = 100.0, weight = 60.0)
    private val notYet = AssessmentInfo(3, "Math", 1, maxScore = 50.0, weight = 20.0)

    @Test fun totalIsWeighted() {
        val scores = mapOf(1L to mapOf(10L to 15.0), 2L to mapOf(10L to 80.0))
        // 15/20*20 + 80/100*60 = 15 + 48 = 63 of 80 possible -> 78.75 out of 100
        assertEquals(78.75, Marking.subjectTotal(listOf(test1, exam), scores, 10L)!!, 1e-9)
    }

    @Test fun assessmentWithNoMarksIsIgnored() {
        val scores = mapOf(1L to mapOf(10L to 20.0), 3L to emptyMap<Long, Double>())
        assertEquals(100.0, Marking.subjectTotal(listOf(test1, notYet), scores, 10L)!!, 1e-9)
    }

    @Test fun missingScoreCountsAsZeroOnceAssessmentHappened() {
        val scores = mapOf(1L to mapOf(10L to 20.0))
        assertEquals(0.0, Marking.subjectTotal(listOf(test1), scores, 11L)!!, 1e-9)
    }

    @Test fun nothingEnteredGivesNull() {
        assertNull(Marking.subjectTotal(listOf(test1), emptyMap(), 10L))
        assertNotNull(Marking.subjectTotal(listOf(test1), mapOf(1L to mapOf(1L to 5.0)), 1L))
    }

    @Test fun positionsHandleTies() {
        val pos = Marking.positions(mapOf(1L to 95.0, 2L to 90.0, 3L to 90.0, 4L to 80.0))
        assertEquals(1, pos[1L]); assertEquals(2, pos[2L]); assertEquals(2, pos[3L]); assertEquals(4, pos[4L])
    }

    @Test fun ordinals() {
        assertEquals("1st", Marking.ordinal(1)); assertEquals("2nd", Marking.ordinal(2))
        assertEquals("3rd", Marking.ordinal(3)); assertEquals("4th", Marking.ordinal(4))
        assertEquals("11th", Marking.ordinal(11)); assertEquals("12th", Marking.ordinal(12))
        assertEquals("21st", Marking.ordinal(21)); assertEquals("112th", Marking.ordinal(112))
    }

    @Test fun attendancePercent() {
        assertEquals(82, AttendanceSummary(present = 8, absent = 2, late = 1, excused = 4).percent) // 9 of 11 attended; excused not counted
        assertEquals(0, AttendanceSummary(0, 0, 0, 3).percent)
    }
}

class ReportCalculatorTest {
    private val ama = com.prince.ghanaianteacherslessonaid.domain.logic.StudentRef(1, "Ama")
    private val kofi = com.prince.ghanaianteacherslessonaid.domain.logic.StudentRef(2, "Kofi")
    private val kwame = com.prince.ghanaianteacherslessonaid.domain.logic.StudentRef(3, "Kwame")

    @Test fun reportsRankStudentsAndGrade() {
        val maths = AssessmentInfo(1, "Maths", 1, 100.0, 100.0)
        val eng = AssessmentInfo(2, "English", 1, 100.0, 100.0)
        val scores = listOf(
            com.prince.ghanaianteacherslessonaid.domain.logic.ScoreInput(1, 1, 90.0),
            com.prince.ghanaianteacherslessonaid.domain.logic.ScoreInput(1, 2, 60.0),
            com.prince.ghanaianteacherslessonaid.domain.logic.ScoreInput(2, 1, 70.0),
            com.prince.ghanaianteacherslessonaid.domain.logic.ScoreInput(2, 2, 60.0)
        )
        val r = com.prince.ghanaianteacherslessonaid.domain.logic.ReportCalculator
            .compute(listOf(ama, kofi, kwame), listOf(maths, eng), scores)
        val a = r.first { it.student.id == 1L }
        val k = r.first { it.student.id == 2L }
        val w = r.first { it.student.id == 3L }
        assertEquals(80.0, a.average!!, 1e-9)
        assertEquals("1", a.averageBand!!.grade)
        assertEquals(1, a.position)
        assertEquals(60.0, k.average!!, 1e-9)
        assertEquals(2, k.position)
        // Kwame has no scores on assessments that have happened: counted as 0, ranked last
        assertEquals(0.0, w.average!!, 1e-9)
        assertEquals(3, w.position)
        assertEquals(3, a.classSize)
        assertEquals(listOf("English", "Maths"), a.lines.map { it.subject })
        assertEquals(1, a.lines.first { it.subject == "Maths" }.position)
    }
}
