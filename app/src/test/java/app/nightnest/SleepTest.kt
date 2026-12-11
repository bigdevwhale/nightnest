package app.nightnest

import app.nightnest.domain.Engine
import app.nightnest.domain.Morning
import app.nightnest.domain.World
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/** Sleep is time in bed less falling asleep and lying awake (#14, #16); «nothing dreamt» is kept until a dream is written (#10, #15). */
class SleepTest {
    private val today = LocalDate.of(2027, 3, 1).toEpochDay()
    private fun t(day: Long, min: Int) = Engine.at(day, min)

    @Test fun fallingAsleepAndWakingComeOffTheSleep() {
        // in bed 00:00 → 09:00, two hours to fall asleep, half an hour awake in the night
        val m = Morning(t(today, 0), t(today, 9 * 60), 3, 3, latency = 120, wakings = 1, awake = 30)
        val n = Engine.morning(World(), m, today).first.night(today)!!
        assertEquals(9 * 60, n.inBed)
        assertEquals(9 * 60 - 120 - 30, n.minutes)
        assertEquals(1, n.wakings)
    }

    @Test fun nothingDreamtStaysUntilADreamIsWritten() {
        var w = Engine.morning(World(), Morning(t(today - 1, 23 * 60), t(today, 7 * 60), 4, 4, noDream = true), today).first
        assertTrue(w.night(today)!!.noDream)
        w = Engine.editNight(w, w.night(today)!!.copy(dream = "Летала над морем"))
        assertFalse(w.night(today)!!.noDream)
    }

    @Test fun moodIsKeptApartFromTheTopic() {
        val m = Morning(t(today - 1, 23 * 60), t(today, 7 * 60), 4, 4, "Гнались по тёмной улице", mood = "STRANGE")
        assertEquals("STRANGE", Engine.morning(World(), m, today).first.night(today)!!.mood)
        // «nothing dreamt» has no feeling
        assertEquals("", Engine.morning(World(), m.copy(dream = "", mood = "JOY", noDream = true), today).first.night(today)!!.mood)
    }

    @Test fun oldSavesReadWithoutTheNewFields() {
        val json = """{"nights":[{"day":$today,"bed":${t(today - 1, 23 * 60)},"wake":${t(today, 7 * 60)}}]}"""
        val w = Json { ignoreUnknownKeys = true }.decodeFromString(World.serializer(), json)
        assertEquals(8 * 60, w.night(today)!!.minutes)
        assertFalse(w.night(today)!!.noDream)
    }
}
