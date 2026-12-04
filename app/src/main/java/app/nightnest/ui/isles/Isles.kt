package app.nightnest.ui.isles

import app.nightnest.ui.kit.DreamEditor
import app.nightnest.ui.kit.DreamBookSheet
import app.nightnest.store
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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

/** One island for each thing you dream about; the more often, the bigger. Tap one to read those dreams. */
@Composable
fun IslesScreen(w: World) {
    val all = w.nights.filter { it.dream.isNotBlank() }
    val years = all.map { LocalDate.ofEpochDay(it.day).year }.distinct().sortedDescending()
    var year by remember { mutableStateOf(0) }
    var tag by remember { mutableStateOf<DreamTag?>(null) }
    var open by remember { mutableStateOf<Night?>(null) }
    var editing by remember { mutableStateOf<Night?>(null) }
    var bookFor by remember { mutableStateOf<String?>(null) }
    val store = androidx.compose.ui.platform.LocalContext.current.store
    val shown = all.filter { year == 0 || LocalDate.ofEpochDay(it.day).year == year }.sortedByDescending { it.day }
    fun tagOf(n: Night) = app.nightnest.domain.Tags.island(n.tags) ?: DreamTag.guess(n.dream).firstOrNull() ?: DreamTag.FLIGHT
    val counts = shown.groupingBy { tagOf(it) }.eachCount().entries.sortedByDescending { it.value }.take(16)
    val most = counts.firstOrNull()?.value ?: 1

    Box(Modifier.fillMaxSize()) {
        Pic("bg_sky", Modifier.fillMaxSize(), scale = ContentScale.Crop)
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 14.dp, vertical = 8.dp)) {
            TopBar(tr("Острова снов", "Dream islands"), dreamsN(shown.size), right = {
                app.nightnest.ui.kit.BookButton(tr("Сонник", "Dream book")) { bookFor = "" }
            }) { Ui.back() }
            app.nightnest.ui.kit.Tip("isles", app.nightnest.domain.tr("Каждый остров – то, о чём вам снится. Чем чаще, тем он больше. Нажмите, чтобы перечитать сны.", "Each island is something you dream about; the more often, the bigger. Tap to reread those dreams."))
            if (years.size > 1) LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 4.dp)) {
                item { Chip(tr("Все", "All"), year == 0) { year = 0 } }
                items(years) { y -> Chip("$y", year == y) { year = y } }
            }
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
                counts.forEachIndexed { i, (t, n) ->
                    val size = (56 + 40 * sqrt(n / most.toFloat())).dp
                    val (fx, fy) = PLACES[i]
                    Column(
                        Modifier.offset(maxWidth * fx - size / 2, maxHeight * fy - size / 2).width(size + 20.dp)
                            .clickable(remember { MutableInteractionSource() }, null) { tag = t },
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Pic("isle_${t.index}", Modifier.size(size))
                        Text("${t.title} · $n", style = T.tiny.copy(color = C.cream), maxLines = 1)
                    }
                }
            }
        }
        if (shown.isEmpty()) Text(
            tr("Здесь появится остров, когда вы запишете первый сон.", "An island will appear here once you write down your first dream."),
            style = T.italic, textAlign = TextAlign.Center, modifier = Modifier.align(Alignment.Center).padding(32.dp),
        )
        // the dreams of one island
        Sheet(tag != null && open == null, { tag = null }) {
            val t = tag ?: return@Sheet
            val list = shown.filter { tagOf(it) == t }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Pic("isle_${t.index}", Modifier.size(64.dp))
                Spacer(Modifier.width(10.dp))
                Column { Text(t.title, style = T.title); Text(dreamsN(list.size), style = T.small) }
            }
            LazyColumn(Modifier.heightIn(max = 420.dp).padding(top = 8.dp)) {
                items(list, key = { it.day }) { n ->
                    Column(Modifier.fillMaxWidth().clickable { open = n }.padding(vertical = 8.dp)) {
                        Text(date(n.day), style = T.tiny.copy(color = C.silver))
                        Text(n.dream, style = T.small.copy(color = C.cream), maxLines = 2, overflow = TextOverflow.Ellipsis)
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
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable { open = null; tag = null; Ui.creature = c.id }) {
                    CreaturePic(c, 56.dp, breathe = false)
                    Spacer(Modifier.width(10.dp))
                    Text(tr("В то утро вылупился жилец: ${c.name}", "That morning ${c.name} hatched"), style = T.small)
                }
            }
            Box(Modifier.navigationBarsPadding())
        }
        editing?.let { n ->
            DreamEditor(true, n.dream, n.tags, n.lucid, remember { app.nightnest.domain.Tags.known(w) }, { editing = null }) { d, tg, l ->
                val e = n.copy(dream = d, tags = tg, lucid = l)
                store.editNight(e)
                open = if (d.isBlank()) null else e
            }
        }
        DreamBookSheet(bookFor != null, bookFor ?: "") { bookFor = null }
    }
}
