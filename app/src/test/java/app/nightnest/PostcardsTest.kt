package app.nightnest

import app.nightnest.domain.Bestiary
import app.nightnest.domain.Card
import app.nightnest.domain.Creature
import app.nightnest.domain.Egg
import app.nightnest.domain.Engine
import app.nightnest.domain.Gift
import app.nightnest.domain.Lang
import app.nightnest.domain.Places
import app.nightnest.domain.Postcards
import app.nightnest.domain.Trait
import app.nightnest.domain.World
import app.nightnest.domain.giftText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PostcardsTest {
    private val sp = Bestiary.all.first().key

    /** #27: cards from one place take turns, and an older one never changes when a new one comes. */
    @Test fun viewsTakeTurnsAndStay() {
        val cards = listOf(Card("marsh", 1, 1), Card("river", 1, 2), Card("marsh", 2, 1), Card("marsh", 3, 1), Card("marsh", 4, 1))
        val w = World(cards = cards)
        assertEquals(listOf(0, 0, 1, 2, 0), cards.map { Postcards.view(w, it) })
        assertEquals(listOf("postcard_0", "postcard_1", "postcard_0_1", "postcard_0_2", "postcard_0"), cards.map { Postcards.picture(w, it) })
        val more = w.copy(cards = cards + Card("marsh", 5, 2))
        assertEquals(cards.map { Postcards.picture(w, it) }, cards.map { Postcards.picture(more, it) })
        assertEquals(5L, Postcards.latest(more, "marsh")!!.day)
    }

    /** Every place, view, nature and day has a letter in both languages, without em dashes. */
    @Test fun everyCardHasALetter() {
        val was = Lang.ru
        try {
            for (ru in listOf(true, false)) {
                Lang.ru = ru
                for (p in Places.all) for (t in Trait.entries) for (d in 0L..11L) {
                    val w = World(creatures = listOf(Creature(1, sp, "Lu", born = 0, trait = t.key)), cards = List(3) { Card(p.key, d * 3 + it, 1) })
                    val texts = w.cards.map { Postcards.letter(w, it) }
                    assertEquals("three letters differ", 3, texts.toSet().size)
                    for (x in texts) {
                        assertTrue(x.length in 40..230); assertFalse('—' in x)
                        assertEquals("language of «$x»", ru, x.any { it in 'а'..'я' })
                    }
                }
            }
            // a sender long gone still leaves a letter
            Lang.ru = true
            val w = World(cards = listOf(Card("marsh", 1, 99)))
            assertTrue(Postcards.letter(w, w.cards[0]).isNotBlank())
        } finally { Lang.ru = was }
    }

    @Test fun everyViewIsDrawn() {
        val dir = java.io.File("src/main/res/drawable-nodpi")
        for (p in Places.all) for (v in 0 until Postcards.VIEWS) assertTrue("${p.key} $v", java.io.File(dir, Postcards.picture(p, v) + ".webp").exists())
    }

    /** #23, #24, #28: whom a gift raises, whose egg waits, whose children they are. */
    @Test fun kinAndGifts() {
        val grow = Bestiary.all.first { it.gift == Gift.GROW }
        val same = Bestiary.all.first { it.family == grow.family && it.key != grow.key }
        val other = Bestiary.all.first { it.family != grow.family }
        val a = Creature(1, grow.key, "A", born = 0); val b = Creature(2, same.key, "B", born = 0); val c = Creature(3, other.key, "C", born = 0, parents = listOf(1, 2))
        val w = World(creatures = listOf(a, b, c), eggs = listOf(Egg(9, "kin", 5, parents = listOf(1, 2)), Egg(10, "lune", 5)))
        assertEquals(listOf("B"), Engine.raisedBy(w, a).map { it.name })
        assertTrue(grow.family.title in grow.giftText())
        assertEquals(listOf(9L), Engine.kinEggs(w, 2).map { it.id })
        assertTrue(Engine.kinEggs(w, 3).isEmpty())
        assertEquals(listOf("C"), Engine.children(w, 1).map { it.name })
    }

    /** The book's filter: its parts add up, the stars show only when asked for. */
    @Test fun thePickAddsUp() {
        val a = Bestiary.all.first(); val b = Bestiary.all.first { it.family != a.family }
        fun c(id: Long, sp: String, growth: Int, home: Boolean = true, star: Long = 0, trip: app.nightnest.domain.Trip? = null) =
            Creature(id, sp, "n${9 - id}", born = 500 - id, growth = growth, home = home, star = star, trip = trip)
        val w = World(creatures = listOf(c(1, a.key, 30), c(2, a.key, 2), c(3, b.key, 30, home = false), c(4, b.key, 10, home = false),
            c(5, a.key, 30, star = 400), c(6, b.key, 30, trip = app.nightnest.domain.Trip("marsh", 1, 900))))
        fun ids(p: app.nightnest.domain.Pick) = p.of(w, 600).map { it.id }
        val p = app.nightnest.domain.Pick()
        assertEquals(listOf(6L, 4L, 3L, 2L, 1L), ids(p))
        assertEquals(listOf(2L, 1L), ids(p.copy(where = "nest")))
        assertEquals(listOf(1L), ids(p.copy(where = "nest", age = "grown")))
        assertEquals(listOf(4L, 3L), ids(p.copy(where = "valley")))
        assertEquals(listOf(6L, 3L), ids(p.copy(age = "grown", family = b.family.key)))
        assertEquals(listOf(5L), ids(p.copy(where = "sky"))); assertEquals(listOf(6L), ids(p.copy(where = "away")))
        assertEquals(listOf(6L, 4L, 3L, 2L, 1L), ids(p.copy(sort = "name"))); assertEquals(listOf(1L, 2L, 3L, 4L, 6L), ids(p.copy(sort = "old")))
        assertEquals("the nearest to grown first", 4L, ids(p.copy(sort = "grow")).first())
    }
}
