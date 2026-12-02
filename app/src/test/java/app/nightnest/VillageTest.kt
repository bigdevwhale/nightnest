package app.nightnest

import app.nightnest.bridge.VillageProvider
import app.nightnest.domain.Bestiary
import app.nightnest.domain.Creature
import app.nightnest.domain.Nap
import app.nightnest.domain.Night
import app.nightnest.domain.Trip
import app.nightnest.domain.World
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class VillageTest {
    private val today = LocalDate.of(2027, 3, 1).toEpochDay()
    private fun at(day: Long, h: Int) = LocalDate.ofEpochDay(day).atTime(h, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

    @Test fun snapshotSpeaksTheVillageProtocol() {
        val sp = Bestiary.all.first().key
        val creatures = listOf(
            Creature(1, sp, "Lu", born = today - 400, growth = 30),                          // an elder
            Creature(2, sp, "Pip", born = today - 3, growth = 2, fav = true),               // young, the favourite
            Creature(3, sp, "Away", born = today - 50, growth = 10, trip = Trip("hills", today - 1, today + 2)),
            Creature(4, sp, "Star", born = today - 90, growth = 25, star = today - 5),     // gone up into the sky
        )
        val nights = listOf(
            Night(today, at(today - 1, 23), at(today, 7), hatched = 2, dream = "a secret dream"),
            Night(today - 20, at(today - 21, 23), at(today - 20, 6)),
        )
        val w = World(nights = nights, naps = listOf(Nap(today, 30)), creatures = creatures)
        val o = VillageProvider.snapshot(w, today) { false }
        assertEquals("nightnest", o.getString("app"))
        val pets = o.getJSONArray("pets")
        assertEquals(3, pets.length())
        val byId = (0 until pets.length()).map { pets.getJSONObject(it) }.associateBy { it.getLong("id") }
        assertEquals(4, byId[1]!!.getInt("stage")); assertEquals(2, byId[1]!!.getInt("frame"))
        assertEquals(1, byId[2]!!.getInt("stage")); assertEquals(0, byId[2]!!.getInt("frame")); assertEquals(0, byId[2]!!.getInt("slot"))
        assertEquals(5, byId[3]!!.getInt("frame")); assertEquals(-1, byId[3]!!.getInt("slot"))
        assertEquals(Bestiary.all.size, o.getJSONArray("species").length())
        val days = o.getJSONArray("days")
        assertEquals(2, days.length())
        val last = days.getJSONObject(1)
        assertEquals(2, last.getInt("n")); assertEquals(8 * 60 + 30, last.getInt("min"))
        val events = o.getJSONArray("events")
        assertEquals(2, events.length())
        assertFalse(o.toString().contains("secret"))
        assertTrue(events.getJSONObject(0).getString("en").contains("Pip"))
    }

    @Test fun onlyACopyOfTheNestIsRestored() {
        assertTrue(VillageProvider.isNest("{}"))
        assertTrue(VillageProvider.isNest("""{"nights":[],"nextId":3}"""))
        assertFalse(VillageProvider.isNest("""{"keepers":[]}"""))
        assertFalse(VillageProvider.isNest("not json"))
    }
}
