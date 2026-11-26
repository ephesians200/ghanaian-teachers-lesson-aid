package com.prince.ghanaianteacherslessonaid.ui.teacher

import com.prince.ghanaianteacherslessonaid.data.local.LessonNoteEntity
import com.prince.ghanaianteacherslessonaid.data.local.TlmItemEntity
import com.prince.ghanaianteacherslessonaid.util.AppSettings
import com.prince.ghanaianteacherslessonaid.util.Dates
import com.prince.ghanaianteacherslessonaid.util.PdfComposer

/** Turns a lesson note into plain text (for WhatsApp) or a PDF (to print or send). */
object LessonNoteExport {

    private fun sections(n: LessonNoteEntity) = listOf(
        "Core competencies" to n.competencies,
        "Teaching / learning materials" to n.tlm,
        "Phase 1: Starter" to n.starter,
        "Phase 2: Main activities (new learning)" to n.mainActivities,
        "Phase 3: Plenary / reflection" to n.plenary,
        "Evaluation / exercise" to n.evaluation,
        "Reference" to n.reference
    )

    fun toText(n: LessonNoteEntity, tlm: List<TlmItemEntity> = emptyList()): String = buildString {
        appendLine("LESSON NOTE: ${n.title}")
        appendLine("Class: ${n.classLevel}   Subject: ${n.subject}   Week: ${n.week}")
        appendLine("Date: ${Dates.pretty(n.date)}   Duration: ${n.duration}")
        if (n.strand.isNotBlank()) appendLine("Strand: ${n.strand}")
        if (n.subStrand.isNotBlank()) appendLine("Sub-strand: ${n.subStrand}")
        if (n.contentStandard.isNotBlank()) appendLine("Content standard: ${n.contentStandard}")
        if (n.indicator.isNotBlank()) appendLine("Indicator: ${n.indicator}")
        sections(n).forEach { (label, text) ->
            if (text.isNotBlank()) { appendLine(); appendLine("$label:"); appendLine(text) }
        }
        if (tlm.isNotEmpty()) {
            appendLine(); appendLine("TLM checklist:")
            tlm.forEach { appendLine((if (it.done) "[x] " else "[ ] ") + it.text) }
        }
    }

    fun toPdf(n: LessonNoteEntity, settings: AppSettings, tlm: List<TlmItemEntity> = emptyList()): ByteArray {
        val pdf = PdfComposer()
        val school = settings.schoolName
        if (school.isNotBlank()) pdf.title(school.uppercase(), 15f)
        pdf.title("LESSON NOTE", 18f)
        pdf.space(4f)
        val w = listOf(0.5f, 0.5f)
        pdf.row(listOf("Class: ${n.classLevel}", "Subject: ${n.subject}"), w)
        pdf.row(listOf("Week: ${n.week}", "Date: ${Dates.pretty(n.date)}"), w)
        pdf.row(listOf("Duration: ${n.duration}", "Teacher: ${settings.teacherName}"), w)
        pdf.space(6f)
        pdf.field("Topic", n.title, 12f)
        pdf.field("Strand", n.strand)
        pdf.field("Sub-strand", n.subStrand)
        pdf.field("Content standard", n.contentStandard)
        pdf.field("Indicator", n.indicator)
        pdf.space(4f)
        sections(n).forEach { (label, text) ->
            if (text.isNotBlank()) {
                pdf.heading(label)
                pdf.paragraph(text)
            }
        }
        if (tlm.isNotEmpty()) {
            pdf.heading("TLM checklist")
            tlm.forEach { pdf.paragraph((if (it.done) "[x] " else "[  ] ") + it.text) }
        }
        return pdf.finish()
    }
}
