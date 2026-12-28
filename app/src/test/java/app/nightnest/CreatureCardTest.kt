package app.nightnest

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.test.core.app.ApplicationProvider
import app.nightnest.data.Store
import app.nightnest.domain.Bestiary
import app.nightnest.domain.Card
import app.nightnest.domain.Creature
import app.nightnest.domain.Engine
import app.nightnest.domain.Lang
import app.nightnest.domain.Postcards
import app.nightnest.domain.Settings
import app.nightnest.domain.World
import app.nightnest.ui.Root
import app.nightnest.ui.Screen
import app.nightnest.ui.Ui
import app.nightnest.ui.kit.NestTheme
import app.nightnest.ui.kit.Still
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The creature's card, clicked through as a finger would. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w393dp-h1400dp-xhdpi")
class CreatureCardTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    private lateinit var store: Store
    private val today = java.time.LocalDate.now().toEpochDay()
    private val sp = Bestiary.all.filter { it.family.key == "glim" }

    private fun grown(id: Long, name: String, parents: List<Long> = emptyList()) =
        Creature(id, sp[(id % sp.size).toInt()].key, name, born = today - 40 + id, growth = 30, parents = parents, gen = if (parents.isEmpty()) 1 else 2)

    @Before fun open() {
        Lang.ru = true; Still.on = true; Ui.reset(); Ui.flock = emptyList(); Ui.egg = null
        store = Store(ApplicationProvider.getApplicationContext(), CoroutineScope(Dispatchers.Unconfined))
        store.replace(World(settings = Settings(onboarded = true, remind = false), nextId = 100,
            creatures = listOf(grown(1, "Ежевика"), grown(2, "Носик"), grown(3, "Буся", listOf(1, 2)), grown(4, "Корица")),
            cards = listOf(Card("marsh", today - 3, 1), Card("marsh", today - 1, 2))))
        rule.setContent { NestTheme { Box(Modifier.fillMaxSize()) { Root(store) } } }
    }

    @After fun close() { Still.on = false; Ui.reset() }

    private fun see(text: String) = rule.onAllNodesWithText(text, substring = true).onFirst().assertIsDisplayed()

    /** #25: sideways through the list it was opened from, stopping at its ends; the arrows do the same. */
    @Test fun swipingLeafsThroughTheList() {
        rule.runOnIdle { Ui.look(1, listOf(1, 4, 2)) }
        see("1 из 3")
        rule.onNodeWithTag("leaf", useUnmergedTree = true).performTouchInput { swipeLeft() }; rule.waitForIdle()
        assertEquals(4L, Ui.creature); see("2 из 3")
        rule.onNodeWithContentDescription("Следующий").performClick(); rule.waitForIdle()
        assertEquals(2L, Ui.creature)
        rule.onNodeWithTag("leaf", useUnmergedTree = true).performTouchInput { swipeLeft() }; rule.waitForIdle()
        assertEquals("the end of the list", 2L, Ui.creature)
        rule.onNodeWithTag("leaf", useUnmergedTree = true).performTouchInput { swipeRight() }; rule.waitForIdle()
        assertEquals(4L, Ui.creature)
    }

    /** #28: from the child to a parent and back to the child. */
    @Test fun kinOpensAtATap() {
        rule.runOnIdle { Ui.look(3, listOf(3, 4)) }
        see("Родители")
        rule.onNodeWithText("Ежевика").performClick(); rule.waitForIdle()
        assertEquals(1L, Ui.creature); see("Малыш")
        rule.onNodeWithText("Буся").performClick(); rule.waitForIdle()
        assertEquals(3L, Ui.creature)
    }

    /** #23: the pair's egg is shown in the basket at once, and each parent's card remembers it. */
    @Test fun aPairIsLedToItsEgg() {
        rule.runOnIdle { Ui.look(1, listOf(1, 2)) }
        rule.onNodeWithText("Свить гнездо").performClick(); rule.waitForIdle()
        see("попадёт в корзинку")
        rule.onAllNodesWithText("Корица").onFirst().performClick(); rule.waitForIdle()
        val egg = store.now().eggs.single()
        assertEquals(listOf(1L, 4L), egg.parents)
        assertEquals(Screen.Book, Ui.screen); assertNull(Ui.creature)
        see("Яйцо рода"); see("Утром вылупится малыш")
        rule.runOnIdle { Ui.look(4, emptyList()) }
        see("Яйцо рода ждёт в корзинке"); see("второй родитель: Ежевика")
        assertEquals(1, Engine.kinEggs(store.now(), 4).size)
    }

    /** #29: from the basket an egg gets a sitter, the evening no longer offers it, the sitter gets up again. */
    @Test fun anEggGetsASitter() {
        rule.runOnIdle { store.replace(store.now().copy(eggs = listOf(app.nightnest.domain.Egg(50, "wander", today - 2), app.nightnest.domain.Egg(51, "nap", today - 1)))); Ui.bookPage = "finds"; Ui.go(Screen.Book) }
        rule.onNodeWithText("Яйцо странника").performClick(); rule.waitForIdle()
        see("Или посадите наседку")
        rule.onAllNodesWithText("Корица").onFirst().performClick(); rule.waitForIdle()
        assertEquals(4L, store.now().eggs.first { it.id == 50L }.sitter); see("ещё 2–3 ночи"); see("НАСЕДКА")
        rule.runOnIdle { Ui.reset(); Ui.go(Screen.Evening) }; rule.waitForIdle()
        assertEquals("the free egg is offered first", 51L, store.now().evening!!.egg)
        rule.onNodeWithText("Странника").assertDoesNotExist()
        rule.runOnIdle { Ui.reset(); Ui.look(4, emptyList()) }
        see("Высиживает яйцо"); rule.onNodeWithText("В путь").assertDoesNotExist()
        rule.runOnIdle { Ui.showEgg(50) }; rule.waitForIdle()
        rule.onNodeWithText("Отпустить наседку").performClick(); rule.waitForIdle()
        assertEquals(0, Engine.sitters(store.now()))
    }

    /** #27: the card turns over at a tap and shows its letter. */
    @Test fun aPostcardTurnsOver() {
        rule.runOnIdle { Ui.bookPage = "finds"; Ui.go(Screen.Book) }
        rule.onNodeWithText("Носик", substring = true).performClick(); rule.waitForIdle()
        val letter = Postcards.letter(store.now(), store.now().cards[1])
        rule.onNodeWithText(letter).assertDoesNotExist()
        rule.onNodeWithTag("postcard").performClick(); rule.waitForIdle()
        see(letter)
    }

    /** The book: a filter picked in the sheet, taken off at its chip; a family from the list of all. */
    @Test fun theBookIsFiltered() {
        rule.runOnIdle { Ui.pick = app.nightnest.domain.Pick(); Ui.bookPage = "lune"; Ui.go(Screen.Book) }
        rule.onNodeWithText("Мои").performClick(); see("Жильцов: 4")
        rule.onNodeWithText("Отбор ▾").performClick(); rule.waitForIdle()
        rule.onNodeWithText("Взрослые · 4").performClick(); rule.onNodeWithText("В гнезде · 4").performClick()
        rule.onNodeWithText("Показать: 4").performClick(); rule.waitForIdle()
        rule.onNodeWithText("Взрослые  ✕").performClick(); rule.waitForIdle()
        assertEquals(app.nightnest.domain.Pick(where = "nest"), Ui.pick)
        rule.onNodeWithText("Семьи").performClick(); rule.waitForIdle()
        rule.onNodeWithText("Луночки").performClick(); rule.waitForIdle()
        rule.onNodeWithText("Вязанки").performClick(); rule.waitForIdle()
        assertEquals("knit", Ui.bookPage)
        rule.onNodeWithContentDescription("Следующая семья").performClick(); rule.waitForIdle()
        assertEquals("wander", Ui.bookPage)
    }
}
