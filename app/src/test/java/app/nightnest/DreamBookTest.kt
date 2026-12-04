package app.nightnest

import app.nightnest.domain.DreamBook
import app.nightnest.domain.DreamTag
import app.nightnest.domain.Own
import app.nightnest.domain.Tags
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class DreamBookTest {
    private val book = DreamBook.parse(File("src/main/assets/dreambook.tsv").readText())

    /** Every line of the book has its name, words and all four readings (#7). */
    @Test fun everyLineIsWhole() {
        assertTrue(book.entries.size >= 110)
        assertEquals(book.entries.size, book.entries.map { it.id }.toSet().size)
        for (e in book.entries) {
            assertTrue(e.id, e.stems.isNotEmpty() && e.nameRu.isNotBlank() && e.nameEn.isNotBlank())
            for ((ru, en) in e.readings) assertTrue(e.id, ru.isNotBlank() && en.isNotBlank() && '—' !in ru)
        }
    }

    @Test fun findsWhatIsInTheDream() {
        val ids = book.find("Снилось, что у меня выпал зуб, а потом я плыла по морю").map { it.id }
        assertTrue(ids.toString(), "teeth" in ids && "sea" in ids)
        // a word that only starts like one of the book's doesn't count
        assertFalse(book.find("Который час? Лестница в деревне").any { it.id in setOf("cat", "forest", "tree") })
        assertTrue(book.search("зуб").any { it.id == "teeth" })
    }

    /** Tags of your own inside a broad one grow its island; a broad one taken off takes them along (#5). */
    @Test fun ownTagsSitInsideTheBroadOnes() {
        val pool = Tags.sub(DreamTag.SEA, "  Бассейн  ")
        assertEquals("SEA/Бассейн", pool)
        var t = Tags.toggle(emptyList(), pool)
        assertEquals(listOf("SEA", pool), t)
        assertEquals(DreamTag.SEA, Tags.island(listOf(Own.key("Работа")) + t))
        t = Tags.toggle(t + Own.key("Работа"), "SEA")
        assertEquals(listOf(Own.key("Работа")), t)
        assertEquals(null, Tags.island(t))
        assertEquals("Бассейн", Tags.title(pool))
    }
}
