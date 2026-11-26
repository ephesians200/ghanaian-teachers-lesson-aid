package com.prince.ghanaianteacherslessonaid.logic

import com.prince.ghanaianteacherslessonaid.domain.logic.NameOrder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NameOrderTest {
    private fun sorted(vararg names: String) = names.toList().sortedWith { a, b -> NameOrder.compare(a, b) }

    @Test fun weeksSortNumerically() {
        assertEquals(listOf("Week 1", "Week 2", "Week 10"), sorted("Week 10", "Week 2", "Week 1"))
    }

    @Test fun wordNumbersAndTerms() {
        assertEquals(
            listOf("Basic One", "Basic Two", "Basic Nine"),
            sorted("Basic Nine", "Basic One", "Basic Two")
        )
        assertEquals(
            listOf("First Term", "Second Term", "Third Term"),
            sorted("Third Term", "First Term", "Second Term")
        )
    }

    @Test fun collectionsInTeacherOrder() {
        assertEquals(
            listOf("Lesson Plan", "Scheme of Learning", "Curriculum", "BECE PAST QUESTIONS"),
            sorted("BECE PAST QUESTIONS", "Curriculum", "Scheme of Learning", "Lesson Plan")
        )
        assertEquals(
            listOf("Kindergarten", "Primary", "Junior High School"),
            sorted("Junior High School", "Primary", "Kindergarten")
        )
    }

    @Test fun mixedNumberAndWordIsATotalOrder() {
        // Comparing numbers with words as text could make 9 < 10 < "5x" < 9 (a cycle) and crash sorting.
        val names = listOf("9", "10", "5x", "a", "Week 9", "Week 10", "Week x", "Week 5x")
        val shuffled = (1..50).map { names.shuffled(java.util.Random(it.toLong())) }
        val first = shuffled.first().sortedWith { a, b -> NameOrder.compare(a, b) }
        shuffled.forEach { assertEquals(first, it.sortedWith { a, b -> NameOrder.compare(a, b) }) }
        assertTrue(NameOrder.compare("9", "10") < 0)
        assertTrue(NameOrder.compare("9", "a") < 0)   // numbers sort before words
        assertTrue(NameOrder.compare("10", "a") < 0)
    }
}
