package com.prince.ghanaianteacherslessonaid.domain.logic

import com.prince.ghanaianteacherslessonaid.domain.model.ItemMeta

/** Works out collection / class / term / week / subject from a path like
 *  "Lesson Plan/Primary/Basic One/First Term/Week 1/English Language.pdf". */
object MetaParser {
    fun parse(relativePath: String): ItemMeta {
        val parts = relativePath.split('/').filter { it.isNotBlank() }
        val title = parts.last().removeSuffix(".pdf").removeSuffix(".PDF")
        val dirs = parts.dropLast(1)
        val collection = dirs.firstOrNull() ?: "Library"

        var classLevel: String? = null
        var term: String? = null
        var week: String? = null
        for (dir in dirs.drop(1)) {
            val t = SearchText.tokens(dir)
            val num = t.firstOrNull { SearchText.isNumber(it) }
            when {
                "basic" in t && num != null -> classLevel = "Basic $num"
                "jhs" in t && num != null -> classLevel = "JHS $num"
                "kg" in t -> classLevel = if (num != null) "KG $num" else "KG"
                "term" in t && num != null -> term = "Term $num"
                "week" in t && num != null -> week = "Week $num"
            }
        }
        return ItemMeta(collection, classLevel, term, week, title)
    }
}
