package app.nightnest.ui.nest

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.nightnest.data.Store
import app.nightnest.domain.Bestiary
import app.nightnest.domain.Creature
import app.nightnest.domain.Decor
import app.nightnest.domain.Engine
import app.nightnest.domain.Family
import app.nightnest.domain.Gift
import app.nightnest.domain.Moon
import app.nightnest.domain.Places
import app.nightnest.domain.Season
import app.nightnest.domain.World
import app.nightnest.domain.date
import app.nightnest.domain.tr
import app.nightnest.domain.weekday
import app.nightnest.ui.Screen
import app.nightnest.ui.Ui
import app.nightnest.ui.kit.Btn
import app.nightnest.ui.kit.C
import app.nightnest.ui.kit.Chip
import app.nightnest.ui.kit.CreaturePic
import app.nightnest.ui.kit.Critter
import app.nightnest.ui.kit.EggPic
import app.nightnest.ui.kit.Help
import app.nightnest.ui.kit.Ic
import app.nightnest.ui.kit.Link
import app.nightnest.ui.kit.DreamEditor
import app.nightnest.ui.evening.NightWake
import app.nightnest.ui.kit.MoonPhase
import app.nightnest.ui.kit.Pic
import app.nightnest.ui.kit.Pose
import app.nightnest.ui.kit.Round
import app.nightnest.ui.kit.Scene
import app.nightnest.ui.kit.SceneScope
import app.nightnest.ui.kit.Sheet
import app.nightnest.ui.kit.Still
import app.nightnest.ui.kit.T
import app.nightnest.ui.kit.Tool
import app.nightnest.ui.kit.velvet
import java.time.LocalTime

/** Where the nest is on each season's picture: the centre of its hollow and where feet rest (fractions of the picture). */
object Spots {
    val nest = mapOf("spring" to (.45f to .47f), "summer" to (.47f to .44f), "autumn" to (.45f to .42f), "winter" to (.46f to .435f))
    /** Up to three sit in the nest side by side, [APART] of the bowl's half width from each other; the rest of the residents sleep in the hollow of the tree. */
    val seats = mapOf(1 to listOf(0f), 2 to listOf(-.6f, .6f), 3 to listOf(0f, -1f, 1f))
    /** The fewer sit in sight, the bigger they are (#26): a grown one's size as a part of the picture's width. */
    val sitter = mapOf(1 to .24f, 2 to .20f, 3 to .16f)
    /** The bowl's inner front edge on each picture: centre x, half width, y at its ends and in the middle (#13). */
    val bowl = mapOf(
        "spring" to listOf(.455f, .19f, .465f, .515f),
        "summer" to listOf(.46f, .20f, .44f, .485f),
        "autumn" to listOf(.465f, .18f, .415f, .45f),
        "winter" to listOf(.46f, .17f, .445f, .472f),
    )
    /** How deep the sitters sink behind the front edge, as a part of the picture's height. */
    const val SINK = .016f
    const val APART = .64f
    val moon = .80f to .165f
}

@Composable
fun NestScreen(store: Store, w: World) {
    val today = store.today()
    val season = Season.of(today).key
    val sitting = Engine.sitting(w)
    val now = LocalTime.now()
    val dayTime = now.hour in 9..17
    val fog = Engine.fog(w, today)
    val ev = w.evening
    val sleeping = ev != null && ev.bed > 0
    // No night yet today and not tucked in: the morning may be due (bed was forgotten), or the night may not have begun.
    // Before seven, with no «Time for bed», going to bed comes first; after it, the morning. The other stays a link.
    val open = w.night(today) == null && !sleeping && now.hour in 4..17
    val morningFirst = sleeping || open && ev == null && now.hour >= 7
    val years = Engine.years(w, today)
    // this morning is written but without a dream: it can still be added once it comes back (#15)
    val todayNight = w.night(today)
    // and once written, another dream remembered later goes under it (#21)
    val dreamLater = todayNight != null && !sleeping
    var dreamOpen by remember { mutableStateOf(false) }
    var nightOpen by remember { mutableStateOf(false) }

    Box(Modifier.fillMaxSize()) {
        Scene("nest_$season") {
            Centre(Spots.moon.first, Spots.moon.second, 84.dp) { MoonPhase(Moon.phase(today), Modifier.size(84.dp)) }
            val (nx, ny) = Spots.nest.getValue(season)
            Sitters(season, sitting, today, asleep = { sleeping || dayTime && it > 0 }) { c -> Ui.look(c.id, (sitting + Engine.residents(w)).map { it.id }.distinct()) }
            // tonight's egg rests in front, on the rim
            val eggKind = ev?.egg?.let { id -> w.eggs.firstOrNull { it.id == id }?.kind } ?: if (ev != null) "plain" else null
            if (eggKind != null) At(nx, ny + .025f, 40.dp) { EggPic(eggKind, 40.dp) }
            FogLayer(fog)
        }
        // the ground under the buttons darkens a little, so they don't sit on top of the picture
        Box(Modifier.fillMaxWidth().fillMaxSize(0.30f).align(Alignment.BottomCenter)
            .background(Brush.verticalGradient(listOf(Color.Transparent, C.night.copy(alpha = 0.55f), C.night.copy(alpha = 0.85f)))))

        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 14.dp, vertical = 8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Round(Ic.CALENDAR) { Ui.go(Screen.Chronicle) }
                Spacer(Modifier.width(8.dp))
                // the date, and under it the week's sleep: a tap opens the statistics
                val week = w.nights.filter { it.day > today - 7 }
                Column(Modifier.weight(1f).velvet(18.dp).clickable { Ui.skyTab = 1; Ui.go(Screen.Sky) }.padding(horizontal = 12.dp, vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("${weekday(today)}, ${date(today, today)}", style = T.uiM, maxLines = 1)
                    if (week.isNotEmpty()) Text(tr("Сон за неделю: ", "This week: ") + app.nightnest.domain.dur(week.map { it.minutes }.average().toInt()) + tr(" в среднем ›", " a night ›"), style = T.tiny.copy(color = C.silver), maxLines = 1)
                    else Text(Moon.name(today) + (if (years > 0) tr(" · гнезду ", " · nest ") + app.nightnest.domain.years(years) else ""), style = T.tiny, maxLines = 1)
                }
                Spacer(Modifier.width(8.dp))
                Round(Ic.HELP) { Help.open = true }
                Spacer(Modifier.width(6.dp))
                Round(Ic.GEAR) { Ui.go(Screen.Settings) }
            }
            Spacer(Modifier.height(8.dp))
            app.nightnest.ui.kit.Tip("nest", tr("Вечером нажмите «Укладываться», утром – «Доброе утро»: из яйца кто-то вылупится. Нажмите на жильца, чтобы узнать о нём.", "In the evening tap «Time for bed», in the morning «Good morning» – someone hatches. Tap a resident to learn about it."))
            News(w, fog)
            Spacer(Modifier.weight(1f))
            val main = if (morningFirst) tr("Доброе утро", "Good morning") else tr("Укладываться", "Time for bed")
            Btn(main, Modifier.fillMaxWidth().padding(horizontal = 24.dp)) {
                Ui.go(if (morningFirst) Screen.Morning else Screen.Evening)
            }
            if (dreamLater && !open) Link(
                if (todayNight!!.dream.isBlank()) tr("Вспомнился сон? Записать", "Remembered the dream? Write it down") else tr("Вспомнился ещё сон? Дописать", "Another dream came back? Add it"),
                Modifier.align(Alignment.CenterHorizontally),
            ) { dreamOpen = true }
            else if (open) {
                val other = if (morningFirst) tr("Ещё не ложились? Укладываться", "Not in bed yet? Time for bed")
                    else tr("Уже проснулись? Доброе утро", "Already up? Good morning")
                Link(other, Modifier.align(Alignment.CenterHorizontally)) {
                    Ui.go(if (morningFirst) Screen.Evening else Screen.Morning)
                }
            } else if (sleeping) {
                // the dreams jotted tonight are safe: a little light says so (#21)
                val jotted = ev!!.jotted.size
                if (jotted > 0) Row(
                    Modifier.align(Alignment.CenterHorizontally).padding(top = 8.dp).clip(androidx.compose.foundation.shape.RoundedCornerShape(14.dp))
                        .background(Color(0x991A1640)).padding(horizontal = 12.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(8.dp).clip(androidx.compose.foundation.shape.CircleShape).background(C.lamp))
                    Spacer(Modifier.width(7.dp))
                    Text(if (jotted == 1) tr("Сон записан, утром он будет на месте", "Dream saved, waiting for the morning")
                        else tr("Записано снов за ночь: $jotted", "Dreams saved tonight: $jotted"), style = T.tiny.copy(color = C.cream))
                }
                Link(tr("Проснулись ночью? Записать", "Woke in the night? Note it"), Modifier.align(Alignment.CenterHorizontally)) {
                    store.nightWake(); nightOpen = true
                }
            } else Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                Tool(Ic.BOOK, tr("Книга", "Book")) { Ui.go(Screen.Book) }
                Tool(Ic.ISLES, tr("Сны", "Dreams")) { Ui.go(Screen.Isles) }
                Tool(Ic.NAP, tr("Дрёма", "Nap")) { Ui.napOpen = true }
                Tool(Ic.MAP, tr("Карта", "Map"), badge = w.returns.isNotEmpty()) { if (w.returns.isNotEmpty()) Ui.returnOpen = true else Ui.go(Screen.Map) }
                Tool(Ic.SKY, tr("Небо", "Sky")) { Ui.skyTab = 0; Ui.go(Screen.Sky) }
            }
        }
        NightWake(store, w, nightOpen) { nightOpen = false }
        if (todayNight != null) DreamEditor(dreamOpen, todayNight.dream.let { if (it.isBlank()) it else it + "\n\n" }, todayNight.tags, todayNight.lucid, todayNight.mood,
            remember { app.nightnest.domain.Tags.known(w) }, { dreamOpen = false }) { d, tg, l, md ->
            store.editNight(todayNight.copy(dream = d, tags = tg, lucid = l, mood = md, noDream = todayNight.noDream && d.isBlank()))
        }
    }
}

/** Those in sight, sitting in the bowl of the nest behind its front edge; [asleep] by seat, 0 being the middle one. */
@Composable
fun SceneScope.Sitters(season: String, sitting: List<app.nightnest.domain.Creature>, today: Long, asleep: (Int) -> Boolean, onTap: (app.nightnest.domain.Creature) -> Unit) {
    // the middle seat first, then left and right; the favourite takes the middle
    // sizes follow the nest on the picture, so three always fit side by side; the favourite sits in the middle, drawn last
    val full = w(Spots.sitter[sitting.size] ?: .165f)
    val (bx, brx, bside, bbottom) = Spots.bowl.getValue(season)
    for (i in sitting.indices.reversed()) {
        val c = sitting[i]
        val size = full * stageScale(c.stage)
        val pose = if (asleep(i)) Pose.ASLEEP else Pose.of(c)
        // feet a little below the bowl's front edge, so the rim hides them and they sit in, not on, the nest
        val fx = bx + Spots.seats.getValue(sitting.size)[i] * brx * Spots.APART
        At(fx, rim(fx, bx, brx, bside, bbottom) + Spots.SINK, size) {
            Box(Modifier.clickable(remember { MutableInteractionSource() }, null) { onTap(c) }) {
                CreaturePic(c, size, pose = pose, today = today)
            }
        }
    }
    Front("nest_$season", bx, brx, bside + .004f, bbottom + .004f)
}

/** Little ones are smaller, but not so small that they get lost in the nest (#26). */
fun stageScale(stage: Int) = when (stage) { 0 -> 0.78f; 1 -> 0.9f; else -> 1f }

/** Lines over the nest: who came back, who's visiting, the fog. At most two, so the scene stays clear. */
@Composable
private fun News(w: World, fog: Float) {
    val lines = buildList<Pair<String, () -> Unit>> {
        if (w.napStart > 0) add(tr("Дрёма идёт – нажмите, когда проснётесь", "Napping – tap when you wake up") to { Ui.napOpen = true })
        w.returns.firstOrNull()?.let { r ->
            val c = w.creature(r.creature)
            if (c != null) add(tr("${c.name} снова дома: ${Places.of(r.place).ru}", "${c.name} is back from ${Places.of(r.place).en}") to { Ui.returnOpen = true })
        }
        val g = w.guest
        if (g != null && !g.stayed) {
            val need = if (Gift.GUEST in Engine.gifts(w)) 2 else 3
            val got = w.nights.count { it.day >= g.week && Engine.facts(it, w.settings).regular }
            add(tr("В гостях ${Bestiary.of(g.species).ru}: ровных ночей $got из $need", "${Bestiary.of(g.species).en} is visiting: steady nights $got of $need") to { Ui.species = g.species })
        }
        val left = Engine.GREAT_NIGHTS - w.warmth
        if (left in 1..14) add(tr("Яйцо года вот-вот проклюнется: ещё ${app.nightnest.domain.nights(left)}", "The egg of the year is about to hatch: ${app.nightnest.domain.nights(left)} to go") to {})
        if (fog > 0.25f) add(tr("Над гнездом туман: недосып за неделю", "Fog over the nest: a week of missed sleep") to {
            Ui.toast = tr("Туман поднимается от недосыпа за неделю. Пара хороших ночей его разгонит.", "Fog rises from a week of missed sleep. A couple of good nights clear it.")
        })
    }
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        for ((text, act) in lines.take(2)) {
            Text(text, style = T.small.copy(color = C.cream), maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(max = 360.dp).velvet(16.dp).clickable(onClick = act).padding(horizontal = 14.dp, vertical = 7.dp))
        }
    }
}

@Composable
private fun FogLayer(fog: Float) {
    if (fog <= 0.02f) return
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0f to Color.Transparent, 0.45f to Color(0x55B8C2D8).copy(alpha = 0.5f * fog), 1f to Color(0xCCB8C2D8).copy(alpha = 0.85f * fog))))
}

/** The egg of the year: a pearly egg with a thin ring of the nights it has been warmed. */
@Composable
fun GreatEgg(warmth: Int, modifier: Modifier, size: Dp = 64.dp) {
    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(size)) {
            drawArc(Color(0x33F7F0E6), -90f, 360f, false, style = androidx.compose.ui.graphics.drawscope.Stroke(3.dp.toPx()))
            drawArc(C.lamp, -90f, 360f * warmth / Engine.GREAT_NIGHTS.toFloat(), false, style = androidx.compose.ui.graphics.drawscope.Stroke(3.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round))
        }
        EggPic("great", size * 0.72f)
    }
}

// ——— the nap ———

@Composable
fun BoxScope.NapSheet(store: Store) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val w = store.now()
    var min by remember { mutableIntStateOf(20) }
    Sheet(Ui.napOpen, { Ui.napOpen = false }) {
        if (w.napStart > 0) {
            // a nap is going on
            var nowMs by remember { androidx.compose.runtime.mutableLongStateOf(System.currentTimeMillis()) }
            androidx.compose.runtime.LaunchedEffect(Unit) { while (true) { kotlinx.coroutines.delay(15_000); nowMs = System.currentTimeMillis() } }
            val gone = ((nowMs - w.napStart) / 60_000L).toInt()
            Text(tr("Дрёма идёт", "Napping"), style = T.title)
            Text(tr("Прошло $gone мин из ${w.napMin}. Будильник стоит в часах телефона.", "$gone of ${w.napMin} min. The alarm is set in the phone's clock."), style = T.small)
            Spacer(Modifier.height(16.dp))
            Btn(tr("Дрёма закончилась", "I'm awake"), Modifier.fillMaxWidth()) {
                val egg = store.endNap()
                Ui.napOpen = false
                Ui.toast = if (egg != null) tr("Дрёма принесла яйцо дремотника! Оно ждёт в корзинке: вечером, нажав «Укладываться», выберите его – и утром вылупится дремотник.", "The nap brought a dozer egg! It waits in the basket: in the evening, after «Time for bed», pick it – and a dozer hatches in the morning.") else tr("Дремотники в гнезде подросли.", "The dozers in the nest grew a little.")
            }
            app.nightnest.ui.kit.Link(tr("Не получилось уснуть", "Couldn't fall asleep"), Modifier.align(Alignment.CenterHorizontally).padding(top = 10.dp)) {
                store.cancelNap(); Ui.napOpen = false
            }
            return@Sheet
        }
        Text(tr("Вздремнуть", "A nap"), style = T.title)
        Text(tr("Поставьте таймер – телефон разбудит. Дремотники растут от дневного сна, а каждая третья дрёма приносит их яйцо.", "Set a timer and the phone will wake you. Dozers grow from naps, and every third nap brings their egg."), style = T.small)
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (m in listOf(10, 20, 30, 45, 60, 90)) Chip(if (m < 60) "$m" else "${m / 60}${if (m % 60 == 30) ",5" else ""} ${tr("ч", "h")}", min == m, Modifier.weight(1f)) { min = m }
        }
        Text(tr("минут", "minutes"), style = T.tiny, modifier = Modifier.padding(top = 4.dp))
        Spacer(Modifier.height(16.dp))
        Btn(tr("Засыпаю", "Going to sleep"), Modifier.fillMaxWidth()) {
            val set = runCatching {
                ctx.startActivity(android.content.Intent(android.provider.AlarmClock.ACTION_SET_TIMER)
                    .putExtra(android.provider.AlarmClock.EXTRA_LENGTH, min * 60)
                    .putExtra(android.provider.AlarmClock.EXTRA_MESSAGE, tr("Дрёма окончена", "Nap's over"))
                    .putExtra(android.provider.AlarmClock.EXTRA_SKIP_UI, true)
                    .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK))
            }.isSuccess
            store.startNap(min)
            Ui.napOpen = false
            Ui.toast = if (set) tr("Таймер на $min мин. Сладкой дрёмы!", "Timer set for $min min. Sweet nap!")
            else tr("Не вышло поставить таймер – заведите будильник сами.", "Couldn't set a timer – please set an alarm yourself.")
        }
        app.nightnest.ui.kit.Link(tr("Дрёма уже была – просто записать", "Already napped – just log it"), Modifier.align(Alignment.CenterHorizontally).padding(top = 10.dp)) {
            val egg = store.nap(min)
            Ui.napOpen = false
            Ui.toast = if (egg != null) tr("Дрёма принесла яйцо дремотника! Оно ждёт в корзинке: вечером, нажав «Укладываться», выберите его – и утром вылупится дремотник.", "The nap brought a dozer egg! It waits in the basket: in the evening, after «Time for bed», pick it – and a dozer hatches in the morning.") else tr("Дремотники в гнезде подросли.", "The dozers in the nest grew a little.")
        }
    }
}

// ——— a traveller back home ———

@Composable
fun BoxScope.ReturnSheet(w: World, store: Store) {
    val r = w.returns.firstOrNull()
    Sheet(Ui.returnOpen && r != null, { Ui.returnOpen = false }) {
        if (r == null) return@Sheet
        val c: Creature? = w.creature(r.creature)
        val p = Places.of(r.place)
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (c != null) Critter(c.species, Pose.TRAVEL, 96.dp, colour = app.nightnest.domain.Colour.of(c.colour))
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(tr("${c?.name ?: "Путник"} снова дома", "${c?.name ?: "A traveller"} is back"), style = T.title)
                Text(tr("Странствие: ${p.ru}", "Journey: ${p.en}"), style = T.small)
            }
        }
        Spacer(Modifier.height(10.dp))
        val card = w.cards.lastOrNull { it.place == r.place && it.by == r.creature && it.day == r.day }
        if (card != null) app.nightnest.ui.book.PostcardView(w, card)
        else Pic("postcard_${p.index}", Modifier.fillMaxWidth().height(170.dp).velvet(12.dp), scale = androidx.compose.ui.layout.ContentScale.Crop)
        Spacer(Modifier.height(10.dp))
        Text(tr("Что принесено:", "Brought home:"), style = T.small)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 6.dp)) {
            for (f in r.finds) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(88.dp)) {
                    when (f.kind) {
                        "decor" -> Pic("decor_${f.value}", Modifier.size(52.dp))
                        "egg" -> EggPic(f.value, 52.dp)
                        else -> app.nightnest.ui.kit.Icon(Ic.SHARE, C.cream, 34.dp)
                    }
                    val label = when (f.kind) {
                        "decor" -> Decor.all[f.value.toInt()].name
                        "egg" -> if (f.value == "wander") tr("Яйцо странника", "Wanderer's egg") else tr("Яйцо: ", "Egg: ") + Family.of(f.value).title
                        else -> tr("Открытка", "Postcard")
                    }
                    Text(label, style = T.tiny, textAlign = TextAlign.Center, maxLines = 2)
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Btn(tr("Встретить", "Welcome home"), Modifier.fillMaxWidth()) {
            store.greet(r)
            if (w.returns.size <= 1) Ui.returnOpen = false
        }
    }
}
