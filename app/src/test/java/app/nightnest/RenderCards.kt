package app.nightnest

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import app.nightnest.data.Demo
import app.nightnest.data.Store
import app.nightnest.domain.Bestiary
import app.nightnest.domain.Creature
import app.nightnest.domain.Engine
import app.nightnest.domain.Lang
import app.nightnest.domain.World
import app.nightnest.ui.Root
import app.nightnest.ui.Screen
import app.nightnest.ui.Ui
import app.nightnest.ui.kit.NestTheme
import app.nightnest.ui.kit.Scene
import app.nightnest.ui.kit.Still
import app.nightnest.ui.nest.Sitters
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** Screens drawn to app/build/art for a look (`-Prender`, `-Plang=en`), not a test. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w393dp-h852dp-xhdpi")
class RenderCards {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    private var store: Store? = null
    private val today = java.time.LocalDate.now().toEpochDay()

    private fun draw(name: String, content: @Composable () -> Unit) {
        rule.setContent { NestTheme { Box(Modifier.fillMaxSize()) { content() } } }
        save(name)
    }

    private fun save(name: String) {
        rule.waitForIdle()
        rule.runOnUiThread {
            val v = rule.activity.window.decorView
            val b = android.graphics.Bitmap.createBitmap(v.width, v.height, android.graphics.Bitmap.Config.ARGB_8888)
            v.draw(android.graphics.Canvas(b))
            val out = File(System.getProperty("render.out") ?: "build/art").apply { mkdirs() }
            File(out, "$name.png").outputStream().use { b.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
        }
    }

    private fun screen(name: String, then: () -> Unit = {}, setup: (World) -> Unit) {
        Lang.ru = System.getProperty("render.lang") != "en"; Still.on = true; Ui.reset(); Ui.flock = emptyList()
        val store = Store(ApplicationProvider.getApplicationContext(), CoroutineScope(Dispatchers.Unconfined)); this.store = store
        store.replace(Demo.world(today)); setup(store.now())
        rule.setContent { NestTheme { Root(store) } }
        rule.waitForIdle(); then(); save(name)
    }

    /** One, two and three in the nest, little and grown, awake and asleep, in every season. */
    private fun nest(season: String) {
        Still.on = true
        val sp = listOf("featherbed", "sicklet", "tocklet").map { k -> Bestiary.all.first { it.key == k } }
        var n = 0
        val cases = listOf(listOf(0) to false, listOf(2) to true, listOf(2, 1) to false, listOf(2, 0, 1) to false, listOf(2, 2, 2) to true, listOf(2, 2, 2) to false)
        val shown = androidx.compose.runtime.mutableStateOf(0)
        rule.setContent {
            val (stages, asleep) = cases[shown.value]
            val who = stages.mapIndexed { i, s -> Creature(i + 1L, sp[i].key, "c$i", born = today - 9, growth = listOf(0, Engine.YOUNG, Engine.GROWN)[s]) }
            Box(Modifier.fillMaxSize()) { Scene("nest_$season") { Sitters(season, who, today, { asleep }) {} } }
        }
        for (i in cases.indices) { rule.runOnIdle { shown.value = i }; save("nest-$season-${n++}") }
    }

    @Test fun spring() = nest("spring")
    @Test fun summer() = nest("summer")
    @Test fun autumn() = nest("autumn")
    @Test fun winter() = nest("winter")

    @Test fun kin() = screen("card-kin") { w -> Ui.look(w.creatures.maxBy { (if (it.parents.isNotEmpty()) 10 else 0) + Engine.children(w, it.id).size }.id, emptyList()) }
    @Test fun grow() = screen("card-grow") { w -> Ui.look(w.creatures.filter { it.here }.maxBy { (if (it.sp.gift == app.nightnest.domain.Gift.GROW) 1000 else 0) + (if (it in Engine.residents(w)) 100 else 0) + Engine.raisedBy(w, it).size }.id, emptyList()) }
    @Test fun actions() = screen("card-actions") { w -> Ui.look(Engine.residents(w).first { it.stage == 2 && Engine.canKin(w, it, today) }.id, emptyList()) }
    @Test fun pair() = screen("pair") { w -> Ui.kinFor = w.creatures.first { Engine.canKin(w, it, today) }.id }
    @Test fun mine() = screen("mine") { Ui.bookPage = "mine"; Ui.go(Screen.Book) }
    @Test fun eggSat() = screen("egg-sat") { w -> Ui.showEgg(w.eggs.first { it.sitter != 0L }.id) }
    @Test fun eggFree() = screen("egg-free") { w -> store!!.unsit(w.eggs.first { it.sitter != 0L }.id); Ui.showEgg(w.eggs.first().id) }
    @Test fun evening() = screen("evening") { Ui.go(Screen.Evening) }
    @Test fun brood() = screen("brood") { w ->
        store!!.replace(w.copy(eggs = w.eggs.map { if (it.sitter != 0L) it.copy(warmth = 5) else it }, nights = w.nights.filter { it.day != today }))
        val bed = Engine.at(today - 1, 23 * 60)
        Ui.report = store!!.morning(app.nightnest.domain.Morning(bed, bed + 8 * 3_600_000L, 4, 4), today); Ui.go(Screen.Hatch)
    }
    @Test fun finds() = screen("finds") { Ui.bookPage = "finds"; Ui.go(Screen.Book) }
    /** The longest letters at the width they have in the find's sheet, on a narrow phone too. */
    private fun back(name: String) {
        Lang.ru = System.getProperty("render.lang") != "en"; Still.on = true
        val w = Demo.world(today)
        val cards = w.cards.sortedByDescending { app.nightnest.domain.Postcards.letter(w, it).length }.take(2)
        rule.setContent { NestTheme { androidx.compose.foundation.layout.Column { for (c in cards) app.nightnest.ui.book.PostcardView(w, c, Modifier.padding(20.dp)) } } }
        for (i in cards.indices) rule.onAllNodesWithTag("postcard")[i].performClick()
        save(name)
    }
    @Test fun back() = back("card-back")
    @Test @Config(qualifiers = "w360dp-h640dp-xhdpi") fun backNarrow() = back("card-back-narrow")
    @Test @Config(qualifiers = "w360dp-h640dp-xhdpi") fun mineNarrow() = screen("card-narrow") { w -> Ui.look(Engine.residents(w).first { it.stage == 2 }.id, emptyList()) }
}
