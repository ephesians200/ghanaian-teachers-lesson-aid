package com.prince.ghanaianteacherslessonaid.logic

import com.prince.ghanaianteacherslessonaid.data.repository.CatalogIndex
import com.prince.ghanaianteacherslessonaid.domain.model.CatalogItem
import com.prince.ghanaianteacherslessonaid.domain.model.LibraryFilter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchEngineTest {

    private fun item(path: String) =
        CatalogItem(id = path, title = path.substringAfterLast('/').removeSuffix(".pdf"), relativePath = path)

    private val index = CatalogIndex(
        listOf(
            "Lesson Plan/Primary/Basic Four/First Term/Week 3/Science.pdf",
            "Lesson Plan/Primary/Basic Four/First Term/Week 10/Science.pdf",
            "Lesson Plan/Primary/Basic Four/Second Term/Week 3/Science.pdf",
            "Lesson Plan/Primary/Basic Three/First Term/Week 4/Science.pdf",
            "Lesson Plan/Primary/Basic Four/First Term/Week 3/English Language.pdf",
            "Lesson Plan/Primary/Basic Four/First Term/Week 3/Mathematics.pdf",
            "Lesson Plan/Junior High School/Basic Seven/First Term/Week 1/Integrated Science.pdf",
            "BECE PAST QUESTIONS/Mathematics/2019.pdf",
            "Curriculum/Kindergarten/KG One/Numeracy.pdf"
        ).map(::item)
    )

    private fun paths(q: String, filter: LibraryFilter = LibraryFilter()) = index.search(q, filter).map { it.relativePath }

    @Test fun digitsFindWordNumberFolders() {
        val r = paths("basic 4 science week 3")
        assertEquals(
            listOf(
                "Lesson Plan/Primary/Basic Four/First Term/Week 3/Science.pdf",
                "Lesson Plan/Primary/Basic Four/Second Term/Week 3/Science.pdf"
            ), r
        )
    }

    @Test fun weekThreeDoesNotMatchWeekTen() {
        assertTrue(paths("week 1").none { "Week 10" in it })
        assertTrue(paths("week 1").any { "Week 1/" in it })
    }

    @Test fun basicNumberMustBeAdjacentToBasic() {
        // "basic 3" must not match Basic Four / Week 3
        val r = paths("basic 3")
        assertEquals(listOf("Lesson Plan/Primary/Basic Three/First Term/Week 4/Science.pdf"), r)
    }

    @Test fun termSpellingsAllWork() {
        val a = paths("basic 4 science term 1 week 3")
        for (q in listOf("basic four science first term week three", "b4 science 1st term wk 3", "p4 science term one week 3")) {
            assertEquals(q, a, paths(q))
        }
        assertEquals(1, a.size)
    }

    @Test fun jhsAliasFindsBasicSeven() {
        assertEquals(listOf("Lesson Plan/Junior High School/Basic Seven/First Term/Week 1/Integrated Science.pdf"), paths("jhs 1 science"))
        assertEquals(paths("jhs1 science"), paths("jhs 1 science"))
    }

    @Test fun mathsSynonym() {
        val r = paths("maths")
        assertTrue(r.any { it.endsWith("Mathematics.pdf") && it.startsWith("Lesson Plan") })
        assertTrue(r.any { it.startsWith("BECE") })
    }

    @Test fun kgAlias() {
        assertEquals(listOf("Curriculum/Kindergarten/KG One/Numeracy.pdf"), paths("kg 1"))
    }

    @Test fun titleMatchesRankAboveFolderMatches() {
        val r = paths("mathematics")
        assertTrue(r.first().endsWith("Mathematics.pdf") || r.first().endsWith("2019.pdf"))
        // BECE folder match is a folder hit (score lower than a title hit)
        assertTrue(r.indexOfFirst { it.endsWith("Primary/Basic Four/First Term/Week 3/Mathematics.pdf") } < r.indexOfFirst { it.startsWith("BECE") })
    }

    @Test fun emptyQueryReturnsNothingWithoutFilter() {
        assertTrue(paths("   ").isEmpty())
    }

    @Test fun filtersWorkWithoutQuery() {
        val r = paths("", LibraryFilter(classLevel = "Basic 4", term = "Term 2"))
        assertEquals(listOf("Lesson Plan/Primary/Basic Four/Second Term/Week 3/Science.pdf"), r)
    }

    @Test fun limitIsAppliedAfterRanking() {
        val many = (1..500).map { item("Folder/Doc $it.pdf") } + item("Folder/Zebra Science.pdf")
        val idx = CatalogIndex(many)
        val r = idx.search("zebra", limit = 5)
        assertEquals("Folder/Zebra Science.pdf", r.first().relativePath)
    }

    @Test fun facetsAreSortedNaturally() {
        assertEquals(listOf("Basic 3", "Basic 4", "Basic 7"), index.classLevels.filter { it.startsWith("Basic") })
        assertEquals(listOf("Term 1", "Term 2"), index.terms)
    }
}
