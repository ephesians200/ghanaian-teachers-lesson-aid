package com.prince.ghanaianteacherslessonaid.ui.teacher

import com.prince.ghanaianteacherslessonaid.data.local.ReportInfoEntity
import com.prince.ghanaianteacherslessonaid.domain.logic.AttendanceSummary
import com.prince.ghanaianteacherslessonaid.domain.logic.GradeBand
import com.prince.ghanaianteacherslessonaid.domain.logic.Marking
import com.prince.ghanaianteacherslessonaid.domain.logic.StudentReport
import com.prince.ghanaianteacherslessonaid.util.AppSettings
import com.prince.ghanaianteacherslessonaid.util.PdfComposer
import java.util.Locale

/** Builds terminal report cards, one page per student. */
object ReportCardPdf {

    fun build(
        settings: AppSettings,
        className: String,
        year: String,
        term: Int,
        reports: List<StudentReport>,
        infos: Map<Long, ReportInfoEntity>,
        attendance: Map<Long, AttendanceSummary>,
        scale: List<GradeBand>
    ): ByteArray {
        val pdf = PdfComposer()
        reports.forEachIndexed { i, r ->
            if (i > 0) pdf.newPage()
            val info = infos[r.student.id]
            val school = settings.schoolName.ifBlank { "School report" }
            pdf.title(school.uppercase(Locale.getDefault()), 18f)
            pdf.title("TERMINAL REPORT  -  TERM $term, $year", 13f)
            pdf.space(6f)
            pdf.field("Name", r.student.name, 12f)
            pdf.field("Class", className, 12f)
            val pos = if (r.position != null) "${Marking.ordinal(r.position)} out of ${r.classSize}" else "-"
            pdf.field("Position in class", pos, 12f)
            attendance[r.student.id]?.takeIf { it.marked > 0 }?.let {
                pdf.field("Attendance", "${it.present + it.late} of ${it.present + it.late + it.absent} days (${it.percent}%)", 12f)
            }
            pdf.space(8f)

            val w = listOf(0.38f, 0.17f, 0.12f, 0.13f, 0.20f)
            pdf.row(listOf("Subject", "Total (100)", "Grade", "Position", "Remark"), w, bold = true, shade = true)
            if (r.lines.isEmpty()) {
                pdf.paragraph("No marks have been recorded for this term.", 11f)
            }
            r.lines.forEach { l ->
                pdf.row(
                    listOf(l.subject, format(l.total), l.band.grade, if (l.position > 0) Marking.ordinal(l.position) else "-", l.band.label),
                    w
                )
            }
            pdf.space(6f)
            if (r.average != null && r.averageBand != null) {
                pdf.row(listOf("Average", format(r.average), r.averageBand.grade, "", r.averageBand.label), w, bold = true, shade = true)
            }
            pdf.space(10f)
            pdf.field("Conduct", info?.conduct.orEmpty())
            pdf.field("Attitude to work", info?.attitude.orEmpty())
            pdf.field("Class teacher's remark", info?.remark.orEmpty())
            if (term == 3) pdf.field("Promoted to", info?.promotedTo.orEmpty())
            pdf.space(4f)
            pdf.signatures(
                "Class teacher" + settings.teacherName.takeIf { it.isNotBlank() }?.let { ": $it" }.orEmpty(),
                "Headteacher" + settings.headteacherName.takeIf { it.isNotBlank() }?.let { ": $it" }.orEmpty()
            )
            pdf.space(14f)
            val key = scale.sortedByDescending { it.min }.joinToString("   ") { "${it.min.toInt()}+ = ${it.grade}" }
            pdf.paragraph("Grading: $key", 9f)
        }
        if (reports.isEmpty()) pdf.paragraph("No students in this class.", 12f)
        return pdf.finish()
    }

    private fun format(v: Double) = String.format(Locale.US, "%.1f", v)
}
