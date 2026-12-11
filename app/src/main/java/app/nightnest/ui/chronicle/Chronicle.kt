package app.nightnest.ui.chronicle

import app.nightnest.ui.kit.DreamEditor
import app.nightnest.ui.kit.DreamBookSheet
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.nightnest.data.Store
import app.nightnest.domain.Engine
import app.nightnest.domain.Lang
import app.nightnest.domain.Night
import app.nightnest.domain.Settings
import app.nightnest.domain.WD_SHORT
import app.nightnest.domain.WD_SHORT_EN
import app.nightnest.domain.World
import app.nightnest.domain.date
import app.nightnest.domain.dreamsN
import app.nightnest.domain.dur
import app.nightnest.domain.hm
import app.nightnest.domain.monthName
import app.nightnest.domain.nights
import app.nightnest.domain.tr
import app.nightnest.ui.Ui
import app.nightnest.ui.kit.Btn
import app.nightnest.ui.kit.C
import app.nightnest.ui.kit.Chip
import app.nightnest.ui.kit.Ghost
import app.nightnest.ui.kit.Icon
import app.nightnest.ui.kit.Ic
import app.nightnest.ui.kit.Link
import app.nightnest.ui.kit.Pic
import app.nightnest.ui.kit.Round
import app.nightnest.ui.kit.Sheet
import app.nightnest.ui.kit.T
import app.nightnest.ui.kit.TimeDialog
import app.nightnest.ui.kit.TopBar
import app.nightnest.ui.kit.Wrap
import app.nightnest.ui.kit.ink
import app.nightnest.ui.morning.FactorChips
import app.nightnest.ui.morning.LatencyChips
import app.nightnest.ui.morning.QUALITY
import app.nightnest.domain.Latency
import java.time.LocalDate
import java.time.YearMonth

/** Averages of a run of nights: bedtime, wake, length, steady share. */
class Summary(nights: List<Night>, s: Settings) {
    val n = nights.size
    val bed = if (n == 0) 0 else nights.map { Engine.eve(Engine.clock(it.bed)) }.average().toInt()
    val wake = if (n == 0) 0 else nights.map { Engine.clock(it.wake) }.average().toInt()
    val length = if (n == 0) 0 else nights.map { it.minutes }.average().toInt()
    val steady = nights.count { Engine.facts(it, s).regular }
    val dreams = nights.count { it.dream.isNotBlank() }
}

/** The chronicle: a moon calendar of the nights, the month in three lines, and the same month a year ago. */
@Composable
fun ChronicleScreen(store: Store, w: World) {
    val today = store.today()
    var ym by remember { mutableStateOf(YearMonth.from(LocalDate.ofEpochDay(today))) }
    var openDay by remember { mutableLongStateOf(Long.MIN_VALUE) }
    var yearsOpen by remember { mutableStateOf(false) }
    val byDay = remember(w.nights) { w.nights.associateBy { it.day } }
    val first = ym.atDay(1).toEpochDay()
    val last = ym.atEndOfMonth().toEpochDay()
    val month = w.nights.filter { it.day in first..last }
    val ago = ym.minusYears(1)
    val lastYear = w.nights.filter { it.day in ago.atDay(1).toEpochDay()..ago.atEndOfMonth().toEpochDay() }
    val sum = Summary(month, w.settings)
    val prev = Summary(lastYear, w.settings)

    Box(Modifier.fillMaxSize()) {
        Pic("bg_book", Modifier.fillMaxSize(), scale = ContentScale.Crop)
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 18.dp, vertical = 8.dp)) {
            TopBar(tr("Летопись", "Chronicle"), tr("Всего ", "In all ") + nights(w.nights.size), onPaper = true,
                right = { app.nightnest.ui.kit.Chip(tr("Статистика", "Statistics"), true, onPaper = true) { Ui.skyTab = 1; Ui.go(app.nightnest.ui.Screen.Sky) } }) { Ui.back() }
            app.nightnest.ui.kit.Tip("chronicle", app.nightnest.domain.tr("Кружок – ночь: цвет – как спалось, обводка – легли вовремя. Нажмите на день, чтобы поправить или добавить ночь.", "A circle is a night: colour – how you slept, a ring – to bed on time. Tap a day to fix or add a night."), onPaper = true)
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 6.dp)) {
                Round(Ic.LEFT, size = 38.dp) { ym = ym.minusMonths(1) }
                Text("${monthName(ym.monthValue)} ${ym.year}", style = T.title.ink(), textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
                Round(Ic.RIGHT, size = 38.dp) { if (ym < YearMonth.from(LocalDate.ofEpochDay(today))) ym = ym.plusMonths(1) }
            }
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth()) {
                for (d in if (Lang.ru) WD_SHORT else WD_SHORT_EN) Text(d, style = T.tiny.ink(C.ink2), textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
            }
            val lead = ym.atDay(1).dayOfWeek.value - 1
            val cells = lead + ym.lengthOfMonth()
            for (row in 0 until (cells + 6) / 7) {
                Row(Modifier.fillMaxWidth()) {
                    for (col in 0..6) {
                        val i = row * 7 + col - lead
                        Box(Modifier.weight(1f).aspectRatio(1f), contentAlignment = Alignment.Center) {
                            if (i in 0 until ym.lengthOfMonth()) {
                                val day = first + i
                                DayCell(day, byDay[day], day == today, day <= today, w.settings) { if (day <= today) openDay = day }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            if (sum.n == 0) Text(tr("В этом месяце ночей не записано.", "No nights written this month."), style = T.italic.ink(C.ink2))
            else {
                Text(tr("Ложились в среднем в ${hm(sum.bed)}, вставали в ${hm(sum.wake)}.", "On average to bed at ${hm(sum.bed)}, up at ${hm(sum.wake)}."), style = T.body.ink())
                Text(tr("Спали ${dur(sum.length)}. Ровных ночей ${sum.steady} из ${sum.n}, ", "Slept ${dur(sum.length)}. Steady nights ${sum.steady} of ${sum.n}, ") + dreamsN(sum.dreams) + ".", style = T.body.ink())
            }
            if (prev.n > 0) Text(
                tr("Год назад: ложились в ${hm(prev.bed)}, спали ${dur(prev.length)}, ровных ночей ${prev.steady} из ${prev.n}.", "A year ago: to bed at ${hm(prev.bed)}, slept ${dur(prev.length)}, steady ${prev.steady} of ${prev.n}."),
                style = T.italic.ink(C.ink2), modifier = Modifier.padding(top = 6.dp),
            )
            Spacer(Modifier.weight(1f))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                Legend()
            }
            if (Engine.years(w, today) >= 1 || w.nights.size > 30) Link(tr("Годы гнезда", "Years of the nest"), Modifier.align(Alignment.CenterHorizontally), color = C.ink2) { yearsOpen = true }
        }
        NightSheet(w, store, openDay) { openDay = Long.MIN_VALUE }
        YearsSheet(w, yearsOpen) { yearsOpen = false }
    }
}

private fun qualityColour(q: Int) = when (q) { 1 -> Color(0xFF5E6E92); 2 -> Color(0xFF8C8FB0); 3 -> Color(0xFFC9B98E); 4 -> Color(0xFFE2B66C); else -> Color(0xFFE59A4E) }

@Composable
private fun DayCell(day: Long, n: Night?, isToday: Boolean, past: Boolean, s: Settings, onClick: () -> Unit) {
    Box(Modifier.fillMaxSize().padding(3.dp).clip(CircleShape).clickable(enabled = past, onClick = onClick), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val r = size.minDimension / 2 * 0.78f
            val c = Offset(size.width / 2, size.height / 2)
            if (n != null) {
                drawCircle(qualityColour(n.quality), r, c)
                if (Engine.facts(n, s).regular) drawCircle(Color(0xFF2E2A33), r + 3f, c, style = Stroke(2f))
                if (n.dream.isNotBlank()) drawCircle(Color(0xFF5E6E92), r * 0.22f, Offset(c.x + r * 0.7f, c.y - r * 0.7f))
            } else if (past) drawCircle(Color(0x449A8E7C), r, c, style = Stroke(1.5f))
            if (isToday) drawCircle(Color(0xFF8E7BC4), r + 6f, c, style = Stroke(2.5f))
        }
        Text("${LocalDate.ofEpochDay(day).dayOfMonth}", style = T.tiny.ink(if (n != null) C.ink else C.inkFaint))
    }
}

@Composable
private fun Legend() {
    Row(verticalAlignment = Alignment.CenterVertically) {
        for (q in 1..5) Box(Modifier.padding(horizontal = 2.dp).size(12.dp)) {
            Canvas(Modifier.fillMaxSize()) { drawCircle(qualityColour(q)) }
        }
        Spacer(Modifier.width(6.dp))
        Text(tr("от плохой ночи к чудесной · обведены ровные", "bad to wonderful · ringed are steady"), style = T.tiny.ink(C.ink2))
    }
}

/** A night: what was written, editable; or a past day with nothing written, to add. */
@Composable
private fun BoxScope.NightSheet(w: World, store: Store, day: Long, onClose: () -> Unit) {
    val open = day != Long.MIN_VALUE
    val n = if (open) w.night(day) else null
    var bed by remember(day) { mutableIntStateOf(n?.let { Engine.clock(it.bed) } ?: w.settings.bedMin) }
    var wake by remember(day) { mutableIntStateOf(n?.let { Engine.clock(it.wake) } ?: w.settings.wakeMin) }
    var quality by remember(day) { mutableIntStateOf(n?.quality ?: 3) }
    var latency by remember(day) { mutableIntStateOf(n?.latency ?: Latency.NONE) }
    var factors by remember(day) { mutableStateOf(n?.factors ?: emptyList()) }
    var wakings by remember(day) { mutableIntStateOf(n?.wakings ?: 0) }
    var awake by remember(day) { mutableIntStateOf(n?.awake ?: 0) }
    var up by remember(day) { mutableStateOf(n?.up ?: false) }
    var editing by remember(day) { mutableStateOf<String?>(null) }
    var confirmDelete by remember(day) { mutableStateOf(false) }
    var dreamEdit by remember(day) { mutableStateOf(false) }
    Sheet(open, onClose, scroll = true) {
        if (!open) return@Sheet
        Text(date(day) + if (n == null) tr(" – ночь не записана", " – no night written") else "", style = T.title)
        w.creature(n?.hatched ?: 0)?.let { Text(tr("В это утро вылупился жилец: ${it.name} (${it.sp.name})", "That morning ${it.name} hatched (${it.sp.name})"), style = T.small) }
        if (n != null && n.dream.isNotBlank()) Text(n.dream, style = T.italic, maxLines = 4, modifier = Modifier.padding(top = 6.dp))
        // the dream can be written or put right afterwards (#4)
        if (n != null) Link(if (n.dream.isBlank()) tr("Записать сон", "Write the dream") else tr("Изменить сон", "Edit the dream")) { dreamEdit = true }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Ghost(tr("Отбой ", "Bed ") + hm(bed), Modifier.weight(1f)) { editing = "bed" }
            Ghost(tr("Подъём ", "Up ") + hm(wake), Modifier.weight(1f)) { editing = "wake" }
        }
        Wrap(Modifier.padding(vertical = 10.dp), gap = 6.dp) { for (q in 1..5) Chip(QUALITY[q - 1], quality == q) { quality = q } }
        Text(tr("Как быстро уснули", "How soon you fell asleep"), style = T.small, modifier = Modifier.padding(bottom = 6.dp))
        LatencyChips(latency) { latency = it }
        app.nightnest.ui.morning.WakingBlock(wakings, awake, up, { wakings = it; if (it > 0 && awake == 0) awake = 5 }, { awake = it }, { up = it })
        Text(tr("Что повлияло на сон", "What touched the night"), style = T.small, modifier = Modifier.padding(top = 10.dp, bottom = 6.dp))
        FactorChips(store, w, factors) { factors = it }
        Spacer(Modifier.height(12.dp))
        val bedT = Engine.at(day - 1, 0) + Engine.eve(bed) * 60_000L
        val wakeT = Engine.at(day, wake)
        Btn(if (n == null) tr("Записать ночь", "Write the night") else tr("Сохранить", "Save"), Modifier.fillMaxWidth(), enabled = wakeT > bedT) {
            val aw = if (wakings > 0) awake else 0
            if (n == null) store.addPast(Night(day, bedT, wakeT, quality, source = "hand", latency = latency, factors = factors, wakings = wakings, awake = aw, up = wakings > 0 && up))
            else store.editNight(n.copy(bed = bedT, wake = wakeT, quality = quality, latency = latency, factors = factors, wakings = wakings, awake = aw, up = wakings > 0 && up))
            onClose()
        }
        if (n == null) Text(tr("Задним числом яйцо не вылупится, но ночь попадёт в летопись и созвездия.", "No egg hatches for a past night, but it counts in the chronicle and the constellations."), style = T.tiny, modifier = Modifier.padding(top = 8.dp))
        if (n != null) {
            if (!confirmDelete) Link(tr("Удалить запись", "Delete this night"), Modifier.align(Alignment.CenterHorizontally)) { confirmDelete = true }
            else Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 8.dp)) {
                Text(tr("Жилец останется в гнезде.", "The creature stays in the nest."), style = T.small, modifier = Modifier.weight(1f))
                Ghost(tr("Удалить", "Delete"), color = C.rose) { store.deleteNight(day); onClose() }
            }
        }
    }
    if (n != null) DreamEditor(dreamEdit, n.dream, n.tags, n.lucid, n.mood, remember(day) { app.nightnest.domain.Tags.known(w) }, { dreamEdit = false }) { d, tg, l, md ->
        store.editNight(n.copy(dream = d, tags = tg, lucid = l, mood = md))
    }
    editing?.let { which ->
        TimeDialog(if (which == "bed") tr("Во сколько легли", "Went to bed at") else tr("Во сколько встали", "Got up at"), if (which == "bed") bed else wake, { editing = null }) { m ->
            if (which == "bed") bed = m else wake = m
            editing = null
        }
    }
}

/** Each year of the nest in a few lines: how the sleep went and who came. */
@Composable
private fun BoxScope.YearsSheet(w: World, open: Boolean, onClose: () -> Unit) {
    Sheet(open, onClose, scroll = true) {
        Text(tr("Годы гнезда", "Years of the nest"), style = T.title)
        val byYear = w.nights.groupBy { LocalDate.ofEpochDay(it.day).year }.toSortedMap(compareByDescending { it })
        for ((y, list) in byYear) {
            val s = Summary(list, w.settings)
            val born = w.creatures.count { LocalDate.ofEpochDay(it.born).year == y }
            Column(Modifier.padding(vertical = 8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Ic.MOON, C.cream, 18.dp)
                    Spacer(Modifier.width(8.dp))
                    Text("$y", style = T.h3)
                }
                Text(tr("${nights(s.n)} · отбой в среднем в ${hm(s.bed)} · сон ${dur(s.length)}", "${nights(s.n)} · bed on average at ${hm(s.bed)} · sleep ${dur(s.length)}"), style = T.small.copy(color = C.cream))
                Text(tr("Ровных ночей ${s.steady * 100 / s.n.coerceAtLeast(1)}% · ", "Steady ${s.steady * 100 / s.n.coerceAtLeast(1)}% · ") + dreamsN(s.dreams) + tr(" · вылупилось $born", " · $born hatched"), style = T.small)
            }
        }
    }
}
