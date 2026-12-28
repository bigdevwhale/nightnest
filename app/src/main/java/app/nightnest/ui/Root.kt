package app.nightnest.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.nightnest.data.Store
import app.nightnest.domain.Report
import app.nightnest.domain.World
import app.nightnest.ui.book.BookScreen
import app.nightnest.ui.book.CreatureSheet
import app.nightnest.ui.book.KinSheet
import app.nightnest.ui.book.SpeciesSheet
import app.nightnest.ui.chronicle.ChronicleScreen
import app.nightnest.ui.evening.EveningScreen
import app.nightnest.ui.evening.NightScreen
import app.nightnest.ui.isles.IslesScreen
import app.nightnest.ui.kit.C
import app.nightnest.ui.kit.HelpSheet
import app.nightnest.ui.kit.Still
import app.nightnest.ui.kit.T
import app.nightnest.ui.kit.velvet
import app.nightnest.ui.map.MapScreen
import app.nightnest.ui.morning.HatchScreen
import app.nightnest.ui.morning.MorningScreen
import app.nightnest.ui.nest.NapSheet
import app.nightnest.ui.nest.NestScreen
import app.nightnest.ui.nest.ReturnSheet
import app.nightnest.ui.settings.SettingsScreen
import app.nightnest.ui.settings.WelcomeScreen
import app.nightnest.ui.sky.SkyScreen

sealed class Screen {
    data object Nest : Screen()
    data object Evening : Screen()
    data object Night : Screen()
    data object Morning : Screen()
    data object Hatch : Screen()
    data object Book : Screen()
    data object Isles : Screen()
    data object Map : Screen()
    data object Sky : Screen()
    data object Chronicle : Screen()
    data object Settings : Screen()
    data object Ritual : Screen()
    data object Welcome : Screen()
}

/** The moment-to-moment state of the interface. */
object Ui {
    var stack by mutableStateOf(listOf<Screen>(Screen.Nest))
    val screen get() = stack.last()
    /** The creature whose card is open from below. */
    var creature by mutableStateOf<Long?>(null)
    /** The creatures to leaf through sideways from the open card, in the order they were listed (#25). */
    var flock by mutableStateOf<List<Long>>(emptyList())
    /** An egg to show in the book's basket as soon as it opens (#23). */
    var egg by mutableStateOf<Long?>(null)

    /** Opens a creature's card out of the list it was tapped in. */
    fun look(id: Long, among: List<Long>) { flock = among; creature = id }

    /** Opens the basket in the book with this egg on top. */
    fun showEgg(id: Long) {
        creature = null; species = null; kinFor = null
        egg = id; bookPage = "finds"
        if (screen != Screen.Book) stack = stack + Screen.Book
    }
    var species by mutableStateOf<String?>(null)
    /** Choosing a partner for this creature. */
    var kinFor by mutableStateOf<Long?>(null)
    /** Sending this creature on a journey: the map opens with it chosen. */
    var sending by mutableStateOf<Long?>(null)
    var napOpen by mutableStateOf(false)
    var returnOpen by mutableStateOf(false)
    var report by mutableStateOf<Report?>(null)
    var toast by mutableStateOf<String?>(null)
    /** The creature whose postcard is being previewed. */
    /** The sky screen's tab: 0 constellations, 1 statistics. */
    var skyTab by mutableStateOf(0)
    var postcard by mutableStateOf<app.nightnest.share.Card.Post?>(null)
    /** The book's page: a family key, "mine" or "finds". */
    var bookPage by mutableStateOf("lune")
    /** The family last looked at, to come back to from the other pages. */
    var bookFamily by mutableStateOf("lune")
    /** Which of your own the book shows. */
    var pick by mutableStateOf(app.nightnest.domain.Pick())

    fun go(s: Screen) { creature = null; species = null; stack = stack + s }
    fun back() { if (stack.size > 1) stack = stack.dropLast(1) }
    fun home() { creature = null; species = null; stack = listOf(Screen.Nest) }
    fun replace(s: Screen) { stack = stack.dropLast(1) + s }
    fun reset() { stack = listOf(Screen.Nest); creature = null; species = null; kinFor = null; sending = null; postcard = null; napOpen = false; returnOpen = false; toast = null }
}

@Composable
fun Root(store: Store) {
    val w by store.world.collectAsState()
    if (!w.settings.onboarded && Ui.screen != Screen.Welcome) Ui.stack = listOf(Screen.Welcome)
    BackHandler(enabled = Ui.stack.size > 1 && Ui.creature == null && Ui.species == null && Ui.kinFor == null && !Ui.napOpen && !Ui.returnOpen && Ui.postcard == null) { Ui.back() }
    LaunchedEffect(Ui.toast) {
        val t = Ui.toast ?: return@LaunchedEffect
        kotlinx.coroutines.delay(3500)
        if (Ui.toast == t) Ui.toast = null
    }
    Box(Modifier.fillMaxSize().background(C.night)) {
        Crossfade(Ui.screen, animationSpec = tween(if (Still.on) 0 else 320), label = "screen") { s -> Screens(s, store, w) }
        SpeciesSheet(w, store)
        CreatureSheet(w, store)
        KinSheet(w, store)
        NapSheet(store)
        ReturnSheet(w, store)
        HelpSheet()
        app.nightnest.share.PostcardPreview(w, store)
        Ui.toast?.let {
            Text(
                it, style = T.small.copy(color = C.cream), textAlign = TextAlign.Center,
                modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(16.dp).fillMaxWidth().velvet().padding(14.dp),
            )
        }
    }
}

@Composable
private fun Screens(s: Screen, store: Store, w: World) {
    when (s) {
        Screen.Nest -> NestScreen(store, w)
        Screen.Evening -> EveningScreen(store, w)
        Screen.Night -> NightScreen(store, w)
        Screen.Morning -> MorningScreen(store, w)
        Screen.Hatch -> HatchScreen(store, w)
        Screen.Book -> BookScreen(w, store)
        Screen.Isles -> IslesScreen(w)
        Screen.Map -> MapScreen(store, w)
        Screen.Sky -> SkyScreen(store, w)
        Screen.Chronicle -> ChronicleScreen(store, w)
        Screen.Settings -> SettingsScreen(store, w)
        Screen.Ritual -> app.nightnest.ui.evening.RitualScreen(store, w)
        Screen.Welcome -> WelcomeScreen(store)
    }
}
