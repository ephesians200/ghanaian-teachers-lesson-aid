package com.prince.ghanaianteacherslessonaid.domain.logic

/**
 * Sorts folder names the way a teacher expects:
 *  Lesson Plan, Scheme of Learning, Curriculum, BECE;  Kindergarten, Primary, JHS;
 *  Basic One .. Basic Nine;  First Term, Second Term, Third Term;  Week 2 before Week 10.
 *
 * Numbers always sort before words at the same position, which keeps the comparison a proper
 * total order (the previous version compared numbers with words as text, which could make
 * Kotlin's sort throw "Comparison method violates its general contract").
 */
object NameOrder {
    private val wordNumbers = mapOf(
        "one" to 1, "two" to 2, "three" to 3, "four" to 4, "five" to 5, "six" to 6,
        "seven" to 7, "eight" to 8, "nine" to 9, "ten" to 10, "first" to 1, "second" to 2, "third" to 3
    )

    private fun rank(name: String): Int {
        val n = name.lowercase()
        return when {
            "lesson plan" in n -> 0
            "scheme" in n -> 1
            "curriculum" in n -> 2
            "bece" in n -> 3
            "kindergarten" in n || n.startsWith("kg") -> 10
            "primary" in n -> 11
            "junior" in n || "jhs" in n -> 12
            else -> 100
        }
    }

    private fun tokens(name: String): List<Any> =
        name.lowercase().split(Regex("[\\s_\\-]+")).filter { it.isNotEmpty() }.flatMap { word ->
            Regex("\\d+|\\D+").findAll(word).map { m ->
                m.value.toIntOrNull() ?: wordNumbers[m.value] ?: m.value
            }.toList()
        }

    fun compare(a: String, b: String): Int {
        val ra = rank(a)
        val rb = rank(b)
        if (ra != rb) return ra.compareTo(rb)
        val ta = tokens(a)
        val tb = tokens(b)
        for (i in 0 until minOf(ta.size, tb.size)) {
            val x = ta[i]
            val y = tb[i]
            val c = when {
                x is Int && y is Int -> x.compareTo(y)
                x is Int -> -1
                y is Int -> 1
                else -> (x as String).compareTo(y as String)
            }
            if (c != 0) return c
        }
        return ta.size.compareTo(tb.size)
    }
}
