package app.nightnest.ui.map

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.nightnest.data.Store
import app.nightnest.domain.Bestiary
import app.nightnest.domain.Engine
import app.nightnest.domain.Journeys
import app.nightnest.domain.Place
import app.nightnest.domain.Places
import app.nightnest.domain.World
import app.nightnest.domain.days
import app.nightnest.domain.nights
import app.nightnest.domain.tr
import app.nightnest.ui.Ui
import app.nightnest.ui.kit.Btn
import app.nightnest.ui.kit.C
import app.nightnest.ui.kit.CreaturePic
import app.nightnest.ui.kit.Critter
import app.nightnest.ui.kit.Icon
import app.nightnest.ui.kit.Ic
import app.nightnest.ui.kit.Pic
import app.nightnest.ui.kit.Pose
import app.nightnest.ui.kit.Scene
import app.nightnest.ui.kit.Sheet
import app.nightnest.ui.kit.T
import app.nightnest.ui.kit.TopBar
import app.nightnest.ui.kit.velvet

/** The land of dreams: far places for grown residents' journeys. Paths open as the nights add up. */
@Composable
fun MapScreen(store: Store, w: World) {
    var open by remember { mutableStateOf<Place?>(null) }
    var journal by remember { mutableStateOf(false) }
    val total = w.nights.size
    val away = w.creatures.filter { it.trip != null }
    Box(Modifier.fillMaxSize()) {
        Scene("bg_map", aspect = 941f / 1672f) {
            // the opened places and the one that opens next; further roads stay out of sight
            val next = Places.all.filter { total < it.opens }.minByOrNull { it.opens }
            for (p in Places.all.filter { total >= it.opens || it == next }) {
                val unlocked = total >= p.opens
                val visited = w.cards.any { it.place == p.key }
                Centre(p.x, p.y, 44.dp) {
                    Box(
                        Modifier.size(44.dp).clip(CircleShape).clickable { open = p }.alpha(if (unlocked) 1f else 0.55f),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(Modifier.size(30.dp).velvet(15.dp, fill = if (visited) Color(0xE68E7BC4) else C.velvet), contentAlignment = Alignment.Center) {
                            Icon(if (unlocked) Ic.TRAVEL else Ic.MOON, C.cream, 16.dp)
                        }
                    }
                }
            }
            for (c in away) {
                val p = Places.of(c.trip!!.place)
                At(p.x + 0.06f, p.y + 0.035f, 52.dp) { CreaturePic(c, 52.dp, pose = Pose.TRAVEL, breathe = false) }
            }
        }
        Box(Modifier.fillMaxWidth().height(150.dp).background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(C.night.copy(alpha = 0.85f), Color.Transparent))))
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 14.dp, vertical = 8.dp)) {
            TopBar(tr("Карта странствий", "Map of journeys"), tr("В пути: ${away.size} из ${Engine.MAX_TRIPS} · открыток ${w.cards.size}", "Away: ${away.size} of ${Engine.MAX_TRIPS} · postcards ${w.cards.size}")) { Ui.sending = null; Ui.back() }
            app.nightnest.ui.kit.Tip("map", app.nightnest.domain.tr("Взрослых жильцов можно отправить в странствие – они приносят открытки, вещи и яйца. Новые места открываются, пока копятся ночи.", "Grown residents can go on journeys and bring back postcards, things and eggs. New places open as the nights add up."))
            Spacer(Modifier.weight(1f))
            // who is where now and what earlier journeys brought (#20)
            if (Ui.sending == null) app.nightnest.ui.kit.BookButton(tr("Дневник странствий", "Journey log"), Modifier.align(Alignment.CenterHorizontally), ic = Ic.TRAVEL) { journal = true }
            Ui.sending?.let { id ->
                w.creature(id)?.let { c ->
                    Text(tr("Куда отправится ${c.name}? Выберите место на карте.", "Where will ${c.name} go? Pick a place on the map."), style = T.small.copy(color = C.cream),
                        textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().velvet().padding(12.dp))
                }
            }
        }
        PlaceSheet(w, store, open) { open = null }
        JournalSheet(w, journal) { journal = false }
    }
}

/** The journey log (#20): who is on the road and where, then every journey back home, newest first, with what it brought. */
@Composable
private fun BoxScope.JournalSheet(w: World, open: Boolean, onClose: () -> Unit) {
    val today = java.time.LocalDate.now().toEpochDay()
    Sheet(open, onClose, scroll = true) {
        if (!open) return@Sheet
        Text(tr("Дневник странствий", "Journey log"), style = T.title)
        val away = w.creatures.filter { it.trip != null }.sortedBy { it.trip!!.back }
        app.nightnest.ui.kit.Section(tr("Сейчас в пути", "On the road now"))
        if (away.isEmpty()) Text(tr("Все дома.", "Everyone is home."), style = T.italic)
        for (c in away) {
            val t = c.trip!!
            val left = (t.back - today).toInt()
            JournalRow(c, Places.of(t.place).name,
                if (left <= 0) tr("возвращается сегодня", "back today") else tr("вернётся через ", "back in ") + days(left),
                tr("в пути с ", "on the road since ") + app.nightnest.domain.date(t.left, today))
        }
        app.nightnest.ui.kit.Section(tr("Вернулись", "Came back"))
        val back = w.cards.sortedByDescending { it.day }
        if (back.isEmpty()) Text(tr("Пока никто не возвращался.", "No one has come back yet."), style = T.italic)
        for (card in back) {
            val c = w.creature(card.by)
            val brought = Journeys.finds(w, card).mapNotNull { Journeys.title(it) }
            JournalRow(c, Places.of(card.place).name, app.nightnest.domain.date(card.day, today),
                tr("Принесено: ", "Brought: ") + (listOf(tr("открытку", "a postcard")) + brought).joinToString(", "), picture = app.nightnest.domain.Postcards.picture(w, card))
        }
        Box(Modifier.navigationBarsPadding())
    }
}

@Composable
private fun JournalRow(c: app.nightnest.domain.Creature?, place: String, `when`: String, more: String, picture: String? = null) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp).clip(RoundedCornerShape(14.dp))
        .background(Color(0x55101528)).clickable(enabled = c != null) { c?.let { Ui.creature = it.id } }.padding(8.dp)) {
        Box(Modifier.size(54.dp), contentAlignment = Alignment.Center) {
            if (picture != null) Pic(picture, Modifier.fillMaxSize().clip(RoundedCornerShape(10.dp)), scale = ContentScale.Crop, alpha = 0.55f)
            if (c != null) { if (c.trip != null) CreaturePic(c, 48.dp, pose = Pose.TRAVEL, breathe = false) else CreaturePic(c, 48.dp, breathe = false) }
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text((c?.name ?: tr("Кто-то", "Someone")) + " · " + place, style = T.uiM, maxLines = 1)
            Text(`when`, style = T.tiny.copy(color = C.silver))
            Text(more, style = T.tiny.copy(color = C.cream2))
        }
    }
}


@Composable
private fun BoxScope.PlaceSheet(w: World, store: Store, p: Place?, onClose: () -> Unit) {
    Sheet(p != null, onClose) {
        if (p == null) return@Sheet
        val total = w.nights.size
        val unlocked = total >= p.opens
        val cards = w.cards.count { it.place == p.key }
        Box(Modifier.fillMaxWidth().height(150.dp).clip(RoundedCornerShape(14.dp)).border(1.dp, C.edge, RoundedCornerShape(14.dp))) {
            Pic(app.nightnest.domain.Postcards.latest(w, p.key)?.let { app.nightnest.domain.Postcards.picture(w, it) } ?: "postcard_${p.index}", Modifier.fillMaxSize(), scale = ContentScale.Crop, alpha = if (cards > 0) 1f else 0.35f)
            if (cards == 0) Text(tr("Открытки отсюда пока нет", "No postcard from here yet"), style = T.small.copy(color = C.cream), modifier = Modifier.align(Alignment.Center))
        }
        Spacer(Modifier.height(10.dp))
        Text(p.name, style = T.title)
        Text(p.about, style = T.italic)
        Spacer(Modifier.height(6.dp))
        Text(tr("Дорога: ", "Road: ") + days(Engine.tripDays(w, p)) + (if (cards > 0) tr(" · открыток: $cards", " · postcards: $cards") else ""), style = T.small)
        if (p.wanderer.isNotEmpty()) {
            val met = w.creatures.any { it.species == p.wanderer }
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 6.dp)) {
                Critter(p.wanderer, Pose.GROWN, 40.dp, silhouette = !met, breathe = false)
                Spacer(Modifier.width(8.dp))
                Text(tr("Здесь живёт странник: ", "A wanderer lives here: ") + (if (met) Bestiary.of(p.wanderer).name else "?"), style = T.small)
            }
        }
        Spacer(Modifier.height(12.dp))
        if (!unlocked) {
            Text(tr("Дорога откроется после ${nights(p.opens)}. Осталось ${p.opens - total}.", "The path opens after ${nights(p.opens)}. ${p.opens - total} to go."), style = T.body)
            return@Sheet
        }
        val sending = Ui.sending?.let { w.creature(it) }
        if (sending != null && Engine.canTravel(w, sending)) {
            Btn(tr("Отправить: ${sending.name}", "Send ${sending.name}"), Modifier.fillMaxWidth()) {
                store.send(sending.id, p); Ui.sending = null; onClose()
                Ui.toast = tr("${sending.name} в пути. Вернётся через ", "${sending.name} is on the way. Back in ") + days(Engine.tripDays(w, p)) + "."
            }
            return@Sheet
        }
        val ready = w.creatures.filter { Engine.canTravel(w, it) }
        if (w.creatures.count { it.trip != null } >= Engine.MAX_TRIPS) {
            Text(tr("Сразу в пути могут быть только трое.", "Only three can travel at once."), style = T.italic)
        } else if (ready.isEmpty()) {
            Text(tr("Отправить пока некого: в странствия ходят только взрослые.", "No one to send yet: only grown ones travel."), style = T.italic)
            // who is nearest to grown (#19)
            val soon = w.creatures.filter { it.free && it.stage == 1 && it.sp.family != app.nightnest.domain.Family.GREAT }.sortedByDescending { it.growth }.take(3)
            if (soon.isNotEmpty()) Text(tr("Скоро подрастут: ", "Growing up soon: ") + soon.joinToString(", ") { it.name }, style = T.small, modifier = Modifier.padding(top = 4.dp))
        } else {
            Text(tr("Кого отправить?", "Who goes?"), style = T.small)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 6.dp)) {
                items(ready, key = { it.id }) { c ->
                    Column(Modifier.clip(RoundedCornerShape(12.dp)).clickable(remember { MutableInteractionSource() }, null) {
                        store.send(c.id, p); onClose()
                        Ui.toast = tr("${c.name} в пути. Вернётся через ", "${c.name} is on the way. Back in ") + days(Engine.tripDays(w, p)) + "."
                    }.background(Color(0x22FFFFFF)).padding(6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        CreaturePic(c, 64.dp, breathe = false)
                        Text(c.name, style = T.tiny, maxLines = 1)
                        Text(c.sp.gift.title, style = T.tiny.copy(color = C.faint), maxLines = 1)
                    }
                }
            }
        }
    }
}
