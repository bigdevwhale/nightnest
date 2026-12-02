package app.nightnest.ui.sky

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.nightnest.domain.Constellation
import app.nightnest.domain.Constellations
import app.nightnest.domain.Stats
import app.nightnest.domain.World
import app.nightnest.domain.date
import app.nightnest.domain.tr
import app.nightnest.ui.Screen
import app.nightnest.ui.Ui
import app.nightnest.ui.kit.C
import app.nightnest.ui.kit.Link
import app.nightnest.ui.kit.Pic
import app.nightnest.ui.kit.Sheet
import app.nightnest.ui.kit.T
import app.nightnest.ui.kit.TopBar
import kotlin.random.Random

/** The sky over the nest: constellations for long things, six skies to swipe through. */
@Composable
fun SkyScreen(store: app.nightnest.data.Store, w: World) {
    val today = java.time.LocalDate.now().toEpochDay()
    val stats = remember(w) { Stats(w, today) }
    val pager = rememberPagerState { Constellations.GROUPS.size }
    var open by remember { mutableStateOf<Constellation?>(null) }
    val lit = w.stars.size
    val starsUp = w.creatures.count { !it.here }
    Box(Modifier.fillMaxSize()) {
        Pic("bg_stars", Modifier.fillMaxSize(), scale = ContentScale.Crop)
        // the numbers read on a darker sky, without a box of their own
        if (Ui.skyTab == 1) Box(Modifier.fillMaxSize().background(Color(0xCC161433)))
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 14.dp, vertical = 8.dp)) {
            TopBar(tr("Небо", "The sky"), tr("Созвездия и ваши ночи в числах", "Constellations and your nights in numbers")) { Ui.back() }
            Row(Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 2.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                app.nightnest.ui.kit.Chip(tr("Созвездия · $lit из ${Constellations.all.size}", "Constellations · $lit of ${Constellations.all.size}"), Ui.skyTab == 0, Modifier.weight(1f)) { Ui.skyTab = 0 }
                app.nightnest.ui.kit.Chip(tr("Статистика", "Statistics"), Ui.skyTab == 1, Modifier.weight(1f)) { Ui.skyTab = 1 }
            }
            if (Ui.skyTab == 1) {
                Box(Modifier.fillMaxWidth().weight(1f).padding(horizontal = 4.dp)) {
                    app.nightnest.ui.chronicle.StatsBody(store, w)
                }
                return@Column
            }
            app.nightnest.ui.kit.Tip("sky", app.nightnest.domain.tr("Созвездия зажигаются за долгое: ровные недели, сны, годы. Листайте небо вбок.", "Constellations light up for long things: steady weeks, dreams, years. Swipe the sky sideways."))
            Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = Arrangement.Center) {
                Constellations.GROUPS.forEachIndexed { i, (ru, en) ->
                    Text(tr(ru, en), style = T.tiny.copy(color = if (pager.currentPage == i) C.silver else C.faint), modifier = Modifier.padding(horizontal = 5.dp))
                }
            }
            HorizontalPager(pager, Modifier.weight(1f)) { page ->
                val list = Constellations.all.filter { it.group == page }
                Column(Modifier.fillMaxSize()) {
                    for (row in list.chunked(3)) {
                        Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            for (c in row) Star(c, c.id in w.stars, Modifier.weight(1f).fillMaxHeight()) { open = c }
                            repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                repeat(Constellations.GROUPS.size) { i ->
                    Box(Modifier.padding(4.dp).size(7.dp).clip(CircleShape).background(if (pager.currentPage == i) C.silver else C.edge))
                }
            }
            if (starsUp > 0) Link(tr("Жильцов среди звёзд: $starsUp", "Residents among the stars: $starsUp"), Modifier.align(Alignment.CenterHorizontally)) {
                Ui.bookPage = "mine"; Ui.go(Screen.Book)
            }
        }
        Sheet(open != null, { open = null }) {
            val c = open ?: return@Sheet
            val got = w.stars[c.id]
            Star(c, got != null, Modifier.fillMaxWidth().height(150.dp), label = false) {}
            Text(c.name, style = T.title, modifier = Modifier.align(Alignment.CenterHorizontally))
            Text(c.text, style = T.body, textAlign = TextAlign.Center, modifier = Modifier.align(Alignment.CenterHorizontally))
            Spacer(Modifier.height(8.dp))
            Text(
                if (got != null) tr("Зажглось ", "Lit on ") + date(got, today)
                else tr("Сейчас: ", "Now: ") + "${c.count(stats).coerceAtMost(c.need)} / ${c.need}",
                style = T.small.copy(color = C.silver), modifier = Modifier.align(Alignment.CenterHorizontally),
            )
        }
    }
}

/** A constellation: a few stars joined by thin lines, gold when lit, faint while waiting. */
@Composable
private fun Star(c: Constellation, on: Boolean, modifier: Modifier, label: Boolean = true, onClick: () -> Unit) {
    Column(modifier.clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick).padding(4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Canvas(Modifier.fillMaxWidth().weight(1f)) {
            val rnd = Random(c.id.hashCode())
            val pts = List(c.size) { Offset(size.width * (0.15f + 0.7f * rnd.nextFloat()), size.height * (0.15f + 0.7f * rnd.nextFloat())) }
                .sortedBy { it.x }
            val line = if (on) Color(0x99D4C2F5) else Color(0x335E6E92)
            for (i in 0 until pts.size - 1) drawLine(line, pts[i], pts[i + 1], 1.6f)
            for (p in pts) {
                if (on) drawCircle(Brush.radialGradient(listOf(Color(0x88D4C2F5), Color(0x00D4C2F5)), center = p, radius = 22f), 22f, p)
                drawCircle(if (on) Color(0xFFFFF1C8) else Color(0x667C86A8), if (on) 5f else 3.5f, p)
            }
        }
        if (label) Text(c.name, style = T.tiny.copy(color = if (on) C.silver else C.faint), textAlign = TextAlign.Center, maxLines = 2)
    }
}
