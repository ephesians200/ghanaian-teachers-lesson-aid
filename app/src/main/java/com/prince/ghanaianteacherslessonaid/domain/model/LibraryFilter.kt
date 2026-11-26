package com.prince.ghanaianteacherslessonaid.domain.model

/** What the library search screen can narrow by. A null field means "any". */
data class LibraryFilter(
    val collection: String? = null,
    val classLevel: String? = null,
    val term: String? = null,
    val week: String? = null,
    val subject: String? = null,
    val query: String = ""
) {
    val isActive: Boolean
        get() = collection != null || classLevel != null || term != null || week != null || subject != null

    fun matches(meta: ItemMeta): Boolean =
        (collection == null || collection == meta.collection) &&
            (classLevel == null || classLevel == meta.classLevel) &&
            (term == null || term == meta.term) &&
            (week == null || week == meta.week) &&
            (subject == null || subject == meta.subject)
}

/** Facts worked out from a PDF's folder names. */
data class ItemMeta(
    val collection: String,
    val classLevel: String?,
    val term: String?,
    val week: String?,
    val subject: String
)
