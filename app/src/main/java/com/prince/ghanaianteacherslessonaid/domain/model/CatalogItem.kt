package com.prince.ghanaianteacherslessonaid.domain.model

/**
 * One PDF in assets/pdfs.
 * [id] / [relativePath] is the path below "pdfs/", e.g.
 * "Lesson Plan/Primary/Basic One/First Term/Week 1/English Language.pdf"
 */
data class CatalogItem(
    val id: String,
    val title: String,
    val relativePath: String,
    val sizeBytes: Long = 0L
) {
    /** Folder the PDF lives in, e.g. "Lesson Plan/Primary/Basic One/First Term/Week 1" */
    val folderPath: String get() = relativePath.substringBeforeLast('/', "")

    /** "Lesson Plan › Primary › Basic One › First Term › Week 1" */
    val breadcrumb: String get() = folderPath.split('/').filter { it.isNotBlank() }.joinToString("  ›  ")
}
