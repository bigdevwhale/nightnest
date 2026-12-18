package app.nightnest.ui.kit

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import app.nightnest.domain.DreamBook
import app.nightnest.domain.DreamTag
import app.nightnest.domain.Own
import app.nightnest.domain.Tags
import app.nightnest.domain.tr

/** The dream book, read from the assets once. */
object Books {
    @Volatile private var book: DreamBook? = null
    fun get(ctx: Context): DreamBook = book ?: runCatching {
        DreamBook.parse(ctx.assets.open("dreambook.tsv").bufferedReader().use { it.readText() })
    }.getOrDefault(DreamBook(emptyList())).also { book = it }
}

/**
 * Picking a dream's tags (#5): the broad ones that grow islands; under each one chosen, your own inside it and a «+»
 * for a new one; then tags of your own on their own. [known] are your own tags written before.
 */
@Composable
fun TagPicker(tags: List<String>, known: List<String>, onChange: (List<String>) -> Unit) {
    var adding by remember { mutableStateOf<String?>(null) }   // a broad tag's name, or "" for one of your own on its own
    var text by remember { mutableStateOf("") }
    Wrap(Modifier.padding(vertical = 8.dp), gap = 6.dp) {
        for (t in DreamTag.entries) Chip(t.title, t.name in tags) { onChange(Tags.toggle(tags, t.name)) }
    }
    val all = (known + tags).distinct()
    // inside the broad ones chosen: your own, more exact ones, and a «+» for each
    val cats = DreamTag.entries.filter { it.name in tags }
    if (cats.isNotEmpty()) {
        Text(tr("Уточнить", "More exactly"), style = T.tiny, modifier = Modifier.padding(top = 4.dp))
        Wrap(Modifier.padding(vertical = 6.dp), gap = 6.dp) {
            for (cat in cats) {
                for (s in all.filter { Tags.isSub(it) && it.substringBefore('/') == cat.name }) Chip(Tags.title(s), s in tags) { onChange(Tags.toggle(tags, s)) }
                Chip(tr("+ в «${cat.title}»", "+ in «${cat.title}»"), adding == cat.name) { adding = if (adding == cat.name) null else cat.name; text = "" }
            }
        }
    }
    val own = all.filter { Own.isOwn(it) }
    Text(tr("Свои метки", "Tags of your own"), style = T.tiny, modifier = Modifier.padding(top = 4.dp))
    Wrap(Modifier.padding(vertical = 6.dp), gap = 6.dp) {
        for (s in own) Chip(Tags.title(s), s in tags) { onChange(Tags.toggle(tags, s)) }
        Chip(tr("+ своя метка", "+ a tag of your own"), adding == "") { adding = if (adding == "") null else ""; text = "" }
    }
    adding?.let { where ->
        val cat = DreamTag.of(where)
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 4.dp)) {
            val add = {
                if (text.isNotBlank()) {
                    val key = if (cat != null) Tags.sub(cat, text) else Own.key(text)
                    if (key !in tags) onChange(Tags.toggle(tags, key))
                }
                adding = null; text = ""
            }
            Field(text, { text = it.take(30) }, if (cat != null) tr("Например: бассейн", "E.g. a pool") else tr("Например: работа", "E.g. work"),
                Modifier.weight(1f), onDone = add)
            Spacer(Modifier.width(8.dp))
            Ghost(tr("Добавить", "Add"), enabled = text.isNotBlank(), onClick = add)
        }
    }
}

/** The tags of a written dream as quiet chips. */
@Composable
fun TagChips(tags: List<String>) {
    if (tags.isEmpty()) return
    Wrap(Modifier.padding(vertical = 10.dp), gap = 6.dp) { for (t in tags) Chip(Tags.title(t), false) {} }
}

/** How the dream felt, apart from what it was about; a second tap takes it back. */
@Composable
fun MoodChips(mood: String, onChange: (String) -> Unit) {
    Text(tr("Какой был сон?", "How did the dream feel?"), style = T.small, modifier = Modifier.padding(top = 10.dp, bottom = 6.dp))
    Wrap(gap = 6.dp) {
        for (m in app.nightnest.domain.DreamMood.entries) Row(
            Modifier.clip(RoundedCornerShape(16.dp)).background(if (mood == m.name) Color(m.colour).copy(alpha = 0.45f) else Color(0x22101528))
                .border(1.dp, if (mood == m.name) Color(m.colour) else C.edge, RoundedCornerShape(16.dp))
                .clickable { onChange(if (mood == m.name) "" else m.name) }.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(10.dp).clip(androidx.compose.foundation.shape.CircleShape).background(Color(m.colour)))
            Spacer(Modifier.width(6.dp))
            Text(m.title, style = T.small.copy(color = C.cream))
        }
    }
}

/** A dream written that morning, changed afterwards (#4): the words, the tags, whether it was lucid. */
@Composable
fun BoxScope.DreamEditor(open: Boolean, dream: String, tags: List<String>, lucid: Boolean, mood: String, known: List<String>, onClose: () -> Unit,
                         onSave: (String, List<String>, Boolean, String) -> Unit) {
    Sheet(open, onClose, scroll = true) {
        if (!open) return@Sheet
        var text by remember(dream) { mutableStateOf(dream) }
        var chosen by remember(tags) { mutableStateOf(tags) }
        var clear by remember(lucid) { mutableStateOf(lucid) }
        var feel by remember(mood) { mutableStateOf(mood) }
        Text(tr("Сон", "The dream"), style = T.title)
        Spacer(Modifier.height(8.dp))
        Field(text, { text = it }, tr("Расскажите сон своими словами…", "Tell the dream in your own words…"), Modifier.fillMaxWidth().height(170.dp), single = false, lines = 7)
        // several dreams in one night: each from a new paragraph (#21)
        if (text.isNotBlank() && !text.endsWith("\n\n")) Text(tr("+ ещё один сон", "+ another dream"), style = T.small.copy(color = C.lamp),
            modifier = Modifier.padding(top = 6.dp).clip(RoundedCornerShape(10.dp)).clickable { text = text.trimEnd() + "\n\n" }.padding(horizontal = 6.dp, vertical = 4.dp))
        TagPicker(chosen, known) { chosen = it }
        MoodChips(feel) { feel = it }
        Chip(tr("Осознанный сон", "A lucid dream"), clear) { clear = !clear }
        Spacer(Modifier.height(12.dp))
        Btn(tr("Сохранить", "Save"), Modifier.fillMaxWidth()) { onSave(text.trim(), if (text.isBlank()) emptyList() else chosen, clear, feel); onClose() }
    }
}

/**
 * The dream book's page (#7): what of the book is in [dream], each thing read four ways, and a word to look up by
 * hand. With no dream it opens on the search.
 */
@Composable
fun BoxScope.DreamBookSheet(open: Boolean, dream: String, onClose: () -> Unit) {
    val ctx = LocalContext.current
    Sheet(open, onClose, scroll = true) {
        if (!open) return@Sheet
        val book = remember { Books.get(ctx) }
        var query by remember(dream) { mutableStateOf("") }
        val found = remember(dream, query) { if (query.isNotBlank()) book.search(query) else book.find(dream) }
        Text(tr("Сонник", "Dream book"), style = T.title)
        Text(tr("Толкования пересказаны своими словами по мотивам старых сонников – для интереса, не для предсказаний.",
            "The readings are retold in our own words after the old dream books – for fun, not for prophecy."), style = T.tiny, modifier = Modifier.padding(top = 2.dp, bottom = 8.dp))
        Field(query, { query = it.take(30) }, tr("Найти слово: зуб, море, кошка…", "Look up a word: teeth, sea, cat…"), Modifier.fillMaxWidth())
        Spacer(Modifier.height(10.dp))
        if (found.isEmpty()) Text(
            if (query.isNotBlank()) tr("Такого в соннике нет – попробуйте другое слово.", "Not in the book – try another word.")
            else if (dream.isNotBlank()) tr("В этом сне сонник ничего знакомого не нашёл. Можно поискать слово самим.", "The book found nothing it knows in this dream. Look a word up yourself.")
            else tr("Напишите слово из сна.", "Type a word from the dream."),
            style = T.italic,
        )
        for (e in found) Reading(e)
    }
}

@Composable
private fun ColumnScope.Reading(e: DreamBook.Entry) {
    var open by remember(e.id) { mutableStateOf(true) }
    Column(Modifier.fillMaxWidth().padding(vertical = 5.dp).velvet(16.dp).clickable { open = !open }.padding(horizontal = 14.dp, vertical = 10.dp)) {
        Text(e.name, style = T.h3)
        if (open) for ((i, b) in DreamBook.BOOKS.withIndex()) {
            Text(b, style = T.tiny.copy(color = C.lamp), modifier = Modifier.padding(top = 8.dp))
            Text(e.reading(i), style = T.small.copy(color = C.cream))
        }
    }
}

/** A small round button with a word, for the dream book. */
@Composable
fun BookButton(text: String, modifier: Modifier = Modifier, ic: Ic = Ic.BOOK, onClick: () -> Unit) {
    Row(modifier.clip(RoundedCornerShape(19.dp)).background(Color(0xC01A1640)).clickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Icon(ic, C.lamp, 18.dp)
        Spacer(Modifier.width(6.dp))
        Text(text, style = T.small.copy(color = C.cream))
    }
}
