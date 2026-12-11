package app.nightnest.ui.chronicle

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.nightnest.data.Store
import app.nightnest.domain.Bestiary
import app.nightnest.domain.DreamTag
import app.nightnest.domain.Engine
import app.nightnest.domain.Family
import app.nightnest.domain.Night
import app.nightnest.domain.Latency
import app.nightnest.domain.Step
import app.nightnest.domain.factorTitle
import app.nightnest.domain.stepTitle
import app.nightnest.domain.World
import app.nightnest.domain.dreamsN
import app.nightnest.domain.dur
import app.nightnest.domain.hm
import app.nightnest.domain.hours
import app.nightnest.domain.monthName
import app.nightnest.domain.nights
import app.nightnest.domain.tr
import app.nightnest.ui.Ui
import app.nightnest.ui.kit.C
import app.nightnest.ui.kit.Chip
import app.nightnest.ui.kit.EggPic
import app.nightnest.ui.kit.MoonPhase
import app.nightnest.ui.kit.Pic
import app.nightnest.ui.kit.T
import app.nightnest.ui.kit.TopBar
import app.nightnest.ui.morning.QUALITY
import java.time.LocalDate
import kotlin.math.abs
import kotlin.math.roundToInt

/** One bar of a chart: its height, the short label under it and what a tap says about it. */
private class Bar(val value: Float, val label: String, val tell: String)

/** Numbers about the nights and the nest: a period to look at, then one small chart or a few lines per question. */
@Composable
fun StatsBody(store: Store, w: World) {
    val today = store.today()
    var period by remember { mutableIntStateOf(30) } // 30 days · 365 days · 0 = all
    val from = if (period == 0) Long.MIN_VALUE else today - period
    val ns = remember(w.nights, period) { w.nights.filter { it.day > from }.sortedBy { it.day } }
    val s = w.settings
    val facts = remember(ns, s) { ns.map { Engine.facts(it, s) } }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().padding(horizontal = 4.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                for ((p, n) in listOf(30 to tr("30 дней", "30 days"), 365 to tr("Год", "Year"), 0 to tr("Всё", "All"))) Chip(n, period == p) { period = p }
                Spacer(Modifier.weight(1f))
                if (ns.isNotEmpty()) app.nightnest.ui.kit.Round(app.nightnest.ui.kit.Ic.SHARE, size = 40.dp) { Ui.postcard = app.nightnest.share.Card.Post.Nights(period) }
            }
            if (ns.isEmpty()) {
                Text(tr("За это время ночей не записано.", "No nights written in this time."), style = T.italic, modifier = Modifier.padding(top = 30.dp))
                return@Column
            }
            LazyColumn(verticalArrangement = Arrangement.spacedBy(26.dp), modifier = Modifier.padding(top = 6.dp)) {
                // ——— the headline ———
                item {
                    val avg = ns.map { it.minutes }.average().toInt()
                    val bed = ns.map { Engine.eve(Engine.clock(it.bed)) }.average().toInt()
                    val wake = ns.map { Engine.clock(it.wake) }.average().toInt()
                    Column {
                        Text(tr("В среднем за ночь", "Average night"), style = T.small)
                        Text(dur(avg), style = T.big.copy(color = C.silver))
                        Text(tr("Норма – ", "Your target – ") + hours(s.target) + " · " + diff(avg - s.target), style = T.small)
                        Spacer(Modifier.height(12.dp))
                        Row {
                            Tile(tr("Отбой", "Bed"), hm(bed), Modifier.weight(1f))
                            Tile(tr("Подъём", "Up"), hm(wake), Modifier.weight(1f))
                            Tile(tr("Разброс отбоя", "Bedtime spread"), "±" + spread(ns) + tr(" мин", " min"), Modifier.weight(1f))
                        }
                    }
                }
                // ——— how long ———
                item {
                    Section(tr("Сколько вы спите", "How long you sleep"), tr("Пунктир – ваша норма. Нажмите на столбик.", "The dashed line is your target. Tap a bar."))
                    val bars = if (period == 30) ns.map { n ->
                        val d = LocalDate.ofEpochDay(n.day)
                        Bar(n.minutes.toFloat(), if (d.dayOfMonth % 5 == 0) "${d.dayOfMonth}" else "", "${d.dayOfMonth} ${app.nightnest.domain.MONTHS_OF[d.monthValue - 1].take(3)}: " + dur(n.minutes))
                    } else ns.groupBy { LocalDate.ofEpochDay(it.day).withDayOfMonth(1) }.toSortedMap().entries.toList().takeLast(24).map { (m, list) ->
                        val a = list.map { it.minutes }.average().toInt()
                        Bar(a.toFloat(), if (m.monthValue % 3 == 1) monthName(m.monthValue).take(3) else "", monthName(m.monthValue) + " ${m.year}: " + dur(a) + tr(" в среднем", " on average"))
                    }
                    Bars(bars, target = s.target.toFloat(), floor = 240f)
                }
                // ——— regularity ———
                item {
                    val steady = facts.count { it.regular }
                    val enough = facts.count { it.long }
                    Section(tr("Режим", "Routine"))
                    Share(tr("Ровные ночи", "Steady nights"), steady, ns.size)
                    Share(tr("Выспались", "Enough sleep"), enough, ns.size)
                    Share(tr("Трудные ночи", "Hard nights"), facts.count { it.hard }, ns.size)
                    val runs = runs(ns, facts.map { it.regular })
                    Text(tr("Лучшая серия ровных ночей – ", "Best run of steady nights – ") + nights(runs.first) + tr(", сейчас – ", ", now – ") + runs.second + ".",
                        style = T.small.copy(color = C.cream), modifier = Modifier.padding(top = 8.dp))
                }
                // ——— when you go to bed ———
                item {
                    Section(tr("Когда вы ложитесь", "When you go to bed"), tr("Сколько ночей пришлось на каждые полчаса.", "Nights per half hour."))
                    val bins = IntArray(14) // 20:30 … 03:30
                    for (n in ns) {
                        val m = Engine.eve(Engine.clock(n.bed))
                        val i = ((m - (20 * 60 + 30)) / 30).coerceIn(0, 13)
                        bins[i]++
                    }
                    Bars(bins.mapIndexed { i, c ->
                        val start = 20 * 60 + 30 + i * 30
                        Bar(c.toFloat(), if (i % 2 == 1) hm(start) else "", hm(start) + "–" + hm(start + 30) + ": " + nights(c))
                    }, mark = (Engine.eve(s.bedMin) - (20 * 60 + 30)) / 30f)
                    Text(tr("Пунктир – ваш обычный отбой.", "The dashed line is your usual bedtime."), style = T.tiny, modifier = Modifier.padding(top = 4.dp))
                }
                // ——— weekdays ———
                item {
                    Section(tr("По дням недели", "By weekday"), tr("Средний сон в ночь перед этим днём.", "Average sleep in the night before that day."))
                    val by = (1..7).map { d -> ns.filter { LocalDate.ofEpochDay(it.day).dayOfWeek.value == d } }
                    val names = if (app.nightnest.domain.Lang.ru) app.nightnest.domain.WD_SHORT else app.nightnest.domain.WD_SHORT_EN
                    Bars(by.mapIndexed { i, l ->
                        val a = if (l.isEmpty()) 0 else l.map { it.minutes }.average().toInt()
                        Bar(a.toFloat(), names[i], names[i] + ": " + if (l.isEmpty()) "—" else dur(a))
                    }, target = s.target.toFloat(), floor = 240f, wide = true)
                    val work = ns.filter { LocalDate.ofEpochDay(it.day).dayOfWeek.value <= 5 }.map { it.minutes }
                    val rest = ns.filter { LocalDate.ofEpochDay(it.day).dayOfWeek.value > 5 }.map { it.minutes }
                    if (work.isNotEmpty() && rest.isNotEmpty()) {
                        val d = (rest.average() - work.average()).roundToInt()
                        Text(
                            if (abs(d) < 10) tr("В будни и выходные вы спите почти одинаково.", "You sleep about the same on weekdays and weekends.")
                            else if (d > 0) tr("В выходные вы спите на ${dur(d)} дольше.", "At weekends you sleep ${dur(d)} longer.")
                            else tr("В выходные вы спите на ${dur(-d)} меньше.", "At weekends you sleep ${dur(-d)} less."),
                            style = T.small.copy(color = C.cream), modifier = Modifier.padding(top = 6.dp),
                        )
                    }
                }
                // ——— how it went ———
                item {
                    Section(tr("Как спалось", "How you slept"))
                    val most = (1..5).maxOf { q -> ns.count { it.quality == q } }.coerceAtLeast(1)
                    for (q in 5 downTo 1) {
                        val c = ns.count { it.quality == q }
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 3.dp)) {
                            MoonPhase(q / 10.0, Modifier.size(18.dp), glow = false)
                            Spacer(Modifier.width(8.dp))
                            Text(QUALITY[q - 1], style = T.small.copy(color = C.cream), modifier = Modifier.width(96.dp))
                            Line(c / most.toFloat(), Modifier.weight(1f))
                            Text("$c", style = T.small.copy(color = C.cream), textAlign = TextAlign.End, modifier = Modifier.width(40.dp))
                        }
                    }
                }
                // ——— falling asleep ———
                item {
                    val noted = ns.filter { it.latency >= 0 }
                    if (noted.isNotEmpty()) {
                        Section(tr("Засыпание", "Falling asleep"), tr("Как быстро вы засыпаете – по утренним отметкам.", "How soon you fall asleep – from your morning notes."))
                        val by = Latency.CHOICES.map { m -> m to noted.count { Latency.title(it.latency) == Latency.title(m) } }
                        val most = by.maxOf { it.second }.coerceAtLeast(1)
                        for ((m, c) in by) Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 3.dp)) {
                            Text(Latency.title(m), style = T.small.copy(color = C.cream), modifier = Modifier.width(110.dp))
                            Line(c / most.toFloat(), Modifier.weight(1f))
                            Text("$c", style = T.small.copy(color = C.cream), textAlign = TextAlign.End, modifier = Modifier.width(40.dp))
                        }
                        val withR = noted.filter { it.ritual.size >= 2 }.map { it.latency }
                        val without = noted.filter { it.ritual.size < 2 }.map { it.latency }
                        if (withR.size >= 3 && without.size >= 3) {
                            val d = (without.average() - withR.average()).roundToInt()
                            Text(
                                if (abs(d) < 5) tr("С ритуалом и без вы засыпаете примерно одинаково.", "You fall asleep about as soon with the ritual as without.")
                                else if (d > 0) tr("После ритуала вы засыпаете примерно на $d мин быстрее.", "After the ritual you fall asleep about $d min sooner.")
                                else tr("После ритуала вы засыпаете примерно на ${-d} мин дольше.", "After the ritual it takes you about ${-d} min longer."),
                                style = T.small.copy(color = C.cream), modifier = Modifier.padding(top = 6.dp),
                            )
                        }
                    }
                }
                // ——— how the dreams felt, against the nights ———
                item {
                    val felt = ns.filter { app.nightnest.domain.DreamMood.of(it.mood) != null }
                    if (felt.isNotEmpty()) {
                        Section(tr("Каким был сон", "How the dreams felt"), tr("Отдельно от того, о чём сон.", "Apart from what they were about."))
                        val by = app.nightnest.domain.DreamMood.entries.map { m -> m to felt.count { it.mood == m.name } }.filter { it.second > 0 }
                        val top = by.maxOf { it.second }
                        for ((m, c) in by) Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 3.dp)) {
                            Box(Modifier.size(12.dp).clip(androidx.compose.foundation.shape.CircleShape).background(Color(m.colour)))
                            Spacer(Modifier.width(8.dp))
                            Text(m.title, style = T.small.copy(color = C.cream), maxLines = 1, modifier = Modifier.width(120.dp))
                            Line(c / top.toFloat(), Modifier.weight(1f))
                            Text("$c", style = T.small.copy(color = C.cream), textAlign = TextAlign.End, modifier = Modifier.width(40.dp))
                        }
                        // when anxious and scary dreams come: after poor nights, after something that touched the night
                        fun tense(l: List<app.nightnest.domain.Night>) = if (l.isEmpty()) 0 else l.count { app.nightnest.domain.DreamMood.of(it.mood)!!.tense } * 100 / l.size
                        val base = tense(felt)
                        val lines = buildList {
                            val poor = felt.filter { it.quality <= 2 }; val good = felt.filter { it.quality >= 3 }
                            if (poor.size >= 3 && good.size >= 3 && tense(poor) - tense(good) >= 15)
                                add(tr("После плохих ночей тревожные и страшные сны – ${tense(poor)}%, после хороших – ${tense(good)}%.",
                                    "After poor nights ${tense(poor)}% of dreams are anxious or scary; after good ones ${tense(good)}%."))
                            val fs = felt.flatMap { it.factors }.distinct().mapNotNull { k ->
                                val with = felt.filter { k in it.factors }
                                if (with.size >= 3 && tense(with) - base >= 15) k to tense(with) else null
                            }.sortedByDescending { it.second }.take(2)
                            for ((k, p) in fs) add(tr("С пометкой «${factorTitle(k)}» тревожных и страшных снов $p%, а обычно $base%.",
                                "With “${factorTitle(k)}” $p% of dreams are anxious or scary; usually $base%."))
                        }
                        for (l in lines) Text(l, style = T.small.copy(color = C.cream), modifier = Modifier.padding(top = 6.dp))
                        if (lines.isEmpty() && felt.size < 10) Text(tr("Отмечайте, каким был сон, – со временем здесь станет видно, что приносит тревожные сны.",
                            "Note how dreams feel – in time this shows what brings the anxious ones."), style = T.tiny, modifier = Modifier.padding(top = 6.dp))
                    }
                }
                // ——— what touched the nights: what helped and what got in the way (#17) ———
                item {
                    val touched = ns.filter { it.factors.isNotEmpty() }
                    if (touched.isNotEmpty()) {
                        val clean = ns.filter { it.factors.isEmpty() }
                        // built-in ones know their side; your own ones were added under «helped» or «got in the way»
                        fun helps(k: String): Boolean = app.nightnest.domain.Factor.of(k)?.good ?: (k in w.settings.goodFactors)
                        val counts = ns.flatMap { it.factors }.groupingBy { it }.eachCount().entries.sortedByDescending { it.value }
                        val top = counts.first().value
                        Section(tr("Что влияло на сон", "What touched the nights"), tr("Сколько ночей и как они прошли.", "How many nights, and how they went."))
                        for ((title, list) in listOf(tr("Помогало", "Helped") to counts.filter { helps(it.key) }.take(5), tr("Мешало", "Got in the way") to counts.filter { !helps(it.key) }.take(5))) {
                            if (list.isEmpty()) continue
                            Text(title, style = T.small.copy(color = C.silver), modifier = Modifier.padding(top = 6.dp, bottom = 2.dp))
                            for ((k, c) in list) {
                                val q = ns.filter { k in it.factors }.map { it.quality }.average().roundToInt().coerceIn(1, 5)
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 3.dp)) {
                                    MoonPhase(q / 10.0, Modifier.size(18.dp), glow = false)
                                    Spacer(Modifier.width(8.dp))
                                    Text(factorTitle(k), style = T.small.copy(color = C.cream), maxLines = 1, modifier = Modifier.width(140.dp))
                                    Line(c / top.toFloat(), Modifier.weight(1f))
                                    Text("$c", style = T.small.copy(color = C.cream), textAlign = TextAlign.End, modifier = Modifier.width(40.dp))
                                }
                            }
                        }
                        val bad = ns.filter { n -> n.factors.any { !helps(it) } }
                        if (clean.size >= 3 && bad.isNotEmpty()) {
                            val a = clean.map { it.quality }.average().roundToInt().coerceIn(1, 5)
                            val b = bad.map { it.quality }.average().roundToInt().coerceIn(1, 5)
                            Text(
                                tr("Когда ничего не мешает, ночь обычно «${QUALITY[a - 1]}», а с помехами – «${QUALITY[b - 1]}».",
                                    "When nothing gets in the way, a night is usually “${QUALITY[a - 1]}”; with something in the way – “${QUALITY[b - 1]}”."),
                                style = T.small.copy(color = C.cream), modifier = Modifier.padding(top = 6.dp),
                            )
                        }
                    }
                }
                // ——— waking in the night (#16) ———
                item {
                    val woke = ns.filter { it.wakings > 0 }
                    if (woke.isNotEmpty()) {
                        Section(tr("Ночные пробуждения", "Waking in the night"))
                        Share(tr("Ночи с пробуждениями", "Nights with waking"), woke.size, ns.size)
                        Text(
                            tr("Не спали в такие ночи в среднем ${dur(woke.map { it.awake }.average().roundToInt())}", "Awake on such nights ${dur(woke.map { it.awake }.average().roundToInt())} on average") +
                                (woke.count { it.up }.takeIf { it > 0 }?.let { tr(", вставали – в $it из них", ", got up on $it of them") } ?: "") + ".",
                            style = T.small.copy(color = C.cream), modifier = Modifier.padding(top = 6.dp),
                        )
                    }
                }
                // ——— the ritual ———
                item {
                    Section(tr("Вечерний ритуал", "Evening ritual"))
                    val withR = ns.filter { it.ritual.size >= 2 }
                    val without = ns.filter { it.ritual.size < 2 }
                    Share(tr("Вечера с ритуалом", "Evenings with the ritual"), withR.size, ns.size)
                    if (withR.size >= 3 && without.size >= 3) {
                        val dq = withR.map { it.quality }.average() - without.map { it.quality }.average()
                        val dm = (withR.map { it.minutes }.average() - without.map { it.minutes }.average()).roundToInt()
                        Text(
                            tr("После ритуала ночь ", "After the ritual the night is ") +
                                (if (abs(dq) < 0.15) tr("проходит так же", "about the same") else if (dq > 0) tr("спокойнее", "calmer") else tr("беспокойнее", "less calm")) +
                                tr(", а сон ", ", and sleep is ") +
                                (if (abs(dm) < 10) tr("почти той же длины.", "about as long.") else if (dm > 0) tr("на ${dur(dm)} дольше.", "${dur(dm)} longer.") else tr("на ${dur(-dm)} короче.", "${dur(-dm)} shorter.")),
                            style = T.small.copy(color = C.cream), modifier = Modifier.padding(vertical = 6.dp),
                        )
                    }
                    val steps = ns.flatMap { it.ritual }.groupingBy { it }.eachCount().entries.sortedByDescending { it.value }.take(5)
                    val top = steps.firstOrNull()?.value ?: 1
                    for ((k, c) in steps) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 3.dp)) {
                            app.nightnest.ui.kit.StepIcon(k, s.ownIcons, 22.dp)
                            Spacer(Modifier.width(8.dp))
                            Text(stepTitle(k), style = T.small.copy(color = C.cream), maxLines = 1, modifier = Modifier.width(150.dp))
                            Line(c / top.toFloat(), Modifier.weight(1f))
                            Text("$c", style = T.small.copy(color = C.cream), textAlign = TextAlign.End, modifier = Modifier.width(40.dp))
                        }
                    }
                }
                // ——— dreams ———
                item {
                    val dreams = ns.filter { it.dream.isNotBlank() }
                    Section(tr("Сны", "Dreams"))
                    Share(tr("Утра с записанным сном", "Mornings with a dream written"), dreams.size, ns.size)
                    val lucid = ns.count { it.lucid }
                    if (lucid > 0) Share(tr("Осознанные сны", "Lucid dreams"), lucid, ns.size)
                    val tags = dreams.mapNotNull { app.nightnest.domain.Tags.island(it.tags)?.name }.groupingBy { it }.eachCount().entries.sortedByDescending { it.value }.take(5)
                    val top = tags.firstOrNull()?.value ?: 1
                    if (tags.isNotEmpty()) Text(tr("Чаще всего снится", "Most often you dream of"), style = T.small, modifier = Modifier.padding(top = 8.dp, bottom = 2.dp))
                    for ((k, c) in tags) {
                        val t = DreamTag.of(k) ?: continue
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 3.dp)) {
                            Pic("isle_${t.index}", Modifier.size(26.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(t.title, style = T.small.copy(color = C.cream), modifier = Modifier.width(110.dp))
                            Line(c / top.toFloat(), Modifier.weight(1f))
                            Text("$c", style = T.small.copy(color = C.cream), textAlign = TextAlign.End, modifier = Modifier.width(40.dp))
                        }
                    }
                }
                // ——— naps ———
                item {
                    val naps = w.naps.filter { it.day > from }
                    if (naps.isNotEmpty()) {
                        Section(tr("Дрёма", "Naps"))
                        Row {
                            Tile(tr("Дрём", "Naps"), "${naps.size}", Modifier.weight(1f))
                            Tile(tr("Всего", "In all"), dur(naps.sumOf { it.minutes }), Modifier.weight(1f))
                            Tile(tr("В среднем", "Average"), "${naps.map { it.minutes }.average().roundToInt()}" + tr(" мин", " min"), Modifier.weight(1f))
                        }
                    }
                }
                // ——— the nest (always the whole time) ———
                item {
                    Section(tr("Гнездо за всё время", "The nest, all time"))
                    val owned = Engine.owned(w)
                    Row {
                        Tile(tr("Вылупилось", "Hatched"), "${w.creatures.size}", Modifier.weight(1f))
                        Tile(tr("Видов", "Species"), "${owned.size} / ${Bestiary.all.size}", Modifier.weight(1f))
                        Tile(tr("Колен в роду", "Generations"), "${w.creatures.maxOfOrNull { it.gen } ?: 0}", Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(10.dp))
                    Row {
                        Tile(tr("Странствий", "Journeys"), "${w.creatures.sumOf { it.trips }}", Modifier.weight(1f))
                        Tile(tr("Открыток", "Postcards"), "${w.cards.size}", Modifier.weight(1f))
                        Tile(tr("Звёзд над гнездом", "Stars overhead"), "${w.creatures.count { !it.here }}", Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(12.dp))
                    for (f in Family.HATCHING + Family.WANDER) {
                        val all = Bestiary.family(f)
                        val have = all.count { it.key in owned }
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 3.dp)) {
                            EggPic(f.key, 22.dp)
                            Spacer(Modifier.width(8.dp))
                            Text(f.title, style = T.small.copy(color = C.cream), modifier = Modifier.width(110.dp))
                            Line(have / all.size.coerceAtLeast(1).toFloat(), Modifier.weight(1f))
                            Text("$have/${all.size}", style = T.small.copy(color = C.cream), textAlign = TextAlign.End, modifier = Modifier.width(56.dp))
                        }
                    }
                    Spacer(Modifier.height(20.dp))
                }
            }
        }
    }
}

private fun diff(d: Int) = when {
    abs(d) < 10 -> tr("как раз", "right on it")
    d > 0 -> tr("на ${dur(d)} больше", "${dur(d)} more")
    else -> tr("на ${dur(-d)} меньше", "${dur(-d)} less")
}

/** How far bedtimes stray from their average, in minutes (mean absolute deviation). */
private fun spread(ns: List<Night>): Int {
    val ms = ns.map { Engine.eve(Engine.clock(it.bed)) }
    val a = ms.average()
    return ms.map { abs(it - a) }.average().roundToInt()
}

/** The best run of consecutive days where [ok] holds, and the run going on now. */
private fun runs(ns: List<Night>, ok: List<Boolean>): Pair<Int, Int> {
    var best = 0; var cur = 0; var prev = Long.MIN_VALUE
    for ((i, n) in ns.withIndex()) {
        cur = if (ok[i]) (if (n.day == prev + 1) cur + 1 else 1) else 0
        prev = n.day
        best = maxOf(best, cur)
    }
    return best to cur
}

@Composable
private fun Section(title: String, sub: String = "") {
    Text(title, style = T.h3)
    if (sub.isNotEmpty()) Text(sub, style = T.tiny)
    Spacer(Modifier.height(8.dp))
}

@Composable
private fun Tile(label: String, value: String, modifier: Modifier) {
    Column(modifier) {
        Text(value, style = T.h3.copy(color = C.cream))
        Text(label, style = T.tiny)
    }
}

/** A share of the nights: label, a thin bar and «12 из 30 · 40 %». */
@Composable
private fun Share(label: String, n: Int, of: Int) {
    Column(Modifier.padding(vertical = 4.dp)) {
        Row {
            Text(label, style = T.small.copy(color = C.cream), modifier = Modifier.weight(1f))
            Text(tr("$n из $of", "$n of $of") + " · " + (if (of == 0) 0 else n * 100 / of) + " %", style = T.small.copy(color = C.cream))
        }
        Spacer(Modifier.height(4.dp))
        Line(if (of == 0) 0f else n / of.toFloat(), Modifier.fillMaxWidth())
    }
}

/** A thin horizontal bar on a faint track. */
@Composable
private fun Line(f: Float, modifier: Modifier) {
    Box(modifier.height(6.dp).clip(RoundedCornerShape(3.dp)).background(C.edge.copy(alpha = 0.5f))) {
        Box(Modifier.fillMaxWidth(f.coerceIn(0f, 1f)).height(6.dp).clip(RoundedCornerShape(3.dp)).background(C.silver))
    }
}

/**
 * Thin bars of one colour from a baseline; [target] draws a dashed line at that value, [mark] a gold tick at a bar index.
 * Tapping a bar tells its value above the chart.
 */
@Composable
private fun Bars(bars: List<Bar>, target: Float? = null, floor: Float = 0f, mark: Float? = null, wide: Boolean = false) {
    var picked by remember(bars.size) { mutableStateOf(-1) }
    val top = maxOf(bars.maxOfOrNull { it.value } ?: 1f, target ?: 0f) * 1.08f
    Text(if (picked in bars.indices) bars[picked].tell else " ", style = T.small.copy(color = C.silver), modifier = Modifier.padding(bottom = 4.dp))
    Canvas(Modifier.fillMaxWidth().height(130.dp).pointerInput(bars) {
        detectTapGestures { p -> picked = (p.x / (size.width / bars.size.toFloat())).toInt().coerceIn(0, bars.size - 1) }
    }) {
        val n = bars.size.coerceAtLeast(1)
        val slot = size.width / n
        val bw = (slot * (if (wide) 0.55f else 0.62f)).coerceAtMost(28.dp.toPx())
        fun y(v: Float) = size.height - (size.height * ((v - floor) / (top - floor)).coerceIn(0f, 1f))
        // a recessive baseline
        drawLine(C.edge, Offset(0f, size.height), Offset(size.width, size.height), 1.dp.toPx())
        bars.forEachIndexed { i, b ->
            if (b.value <= floor) return@forEachIndexed
            val x = slot * i + (slot - bw) / 2
            val yy = y(b.value)
            drawRoundRect(if (i == picked) C.moon else C.silver, Offset(x, yy), Size(bw, size.height - yy), CornerRadius(minOf(bw / 2, 4.dp.toPx())))
        }
        target?.let {
            val yy = y(it)
            drawLine(C.cream2, Offset(0f, yy), Offset(size.width, yy), 1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f)))
        }
        mark?.let {
            val x = slot * it + slot / 2
            drawLine(C.cream, Offset(x, 0f), Offset(x, size.height), 1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f)))
        }
    }
    Row(Modifier.fillMaxWidth()) {
        for (b in bars) Text(b.label, style = T.tiny, maxLines = 1, softWrap = false, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
    }
}
