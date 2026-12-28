package app.nightnest.ui.evening

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.nightnest.data.Store
import app.nightnest.domain.Engine
import app.nightnest.domain.Family
import app.nightnest.domain.Season
import app.nightnest.domain.Step
import app.nightnest.domain.stepTitle
import app.nightnest.domain.World
import app.nightnest.domain.hm
import app.nightnest.domain.tr
import app.nightnest.sound.Noise
import app.nightnest.ui.Screen
import app.nightnest.ui.Ui
import app.nightnest.ui.kit.Btn
import app.nightnest.ui.kit.C
import app.nightnest.ui.kit.Chip
import app.nightnest.ui.kit.CreaturePic
import app.nightnest.ui.kit.EggPic
import app.nightnest.ui.kit.Ghost
import app.nightnest.ui.kit.Icon
import app.nightnest.ui.kit.Ic
import app.nightnest.ui.kit.Link
import app.nightnest.ui.kit.Pic
import app.nightnest.ui.kit.Pose
import app.nightnest.ui.kit.T
import app.nightnest.ui.kit.Sheet
import app.nightnest.ui.kit.TopBar
import app.nightnest.ui.kit.velvet
import java.time.LocalTime

/** The evening: lay an egg, keep a few steps of the ritual, go to bed. */
@Composable
fun EveningScreen(store: Store, w: World) {
    val today = store.today()
    val ev = w.evening
    val steps = w.settings.ritual
    val done = ev?.ritual ?: emptyList()
    val chosen = ev?.egg ?: 0L
    // an egg under a sitting resident hatches on its own (#29)
    val spare = w.eggs.filter { it.sitter == 0L }
    LaunchedEffect(Unit) { if (w.evening == null) store.startEvening(spare.firstOrNull()?.id ?: 0L) }

    Box(Modifier.fillMaxSize()) {
        Pic("nest_${Season.of(today).key}", Modifier.fillMaxSize(), scale = androidx.compose.ui.layout.ContentScale.Crop)
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xCC0B0F1E), Color(0x880B0F1E), Color(0xEE0B0F1E)))))
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 18.dp, vertical = 8.dp)) {
            TopBar(tr("Вечер", "Evening"), tr("Обычно вы ложитесь в ", "You usually go to bed at ") + hm(w.settings.bedMin)) { Ui.back() }
            app.nightnest.ui.kit.Tip("evening", app.nightnest.domain.tr("Выберите яйцо и отметьте, что успели сделать перед сном. Два шага и больше – придёт огонёк.", "Pick an egg and tick what you did before bed. Two steps or more bring a glimmer."))
            Spacer(Modifier.height(10.dp))
            Text(tr("Какое яйцо положить в гнездо?", "Which egg goes into the nest?"), style = T.h3)
            Spacer(Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                item { EggChoice("plain", tr("Ночное", "Night egg"), chosen == 0L) { store.layEgg(0) } }
                items(spare, key = { it.id }) { e ->
                    val name = when (e.kind) {
                        "kin" -> tr("Яйцо рода", "Kin egg")
                        "wander" -> tr("Странника", "Wanderer")
                        else -> Family.of(e.kind).title
                    }
                    EggChoice(e.kind, name, chosen == e.id) { store.layEgg(e.id) }
                }
            }
            Text(
                if (chosen == 0L) tr("Кто вылупится – решит сама ночь.", "The night itself decides who hatches.")
                else if (w.eggs.firstOrNull { it.id == chosen }?.kind == "kin") tr("Утром вылупится малыш этой пары.", "In the morning this pair's little one hatches.")
                else tr("Семья уже известна, а вид решит ночь.", "The family is known; the night decides the rest."),
                style = T.tiny, modifier = Modifier.padding(top = 6.dp),
            )
            if (spare.any { it.id != chosen } && Engine.sitters(w) < Engine.seats(w) && w.creatures.any { Engine.canSit(w, it) })
                Link(tr("Другое яйцо можно отдать наседке", "Another egg can go to a sitter"), Modifier.align(Alignment.CenterHorizontally).padding(top = 4.dp)) { Ui.bookPage = "finds"; Ui.go(Screen.Book) }
            Spacer(Modifier.height(16.dp))
          Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(tr("Ритуал", "Ritual"), style = T.h3, modifier = Modifier.weight(1f))
                Text(tr("${done.size} из ${steps.size}", "${done.size} of ${steps.size}"), style = T.small)
            }
            Text(tr("Два шага и больше – и придёт огонёк.", "Two steps or more bring a glimmer."), style = T.tiny)
            Spacer(Modifier.height(8.dp))
            for (row in steps.chunked(2)) {
                Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (k in row) StepTile(k, w.settings.ownIcons, k in done, Modifier.weight(1f)) { store.toggleStep(k) }
                    if (row.size == 1) Spacer(Modifier.weight(1f))
                }
            }
            Link(tr("Настроить ритуал", "Set up the ritual"), Modifier.align(Alignment.CenterHorizontally)) { Ui.go(Screen.Ritual) }
          }
            Btn(tr("Ложусь спать", "Going to bed"), Modifier.fillMaxWidth()) {
                store.goToBed()
                Ui.replace(Screen.Night)
            }
        }
    }
}

@Composable
private fun EggChoice(kind: String, name: String, on: Boolean, onClick: () -> Unit) {
    Column(
        Modifier.width(78.dp).clip(RoundedCornerShape(16.dp)).background(if (on) Color(0x55D9C8F0) else Color.Transparent)
            .border(1.dp, if (on) C.moonlight else Color.Transparent, RoundedCornerShape(16.dp)).clickable(onClick = onClick).padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        EggPic(kind, 50.dp)
        Text(name, style = T.tiny.copy(color = C.cream), textAlign = TextAlign.Center, maxLines = 2)
    }
}

@Composable
private fun StepTile(key: String, icons: Map<String, String>, on: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Row(
        modifier.heightIn(min = 58.dp).clip(RoundedCornerShape(16.dp))
            .background(if (on) Color(0x66D9C8F0) else Color(0x44101528))
            .border(1.dp, if (on) C.moonlight else C.edge, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick).padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        app.nightnest.ui.kit.StepIcon(key, icons, 38.dp)
        Spacer(Modifier.width(8.dp))
        Text(stepTitle(key), style = T.small.copy(color = C.cream), modifier = Modifier.weight(1f), maxLines = 2)
        if (on) Box(Modifier.size(22.dp).clip(CircleShape).background(C.moonlight), contentAlignment = Alignment.Center) { Icon(Ic.CHECK, C.night, 16.dp) }
    }
}

/** Asleep: the screen goes dark and warm; a sound can play and fade. */
@Composable
fun NightScreen(store: Store, w: World) {
    val ctx = LocalContext.current
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) { while (true) { now = System.currentTimeMillis(); kotlinx.coroutines.delay(20_000) } }
    val fav = Engine.residents(w).firstOrNull()
    val t = remember(now) { LocalTime.now() }
    var nightOpen by remember { mutableStateOf(false) }
    Box(Modifier.fillMaxSize().background(Color(0xFF07090F))) {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(Modifier.height(40.dp))
            Text("%d:%02d".format(t.hour, t.minute), style = T.clock.copy(color = Color(0xFF8A7556)))
            Text(tr("Спокойной ночи", "Good night"), style = T.h3.copy(color = Color(0xFF8A7556)))
            if (Step.INTENT.name in (w.evening?.ritual ?: emptyList())) Text(
                tr("Засыпая, повторяйте про себя:\n«Когда мне приснится сон, я замечу, что сплю».",
                    "As you fall asleep, repeat to yourself:\n“When I dream, I will notice that I'm dreaming.”"),
                style = T.italic.copy(color = Color(0xFF8E86B0)), textAlign = TextAlign.Center, modifier = Modifier.padding(top = 18.dp, start = 12.dp, end = 12.dp),
            )
            app.nightnest.ui.kit.Tip("night", tr("Положите телефон экраном вниз. Утром нажмите «Доброе утро» – время сна запишется само.", "Put the phone face down. In the morning tap «I'm awake» – the sleep time is noted by itself."))
            Spacer(Modifier.weight(1f))
            Box(contentAlignment = Alignment.BottomCenter) {
                if (fav != null) CreaturePic(fav, 150.dp, pose = Pose.ASLEEP)
            }
            val eggKind = w.evening?.egg?.let { id -> w.eggs.firstOrNull { it.id == id }?.kind } ?: "plain"
            EggPic(eggKind, 54.dp, alpha = 0.6f)
            Spacer(Modifier.weight(1f))
            Column(Modifier.fillMaxWidth().velvet(fill = Color(0xCC0E1220)).padding(14.dp)) {
                Text(tr("Звук на ночь", "A sound for the night"), style = T.small.copy(color = Color(0xFF9C8A6C)))
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (k in Noise.KINDS) Chip(Noise.name(k), Noise.playing == k, Modifier.weight(1f)) {
                        if (Noise.playing == k) Noise.stop(ctx) else { Noise.start(ctx, k, w.settings.soundMin); store.settings { it.copy(sound = k) } }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(tr("Затихнет через", "Fades in"), style = T.tiny, modifier = Modifier.weight(1f))
                    for (m in listOf(15, 30, 60)) Chip("$m", w.settings.soundMin == m) {
                        store.settings { it.copy(soundMin = m) }
                        if (Noise.playing.isNotEmpty()) Noise.start(ctx, Noise.playing, m)
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            Ghost(tr("Доброе утро", "I'm awake"), Modifier.fillMaxWidth(), color = Color(0xFFBFA37A)) {
                Noise.stop(ctx)
                Ui.replace(Screen.Morning)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                // woke in the night: the time awake and a dream, noted right away (#16)
                Link(tr("Проснулись ночью?", "Woke in the night?"), color = Color(0xFF8A7556)) { store.nightWake(); nightOpen = true }
                Link(tr("Ещё не сплю", "Not asleep yet"), color = Color(0xFF8A7556)) {
                    store.notYet(); Noise.stop(ctx); Ui.home()
                }
            }
        }
        NightWake(store, w, nightOpen) { nightOpen = false }
    }
}


/** Woken in the night (#16): the time awake counts by itself from the moment this opens; a dream can be jotted down. */
@Composable
fun BoxScope.NightWake(store: Store, w: World, open: Boolean, onClose: () -> Unit) {
    // woken in the night: jot the dream down while it's fresh; the time awake counts by itself (#16)
    val ev = w.evening
    if (ev != null) {
        // each waking writes a dream of its own; the ones already jotted stay as they are (#21)
        var jot by remember(open) { mutableStateOf("") }
        val voice = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult()) { r ->
            val said = r.data?.getStringArrayListExtra(android.speech.RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
            if (!said.isNullOrBlank()) jot = (jot.trimEnd() + " " + said).trim()
        }
        fun back() {
            val saved = jot.isNotBlank()
            store.nightBack(jot); onClose()
            if (saved) Ui.toast = tr("Сон записан. Утром он будет на месте.", "The dream is saved. It will be waiting in the morning.")
        }
        Sheet(open, { back() }, scroll = true) {
            Text(tr("Не спится?", "Awake?"), style = T.title)
            Text(tr("Время, пока вы не спите, посчитается само. Если что-то снилось – запишите или надиктуйте, пока не забылось, утром сон будет уже на месте.",
                "The time you lie awake counts by itself. If you were dreaming, write or say it before it fades: it will be waiting in the morning."), style = T.small, modifier = Modifier.padding(top = 4.dp, bottom = 10.dp))
            for ((i, d) in ev.jotted.withIndex()) Row(verticalAlignment = Alignment.Top, modifier = Modifier.padding(bottom = 6.dp)) {
                app.nightnest.ui.kit.Icon(app.nightnest.ui.kit.Ic.CHECK, C.lamp, 16.dp, Modifier.padding(top = 2.dp))
                Spacer(Modifier.width(8.dp))
                Text(tr("Сон ${i + 1} записан: ", "Dream ${i + 1} saved: ") + d, style = T.small.copy(color = C.cream2), maxLines = 2, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
            }
            app.nightnest.ui.kit.Field(jot, { jot = it }, if (ev.jotted.isEmpty()) tr("Что снилось…", "What you dreamt…") else tr("Ещё один сон…", "Another dream…"),
                Modifier.fillMaxWidth().height(150.dp), single = false, lines = 6)
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 8.dp)) {
                app.nightnest.ui.kit.Round(app.nightnest.ui.kit.Ic.MIC, size = 44.dp) {
                    val i = android.content.Intent(android.speech.RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                        .putExtra(android.speech.RecognizerIntent.EXTRA_LANGUAGE_MODEL, android.speech.RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                        .putExtra(android.speech.RecognizerIntent.EXTRA_PROMPT, tr("Что снилось?", "What did you dream?"))
                    runCatching { voice.launch(i) }.onFailure { Ui.toast = tr("На телефоне нет распознавания речи", "No speech recognition on this phone") }
                }
                Spacer(Modifier.width(10.dp))
                Text(tr("Можно надиктовать", "You can dictate it"), style = T.small, modifier = Modifier.weight(1f))
            }
            if (ev.wakings > 0) Text(tr("Этой ночью уже просыпались: ${ev.wakings}", "Woken already tonight: ${ev.wakings}"), style = T.tiny, modifier = Modifier.padding(top = 6.dp))
            Spacer(Modifier.height(12.dp))
            Btn(if (jot.isBlank()) tr("Снова спать", "Back to sleep") else tr("Сохранить сон и спать", "Save the dream and sleep"), Modifier.fillMaxWidth()) { back() }
        }
    }
}
