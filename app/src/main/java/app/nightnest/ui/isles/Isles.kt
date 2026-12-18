package app.nightnest.ui.isles

import app.nightnest.ui.kit.DreamEditor
import app.nightnest.ui.kit.DreamBookSheet
import app.nightnest.store
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.nightnest.domain.DreamTag
import app.nightnest.domain.Night
import app.nightnest.domain.World
import app.nightnest.domain.date
import app.nightnest.domain.dreamsN
import app.nightnest.domain.tr
import app.nightnest.ui.Ui
import app.nightnest.ui.kit.C
import app.nightnest.ui.kit.Chip
import app.nightnest.ui.kit.CreaturePic
import app.nightnest.ui.kit.Pic
import app.nightnest.ui.kit.Sheet
import app.nightnest.ui.kit.T
import app.nightnest.ui.kit.TopBar
import app.nightnest.ui.kit.Wrap
import java.time.LocalDate
import kotlin.math.sqrt

/** Loose places for up to sixteen islands, as fractions of the free area: four staggered rows of four. */
private val PLACES = List(16) { i ->
    val row = i / 4; val col = i % 4
    val x = 0.15f + col * 0.22f + (if (row % 2 == 1) 0.05f else 0f)
    val y = 0.10f + row * 0.235f + (if (col % 2 == 1) 0.05f else 0f)
    x to y
}

/** What a sheet of dreams is about: an island, a tag of your own (#18) or the nights with no dreams (#10). */
private data class Pick(val title: String, val pic: String?, val nights: List<Night>)

/** One island for each thing you dream about; the more often, the bigger. Tap one to read those dreams. */
@Composable
fun IslesScreen(w: World) {
    val all = w.nights.filter { it.dream.isNotBlank() }
    val years = (all + w.nights.filter { it.noDream }).map { LocalDate.ofEpochDay(it.day).year }.distinct().sortedDescending()
    var year by remember { mutableStateOf(0) }
    var picked by remember { mutableStateOf<Pick?>(null) }
    var tab by remember { mutableStateOf(0) }
    var open by remember { mutableStateOf<Night?>(null) }
    var editing by remember { mutableStateOf<Night?>(null) }
    var bookFor by remember { mutableStateOf<String?>(null) }
    val store = androidx.compose.ui.platform.LocalContext.current.store
    val shown = all.filter { year == 0 || LocalDate.ofEpochDay(it.day).year == year }.sortedByDescending { it.day }
    fun tagOf(n: Night) = app.nightnest.domain.Tags.island(n.tags) ?: DreamTag.guess(n.dream).firstOrNull() ?: DreamTag.FLIGHT
    val empty = w.nights.filter { it.noDream && (year == 0 || LocalDate.ofEpochDay(it.day).year == year) }.sortedByDescending { it.day }
    val counts = shown.groupingBy { tagOf(it) }.eachCount().entries.sortedByDescending { it.value }.take(if (empty.isEmpty()) 16 else 15)
    val most = counts.firstOrNull()?.value ?: 1
    // how each island's dreams felt: the glow is the feeling that stands out most against all dreams, the strip under the name the mix
    val moodMix = shown.filter { app.nightnest.domain.DreamMood.of(it.mood) != null }.groupBy { tagOf(it) }
        .mapValues { (_, l) -> app.nightnest.domain.DreamMood.entries.map { m -> m to l.count { it.mood == m.name } }.filter { it.second > 0 } }
    val share = shown.filter { it.mood.isNotEmpty() }.let { all -> app.nightnest.domain.DreamMood.entries.associateWith { m -> all.count { it.mood == m.name } / all.size.coerceAtLeast(1).toFloat() } }
    val moodOf = moodMix.mapValues { (_, mix) -> val n = mix.sumOf { it.second }.toFloat(); mix.maxByOrNull { (m, c) -> c / n - (share[m] ?: 0f) }?.first }
    // your own tags and the ones inside a broad one, by how often they come (#18)
    val ownTags = shown.flatMap { n -> n.tags.filter { app.nightnest.domain.Tags.isSub(it) || app.nightnest.domain.Own.isOwn(it) }.distinct() }
        .groupingBy { it }.eachCount().entries.sortedByDescending { it.value }

    Box(Modifier.fillMaxSize()) {
        Pic("bg_sky", Modifier.fillMaxSize(), scale = ContentScale.Crop)
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 14.dp, vertical = 8.dp)) {
            TopBar(tr("Острова снов", "Dream islands"), dreamsN(shown.size), right = {
                app.nightnest.ui.kit.BookButton(tr("Сонник", "Dream book")) { bookFor = "" }
            }) { Ui.back() }
            app.nightnest.ui.kit.Tip("isles", app.nightnest.domain.tr("Каждый остров – то, о чём вам снится. Чем чаще, тем он больше. Нажмите, чтобы перечитать сны.", "Each island is something you dream about; the more often, the bigger. Tap to reread those dreams."))
            if (moodOf.values.any { it != null } && tab == 0) Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
                for (m in app.nightnest.domain.DreamMood.entries) Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(8.dp).clip(androidx.compose.foundation.shape.CircleShape).background(androidx.compose.ui.graphics.Color(m.colour)))
                    Spacer(Modifier.width(3.dp))
                    Text(m.title.lowercase(), style = T.tiny.copy(color = C.cream))
                }
            }
            if (shown.isNotEmpty()) Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 4.dp)) {
                Chip(tr("Острова", "Islands"), tab == 0) { tab = 0 }
                if (ownTags.isNotEmpty()) Chip(tr("Мои теги", "My tags"), tab == 1) { tab = 1 }
                // all the dreams in a row, newest first, and saved to a file (#22)
                Chip(tr("Списком", "As a list"), tab == 2) { tab = 2 }
            }
            if (years.size > 1) LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 4.dp)) {
                item { Chip(tr("Все", "All"), year == 0) { year = 0 } }
                items(years) { y -> Chip("$y", year == y) { year = y } }
            }
            if (tab == 2 && shown.isNotEmpty()) {
                DreamList(shown, Modifier.weight(1f)) { open = it }
            } else if (tab == 1 && ownTags.isNotEmpty()) {
                // a cloud of your own tags: the more dreams, the bigger the word; a tap reads them
                val top = ownTags.first().value
                androidx.compose.foundation.layout.FlowRow(
                    Modifier.weight(1f).fillMaxWidth().verticalScroll(androidx.compose.foundation.rememberScrollState()).padding(top = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally), verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    for ((k, n) in ownTags) {
                        val big = 13 + 11 * sqrt(n / top.toFloat())
                        Text(app.nightnest.domain.Tags.title(k) + " · $n", style = T.uiM.copy(color = C.cream, fontSize = big.sp),
                            modifier = Modifier.clip(androidx.compose.foundation.shape.RoundedCornerShape(14.dp)).background(androidx.compose.ui.graphics.Color(0x33101528))
                                .clickable { picked = Pick(app.nightnest.domain.Tags.title(k), app.nightnest.domain.Tags.category(k)?.let { "isle_${it.index}" }, shown.filter { k in it.tags }) }
                                .padding(horizontal = 12.dp, vertical = 6.dp))
                    }
                }
            } else BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
                counts.forEachIndexed { i, (t, n) ->
                    val size = (56 + 40 * sqrt(n / most.toFloat())).dp
                    val (fx, fy) = PLACES[i]
                    Column(
                        Modifier.offset(maxWidth * fx - size / 2, maxHeight * fy - size / 2).width(size + 20.dp)
                            .clickable(remember { MutableInteractionSource() }, null) { picked = Pick(t.title, "isle_${t.index}", shown.filter { tagOf(it) == t }) },
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            moodOf[t]?.let { m ->
                                androidx.compose.foundation.Canvas(Modifier.size(size * 1.25f)) {
                                    drawCircle(androidx.compose.ui.graphics.Brush.radialGradient(listOf(androidx.compose.ui.graphics.Color(m.colour).copy(alpha = 0.9f), androidx.compose.ui.graphics.Color(m.colour).copy(alpha = 0.35f), androidx.compose.ui.graphics.Color.Transparent)))
                                }
                            }
                            Pic("isle_${t.index}", Modifier.size(size))
                        }
                        Text("${t.title} · $n", style = T.tiny.copy(color = C.cream), maxLines = 1)
                        moodMix[t]?.let { mix ->
                            val all = mix.sumOf { it.second }.toFloat()
                            Row(Modifier.padding(top = 2.dp).width(size * 0.6f).height(3.dp).clip(androidx.compose.foundation.shape.RoundedCornerShape(2.dp))) {
                                for ((m, c) in mix) Box(Modifier.weight(c / all).fillMaxHeight().background(androidx.compose.ui.graphics.Color(m.colour)))
                            }
                        }
                    }
                }
                // the empty island: nights with nothing dreamt (#10)
                if (empty.isNotEmpty()) {
                    val size = (56 + 24 * sqrt((empty.size / most.toFloat()).coerceAtMost(1f))).dp
                    val (fx, fy) = PLACES[counts.size]
                    Column(
                        Modifier.offset(maxWidth * fx - size / 2, maxHeight * fy - size / 2).width(size + 20.dp)
                            .clickable(remember { MutableInteractionSource() }, null) { picked = Pick(tr("Без снов", "No dreams"), "isle_empty", empty) },
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Pic("isle_empty", Modifier.size(size))
                        Text(tr("Без снов", "No dreams") + " · ${empty.size}", style = T.tiny.copy(color = C.cream), maxLines = 1)
                    }
                }
            }
        }
        if (shown.isEmpty() && empty.isEmpty()) Text(
            tr("Здесь появится остров, когда вы запишете первый сон.", "An island will appear here once you write down your first dream."),
            style = T.italic, textAlign = TextAlign.Center, modifier = Modifier.align(Alignment.Center).padding(32.dp),
        )
        // the dreams of one island or tag; the empty island lists its nights
        Sheet(picked != null && open == null, { picked = null }) {
            val pk = picked ?: return@Sheet
            val list = pk.nights
            Row(verticalAlignment = Alignment.CenterVertically) {
                pk.pic?.let { Pic(it, Modifier.size(64.dp)); Spacer(Modifier.width(10.dp)) }
                Column {
                    Text(pk.title, style = T.title)
                    Text(if (list.all { it.noDream }) tr("Ночей без снов: ${list.size}", "Nights without dreams: ${list.size}") else dreamsN(list.size), style = T.small)
                }
            }
            LazyColumn(Modifier.heightIn(max = 420.dp).padding(top = 8.dp)) {
                items(list, key = { it.day }) { n ->
                    Column(Modifier.fillMaxWidth().clickable(enabled = n.dream.isNotBlank()) { open = n }.padding(vertical = 8.dp)) {
                        Text(date(n.day), style = T.tiny.copy(color = C.silver))
                        if (n.dream.isNotBlank()) Text(n.dream, style = T.small.copy(color = C.cream), maxLines = 2, overflow = TextOverflow.Ellipsis)
                        else Text(tr("Ничего не снилось", "Nothing was dreamt"), style = T.small.copy(color = C.cream))
                    }
                }
            }
            Box(Modifier.navigationBarsPadding())
        }
        // one dream
        Sheet(open != null, { open = null }, scroll = true) {
            val n = open ?: return@Sheet
            Text(date(n.day), style = T.title)
            Spacer(Modifier.height(8.dp))
            Text(n.dream, style = T.body)
            app.nightnest.ui.kit.TagChips(n.tags)
            Row(horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp), modifier = Modifier.padding(bottom = 10.dp)) {
                app.nightnest.ui.kit.BookButton(tr("Сонник", "Dream book")) { bookFor = n.dream }
                app.nightnest.ui.kit.BookButton(tr("Изменить", "Edit"), ic = app.nightnest.ui.kit.Ic.PEN) { editing = n }
            }
            w.creature(n.hatched)?.let { c ->
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable { open = null; picked = null; Ui.creature = c.id }) {
                    CreaturePic(c, 56.dp, breathe = false)
                    Spacer(Modifier.width(10.dp))
                    Text(tr("В то утро вылупился жилец: ${c.name}", "That morning ${c.name} hatched"), style = T.small)
                }
            }
            Box(Modifier.navigationBarsPadding())
        }
        editing?.let { n ->
            DreamEditor(true, n.dream, n.tags, n.lucid, n.mood, remember { app.nightnest.domain.Tags.known(w) }, { editing = null }) { d, tg, l, md ->
                val e = n.copy(dream = d, tags = tg, lucid = l, mood = md)
                store.editNight(e)
                open = if (d.isBlank()) null else e
            }
        }
        DreamBookSheet(bookFor != null, bookFor ?: "") { bookFor = null }
    }
}

/** Every dream in a row, newest first (#22): the whole text, and a file with all of them, oldest first. */
@Composable
private fun DreamList(dreams: List<Night>, modifier: Modifier, onOpen: (Night) -> Unit) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val save = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.CreateDocument("text/plain")) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val ok = runCatching { ctx.contentResolver.openOutputStream(uri, "wt")!!.use { it.write(dreamsText(dreams).toByteArray()) } }.isSuccess
        Ui.toast = if (ok) tr("Сны сохранены в файл", "Dreams saved to a file") else tr("Не получилось сохранить файл", "Couldn't save the file")
    }
    Column(modifier.fillMaxWidth().padding(top = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(tr("По датам, новые сверху", "By date, newest first"), style = T.small.copy(color = C.cream2), modifier = Modifier.weight(1f))
            app.nightnest.ui.kit.BookButton(tr("В файл", "To a file"), ic = app.nightnest.ui.kit.Ic.PEN) { save.launch("nightnest-dreams-${LocalDate.now()}.txt") }
        }
        LazyColumn(Modifier.fillMaxWidth().padding(top = 6.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(dreams, key = { it.day }) { n ->
                Column(
                    Modifier.fillMaxWidth().clip(androidx.compose.foundation.shape.RoundedCornerShape(14.dp)).background(androidx.compose.ui.graphics.Color(0xB01A1640))
                        .clickable { onOpen(n) }.padding(horizontal = 14.dp, vertical = 10.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(app.nightnest.domain.weekday(n.day) + ", " + date(n.day), style = T.tiny.copy(color = C.silver), modifier = Modifier.weight(1f))
                        app.nightnest.domain.DreamMood.of(n.mood)?.let { m -> Box(Modifier.size(8.dp).clip(androidx.compose.foundation.shape.CircleShape).background(androidx.compose.ui.graphics.Color(m.colour))) }
                    }
                    Text(n.dream, style = T.small.copy(color = C.cream), maxLines = 8, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 3.dp))
                    if (n.tags.isNotEmpty()) Text(n.tags.joinToString(" · ") { app.nightnest.domain.Tags.title(it) }, style = T.tiny.copy(color = C.faint), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp))
                }
            }
            item { Spacer(Modifier.height(20.dp)) }
        }
    }
}

/** The dreams as plain text, oldest first: the date, the dream in its own paragraphs, what it was about. */
fun dreamsText(dreams: List<Night>): String = buildString {
    append(tr("Сны · Ночное гнездо", "Dreams · Nightnest")).append("\n\n")
    for (n in dreams.sortedBy { it.day }) {
        append(app.nightnest.domain.weekday(n.day)).append(", ").append(date(n.day, -1)).append("\n")
        append(n.dream.trim()).append("\n")
        val about = n.tags.map { app.nightnest.domain.Tags.title(it) } + listOfNotNull(app.nightnest.domain.DreamMood.of(n.mood)?.title?.lowercase(), if (n.lucid) tr("осознанный", "lucid") else null)
        if (about.isNotEmpty()) append("– ").append(about.joinToString(", ")).append("\n")
        append("\n")
    }
}
