package com.prince.ghanaianteacherslessonaid.domain.logic

/**
 * Teacher-friendly search.
 *
 * Folder names say "Basic Four" and "First Term", but teachers type "basic 4", "term 1", "p4",
 * "jhs1", "maths". Both the library paths and the query are reduced to the same canonical
 * tokens so these all find each other:
 *   basic four / basic 4 / b4      first term / 1st term / term 1 / term one
 *   jhs 1 (also finds Basic Seven)  p4 / primary 4 (also finds Basic Four)  kg 2
 *   maths / mathematics            junior high school -> jhs
 * Pure Kotlin (no Android classes) so it can be unit-tested on the JVM.
 */
object SearchText {
    private val wordNumbers = mapOf(
        "one" to "1", "two" to "2", "three" to "3", "four" to "4", "five" to "5", "six" to "6",
        "seven" to "7", "eight" to "8", "nine" to "9", "ten" to "10", "eleven" to "11", "twelve" to "12",
        "first" to "1", "second" to "2", "third" to "3", "fourth" to "4", "fifth" to "5", "sixth" to "6"
    )

    private val synonyms = mapOf(
        "mathematics" to "math", "maths" to "math", "mathematic" to "math",
        "kindergarten" to "kg",
        "wk" to "week", "wks" to "week",
        "sci" to "science"
    )

    private val phrases = listOf(
        Regex("junior high school|junior high") to "jhs",
        Regex("senior high school|senior high") to "shs",
        Regex("religious and moral education") to "rme",
        Regex("our world our people") to "owop"
    )

    private val ordinal = Regex("\\b(\\d+)(st|nd|rd|th)\\b")
    private val boundary = Regex("(?<=\\p{L})(?=\\d)|(?<=\\d)(?=\\p{L})")
    private val splitter = Regex("[^\\p{L}\\p{N}]+")

    fun isNumber(token: String) = token.isNotEmpty() && token.all { it in '0'..'9' }

    /** Canonical tokens of any text (path, title or query). */
    fun tokens(text: String): List<String> {
        var s = text.lowercase().replace("&", " and ")
        s = ordinal.replace(s) { it.groupValues[1] }
        for ((rx, to) in phrases) s = rx.replace(s, to)
        return s.split(splitter)
            .filter { it.isNotEmpty() }
            .flatMap { it.split(boundary) }
            .filter { it.isNotEmpty() }
            .map { wordNumbers[it] ?: synonyms[it] ?: it }
    }
}

/** A document prepared once, so each keystroke only compares small lists of tokens. */
class SearchDoc(val tokens: List<String>, val titleStart: Int) {
    companion object {
        fun forPath(relativePath: String): SearchDoc {
            val folder = relativePath.substringBeforeLast('/', "")
            val title = relativePath.substringAfterLast('/').removeSuffix(".pdf").removeSuffix(".PDF")
            val f = SearchText.tokens(folder)
            val t = SearchText.tokens(title)
            return SearchDoc(f + t, f.size)
        }
    }
}

/** A parsed query. Every term must match; each term has alternative spellings. */
class SearchQuery private constructor(private val terms: List<List<List<String>>>) {

    val isEmpty: Boolean get() = terms.isEmpty()

    /** -1 when the document does not match, otherwise higher = better (title hits count more). */
    fun score(doc: SearchDoc): Int {
        if (terms.isEmpty()) return -1
        var total = 0
        for (term in terms) {
            var best = -1
            for (alt in term) {
                val s = matchAlternative(alt, doc)
                if (s > best) best = s
            }
            if (best < 0) return -1
            total += best
        }
        return total
    }

    private fun matchAlternative(alt: List<String>, doc: SearchDoc): Int {
        val h = doc.tokens
        var best = -1
        if (alt.size == 1) {
            for (i in h.indices) {
                val s = tokenScore(alt[0], h[i])
                if (s > 0) best = maxOf(best, s + if (i >= doc.titleStart) 3 else 1)
            }
            return best
        }
        // Phrase of 2 (word + number): adjacent in either order ("term 1" == "1 term").
        val a = alt[0]
        val b = alt[1]
        for (i in 0 until h.size - 1) {
            val forward = tokenScore(a, h[i]) > 0 && tokenScore(b, h[i + 1]) > 0
            val backward = SearchText.isNumber(b) && tokenScore(b, h[i]) > 0 && tokenScore(a, h[i + 1]) > 0
            if (forward || backward) {
                val s = 3 + if (i >= doc.titleStart) 3 else 1
                if (s > best) best = s
            }
        }
        return best
    }

    /** 0 = no match, 1 = partial, 2 = exact. Numbers must match exactly ("1" is not "10"). */
    private fun tokenScore(q: String, h: String): Int = when {
        q == h -> 2
        SearchText.isNumber(q) -> 0
        h.startsWith(q) -> 1
        q.length >= 4 && h.contains(q) -> 1
        else -> 0
    }

    companion object {
        private val UNIT_WORDS = setOf(
            "term", "week", "basic", "kg", "jhs", "shs", "primary", "class", "grade", "form"
        )

        fun parse(query: String): SearchQuery {
            val qt = SearchText.tokens(query)
            val terms = ArrayList<List<List<String>>>()
            var i = 0
            while (i < qt.size) {
                val t = qt[i]
                val next = qt.getOrNull(i + 1)
                val n = next?.takeIf { SearchText.isNumber(it) }?.toIntOrNull()
                when {
                    // jhs 1..3 are Basic 7..9
                    t == "jhs" && n != null && n in 1..3 -> {
                        terms.add(listOf(listOf("jhs", n.toString()), listOf("basic", (n + 6).toString())))
                        i += 2
                    }
                    // p4 / pri 4 / primary 4 are Basic 4
                    (t == "p" || t == "pri" || t == "primary") && n != null && n in 1..6 -> {
                        terms.add(listOf(listOf("primary", n.toString()), listOf("basic", n.toString())))
                        i += 2
                    }
                    // b4 / bs4 / class 4 / grade 4
                    (t == "b" || t == "bs" || t == "class" || t == "grade") && n != null -> {
                        terms.add(listOf(listOf("basic", n.toString())))
                        i += 2
                    }
                    // "basic 4", "term 1", "week 3": a unit word takes the number after it
                    t in UNIT_WORDS && n != null -> {
                        terms.add(listOf(listOf(t, next!!)))
                        i += 2
                    }
                    // "1st term" / "first term" / "3 week": the number belongs to the unit word AFTER it
                    SearchText.isNumber(t) && next != null && next in UNIT_WORDS -> {
                        terms.add(listOf(listOf(next, t)))
                        i += 2
                    }
                    // any other word followed by a number ("unit 3"), unless that number is
                    // really the start of "3 term"
                    !SearchText.isNumber(t) && n != null && qt.getOrNull(i + 2) !in UNIT_WORDS -> {
                        terms.add(listOf(listOf(t, next!!)))
                        i += 2
                    }
                    else -> {
                        terms.add(listOf(listOf(t)))
                        i += 1
                    }
                }
            }
            return SearchQuery(terms)
        }
    }
}
