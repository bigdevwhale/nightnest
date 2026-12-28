package app.nightnest.ui.morning

import app.nightnest.ui.kit.DreamEditor
import app.nightnest.ui.kit.DreamBookSheet
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.nightnest.data.HealthSleep
import app.nightnest.data.SleepGuess
import app.nightnest.data.Store
import app.nightnest.domain.Colour
import app.nightnest.domain.Constellations
import app.nightnest.domain.DreamTag
import app.nightnest.domain.Engine
import app.nightnest.domain.Morning
import app.nightnest.domain.Factor
import app.nightnest.domain.Latency
import app.nightnest.domain.Own
import app.nightnest.domain.stepTitle
import app.nightnest.domain.Trait
import app.nightnest.domain.World
import app.nightnest.domain.dur
import app.nightnest.domain.hm
import app.nightnest.domain.tr
import app.nightnest.ui.Screen
import app.nightnest.ui.Ui
import app.nightnest.ui.kit.AddChip
import app.nightnest.ui.kit.Btn
import app.nightnest.ui.kit.C
import app.nightnest.ui.kit.Chip
import app.nightnest.ui.kit.CreaturePic
import app.nightnest.ui.kit.EggPic
import app.nightnest.ui.kit.Field
import app.nightnest.ui.kit.Icon
import app.nightnest.ui.kit.Ic
import app.nightnest.ui.kit.Link
import app.nightnest.ui.kit.MoonPhase
import app.nightnest.ui.kit.Pic
import app.nightnest.ui.kit.Pose
import app.nightnest.ui.kit.Round
import app.nightnest.ui.kit.Still
import app.nightnest.ui.kit.T
import app.nightnest.ui.kit.TimeDialog
import app.nightnest.ui.kit.TopBar
import app.nightnest.ui.kit.Wrap
import app.nightnest.ui.kit.velvet
import kotlinx.coroutines.launch

val QUALITY get() = listOf(tr("Плохо", "Badly"), tr("Так себе", "So-so"), tr("Нормально", "All right"), tr("Хорошо", "Well"), tr("Чудесно", "Wonderfully"))
val FEEL get() = listOf(tr("Без сил", "Wrecked"), tr("Сонно", "Sluggish"), tr("Ничего", "Okay"), tr("Бодро", "Fresh"), tr("Полно сил", "Full of energy"))

/** The morning: two short steps (how the night went, then the dream), then the egg wakes. */
@Composable
fun MorningScreen(store: Store, w: World) {
    val ctx = LocalContext.current
    val today = store.today()
    val (gb, gw) = remember { Engine.guess(w, today) }
    val auto = remember { if (w.settings.auto && (w.evening?.bed ?: 0L) == 0L) SleepGuess.guess(ctx, today) else null }
    var bed by remember { mutableLongStateOf(auto?.first ?: gb) }
    var wake by remember { mutableLongStateOf(auto?.second ?: gw) }
    // Health Connect answers a moment later; it fills the times in unless they were already changed by hand.
    var hand by remember { mutableStateOf(false) }
    var fromHealth by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (w.settings.health) HealthSleep(ctx).night(today)?.let { (b, e) -> if (!hand) { bed = b; wake = e; fromHealth = true } }
    }
    var quality by remember { mutableIntStateOf(0) }
    var feel by remember { mutableIntStateOf(0) }
    var ritual by remember { mutableStateOf(w.evening?.ritual ?: emptyList()) }
    var latency by remember { mutableIntStateOf(Latency.NONE) }
    // what was noted in the night comes in already filled (#16)
    val ev = w.evening
    var wakings by remember { mutableIntStateOf((ev?.wakings ?: 0).coerceAtMost(3)) }
    var awake by remember { mutableIntStateOf(ev?.takeIf { it.wakings > 0 }?.let { e -> app.nightnest.domain.Sleep.AWAKE.minBy { kotlin.math.abs(it - e.awake) } } ?: 0) }
    var up by remember { mutableStateOf(false) }
    var factors by remember { mutableStateOf(listOf<String>()) }
    var page by remember { mutableIntStateOf(0) }
    // the dreams jotted in the night each keep a page of their own; the field below is for one more (#21)
    val night = remember { androidx.compose.runtime.mutableStateListOf(*(ev?.jotted ?: emptyList()).toTypedArray()) }
    var dream by remember { mutableStateOf("") }
    val full = (night + dream).map { it.trim() }.filter { it.isNotEmpty() }.joinToString("\n\n")
    var lucid by remember { mutableStateOf(false) }
    var mood by remember { mutableStateOf("") }
    var tags by remember { mutableStateOf(listOf<String>()) }
    var touched by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<String?>(null) }
    var bookOpen by remember { mutableStateOf(false) }
    val voice = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        val said = r.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
        if (!said.isNullOrBlank()) dream = (dream.trimEnd() + " " + said).trim()
    }
    if (!touched) {
        val g = DreamTag.guess(full).map { it.name }
        if (g != tags) tags = g
    }

    Box(Modifier.fillMaxSize()) {
        Pic("bg_morning", Modifier.fillMaxSize(), scale = androidx.compose.ui.layout.ContentScale.Crop)
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0x99161433), Color(0x88161433), Color(0xEE161433)))))
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding().padding(horizontal = 18.dp, vertical = 8.dp)) {
            TopBar(tr("Доброе утро", "Good morning"), if (page == 0) tr("Как прошла ночь?", "How was the night?") else tr("Что снилось?", "What did you dream?")) {
                if (page == 1) page = 0 else Ui.back()
            }
            if (page == 0) app.nightnest.ui.kit.Tip("morning", tr("Время подставлено само – поправьте, если не так. Чем честнее ночь, тем точнее, кто вылупится.", "The times are filled in – fix them if they're off. The truer the night, the truer who hatches."))
            else app.nightnest.ui.kit.Tip("dream", tr("Сон можно записать или наговорить. Из каждого записанного сна вырастает остров.", "Write the dream down or say it aloud. Every dream written grows an island."))
            Spacer(if (page == 0) Modifier.height(8.dp) else Modifier.weight(0.3f))
            if (page == 0) {
              Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                Column(Modifier.fillMaxWidth().velvet(20.dp).padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TimeBox(tr("Легли", "Bed"), Engine.clock(bed), Modifier.weight(1f),
                            onMinus = { hand = true; bed -= 600_000L }, onPlus = { hand = true; bed += 600_000L }) { editing = "bed" }
                        Spacer(Modifier.width(10.dp))
                        TimeBox(tr("Встали", "Up"), Engine.clock(wake), Modifier.weight(1f),
                            onMinus = { hand = true; wake -= 600_000L }, onPlus = { hand = true; wake += 600_000L }) { editing = "wake" }
                    }
                    val inBed = ((wake - bed) / 60_000L).toInt().coerceAtLeast(0)
                    // falling asleep and lying awake come off the sleep itself (#14, #16)
                    val mins = app.nightnest.domain.Sleep.asleep(inBed, latency, if (wakings > 0) awake else 0)
                    Text(
                        tr("Сон: ", "Sleep: ") + dur(mins) + (if (mins < inBed - 4) tr(" (в постели ", " (in bed ") + dur(inBed) + ")" else "") + when { fromHealth -> tr(" · из Health Connect", " · from Health Connect"); auto != null -> tr(" · по экрану телефона", " · from the phone's screen"); else -> "" },
                        style = T.small, modifier = Modifier.padding(top = 8.dp).align(Alignment.CenterHorizontally),
                    )
                    Text(tr("Как быстро уснули?", "How soon did you fall asleep?"), style = T.small, modifier = Modifier.padding(top = 10.dp, bottom = 6.dp))
                    LatencyChips(latency) { latency = it }
                    WakingBlock(wakings, awake, up, { wakings = it; if (it > 0 && awake == 0) awake = 5 }, { awake = it }, { up = it })
                }
                Spacer(Modifier.height(14.dp))
                Column(Modifier.fillMaxWidth().velvet(20.dp).padding(horizontal = 8.dp, vertical = 12.dp)) {
                Text(tr("Как спалось?", "How did you sleep?"), style = T.h3)
                Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    for (q in 1..5) {
                        Column(Modifier.clip(RoundedCornerShape(14.dp)).background(if (quality == q) Color(0x55D9C8F0) else Color.Transparent).clickable { quality = q }.padding(6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally) {
                            MoonPhase(0.08 + 0.105 * (q - 1), Modifier.size(46.dp), glow = quality == q)
                            Text(QUALITY[q - 1], style = T.tiny.copy(color = if (quality == q) C.moon else C.cream, fontWeight = androidx.compose.ui.text.font.FontWeight.Medium), textAlign = TextAlign.Center, maxLines = 1)
                        }
                    }
                }
                Text(tr("Как самочувствие?", "How do you feel now?"), style = T.h3, modifier = Modifier.padding(top = 6.dp))
                Wrap(Modifier.padding(vertical = 6.dp)) { for (f in 1..5) Chip(FEEL[f - 1], feel == f) { feel = f } }
                val steps = w.settings.ritual
                if (steps.isNotEmpty()) {
                    Text(tr("Вечером было:", "Last evening:"), style = T.small, modifier = Modifier.padding(top = 8.dp))
                    Wrap(Modifier.padding(vertical = 6.dp)) {
                        for (k in steps) Chip(stepTitle(k), k in ritual) { ritual = if (k in ritual) ritual - k else ritual + k }
                    }
                }
                }
                Spacer(Modifier.height(10.dp))
                FactorBlock(store, w, factors, open = quality in 1..2) { factors = it }
                Spacer(Modifier.height(12.dp))
              }
                Btn(tr("Дальше", "Next"), Modifier.fillMaxWidth(), enabled = quality > 0 && wake > bed) { page = 1 }
            } else {
              Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                for (i in night.indices) {
                    Text(tr("Записано ночью", "Jotted in the night") + if (night.size > 1) " · ${i + 1}" else "", style = T.tiny.copy(color = C.lamp), modifier = Modifier.padding(bottom = 4.dp))
                    Field(night[i], { night[i] = it }, tr("Сон", "Dream"), Modifier.fillMaxWidth().height(110.dp).padding(bottom = 8.dp), single = false, lines = 5)
                }
                Field(dream, { dream = it }, if (night.isEmpty()) tr("Расскажите сон своими словами…", "Tell the dream in your own words…") else tr("Ещё один сон, если вспомнился…", "One more dream, if it came back…"),
                    Modifier.fillMaxWidth().height(if (night.isEmpty()) 170.dp else 120.dp), single = false, lines = 7)
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 8.dp)) {
                    Round(Ic.MIC, size = 44.dp) {
                        val i = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                            .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                            .putExtra(RecognizerIntent.EXTRA_PROMPT, tr("Что снилось?", "What did you dream?"))
                        runCatching { voice.launch(i) }.onFailure { Ui.toast = tr("На телефоне нет распознавания речи", "No speech recognition on this phone") }
                    }
                    Spacer(Modifier.width(10.dp))
                    Text(tr("Можно надиктовать", "You can dictate it"), style = T.small, modifier = Modifier.weight(1f))
                    // what the dream books say of it (#7)
                    if (full.isNotBlank()) app.nightnest.ui.kit.BookButton(tr("Сонник", "Dream book")) { bookOpen = true }
                }
                Text(tr("О чём был сон? Из этого вырастет остров.", "What was it about? An island grows from it."), style = T.small, modifier = Modifier.padding(top = 12.dp))
                app.nightnest.ui.kit.TagPicker(tags, remember { app.nightnest.domain.Tags.known(w) }) { touched = true; tags = it }
                // how it felt, apart from what it was about
                app.nightnest.ui.kit.MoodChips(mood) { mood = it }
                // a lucid dream: the clearlings come for it
                Row(
                    Modifier.fillMaxWidth().padding(top = 4.dp).clip(RoundedCornerShape(14.dp))
                        .background(if (lucid) Color(0x40B9A6EA) else Color(0x22101528))
                        .border(1.dp, if (lucid) C.moonlight else C.edge, RoundedCornerShape(14.dp))
                        .clickable { lucid = !lucid }.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(tr("Осознанный сон", "A lucid dream"), style = T.uiM)
                        Text(tr("Во сне стало ясно, что это сон", "In the dream it became clear it was a dream"), style = T.tiny)
                    }
                    Box(Modifier.size(24.dp).clip(CircleShape).background(if (lucid) C.moonlight else Color.Transparent).border(1.5.dp, if (lucid) C.moonlight else C.edge, CircleShape),
                        contentAlignment = Alignment.Center) { if (lucid) app.nightnest.ui.kit.Icon(Ic.CHECK, C.night, 16.dp) }
                }
                Spacer(Modifier.height(12.dp))
              }
                Btn(if (full.isBlank()) tr("Разбудить яйцо", "Wake the egg") else tr("Записать сон и разбудить яйцо", "Save the dream and wake the egg"), Modifier.fillMaxWidth()) {
                    Ui.report = store.morning(
                        Morning(bed, wake, quality, if (feel == 0) 3 else feel, full, if (full.isBlank()) emptyList() else tags, ritual, lucid = lucid,
                            latency = latency, factors = factors, wakings = wakings, awake = if (wakings > 0) awake else 0, up = wakings > 0 && up, mood = mood,
                            source = when { fromHealth -> "health"; auto != null -> "screen"; (w.evening?.bed ?: 0L) > 0 -> "evening"; else -> "hand" }),
                        today,
                    )
                    Ui.replace(Screen.Hatch)
                }
                if (full.isBlank() && !lucid && mood.isEmpty()) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    fun done(none: Boolean) {
                        Ui.report = store.morning(Morning(bed, wake, quality, if (feel == 0) 3 else feel, ritual = ritual, latency = latency, factors = factors,
                            wakings = wakings, awake = if (wakings > 0) awake else 0, up = wakings > 0 && up, noDream = none), today)
                        Ui.replace(Screen.Hatch)
                    }
                    Link(tr("Сон не помню", "I don't remember")) { done(false) }
                    // a night with no dreams at all is a thing of its own: it goes to the empty island (#10)
                    Link(tr("Ничего не снилось", "Nothing was dreamt")) { done(true) }
                }
            }
        }
        DreamBookSheet(bookOpen, full) { bookOpen = false }
        editing?.let { which ->
            val cur = if (which == "bed") bed else wake
            TimeDialog(if (which == "bed") tr("Во сколько легли", "Went to bed at") else tr("Во сколько встали", "Got up at"), Engine.clock(cur), { editing = null }) { m ->
                hand = true
                if (which == "bed") bed = Engine.at(today - 1, 0) + Engine.eve(m) * 60_000L
                else wake = Engine.at(today, m)
                editing = null
            }
        }
    }
}

@Composable
private fun TimeBox(label: String, min: Int, modifier: Modifier, onMinus: () -> Unit, onPlus: () -> Unit, onTap: () -> Unit) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = T.small)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(34.dp).clip(CircleShape).clickable(onClick = onMinus), contentAlignment = Alignment.Center) { Icon(Ic.MINUS, C.cream2, 18.dp) }
            Text(hm(min), style = T.title.copy(color = C.silver), modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable(onClick = onTap).padding(horizontal = 6.dp))
            Box(Modifier.size(34.dp).clip(CircleShape).clickable(onClick = onPlus), contentAlignment = Alignment.Center) { Icon(Ic.PLUS, C.cream2, 18.dp) }
        }
    }
}

/** The egg wakes: tap it three times, it cracks, someone looks out. Then the morning's news. */
@Composable
fun HatchScreen(store: Store, w: World) {
    val r = Ui.report
    if (r == null) { LaunchedEffect(Unit) { Ui.home() }; return }
    val today = store.today()
    val c = w.creature(r.hatched.id) ?: r.hatched
    var taps by remember { mutableIntStateOf(if (Still.on) 3 else 0) }
    val reveal = remember { Animatable(if (Still.on) 1f else 0f) }
    val scope = rememberCoroutineScope()
    var renaming by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf(c.name) }

    Box(Modifier.fillMaxSize()) {
        Pic("bg_morning", Modifier.fillMaxSize(), scale = androidx.compose.ui.layout.ContentScale.Crop)
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 18.dp, vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(Modifier.height(20.dp))
            Box(Modifier.size(230.dp), contentAlignment = Alignment.BottomCenter) {
                if (taps < 3) {
                    val shake = if (Still.on) 0f else {
                        val t = rememberInfiniteTransition(label = "shake")
                        val v by t.animateFloat(-4f - taps * 2, 4f + taps * 2, infiniteRepeatable(tween(260 - taps * 50), RepeatMode.Reverse), label = "a")
                        v
                    }
                    val eggKind = if (c.parents.isNotEmpty()) "kin" else if (c.sp.family == app.nightnest.domain.Family.WANDER) "wander" else c.sp.family.key
                    Box(Modifier.size(150.dp).graphicsLayer { rotationZ = shake; transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 1f) }
                        .clickable(remember { MutableInteractionSource() }, null) {
                            taps++
                            if (taps >= 3) scope.launch { reveal.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = 120f)) }
                        }, contentAlignment = Alignment.Center) {
                        EggPic(eggKind, 150.dp)
                        Cracks(taps, Modifier.size(150.dp))
                    }
                } else {
                    Pic("egg_shell", Modifier.size(200.dp, 90.dp).graphicsLayer { alpha = 0.9f })
                    Box(Modifier.graphicsLayer { scaleX = reveal.value; scaleY = reveal.value; alpha = reveal.value; transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 1f) }) {
                        CreaturePic(c, 200.dp, pose = Pose.MORNING)
                    }
                }
            }
            if (taps < 3) {
                Spacer(Modifier.height(20.dp))
                Text(tr("Коснитесь яйца", "Tap the egg"), style = T.h3.copy(color = C.night))
                Text(tr("Ещё ${3 - taps}", "${3 - taps} more"), style = T.small.copy(color = C.night))
                return@Column
            }
            Spacer(Modifier.height(10.dp))
            Column(Modifier.fillMaxWidth().weight(1f).velvet(22.dp).padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (renaming) {
                        Field(name, { name = it }, tr("Имя", "Name"), Modifier.weight(1f), onDone = { store.rename(c.id, name); renaming = false })
                    } else {
                        Text(c.name, style = T.big, modifier = Modifier.weight(1f))
                        Round(Ic.PEN, size = 38.dp) { renaming = true }
                    }
                }
                Text("${c.sp.name} · ${c.sp.family.title}", style = T.small)
                Text(r.why, style = T.italic, modifier = Modifier.padding(top = 6.dp))
                Wrap(Modifier.padding(top = 8.dp), gap = 6.dp) {
                    Tag(Trait.of(c.trait).title)
                    Tag(tr("Дар: ", "Gift: ") + c.sp.gift.title)
                    r.festival?.let { Tag(it.title, true) }
                }
                Spacer(Modifier.height(10.dp))
                // the little ones hatched under sitting residents (#29)
                for ((baby, sitter) in r.brood) Row(Modifier.fillMaxWidth().padding(bottom = 6.dp).clip(RoundedCornerShape(14.dp)).background(Color(0x1FD4C2F5)).padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    CreaturePic(baby, 54.dp, breathe = false)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(tr("Ещё один малыш: ", "One more little one: ") + baby.name, style = T.uiM.copy(color = C.silver))
                        Text(baby.sp.name + (w.creature(sitter)?.let { tr(" · наседка: ", " · hatched by ") + it.name } ?: ""), style = T.tiny.copy(color = C.cream))
                    }
                }
                for (line in news(w, r).take(if (r.brood.isEmpty()) 5 else 4)) {
                    Row(Modifier.padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(line.first, C.cream, 18.dp)
                        Spacer(Modifier.width(10.dp))
                        Text(line.second, style = T.small.copy(color = C.cream))
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Btn(tr("В гнездо", "To the nest"), Modifier.fillMaxWidth()) {
                if (renaming) store.rename(c.id, name)
                Ui.report = null
                Ui.home()
            }
            app.nightnest.ui.kit.Link(tr("Отправить открытку", "Send a postcard"), Modifier.align(Alignment.CenterHorizontally).padding(top = 8.dp)) {
                if (renaming) store.rename(c.id, name)
                Ui.postcard = app.nightnest.share.Card.Post.Of(c.id)
            }
        }
    }
}

@Composable
private fun Tag(text: String, rare: Boolean = false) {
    Text(text, style = T.tiny.copy(color = if (rare) C.night else C.cream),
        modifier = Modifier.clip(RoundedCornerShape(12.dp)).background(if (rare) C.silver else Color(0x33FFFFFF))
            .border(1.dp, if (rare) C.moonlight else C.edge, RoundedCornerShape(12.dp)).padding(horizontal = 10.dp, vertical = 5.dp))
}

/** The morning's other news, most important first. */
private fun news(w: World, r: app.nightnest.domain.Report): List<Pair<Ic, String>> = buildList {
    r.great?.let { add(Ic.STAR to tr("Яйцо года проснулось: ${it.sp.ru}!", "The egg of the year woke: ${it.sp.en}!")) }
    r.guest?.let { add(Ic.HOME to tr("Гость недели остался: ${it.sp.ru}", "This week's guest stayed: ${it.sp.en}")) }
    if (r.comeback) add(Ic.HOME to tr("С возвращением! Гнездо ждало – в корзине яйцо странника.", "Welcome back! The nest waited – a wanderer's egg is in the basket."))
    for (id in r.stars) Constellations.of(id)?.let { add(Ic.SKY to tr("Зажглось созвездие «${it.ru}»", "A constellation lit up: ${it.en}")) }
    for ((id, stage) in r.grew) w.creature(id)?.let {
        add(Ic.MOON to when (stage) { 1 -> tr("${it.name} подрастает", "${it.name} is growing up"); else -> tr("${it.name} – теперь взрослый жилец", "${it.name} is grown up now") })
    }
    for (e in w.eggs) w.creature(e.sitter)?.let { add(Ic.EGG to tr("${it.name} греет яйцо: ", "${it.name} warms an egg: ") + app.nightnest.ui.book.nightsLeft(e)) }
    r.isle?.let { add(Ic.ISLES to tr("Появился остров: ${it.ru.lowercase()}", "A new island: ${it.en.lowercase()}")) }
    if (r.fogBefore - r.fogAfter > 0.1f) add(Ic.SUN to tr("Туман над гнездом редеет", "The fog over the nest is thinning"))
    if (w.warmth > 0 && r.great == null && w.warmth % 50 == 0) add(Ic.EGG to tr("Яйцо года: ${w.warmth} из ${Engine.GREAT_NIGHTS}", "Egg of the year: ${w.warmth} of ${Engine.GREAT_NIGHTS}"))
}

/** Cracks spreading over the egg with each tap. */
@Composable
private fun Cracks(n: Int, modifier: Modifier) {
    if (n == 0) return
    Canvas(modifier) {
        val c = Color(0xFF4A3A2A)
        val w = size.width; val h = size.height
        val paths = listOf(
            listOf(.50f to .30f, .45f to .40f, .53f to .47f, .47f to .55f),
            listOf(.47f to .55f, .38f to .58f, .33f to .66f),
            listOf(.53f to .47f, .62f to .50f, .66f to .58f, .60f to .64f),
        )
        for (p in paths.take(n)) for (i in 0 until p.size - 1) {
            drawLine(c, Offset(p[i].first * w, p[i].second * h), Offset(p[i + 1].first * w, p[i + 1].second * h), 3.5f, StrokeCap.Round)
        }
    }
}

/** Woken in the night (#16): how often, how long awake in all, whether you got up. */
@Composable
fun WakingBlock(wakings: Int, awake: Int, up: Boolean, onWakings: (Int) -> Unit, onAwake: (Int) -> Unit, onUp: (Boolean) -> Unit) {
    Text(tr("Просыпались ночью?", "Woke in the night?"), style = T.small, modifier = Modifier.padding(top = 10.dp, bottom = 6.dp))
    Wrap(gap = 6.dp) {
        for ((k, t) in listOf(0 to tr("Нет", "No"), 1 to tr("Раз", "Once"), 2 to tr("Два раза", "Twice"), 3 to tr("Чаще", "More"))) Chip(t, wakings == k) { onWakings(k) }
    }
    if (wakings > 0) {
        Text(tr("Сколько не спали в сумме?", "How long were you awake in all?"), style = T.small, modifier = Modifier.padding(top = 8.dp, bottom = 6.dp))
        Wrap(gap = 6.dp) {
            for (m in app.nightnest.domain.Sleep.AWAKE) Chip(app.nightnest.domain.Sleep.awakeTitle(m), awake == m) { onAwake(m) }
            Chip(tr("Вставали, что-то делали", "Got up and did something"), up) { onUp(!up) }
        }
    }
}

/** How long it took to fall asleep: a few rough answers; a second tap takes the answer back. */
@Composable
fun LatencyChips(value: Int, onChange: (Int) -> Unit) {
    Wrap(gap = 6.dp) { for (m in Latency.CHOICES) Chip(Latency.title(m), value == m) { onChange(if (value == m) Latency.NONE else m) } }
}

/** What else touched the night: the usual things, your own words, and a way to add more. */
@Composable
fun FactorChips(store: Store, w: World, chosen: List<String>, onChange: (List<String>) -> Unit) {
    fun flip(k: String) = onChange(if (k in chosen) chosen - k else chosen + k)
    val own = (w.settings.ownFactors + chosen.filter { Own.isOwn(it) }).distinct()
    val goodOwn = w.settings.goodFactors
    // what helps, then what gets in the way (#17); each takes your own
    for (good in listOf(true, false)) {
        Text(if (good) tr("Помогало", "Helped") else tr("Мешало", "Got in the way"), style = T.tiny.copy(color = C.silver), modifier = Modifier.padding(top = 4.dp, bottom = 4.dp))
        Wrap(gap = 6.dp) {
            for (f in Factor.entries.filter { it.good == good }) Chip(f.title, f.name in chosen) { flip(f.name) }
            for (k in own.filter { (it in goodOwn) == good }) Chip(Own.text(k), k in chosen) { flip(k) }
            AddChip(tr("своё", "your own"), if (good) tr("Например, медитация", "E.g. meditation") else tr("Например, температура", "E.g. a fever")) { t ->
                store.addOwnFactor(t, good)?.let { if (it !in chosen) onChange(chosen + it) }
            }
        }
    }
}

/** The factors folded under one line, so a calm morning stays short; opened by itself after a poor night. */
@Composable
private fun FactorBlock(store: Store, w: World, chosen: List<String>, open: Boolean, onChange: (List<String>) -> Unit) {
    var shown by remember { mutableStateOf(false) }
    val on = shown || open || chosen.isNotEmpty()
    Row(
        Modifier.fillMaxWidth().padding(top = 8.dp).clip(RoundedCornerShape(12.dp)).clickable { shown = !on }.padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(tr("Что-то ещё повлияло на сон?", "Did anything else touch the night?"), style = T.small, modifier = Modifier.weight(1f))
        Text(if (on) "▴" else "▾", style = T.small)
    }
    if (on) {
        Text(tr("И хорошее, и плохое: прогулка, тёплый душ или, скажем, температура. В статистике будет видно, что помогает спать, а что мешает.",
            "The good and the bad: a walk, a warm shower or, say, a fever. The statistics will show what helps you sleep and what gets in the way."), style = T.tiny, modifier = Modifier.padding(bottom = 6.dp))
        FactorChips(store, w, chosen, onChange)
    }
}
