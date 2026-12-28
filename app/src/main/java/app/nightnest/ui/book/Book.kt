package app.nightnest.ui.book

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import app.nightnest.domain.giftText
import app.nightnest.ui.kit.Still
import kotlinx.coroutines.launch
import app.nightnest.data.Store
import app.nightnest.domain.Bestiary
import app.nightnest.domain.Colour
import app.nightnest.domain.Creature
import app.nightnest.domain.DreamTag
import app.nightnest.domain.Engine
import app.nightnest.domain.Family
import app.nightnest.domain.Moon
import app.nightnest.domain.Places
import app.nightnest.domain.Rarity
import app.nightnest.domain.Trait
import app.nightnest.domain.World
import app.nightnest.domain.date
import app.nightnest.domain.days
import app.nightnest.domain.dur
import app.nightnest.domain.inDays
import app.nightnest.domain.tr
import app.nightnest.ui.Screen
import app.nightnest.ui.Ui
import app.nightnest.ui.kit.Btn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.graphics.Brush
import app.nightnest.ui.kit.Tool
import app.nightnest.ui.kit.Ic
import app.nightnest.ui.kit.Icon
import app.nightnest.ui.kit.C
import app.nightnest.ui.kit.Chip
import app.nightnest.ui.kit.CreaturePic
import app.nightnest.ui.kit.Critter
import app.nightnest.ui.kit.Field
import app.nightnest.ui.kit.Ghost
import app.nightnest.ui.kit.Moons
import app.nightnest.ui.kit.Pic
import app.nightnest.ui.kit.Pose
import app.nightnest.ui.kit.Sheet
import app.nightnest.ui.kit.T
import app.nightnest.ui.kit.TopBar
import app.nightnest.ui.kit.Wrap
import app.nightnest.ui.kit.ink
import app.nightnest.ui.kit.paper

/** The book of creatures: a page per family, silhouettes for those not met yet, and «Мои» – everyone you have. */
@Composable
fun BookScreen(w: World, store: Store) {
    val owned = Engine.owned(w)
    var look by remember { mutableStateOf<Look?>(null) }
    // sent here to see an egg just laid by a pair (#23)
    androidx.compose.runtime.LaunchedEffect(Ui.egg) { Ui.egg?.let { look = Look.OfEgg(it); Ui.egg = null } }
    var families by remember { mutableStateOf(false) }
    var picking by remember { mutableStateOf(false) }
    val page = Ui.bookPage
    androidx.compose.runtime.LaunchedEffect(page) { if (page != "mine" && page != "finds") Ui.bookFamily = page }
    Box(Modifier.fillMaxSize().background(C.night)) {
        Pic("bg_book", Modifier.fillMaxSize(), scale = ContentScale.Crop)
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 8.dp)) {
            TopBar(tr("Книга существ", "Book of creatures"), tr("Встречено ${owned.size} из ${Bestiary.all.size}", "Met ${owned.size} of ${Bestiary.all.size}"), onPaper = true) { Ui.back() }
            app.nightnest.ui.kit.Tip("book", app.nightnest.domain.tr("Силуэты – те, кого вы ещё не встречали. Какая ночь приводит семью – написано вверху страницы, а у редких – ещё и под силуэтом.", "Silhouettes are the ones you haven't met yet. Which night brings the family is at the top of the page; rare ones say more under the silhouette."), onPaper = true)
            Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Tab(tr("Семьи", "Families"), page != "mine" && page != "finds", Modifier.weight(1f)) { Ui.bookPage = Ui.bookFamily }
                Tab(tr("Мои", "Mine"), page == "mine", Modifier.weight(1f)) { Ui.bookPage = "mine" }
                Tab(tr("Находки", "Finds"), page == "finds", Modifier.weight(1f)) { Ui.bookPage = "finds" }
            }
            when (page) { "mine" -> Mine(w) { picking = true }; "finds" -> Finds(w) { look = it }; else -> FamilyPage(w, Family.of(page), owned) { families = true } }
        }
        FindSheet(w, store, look) { look = null }
        FamilySheet(owned, families) { families = false }
        PickSheet(w, picking) { picking = false }
    }
}

@Composable
private fun FamilyPage(w: World, f: Family, owned: Set<String>, onAll: () -> Unit) {
    val list = Bestiary.family(f)
    val have = list.count { it.key in owned }
    Column(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp)) {
        // the family's name opens the list of all; the arrows turn to the next one
        val at = Family.BOOK.indexOf(f)
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 6.dp)) {
            PageTurn(Ic.LEFT, tr("Предыдущая семья", "Previous family")) { Ui.bookPage = Family.BOOK[(at - 1).mod(Family.BOOK.size)].key }
            Row(Modifier.weight(1f).padding(horizontal = 4.dp).paper(14.dp).clickable(onClick = onAll).padding(horizontal = 10.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                FamilyMark(f, 34.dp)
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f)) {
                    Text(f.title, style = T.h3.ink(), maxLines = 1)
                    Text(tr("встречено $have из ${list.size}", "met $have of ${list.size}"), style = T.tiny.ink(C.ink2), maxLines = 1)
                }
                Text("▾", style = T.h3.ink(C.ink2))
            }
            PageTurn(Ic.RIGHT, tr("Следующая семья", "Next family")) { Ui.bookPage = Family.BOOK[(at + 1).mod(Family.BOOK.size)].key }
        }
        Text(f.about, style = T.italic.ink(C.ink2))
        Text(f.grow, style = T.small.ink(C.ink2), modifier = Modifier.padding(top = 2.dp))
        Spacer(Modifier.height(10.dp))
        LazyVerticalGrid(GridCells.Fixed(3), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(list, key = { it.key }) { s ->
                val mine = s.key in owned
                val n = w.creatures.count { it.species == s.key }
                Column(
                    Modifier.clip(RoundedCornerShape(12.dp)).clickable { Ui.species = s.key }.padding(4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(Modifier.fillMaxWidth().aspectRatio(1f), contentAlignment = Alignment.Center) {
                        Critter(s.key, Pose.GROWN, 96.dp, silhouette = !mine, alpha = if (mine) 1f else 0.55f, breathe = false)
                    }
                    Text(if (mine) s.name else "?", style = T.name.ink(), textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        if (mine) (if (n > 1) "×$n" else "") + (if (s.rarity == Rarity.RARE) tr(" редкий", " rare") else "")
                        else if (s.rarity == Rarity.RARE || f == Family.WANDER) s.hint else "",
                        style = T.tiny.ink(C.ink2), textAlign = TextAlign.Center, maxLines = 3,
                    )
                }
            }
        }
    }
}

/** The three parts of the book, like bookmarks along the top of the page. */
@Composable
private fun Tab(text: String, on: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Box(modifier.height(42.dp).clip(RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp, bottomStart = 4.dp, bottomEnd = 4.dp))
        .background(if (on) C.night2 else C.paper2).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        Text(text, style = T.name.ink(if (on) C.cream else C.ink), maxLines = 1)
    }
}

@Composable
private fun PageTurn(ic: Ic, what: String, onClick: () -> Unit) {
    Box(Modifier.size(width = 34.dp, height = 48.dp).clip(RoundedCornerShape(12.dp)).clickable(onClickLabel = what, onClick = onClick).semantics { contentDescription = what }, contentAlignment = Alignment.Center) { Icon(ic, C.ink, 22.dp) }
}

/** A family's egg; the great ones have the egg of the year. */
@Composable
private fun FamilyMark(f: Family, size: androidx.compose.ui.unit.Dp) = app.nightnest.ui.kit.EggPic(f.key, size)

/** Every family at once, with how many of it were met. */
@Composable
private fun BoxScope.FamilySheet(owned: Set<String>, open: Boolean, onClose: () -> Unit) {
    Sheet(open, onClose, scroll = true) {
        Text(tr("Семьи", "Families"), style = T.title)
        Spacer(Modifier.height(8.dp))
        for (row in Family.BOOK.chunked(2)) Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (f in row) {
                val all = Bestiary.family(f)
                val on = Ui.bookPage == f.key
                Row(Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).background(if (on) Color(0x40D4C2F5) else Color(0x14FFFFFF))
                    .border(1.dp, if (on) C.moonlight else Color.Transparent, RoundedCornerShape(14.dp))
                    .clickable { Ui.bookPage = f.key; onClose() }.padding(horizontal = 8.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                    FamilyMark(f, 38.dp)
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(f.title, style = T.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(tr("${all.count { it.key in owned }} из ${all.size}", "${all.count { it.key in owned }} of ${all.size}"), style = T.tiny)
                    }
                }
            }
        }
    }
}

/** Who to show among your own: every choice in sight, each with how many it would leave; the parts add up. */
@Composable
private fun BoxScope.PickSheet(w: World, open: Boolean, onClose: () -> Unit) {
    val today = java.time.LocalDate.now().toEpochDay()
    Sheet(open, onClose, scroll = true) {
        if (!open) return@Sheet
        val p = Ui.pick
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(tr("Кого показать", "Who to show"), style = T.title, modifier = Modifier.weight(1f))
            if (!p.any) app.nightnest.ui.kit.Link(tr("Сбросить", "Clear")) { Ui.pick = app.nightnest.domain.Pick(sort = p.sort) }
        }
        @Composable fun part(title: String, keys: List<String>, now: String, with: (String) -> app.nightnest.domain.Pick) {
            app.nightnest.ui.kit.Section(title)
            Wrap(gap = 6.dp) {
                for (k in keys) {
                    val n = with(k).of(w, today).size
                    if (n > 0 || now == k) Chip(app.nightnest.domain.Pick.title(k) + " · $n", now == k) { Ui.pick = with(if (now == k) "" else k) }
                }
            }
        }
        part(tr("Где", "Where"), app.nightnest.domain.Pick.WHERE, p.where) { p.copy(where = it) }
        part(tr("Возраст", "Age"), app.nightnest.domain.Pick.AGE, p.age) { p.copy(age = it) }
        part(tr("Семья", "Family"), Family.BOOK.map { it.key }, p.family) { p.copy(family = it) }
        app.nightnest.ui.kit.Section(tr("Порядок", "Order"))
        Wrap(gap = 6.dp) { for (k in app.nightnest.domain.Pick.SORT) Chip(app.nightnest.domain.Pick.title(k), p.sort == k) { Ui.pick = p.copy(sort = k) } }
        Spacer(Modifier.height(14.dp))
        Btn(tr("Показать: ", "Show: ") + p.of(w, today).size, Modifier.fillMaxWidth()) { onClose() }
    }
}

@Composable
private fun Mine(w: World, onPick: () -> Unit) {
    val today = java.time.LocalDate.now().toEpochDay()
    val p = Ui.pick
    val list = remember(w, p) { p.of(w, today) }
    Column(Modifier.fillMaxWidth().padding(horizontal = 6.dp)) {
        // what is chosen, each taken off at a tap; with nothing chosen – the two asked for most
        androidx.compose.foundation.layout.FlowRow(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(Modifier.height(38.dp).clip(RoundedCornerShape(19.dp)).background(C.night2).clickable(onClick = onPick).padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(tr("Отбор", "Filter") + " ▾", style = T.small.copy(color = C.cream), maxLines = 1)
            }
            if (p.where.isNotEmpty()) Chip(app.nightnest.domain.Pick.title(p.where) + "  ✕", true, onPaper = true) { Ui.pick = p.copy(where = "") }
            if (p.age.isNotEmpty()) Chip(app.nightnest.domain.Pick.title(p.age) + "  ✕", true, onPaper = true) { Ui.pick = p.copy(age = "") }
            if (p.family.isNotEmpty()) Chip(app.nightnest.domain.Pick.title(p.family) + "  ✕", true, onPaper = true) { Ui.pick = p.copy(family = "") }
            if (p.any) {
                Chip(app.nightnest.domain.Pick.title("nest"), false, onPaper = true) { Ui.pick = p.copy(where = "nest") }
                Chip(app.nightnest.domain.Pick.title("grown"), false, onPaper = true) { Ui.pick = p.copy(age = "grown") }
            }
        }
        Text((if (p.where == "sky") tr("Звёзд: ", "Stars: ") else tr("Жильцов: ", "Creatures: ")) + list.size + " · " + app.nightnest.domain.Pick.title(p.sort).lowercase(), style = T.tiny.ink(C.ink2), modifier = Modifier.padding(start = 4.dp, bottom = 6.dp))
        if (list.isEmpty()) Text(if (p.any) tr("Пока никого.", "No one yet.") else tr("Таких нет. Снимите что-нибудь из отбора.", "None like that. Take something off the filter."), style = T.italic.ink(C.ink2), modifier = Modifier.padding(20.dp))
        // another filter starts from the top
        LazyVerticalGrid(GridCells.Fixed(4), state = androidx.compose.runtime.key(p) { androidx.compose.foundation.lazy.grid.rememberLazyGridState() }, horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(list, key = { it.id }) { c ->
                Column(Modifier.clip(RoundedCornerShape(10.dp)).clickable { Ui.look(c.id, list.map { it.id }) }.padding(2.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    CreaturePic(c, 70.dp, breathe = false, today = today)
                    Text(c.name, style = T.tiny.ink(), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    // the age at a glance, and who is free to travel (#19)
                    AgeTag(c, w.eggUnder(c.id) != null)
                    Text(c.sp.family.title, style = T.tiny.ink(C.ink2).copy(fontSize = 10.sp), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

/** What the nights and journeys brought: eggs waiting in the basket, trinkets on the shelf, postcards. */
@Composable
private fun Finds(w: World, onLook: (Look) -> Unit) {
    val today = java.time.LocalDate.now().toEpochDay()
    androidx.compose.foundation.lazy.LazyColumn(Modifier.fillMaxWidth().padding(horizontal = 6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        item {
            FindsTitle(tr("Корзинка", "The basket"), tr("Запасные яйца от дрёмы, странствий и пар. Вечером, нажав «Укладываться», выберите одно из них вместо ночного – или коснитесь яйца и посадите на него наседку.",
                "Spare eggs from naps, journeys and pairs. In the evening, after «Time for bed», pick one instead of the night egg – or tap an egg and seat a resident on it."))
            if (w.eggs.isEmpty()) Text(tr("Пока пусто.", "Empty for now."), style = T.italic.ink(C.ink2), modifier = Modifier.padding(vertical = 6.dp))
            else androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(w.eggs, key = { it.id }) { e ->
                    Column(Modifier.width(84.dp).clip(RoundedCornerShape(10.dp)).clickable { onLook(Look.OfEgg(e.id)) }, horizontalAlignment = Alignment.CenterHorizontally) {
                        val sitter = w.creature(e.sitter)
                        if (sitter == null) app.nightnest.ui.kit.EggPic(e.kind, 52.dp) else OnEgg(sitter, e.kind, 52.dp)
                        val name = when (e.kind) {
                            "kin" -> tr("Яйцо рода", "Kin egg")
                            "wander" -> tr("Яйцо странника", "Wanderer's egg")
                            else -> Family.of(e.kind).title
                        }
                        Text(name, style = T.tiny.ink(), textAlign = TextAlign.Center, maxLines = 2)
                        Text(if (sitter != null) nightsLeft(e) else date(e.got, today), style = T.tiny.ink(C.inkFaint), maxLines = 1)
                    }
                }
            }
        }
        item {
            val have = w.decor.toSet()
            FindsTitle(tr("Полка", "The shelf"), tr("Безделушки из странствий: ", "Trinkets from journeys: ") + "${have.size} " + tr("из ", "of ") + "${app.nightnest.domain.Decor.all.size}.")
            for (row in app.nightnest.domain.Decor.all.chunked(4)) {
                Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                    for (d in row) Column(Modifier.weight(1f).clip(RoundedCornerShape(10.dp)).clickable(enabled = d.index in have) { onLook(Look.OfDecor(d.index)) }, horizontalAlignment = Alignment.CenterHorizontally) {
                        val got = d.index in have
                        Pic("decor_${d.index}", Modifier.size(56.dp), alpha = if (got) 1f else 0.18f,
                            filter = if (got) null else androidx.compose.ui.graphics.ColorFilter.tint(C.ink2))
                        Text(if (got) d.name else "?", style = T.tiny.ink(if (got) C.ink else C.inkFaint), textAlign = TextAlign.Center, maxLines = 2)
                    }
                    repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
        item {
            FindsTitle(tr("Открытки", "Postcards"), tr("Их присылают жильцы из странствий.", "Residents send them from their journeys."))
            if (w.cards.isEmpty()) Text(tr("Пока ни одной. Отправьте кого-нибудь в путь с карты.", "None yet. Send someone on a journey from the map."), style = T.italic.ink(C.ink2), modifier = Modifier.padding(vertical = 6.dp))
        }
        items(w.cards.sortedByDescending { it.day }.chunked(2)) { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (c in row) Column(Modifier.weight(1f).clip(RoundedCornerShape(8.dp)).clickable { onLook(Look.OfCard(w.cards.indexOf(c))) }) {
                    val p = Places.of(c.place)
                    Pic(app.nightnest.domain.Postcards.picture(w, c), Modifier.fillMaxWidth().height(110.dp).clip(RoundedCornerShape(8.dp)).border(1.dp, C.paperEdge, RoundedCornerShape(8.dp)),
                        scale = androidx.compose.ui.layout.ContentScale.Crop)
                    Text(tr(p.ru, p.en), style = T.tiny.ink(), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 3.dp))
                    Text(date(c.day, today) + (w.creature(c.by)?.let { " · " + it.name } ?: ""), style = T.tiny.ink(C.inkFaint), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
        item { Spacer(Modifier.height(20.dp)) }
    }
}

@Composable
private fun FindsTitle(title: String, sub: String) {
    Text(title, style = T.h3.ink(), modifier = Modifier.padding(top = 12.dp))
    Text(sub, style = T.tiny.ink(C.ink2), modifier = Modifier.padding(bottom = 6.dp))
}

/** «ещё 2–3 ночи»: how long an egg still needs under its sitter. */
fun nightsLeft(e: app.nightnest.domain.Egg): String {
    val r = Engine.nightsLeft(e)
    return when {
        r.last == 1 -> tr("ещё одна ночь", "one more night")
        r.first == r.last -> tr("ещё ${r.last} ночи", "${r.last} more nights")
        else -> tr("ещё ${r.first}–${r.last} ночи", "${r.first}–${r.last} more nights")
    }
}

/** A resident asleep on an egg (#29): the egg shows from under it. */
@Composable
private fun OnEgg(c: Creature, kind: String, size: androidx.compose.ui.unit.Dp) {
    Box(Modifier.size(size), contentAlignment = Alignment.BottomCenter) {
        app.nightnest.ui.kit.EggPic(kind, size * 0.62f)
        Box(Modifier.align(Alignment.TopCenter)) { CreaturePic(c, size * 0.68f, pose = Pose.ASLEEP, breathe = false) }
    }
}

/** Who sits on this egg and for how long. */
@Composable
private fun androidx.compose.foundation.layout.ColumnScope.Sitting(w: World, store: Store, e: app.nightnest.domain.Egg) {
    val c = w.creature(e.sitter) ?: return
    FindRow(Ic.HOME, tr("Наседка", "Sitter"), c.name, who = c)
    FindRow(Ic.MOON, tr("Осталось", "Left"), nightsLeft(e))
    Text(tr("Каждая ночь, записанная утром, греет яйцо, а если вы выспались – греет сильнее. Малыш вылупится вместе с ночным.", "Every night you write down in the morning warms the egg, and one with enough sleep warms it more. The little one hatches along with the night's."),
        style = T.small, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 10.dp))
    app.nightnest.ui.kit.Link(tr("Отпустить наседку", "Let the sitter go"), Modifier.align(Alignment.CenterHorizontally).padding(top = 6.dp)) {
        store.unsit(e.id); Ui.toast = tr("Яйцо снова в корзинке, тепло в нём осталось.", "The egg is back in the basket and keeps its warmth.")
    }
}

/** Seats a grown resident on the egg, or says why no one can sit now. */
@Composable
private fun androidx.compose.foundation.layout.ColumnScope.SeatOne(w: World, store: Store, e: app.nightnest.domain.Egg) {
    val ready = w.creatures.filter { Engine.canSit(w, it) }.sortedWith(compareBy<Creature> { it.fav }.thenByDescending { it.id })
    val busy = w.eggs.mapNotNull { w.creature(it.sitter) }
    Text(tr("Или посадите наседку", "Or seat a resident on it"), style = T.h3, modifier = Modifier.padding(top = 14.dp))
    val why = when {
        w.evening?.egg == e.id -> tr("Это яйцо уже лежит в гнезде на эту ночь.", "This egg is already laid for tonight.")
        busy.size >= Engine.seats(w) -> tr("Сейчас место наседки занято: ", "The sitter's place is taken: ") + busy.joinToString(", ") { it.name } + "." +
            if (Engine.seats(w) == 1) tr(" Второе откроется, когда яиц в корзинке станет больше ${Engine.MANY_EGGS}.", " A second one opens when the basket holds more than ${Engine.MANY_EGGS} eggs.") else ""
        ready.isEmpty() -> tr("Для этого нужен взрослый жилец, который сейчас не в пути.", "It takes a grown resident who is not away.")
        else -> null
    }
    Text(why ?: tr("Взрослый жилец высидит яйцо за три ночи, а если будете высыпаться – за две. Ночное яйцо вылупится как обычно.", "A grown resident hatches it in three nights, or in two if you get enough sleep. The night egg hatches as usual."),
        style = T.small, modifier = Modifier.padding(top = 4.dp))
    if (why == null) LazyRow(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        items(ready, key = { it.id }) { c ->
            Column(Modifier.width(84.dp).clip(RoundedCornerShape(14.dp)).clickable {
                store.sit(e.id, c.id); Ui.toast = tr("${c.name} греет яйцо.", "${c.name} warms the egg.")
            }.padding(4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                CreaturePic(c, 70.dp, breathe = false)
                Text(c.name, style = T.tiny.copy(color = C.cream), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

/** A find to look at closely: an egg in the basket, a trinket on the shelf or a postcard. */
sealed interface Look {
    data class OfEgg(val id: Long) : Look
    data class OfDecor(val index: Int) : Look
    data class OfCard(val index: Int) : Look
}

/** A find large, with who brought it, when and from where. */
@Composable
private fun BoxScope.FindSheet(w: World, store: Store, look: Look?, onClose: () -> Unit) {
    val today = java.time.LocalDate.now().toEpochDay()
    Sheet(look != null, onClose) {
        when (look) {
            is Look.OfEgg -> {
                val e = w.eggs.firstOrNull { it.id == look.id } ?: return@Sheet
                Box(Modifier.fillMaxWidth().height(190.dp), contentAlignment = Alignment.Center) {
                    val sitter = w.creature(e.sitter)
                    if (sitter == null) app.nightnest.ui.kit.EggPic(e.kind, 150.dp) else OnEgg(sitter, e.kind, 180.dp)
                }
                val name = when (e.kind) {
                    "kin" -> tr("Яйцо рода", "Kin egg")
                    "wander" -> tr("Яйцо странника", "Wanderer's egg")
                    else -> tr("Яйцо: ", "Egg: ") + Family.of(e.kind).title.lowercase()
                }
                Text(name, style = T.title, modifier = Modifier.align(Alignment.CenterHorizontally))
                Spacer(Modifier.height(12.dp))
                FindRow(Ic.CALENDAR, tr("Получено", "Received"), date(e.got, today))
                when {
                    e.kind == "kin" -> {
                        val ps = e.parents.mapNotNull { w.creature(it) }
                        for (p in ps) FindRow(Ic.KIN, tr("Родитель", "Parent"), p.name + " · " + p.sp.name, who = p, among = ps.map { it.id })
                    }
                    e.from == "nap" -> FindRow(Ic.NAP, tr("Откуда", "From"), tr("Принесла дрёма", "A nap brought it"))
                    e.from == "comeback" -> FindRow(Ic.HOME, tr("Откуда", "From"), tr("Гнездо ждало вас после долгого перерыва", "The nest waited for you after a long break"))
                    e.from.isNotEmpty() -> {
                        val p = Places.of(e.from)
                        FindRow(Ic.MAP, tr("Откуда", "From"), tr(p.ru, p.en))
                        w.creature(e.by)?.let { FindRow(Ic.TRAVEL, tr("Кто принёс", "Brought by"), it.name, who = it) }
                    }
                }
                if (e.sitter != 0L) Sitting(w, store, e)
                else if (e.kind == "kin") Text(tr("Вечером нажмите «Укладываться» и выберите это яйцо вместо ночного. Утром вылупится малыш: чаще всего того же вида, что один из родителей, а нрав возьмёт у кого-то из них.", "In the evening tap «Time for bed» and pick this egg instead of the night one. In the morning a little one hatches: most often of one parent's species, with the nature of one of them."),
                    style = T.small, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 10.dp))
                else Text(tr("Чтобы оно проснулось, вечером нажмите «Укладываться» и выберите его вместо ночного яйца. Утром из него вылупится существо этой семьи, какой бы ни была ночь.", "To wake it, tap «Time for bed» in the evening and pick it instead of the night egg. In the morning a creature of its family hatches, whatever the night was like."),
                    style = T.small, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 10.dp))
                if (e.sitter == 0L) SeatOne(w, store, e)
            }
            is Look.OfDecor -> {
                val d = app.nightnest.domain.Decor.all.getOrNull(look.index) ?: return@Sheet
                Box(Modifier.fillMaxWidth().height(210.dp), contentAlignment = Alignment.Center) { Pic("decor_${d.index}", Modifier.size(190.dp)) }
                Text(d.name, style = T.title, modifier = Modifier.align(Alignment.CenterHorizontally))
                Spacer(Modifier.height(12.dp))
                val got = w.decorGot[d.index]
                if (got == null) FindRow(Ic.CALENDAR, tr("Когда", "When"), tr("Давно – ещё до того, как гнездо стало это записывать", "Long ago – before the nest kept track"))
                else {
                    FindRow(Ic.CALENDAR, tr("Когда", "When"), date(got.day, today))
                    val p = Places.of(got.place)
                    FindRow(Ic.MAP, tr("Откуда", "From"), tr(p.ru, p.en))
                    w.creature(got.by)?.let { FindRow(Ic.TRAVEL, tr("Кто принёс", "Brought by"), it.name, who = it) }
                }
            }
            is Look.OfCard -> {
                val c = w.cards.getOrNull(look.index) ?: return@Sheet
                val p = Places.of(c.place)
                PostcardView(w, c)
                Text(tr("Нажмите, чтобы перевернуть", "Tap to turn it over"), style = T.tiny, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 6.dp))
                Spacer(Modifier.height(10.dp))
                Text(tr(p.ru, p.en), style = T.title, modifier = Modifier.align(Alignment.CenterHorizontally))
                Text(tr(p.aboutRu, p.aboutEn), style = T.italic, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 8.dp))
                FindRow(Ic.CALENDAR, tr("Пришла", "Arrived"), date(c.day, today))
                w.creature(c.by)?.let { FindRow(Ic.TRAVEL, tr("Кто прислал", "Sent by"), it.name, who = it) }
                val more = w.cards.count { it.place == c.place }
                if (more > 1) Text(tr("Открыток отсюда: $more", "Postcards from here: $more"), style = T.small, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 6.dp))
            }
            null -> {}
        }
    }
}

/** One line of a find: an icon, what it is, and – if a creature – its small picture, which opens its card. */
@Composable
private fun FindRow(ic: Ic, label: String, value: String, who: Creature? = null, among: List<Long> = emptyList()) {
    val today = java.time.LocalDate.now().toEpochDay()
    Row(
        Modifier.fillMaxWidth().padding(vertical = 4.dp).clip(RoundedCornerShape(12.dp))
            .then(if (who != null) Modifier.clickable { Ui.look(who.id, among) } else Modifier).padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) { app.nightnest.ui.kit.Icon(ic, C.cream, 22.dp) }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(label.uppercase(), style = T.tiny.copy(color = C.faint))
            Text(value, style = T.ui)
        }
        if (who != null) {
            CreaturePic(who, 44.dp, breathe = false, today = today)
            Text("›", style = T.title.copy(color = C.faint), modifier = Modifier.padding(start = 4.dp))
        }
    }
}

// ——— the species page ———

@Composable
fun BoxScope.SpeciesSheet(w: World, store: Store) {
    val key = Ui.species
    Sheet(key != null, { Ui.species = null }) {
        if (key == null) return@Sheet
        val s = Bestiary.of(key)
        val mine = w.creatures.filter { it.species == key }
        val met = mine.isNotEmpty()
        Row(verticalAlignment = Alignment.CenterVertically) {
            Critter(key, Pose.GROWN, 130.dp, silhouette = !met && w.guest?.species != key)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(if (met || w.guest?.species == key) s.name else "?", style = T.title)
                Text(s.family.title + when (s.rarity) { Rarity.RARE -> tr(" · редкий", " · rare"); Rarity.UNCOMMON -> tr(" · нечастый", " · uncommon"); else -> "" }, style = T.small)
                Text(tr("Дар: ", "Gift: ") + s.gift.title, style = T.uiM.copy(color = C.silver), modifier = Modifier.padding(top = 6.dp))
                Text(s.giftText(), style = T.tiny)
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(if (met) s.about else s.hint, style = T.body)
        if (w.guest?.species == key && w.guest?.stayed == false) {
            Text(tr("Гостит у вас на этой неделе. Останется после трёх ровных ночей.", "Visiting this week. Stays after three steady nights."), style = T.italic, modifier = Modifier.padding(top = 6.dp))
        }
        if (mine.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            Text(tr("Ваши: ${mine.size}", "Yours: ${mine.size}"), style = T.small)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 6.dp)) {
                items(mine, key = { it.id }) { c ->
                    Column(Modifier.clip(RoundedCornerShape(12.dp)).clickable { Ui.species = null; Ui.look(c.id, mine.map { it.id }) }.padding(4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        CreaturePic(c, 64.dp, breathe = false)
                        Text(c.name, style = T.tiny, maxLines = 1)
                    }
                }
            }
        }
    }
}

// ——— one creature ———

@Composable
fun BoxScope.CreatureSheet(w: World, store: Store) {
    val id = Ui.creature
    val c = id?.let { w.creature(it) }
    var confirmSky by remember(id) { mutableStateOf(false) }
    var renaming by remember(id) { mutableStateOf(false) }
    var name by remember(id) { mutableStateOf(c?.name ?: "") }
    Sheet(c != null, { Ui.creature = null }, scroll = true) {
        if (c == null) return@Sheet
        val today = store.today()
        // the neighbours in the list it was opened from; from elsewhere – everyone who is here (#25)
        val flock = Ui.flock.filter { w.creature(it) != null }.takeIf { c.id in it && it.size > 1 }
            ?: w.creatures.filter { it.here == c.here }.sortedByDescending { it.id }.map { it.id }
      Leaf(flock, c.id) {
        // ——— who it is ———
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(128.dp).clip(CircleShape).background(Brush.radialGradient(listOf(Color(0x33D4C2F5), Color.Transparent))), contentAlignment = Alignment.Center) {
                CreaturePic(c, 118.dp, today = today, pose = if (c.trip != null) Pose.TRAVEL else Pose.of(c))
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                if (renaming) Field(name, { name = it }, tr("Имя", "Name"), onDone = { store.rename(c.id, name); renaming = false })
                else Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(c.name, style = T.title, maxLines = 1, modifier = Modifier.weight(1f, fill = false).clickable { renaming = true })
                    Icon(Ic.PEN, C.faint, 13.dp, Modifier.padding(start = 6.dp).clickable { renaming = true })
                }
                Text(c.sp.name + " · " + c.sp.family.title, style = T.small.copy(color = C.silver), modifier = Modifier.clickable { Ui.creature = null; Ui.species = c.species })
                Spacer(Modifier.height(8.dp))
                Moons(c.stage, progress(c))
                Text(stageName(c, today), style = T.tiny, modifier = Modifier.padding(top = 4.dp))
            }
            if (c.here) Box(Modifier.size(44.dp).clip(CircleShape).clickable { store.fav(c.id) }, contentAlignment = Alignment.Center) {
                Text(if (c.fav) "★" else "☆", style = T.title.copy(color = if (c.fav) C.silver else C.faint))
            }
        }
        Spacer(Modifier.height(8.dp))
        app.nightnest.ui.kit.Tip("creature", tr("Жилец растёт от «своих» ночей, а через год становится старейшиной. В гнезде живут семеро – их дары работают, пока они дома.",
            "A resident grows from its own kind of night and becomes an elder after a year. Seven live in the nest – their gifts work while they are home."))

        // ——— the gift, the thing that matters most for the nest ———
        Row(Modifier.fillMaxWidth().padding(top = 6.dp).clip(RoundedCornerShape(14.dp)).background(Color(0x1FD4C2F5))
            .border(1.dp, Color(0x40D4C2F5), RoundedCornerShape(14.dp)).padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Ic.STAR, C.silver, 22.dp)
            Spacer(Modifier.width(12.dp))
            Column {
                Text(tr("Дар: ", "Gift: ") + c.sp.gift.title, style = T.uiM.copy(color = C.silver))
                val grow = c.sp.gift == app.nightnest.domain.Gift.GROW
                val works = c.home && c in Engine.residents(w)
                Text(c.sp.giftText() + if (!works && !grow) tr(" Действует, пока живёт в гнезде.", " Works while it lives in the nest.") else "", style = T.tiny.copy(color = C.cream))
                if (grow && works) {
                    val kin = Engine.raisedBy(w, c)
                    Text(if (kin.isEmpty()) tr("Сейчас других из этой семьи в гнезде нет.", "No one else of this family is in the nest now.") else tr("Сейчас растут: ", "Growing now: ") + kin.joinToString(", ") { it.name },
                        style = T.tiny.copy(color = C.silver), modifier = Modifier.padding(top = 3.dp))
                }
            }
        }

        // ——— facts, one per line ———
        Column(Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            val n = w.night(c.born)
            Fact(Ic.EGG, tr("Вылупление", "Hatched"), date(c.born, today),
                Moon.name(c.born - 1) + (n?.let { tr(" · после ", " · after ") + dur(it.minutes) + tr(" сна", " of sleep") } ?: ""))
            val fest = c.festival.takeIf { it.isNotEmpty() }?.let { f -> app.nightnest.domain.Festival.entries.firstOrNull { it.key == f.substringBefore(':') }?.let { it.title + " " + f.substringAfter(':') } }
            Fact(Ic.SUN, tr("Нрав", "Nature"), Trait.of(c.trait).title, fest?.let { tr("родился в ", "born on ") + it }, highlight = fest != null)
            val kids = Engine.children(w, c.id)
            val eggs = Engine.kinEggs(w, c.id)
            val parents = c.parents.mapNotNull { w.creature(it) }
            if (parents.isNotEmpty() || kids.isNotEmpty() || eggs.isNotEmpty() || c.gen > 1) { Fact(Ic.KIN, tr("Род", "Kin"),
                if (c.gen > 1) tr("${c.gen}-е колено", "generation ${c.gen}") else tr("первое колено", "first generation"), null)
                Kin(w, c, parents, kids, eggs)
            }
            when {
                !c.here -> Fact(Ic.SKY, tr("Сейчас", "Now"), tr("Звезда над гнездом", "A star over the nest"), tr("с ", "since ") + date(c.star, today))
                w.eggUnder(c.id) != null -> Fact(Ic.EGG, tr("Сейчас", "Now"), tr("Высиживает яйцо", "Sits on an egg"), nightsLeft(w.eggUnder(c.id)!!) + tr(" · в путь пока нельзя", " · no journeys for now"))
                c.trip != null -> { val p = Places.of(c.trip.place); Fact(Ic.TRAVEL, tr("Сейчас", "Now"), tr("В пути: ", "Away: ") + p.name, tr("вернётся ", "back ") + inDays((c.trip.back - today).toInt())) }
                else -> Fact(Ic.HOME, tr("Сейчас", "Now"), if (c.home && c in Engine.residents(w)) tr("Живёт в гнезде", "Lives in the nest") else tr("Гуляет в долине", "Roams the valley"),
                    if (c.home && c in Engine.residents(w)) tr("растёт, дар работает", "grows, the gift works")
                    else tr("не растёт, дар не работает · вернуть можно в любой момент", "doesn't grow, no gift · can come back any time"))
            }
        }
        Spacer(Modifier.height(14.dp))
        if (c.here && c.trip == null) Actions(w, store, c, today) { confirmSky = true }
        if (confirmSky) {
            Spacer(Modifier.height(10.dp))
            Text(tr("${c.name} поднимется в небо и станет звездой над гнездом. Вернуть нельзя, но звезда останется навсегда.", "${c.name} will rise into the sky and become a star over the nest. It cannot be undone, but the star stays forever."), style = T.small.copy(color = C.cream))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(top = 8.dp)) {
                Ghost(tr("Не сейчас", "Not now"), Modifier.weight(1f)) { confirmSky = false }
                Btn(tr("Отпустить", "Let go"), Modifier.weight(1f)) { store.toSky(c.id); Ui.creature = null; Ui.toast = tr("Над гнездом зажглась новая звезда.", "A new star lit up over the nest.") }
            }
        }
      }
    }
}

/**
 * One card among its neighbours (#25): it follows the finger sideways and gives way to the next or the previous one;
 * the arrows on top do the same.
 */
@Composable
private fun Leaf(flock: List<Long>, id: Long, content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    val at = flock.indexOf(id)
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val shift = remember { androidx.compose.animation.core.Animatable(0f) }
    var wide by remember { mutableStateOf(1) }
    // read inside the gesture, which outlives a change of card
    val now by androidx.compose.runtime.rememberUpdatedState(flock to at)
    fun go(step: Int) {
        val (f, i) = now
        val to = f.getOrNull(i + step)
        scope.launch {
            if (to != null) {
                shift.animateTo(-step * wide.toFloat(), tween(if (Still.on) 0 else 150))
                Ui.creature = to
                shift.snapTo(step * wide * 0.5f)
            }
            shift.animateTo(0f, tween(if (Still.on) 0 else 200))
        }
    }
    Column(
        Modifier.fillMaxWidth().onSizeChanged { wide = it.width }.testTag("leaf").pointerInput(Unit) {
            val far = 56.dp.toPx()
            detectHorizontalDragGestures(
                onDragEnd = { val x = shift.value; go(if (x < -far) 1 else if (x > far) -1 else 0) },
                onDragCancel = { go(0) },
            ) { change, dx ->
                change.consume()
                val (f, i) = now
                // at the ends of the list the card gives only a little
                val free = f.getOrNull(if (shift.value + dx < 0) i + 1 else i - 1) != null
                scope.launch { shift.snapTo(shift.value + if (free) dx else dx * 0.25f) }
            }
        },
    ) {
        if (at >= 0 && flock.size > 1) Row(Modifier.align(Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically) {
            Turn(Ic.LEFT, tr("Предыдущий", "Previous"), at > 0) { go(-1) }
            Text(tr("${at + 1} из ${flock.size}", "${at + 1} of ${flock.size}"), style = T.tiny.copy(color = C.faint), textAlign = TextAlign.Center, modifier = Modifier.width(76.dp))
            Turn(Ic.RIGHT, tr("Следующий", "Next"), at < flock.lastIndex) { go(1) }
        }
        Column(Modifier.fillMaxWidth().graphicsLayer { translationX = shift.value; alpha = 1f - (kotlin.math.abs(shift.value) / wide).coerceIn(0f, 1f) * 0.8f }, content = content)
    }
}

@Composable
private fun Turn(ic: Ic, what: String, on: Boolean, onClick: () -> Unit) {
    Box(Modifier.size(width = 48.dp, height = 36.dp).clip(CircleShape).clickable(enabled = on, onClickLabel = what, onClick = onClick).semantics { contentDescription = what }, contentAlignment = Alignment.Center) {
        Icon(ic, if (on) C.cream2 else C.edge, 18.dp)
    }
}

/** The family under «Род»: the parents, the children and an egg still waiting – each opens at a tap (#28, #23). */
@Composable
private fun Kin(w: World, c: Creature, parents: List<Creature>, kids: List<Creature>, eggs: List<app.nightnest.domain.Egg>) {
    val all = parents.map { it.id } + c.id + kids.map { it.id }
    @Composable fun faces(title: String, who: List<Creature>) {
        Text(title, style = T.tiny.copy(color = C.faint), modifier = Modifier.padding(start = 50.dp))
        Wrap(Modifier.padding(start = 46.dp), gap = 4.dp) {
            for (k in who) Column(Modifier.width(66.dp).clip(RoundedCornerShape(12.dp)).clickable { Ui.look(k.id, all) }.padding(3.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                CreaturePic(k, 48.dp, breathe = false)
                Text(k.name, style = T.tiny.copy(color = C.cream), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
    if (parents.isNotEmpty()) faces(tr("Родители", "Parents"), parents)
    if (kids.isNotEmpty()) faces(if (kids.size == 1) tr("Малыш", "Child") else tr("Дети: ${kids.size}", "Children: ${kids.size}"), kids)
    for (e in eggs) {
        val other = e.parents.firstOrNull { it != c.id }?.let { w.creature(it) }
        Row(Modifier.fillMaxWidth().padding(start = 46.dp).clip(RoundedCornerShape(12.dp)).background(Color(0x14FFFFFF)).clickable { Ui.showEgg(e.id) }.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            app.nightnest.ui.kit.EggPic("kin", 34.dp)
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f)) {
                Text(if (w.evening?.egg == e.id) tr("Яйцо рода уже в гнезде", "The kin egg is in the nest") else tr("Яйцо рода ждёт в корзинке", "A kin egg waits in the basket"), style = T.small.copy(color = C.cream))
                if (other != null) Text(tr("второй родитель: ", "the other parent: ") + other.name, style = T.tiny)
            }
            Text("›", style = T.title.copy(color = C.faint))
        }
    }
}

/** One line of the card: a painted icon, a small label and the value under it. */
@Composable
private fun Fact(ic: Ic, label: String, value: String, sub: String?, highlight: Boolean = false) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(38.dp).clip(CircleShape).background(Color(0x1AFFFFFF)), contentAlignment = Alignment.Center) { Icon(ic, C.cream, 17.dp) }
        Spacer(Modifier.width(12.dp))
        Column {
            Text(label.uppercase(), style = T.tiny.copy(color = C.faint))
            Text(value, style = T.ui.copy(color = if (highlight) C.silver else C.cream))
            if (!sub.isNullOrEmpty()) Text(sub, style = T.tiny)
        }
    }
}

@Composable
private fun Actions(w: World, store: Store, c: Creature, today: Long, onSky: () -> Unit) {
    val inNest = c.home && c in Engine.residents(w)
    // up to six share the width, so the last word is not cut off
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
        val each = Modifier.weight(1f)
        Tool(Ic.HOME, if (inNest) tr("В долину", "To valley") else tr("В гнездо", "To the nest"), each, lines = 2) {
            val before = Engine.residents(w).map { it.id }.toSet()
            store.setHome(c.id, !inNest)
            val after = Engine.residents(store.now())
            val came = after.firstOrNull { it.id !in before && it.id != c.id }
            val left = w.creatures.firstOrNull { it.id in before && it.id != c.id && after.none { a -> a.id == it.id } }
            Ui.toast = if (inNest) tr("${c.name} гуляет в долине.", "${c.name} roams the valley.") + (came?.let { tr(" Место в гнезде занимает ${it.name}.", " ${it.name} takes the place in the nest.") } ?: "")
            else tr("${c.name} теперь в гнезде.", "${c.name} lives in the nest now.") + (left?.let { tr(" ${it.name} уходит гулять в долину.", " ${it.name} goes to roam the valley.") } ?: "")
        }
        // three residents sit in sight, the others sleep in the hollow (#13)
        if (inNest) {
            val seen = Engine.sitting(w).any { it.id == c.id }
            Tool(if (seen) Ic.NAP else Ic.SUN, if (seen) tr("В дупло", "To the hollow") else tr("На виду", "In sight"), each, lines = 2) {
                val before = Engine.sitting(w).map { it.id }.toSet()
                store.setShown(c.id, !seen)
                val after = Engine.sitting(store.now())
                val left = w.creatures.firstOrNull { it.id in before && it.id != c.id && after.none { a -> a.id == it.id } }
                val came = after.firstOrNull { it.id !in before && it.id != c.id }
                Ui.toast = if (seen) tr("${c.name} спит в дупле.", "${c.name} sleeps in the hollow.") + (came?.let { tr(" На виду теперь ${it.name}.", " ${it.name} sits in sight now.") } ?: "")
                    else tr("${c.name} сидит в гнезде на виду.", "${c.name} sits in the nest in sight.") + (left?.let { tr(" ${it.name} уходит спать в дупло.", " ${it.name} goes to sleep in the hollow.") } ?: "")
            }
        }
        if (Engine.canTravel(w, c)) Tool(Ic.TRAVEL, tr("В путь", "Journey"), each, lines = 2) { Ui.sending = c.id; Ui.creature = null; Ui.go(Screen.Map) }
        if (Engine.canKin(w, c, today)) Tool(Ic.KIN, tr("Свить гнездо", "Nest together"), each, lines = 2) { Ui.kinFor = c.id }
        if (c.stage == 2) Tool(Ic.SKY, tr("В небо", "To the sky"), each, lines = 2, onClick = onSky)
        Tool(Ic.SHARE, tr("Открытка", "Postcard"), each, lines = 2) { Ui.postcard = app.nightnest.share.Card.Post.Of(c.id) }
    }
    val note = when {
        c.stage < 2 -> tr("Странствовать и вить гнездо можно, когда подрастёт.", "Journeys and nesting come once it is grown.")
        !Engine.canKin(w, c, today) && c.sp.family != Family.GREAT -> tr("Свить гнездо снова можно ", "Can nest again ") + inDays((c.kinAt + Engine.kinRest(w) - today).toInt())
        else -> null
    }
    if (note != null) Text(note, style = T.tiny, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
}

@Composable
private fun Badge(text: String, rare: Boolean = false) {
    Text(text, style = T.tiny.copy(color = if (rare) C.night else C.cream),
        modifier = Modifier.clip(RoundedCornerShape(12.dp)).background(if (rare) C.silver else Color(0x22FFFFFF))
            .border(1.dp, if (rare) C.moonlight else C.edge, RoundedCornerShape(12.dp)).padding(horizontal = 10.dp, vertical = 5.dp))
}

fun progress(c: Creature): Float = when (c.stage) {
    0 -> c.growth / Engine.YOUNG.toFloat()
    1 -> (c.growth - Engine.YOUNG) / (Engine.GROWN - Engine.YOUNG).toFloat()
    else -> 1f
}

fun stageName(c: Creature, today: Long): String = when {
    c.elder(today) -> tr("Старейшина", "Elder")
    c.stage == 0 -> tr("Малыш", "Little one")
    c.stage == 1 -> tr("Подросток", "Youngster")
    else -> tr("Взрослый", "Grown")
} + " · " + days((today - c.born).toInt().coerceAtLeast(0)) + tr(" от роду", " old")

/** «Вылупился 14 марта 2027 в полнолуние, после 7 ч 50 мин сна». */

// ——— choosing a partner ———

@Composable
fun BoxScope.KinSheet(w: World, store: Store) {
    val a = Ui.kinFor?.let { w.creature(it) }
    Sheet(a != null, { Ui.kinFor = null }) {
        if (a == null) return@Sheet
        val today = store.today()
        val ready = w.creatures.filter { it.id != a.id && Engine.canKin(w, it, today) }
        Text(tr("С кем ${a.name} совьёт гнездо?", "Who will ${a.name} nest with?"), style = T.title)
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 6.dp)) {
            app.nightnest.ui.kit.EggPic("kin", 46.dp)
            Spacer(Modifier.width(10.dp))
            Text(tr("У пары появится яйцо рода, оно попадёт в корзинку. Вечером положите его в гнездо вместо ночного, и утром вылупится малыш этой пары.", "The pair gets a kin egg, and it goes to the basket. Lay it in the nest in the evening instead of the night one, and in the morning their little one hatches."), style = T.small)
        }
        Text(tr("Снова свить гнездо эти двое смогут через ", "These two can nest again in ") + days(Engine.kinRest(w)) + ".", style = T.tiny, modifier = Modifier.padding(top = 6.dp))
        Spacer(Modifier.height(10.dp))
        if (ready.isEmpty()) Text(tr("Сейчас никто не готов: нужны взрослые, которые не вили гнездо последний месяц.", "No one is ready: it takes grown ones who haven't nested this past month."), style = T.italic)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(ready, key = { it.id }) { b ->
                Column(Modifier.clip(RoundedCornerShape(14.dp)).clickable {
                    store.kin(a.id, b.id)
                    // straight to the egg in the basket: where it is and what to do with it (#23)
                    store.now().eggs.lastOrNull { it.kind == "kin" && it.parents == listOf(a.id, b.id) }?.let { Ui.showEgg(it.id) }
                }.padding(6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    CreaturePic(b, 80.dp, breathe = false)
                    Text(b.name, style = T.tiny, maxLines = 1)
                    Text(b.sp.name, style = T.tiny.copy(color = C.faint), maxLines = 1)
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Box(Modifier.size(1.dp))
    }
}

/** Under a resident: little one / youngster / grown with how far it has to grow, a small road when it can travel (#19). */
@Composable
private fun AgeTag(c: Creature, sits: Boolean) {
    val ready = !sits && c.free && c.stage == 2 && c.sp.family != Family.GREAT
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (c.here && c.stage < 2) Box(Modifier.width(18.dp).height(3.dp).clip(RoundedCornerShape(2.dp)).background(C.paperEdge)) {
            Box(Modifier.fillMaxHeight().fillMaxWidth(progress(c).coerceIn(0.05f, 1f)).background(C.ink2))
        }
        if (c.here && c.stage < 2) Spacer(Modifier.width(3.dp))
        if (ready) { app.nightnest.ui.kit.Icon(Ic.TRAVEL, C.ink2, 11.dp); Spacer(Modifier.width(2.dp)) }
        Text(
            when { !c.here -> tr("звезда", "a star"); c.trip != null -> tr("в пути", "away"); sits -> tr("наседка", "sitting"); c.stage == 0 -> tr("малыш", "little"); c.stage == 1 -> tr("подросток", "youngster"); else -> tr("взрослый", "grown") },
            style = T.tiny.ink(C.inkFaint).copy(fontSize = 10.sp), maxLines = 1,
        )
    }
}
