package app.nightnest

import app.nightnest.domain.Bestiary
import app.nightnest.domain.Creature
import app.nightnest.domain.Engine
import app.nightnest.domain.World
import org.junit.Assert.assertEquals
import org.junit.Test

/** #13: which three residents sit in the nest in sight. */
class SittingTest {
    private val sp = Bestiary.all.first().key
    private val w = World(creatures = (1L..6L).map { Creature(it, sp, "c$it", born = 0, fav = it == 2L) })

    private fun ids(w: World) = Engine.sitting(w).map { it.id }

    @Test fun byDefaultTheFavouriteAndTheNewest() = assertEquals(listOf(2L, 6L, 5L), ids(w))

    @Test fun pickedOnesComeIntoSight() {
        var x = Engine.setShown(w, 1, true)
        assertEquals(listOf(2L, 1L, 6L), ids(x))
        x = Engine.setShown(x, 3, true)
        assertEquals(listOf(2L, 3L, 1L), ids(x))
        // the favourite sent to the hollow leaves its seat to the next
        x = Engine.setShown(x, 2, false)
        assertEquals(listOf(3L, 1L, 6L), ids(x))
        // and comes back when asked
        x = Engine.setShown(x, 2, true)
        assertEquals(listOf(2L, 3L, 1L), ids(x))
    }
}
