package app.nightnest

import app.nightnest.data.Demo
import app.nightnest.domain.Bestiary
import app.nightnest.domain.Constellations
import app.nightnest.domain.Creature
import app.nightnest.domain.Engine
import app.nightnest.domain.Family
import app.nightnest.domain.Morning
import app.nightnest.domain.Settings
import app.nightnest.domain.World
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import kotlin.random.Random

class EngineTest {
    private val today = LocalDate.of(2027, 3, 1).toEpochDay()

    private fun night(w: World, day: Long, bedMin: Int, length: Int, q: Int = 4, dream: String = "", ritual: List<String> = emptyList(), lucid: Boolean = false) =
        Engine.morning(w, Morning(Engine.at(day - 1, 0) + bedMin * 60_000L, Engine.at(day - 1, 0) + (bedMin + length) * 60_000L, q, q, dream, ritual = ritual, lucid = lucid), day).first

    @Test fun healthNightJoinsWakingsAndAppsAndSkipsNaps() {
        fun t(day: Long, h: Int, m: Int = 0) = Engine.at(day, h * 60 + m)
        val sessions = listOf(
            t(today - 1, 13) to t(today - 1, 14),          // yesterday's nap: outside the night
            t(today - 1, 23, 30) to t(today, 3),            // the watch
            t(today - 1, 23, 40) to t(today, 2, 50),        // a sleep app, the same night
            t(today, 3, 40) to t(today, 7, 15),             // back asleep after a waking
            t(today, 13, 30) to t(today, 15),               // a nap today, clipped and too short
        )
        assertEquals(t(today - 1, 23, 30) to t(today, 7, 15), Engine.healthNight(sessions, today))
        assertEquals(null, Engine.healthNight(listOf(t(today, 1) to t(today, 1, 40)), today))
        assertEquals(null, Engine.healthNight(emptyList(), today))
    }

    @Test fun steadyNightHatchesALune() {
        var w = World(settings = Settings(bedMin = 23 * 60, target = 480, onboarded = true))
        w = night(w, today, 23 * 60 + 10, 400)
        assertEquals(1, w.creatures.size)
        assertEquals(Family.LUNE, w.creatures[0].sp.family)
    }

    @Test fun hardNightBringsAKnit() {
        var w = World(settings = Settings(bedMin = 23 * 60, target = 480, onboarded = true))
        w = night(w, today, 26 * 60, 250, q = 1)
        assertEquals(Family.KNIT, w.creatures.single().sp.family)
    }

    /** #29: a resident hatches an egg in three written nights, or in two of enough sleep, along with the night's own. */
    @Test fun aSitterHatchesAnEgg() {
        val day = 20000L
        fun nest(eggs: Int = 1) = World(nextId = 100, settings = Settings(remind = false),
            creatures = listOf(Creature(1, "featherbed", "Ежевика", born = day - 90, growth = 30), Creature(2, "sicklet", "Носик", born = day - 90, growth = 30), Creature(3, "tocklet", "Кроха", born = day)),
            eggs = (1..eggs).map { app.nightnest.domain.Egg(10L + it, "wander", day - it) })
        fun World.after(d: Long, length: Int) = Engine.at(d - 1, 23 * 60).let { Engine.morning(this, Morning(it, it + length * 60_000L, 4, 4), d) }

        // short nights: three; long ones: two; the night's own egg hatches every morning
        var w = Engine.sit(nest(), 11, 1)
        assertEquals(2..3, Engine.nightsLeft(w.eggs.single()))
        w = w.after(day, 7 * 60).first; w = w.after(day + 1, 7 * 60).also { assertTrue(it.second.brood.isEmpty()) }.first
        assertEquals(1..1, Engine.nightsLeft(w.eggs.single()))
        val (w3, r3) = w.after(day + 2, 7 * 60)
        assertEquals(1L, r3.brood.single().second); assertEquals(app.nightnest.domain.Family.WANDER, r3.brood.single().first.sp.family)
        assertTrue(w3.eggs.isEmpty()); assertTrue(r3.hatched.id != r3.brood.single().first.id)
        assertEquals(w3.creatures.size, w3.creatures.map { it.id }.toSet().size)
        var g = Engine.sit(nest(), 11, 1).after(day, 9 * 60).first
        // the same morning written twice warms once
        g = g.after(day, 9 * 60).first; assertEquals(3, g.eggs.single().warmth)
        assertEquals(1, g.after(day + 1, 9 * 60).second.brood.size)

        // only a grown one who is home and free; an egg laid for tonight stays the night's
        assertEquals(0, Engine.sitters(Engine.sit(nest(), 11, 3)))
        val laid = nest().copy(evening = app.nightnest.domain.Evening(day, egg = 11))
        assertEquals(0, Engine.sitters(Engine.sit(laid, 11, 1)))
        val sat = Engine.sit(nest(5), 11, 1)
        assertFalse(Engine.canTravel(sat, sat.creature(1)!!)); assertTrue(Engine.canTravel(sat, sat.creature(2)!!))
        assertEquals("one seat", 1, Engine.sitters(Engine.sit(sat, 12, 2)))
        assertEquals("two seats", 2, Engine.sitters(Engine.sit(Engine.sit(nest(6), 11, 1), 12, 2)))
        assertEquals("one egg each", 1, Engine.sitters(Engine.sit(Engine.sit(nest(6), 11, 1), 12, 1)))
        // the warmth stays when the sitter leaves, for the sky too
        val warm = sat.after(day, 7 * 60).first
        assertEquals(2, Engine.unsit(warm, 11).eggs.first { it.id == 11L }.warmth)
        assertEquals(0, Engine.sitters(Engine.toSky(warm, 1, day)))
    }

    @Test fun twoYearsOfDemo() {
        val w = Demo.world(today)
        assertEquals(w.creatures.size, w.creatures.map { it.id }.toSet().size)
        assertTrue("nest holds at most ${Engine.NEST}", Engine.residents(w).size <= Engine.NEST)
        assertTrue("creatures ${w.creatures.size}", w.creatures.size > 300)
        assertTrue("great ones ${w.greatHatched}", w.creatures.count { it.sp.family == Family.GREAT } in 1..2)
        assertTrue("lineage", w.creatures.any { it.gen >= 2 })
        assertTrue("constellations ${w.stars.size}", w.stars.size in 15 until Constellations.all.size)
        for (f in listOf(Family.LUNE, Family.DOWN, Family.GLIM, Family.MIST, Family.NIGHT, Family.KNIT))
            assertTrue("family $f", w.creatures.any { it.sp.family == f })
        assertTrue("trips", w.cards.isNotEmpty())
        // the save file goes there and back
        val json = Json { ignoreUnknownKeys = true; encodeDefaults = false }
        assertEquals(w, json.decodeFromString(World.serializer(), json.encodeToString(World.serializer(), w)))
    }

    @Test fun tenYearsStayInteresting() {
        val rnd = Random(5)
        var w = World(settings = Settings(bedMin = 23 * 60, target = 480, onboarded = true))
        val start = today - 3650
        for (day in start until today) {
            if (rnd.nextFloat() < 0.1f) { w = Engine.tick(w, day); continue }
            val q = 2 + rnd.nextInt(4)
            val dream = if (rnd.nextFloat() < 0.25f) "a dream about the sea" else ""
            // now and then a lucid dream: the clearlings come only for those
            w = night(w, day, 23 * 60 + rnd.nextInt(-50, 110), 360 + rnd.nextInt(180), q,
                dream, if (rnd.nextBoolean()) listOf("TEA", "READ") else emptyList(), lucid = dream.isNotEmpty() && rnd.nextFloat() < 0.1f)
        }
        val greats = w.creatures.filter { it.sp.family == Family.GREAT }
        assertTrue("one great egg a year: ${greats.size}", greats.size in 8..10)
        val missing = Bestiary.all.filter { it.family != Family.WANDER && it.family != Family.GREAT && it.family != Family.NAP && it.rarity != app.nightnest.domain.Rarity.RARE }.filter { s -> w.creatures.none { it.species == s.key } }.map { it.key }
        assertTrue("every common species met, missing $missing", missing.isEmpty())
        assertTrue("individuals keep differing", w.creatures.map { it.species to it.trait }.toSet().size > 60)
        assertTrue("sky still not full after ten years: ${w.stars.size}", w.stars.size < Constellations.all.size + 1)
    }

    @Test fun ownStepsCountForTheRitual() {
        val pills = app.nightnest.domain.Own.key("  Таблетки ")
        assertEquals("my:Таблетки", pills)
        assertEquals("Таблетки", app.nightnest.domain.stepTitle(pills))
        val s = Settings(bedMin = 23 * 60, target = 480, onboarded = true)
        val n = app.nightnest.domain.Night(today, 0, 1, ritual = listOf(pills, "TEA"))
        assertTrue(Engine.facts(n, s).ritual)
    }

    @Test fun latencyAndFactorsAreKeptAndOldSavesStillRead() {
        var w = World(settings = Settings(bedMin = 23 * 60, target = 480, onboarded = true))
        val m = Morning(Engine.at(today - 1, 23 * 60), Engine.at(today, 7 * 60), 2, 2, latency = 60, factors = listOf("ILL", "my:Соседи"))
        w = Engine.morning(w, m, today).first
        val json = Json { ignoreUnknownKeys = true; encodeDefaults = false }
        val back = json.decodeFromString(World.serializer(), json.encodeToString(World.serializer(), w))
        assertEquals(60, back.nights.single().latency)
        assertEquals(listOf("ILL", "my:Соседи"), back.nights.single().factors)
        val old = json.decodeFromString(World.serializer(), """{"nights":[{"day":1,"bed":0,"wake":1}]}""")
        assertEquals(app.nightnest.domain.Latency.NONE, old.nights.single().latency)
        assertTrue(old.nights.single().factors.isEmpty() && old.settings.ownSteps.isEmpty())
    }
}
