package app.nightnest

import app.nightnest.data.Demo
import app.nightnest.domain.Card
import app.nightnest.domain.Egg
import app.nightnest.domain.Evening
import app.nightnest.domain.Find
import app.nightnest.domain.Got
import app.nightnest.domain.Journeys
import app.nightnest.domain.World
import app.nightnest.ui.isles.dreamsText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class JourneysTest {
    private val today = LocalDate.of(2027, 3, 1).toEpochDay()

    @Test fun newPostcardsKeepWhatTheJourneyBrought() {
        val w = Demo.world(today)
        val fresh = w.cards.filter { it.finds.isNotEmpty() }
        assertTrue("cards with finds", fresh.isNotEmpty())
        assertTrue(fresh.all { c -> c.finds.first() == Find("card", c.place) && Journeys.finds(w, c).isNotEmpty() })
    }

    @Test fun olderPostcardsAreMatchedByDayTravellerAndPlace() {
        val w = World(
            cards = listOf(Card("hills", today, 7)),
            decorGot = mapOf(3 to Got(today, 7, "hills"), 4 to Got(today, 8, "hills")),
            decor = listOf(3, 4),
            eggs = listOf(Egg(1, "wander", today, from = "hills", by = 7), Egg(2, "lune", today, from = "sea", by = 7)),
        )
        assertEquals(listOf(Find("decor", "3"), Find("egg", "wander")), Journeys.finds(w, w.cards[0]))
    }

    @Test fun nightDreamsAddUpAndOldSavesKeepTheirOne() {
        assertEquals(listOf("a", "b"), Evening(today, dream = "a", dreams = listOf("b")).jotted)
        assertEquals(listOf("b"), Evening(today, dream = " ", dreams = listOf("b")).jotted)
    }

    @Test fun dreamsFileGoesOldestFirstWithParagraphs() {
        val w = Demo.world(today)
        val ds = w.nights.filter { it.dream.isNotBlank() }.take(3) + w.nights.first().copy(day = today - 900, dream = "first\n\nsecond")
        val text = dreamsText(ds)
        assertTrue(text.indexOf("first\n\nsecond") in 0 until text.indexOf(ds.first().dream.trim()))
    }
}
