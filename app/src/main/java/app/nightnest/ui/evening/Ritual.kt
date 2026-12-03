package app.nightnest.ui.evening

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.nightnest.data.Store
import app.nightnest.domain.Own
import app.nightnest.domain.STEP_EMOJI
import app.nightnest.domain.Step
import app.nightnest.domain.World
import app.nightnest.domain.stepTitle
import app.nightnest.domain.tr
import app.nightnest.ui.Ui
import app.nightnest.ui.kit.Btn
import app.nightnest.ui.kit.C
import app.nightnest.ui.kit.Field
import app.nightnest.ui.kit.Ghost
import app.nightnest.ui.kit.Ic
import app.nightnest.ui.kit.Icon
import app.nightnest.ui.kit.Link
import app.nightnest.ui.kit.Pic
import app.nightnest.ui.kit.Section
import app.nightnest.ui.kit.Sheet
import app.nightnest.ui.kit.StepIcon
import app.nightnest.ui.kit.T
import app.nightnest.ui.kit.TopBar
import app.nightnest.ui.kit.Wrap

/** "New step" in the editor sheet. */
private const val NEW = "+"

/** Your evening ritual: every step as a tile with its picture; tap to keep it in the evening, add steps of your own with an icon. */
@Composable
fun RitualScreen(store: Store, w: World) {
    val s = w.settings
    var editing by remember { mutableStateOf<String?>(null) }
    val all = Step.entries.map { it.name } + s.ownSteps
    // a steady order, so a tile never jumps away from under the finger
    val shown = all

    Box(Modifier.fillMaxSize().background(C.night)) {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 18.dp)) {
            TopBar(tr("Мой ритуал", "My ritual"), tr("Выбрано шагов: ${s.ritual.size}", "Steps chosen: ${s.ritual.size}")) { Ui.back() }
            app.nightnest.ui.kit.Tip("ritual", tr("Отмеченные шаги будут на вечернем экране. Не хватает нужного – таблеток, молитвы, чего угодно? Добавьте шаг и выберите ему иконку.",
                "The ticked steps show on the evening screen. Add your own – pills, a prayer, anything – and give each an icon."))
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                Spacer(Modifier.height(8.dp))
                for (row in (shown + NEW).chunked(2)) {
                    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        for (k in row) {
                            if (k == NEW) AddTile(Modifier.weight(1f)) { editing = NEW }
                            else RitualTile(k, s.ownIcons, k in s.ritual, Modifier.weight(1f), onEdit = if (Own.isOwn(k)) ({ editing = k }) else null) {
                                store.settings { st -> st.copy(ritual = if (k in st.ritual) st.ritual - k else st.ritual + k) }
                            }
                        }
                        if (row.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
                Text(tr("Два шага и больше за вечер – и придёт огонёк.", "Two steps or more in an evening bring a glimmer."),
                    style = T.tiny, modifier = Modifier.padding(vertical = 14.dp).fillMaxWidth(), textAlign = TextAlign.Center)
            }
        }
        editing?.let { k -> StepSheet(store, w, k) { editing = null } }
    }
}

@Composable
private fun RitualTile(key: String, icons: Map<String, String>, on: Boolean, modifier: Modifier, onEdit: (() -> Unit)?, onClick: () -> Unit) {
    Row(
        modifier.heightIn(min = 64.dp).clip(RoundedCornerShape(16.dp))
            .background(if (on) Color(0x66D9C8F0) else Color(0x44101528))
            .border(1.dp, if (on) C.moonlight else C.edge, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick).padding(start = 10.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StepIcon(key, icons, 40.dp)
        Spacer(Modifier.width(8.dp))
        Text(stepTitle(key), style = T.small.copy(color = C.cream), modifier = Modifier.weight(1f), maxLines = 2)
        if (onEdit != null) Box(Modifier.size(30.dp).clip(CircleShape).clickable(onClick = onEdit), contentAlignment = Alignment.Center) {
            Text("✎", style = T.small.copy(color = C.cream2))
        }
        Box(
            Modifier.size(22.dp).clip(CircleShape).background(if (on) C.moonlight else Color.Transparent).border(1.5.dp, if (on) C.moonlight else C.edge, CircleShape),
            contentAlignment = Alignment.Center,
        ) { if (on) Icon(Ic.CHECK, C.night, 16.dp) }
    }
}

@Composable
private fun AddTile(modifier: Modifier, onClick: () -> Unit) {
    Row(
        modifier.heightIn(min = 64.dp).clip(RoundedCornerShape(16.dp)).border(1.dp, C.edge, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center,
    ) {
        Icon(Ic.PLUS, C.cream2, 20.dp)
        Spacer(Modifier.width(8.dp))
        Text(tr("Добавить шаг", "Add a step"), style = T.small.copy(color = C.cream2))
    }
}

/** Making or changing a step of your own: its words and its icon – a painted picture, an emoji from the list, or any emoji typed in. */
@Composable
private fun androidx.compose.foundation.layout.BoxScope.StepSheet(store: Store, w: World, key: String, onClose: () -> Unit) {
    val isNew = key == NEW
    var name by remember(key) { mutableStateOf(if (isNew) "" else Own.text(key)) }
    var icon by remember(key) { mutableStateOf(if (isNew) STEP_EMOJI.first() else w.settings.ownIcons[key].orEmpty()) }
    var typed by remember(key) { mutableStateOf("") }
    var confirmDelete by remember(key) { mutableStateOf(false) }
    Sheet(true, onClose, scroll = true) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(56.dp).clip(RoundedCornerShape(16.dp)).background(Color(0x44101528)), contentAlignment = Alignment.Center) {
                when {
                    icon.startsWith("ritual_") -> Pic(icon, Modifier.size(46.dp))
                    icon.isNotBlank() -> Text(icon, style = T.body.copy(fontSize = 30.sp))
                    else -> Icon(Ic.STAR, C.cream, 26.dp)
                }
            }
            Spacer(Modifier.width(12.dp))
            Text(if (isNew) tr("Новый шаг", "A new step") else tr("Изменить шаг", "Change the step"), style = T.title)
        }
        Spacer(Modifier.height(12.dp))
        Field(name, { name = it.take(40) }, tr("Например, таблетки", "E.g. pills"), Modifier.fillMaxWidth())
        Section(tr("Иконка", "Icon"))
        Wrap(gap = 6.dp) {
            for (e in STEP_EMOJI) IconChoice(icon == e, { icon = e }) { Text(e, style = T.body.copy(fontSize = 24.sp)) }
        }
        Text(tr("Или картинка", "Or a picture"), style = T.small, modifier = Modifier.padding(top = 12.dp, bottom = 6.dp))
        Wrap(gap = 6.dp) {
            for (st in Step.entries) { val p = "ritual_${st.index}"; IconChoice(icon == p, { icon = p }) { Pic(p, Modifier.size(36.dp)) } }
        }
        Text(tr("Или любой эмодзи с клавиатуры", "Or any emoji from the keyboard"), style = T.small, modifier = Modifier.padding(top = 12.dp, bottom = 6.dp))
        Field(typed, { t ->
            typed = t.take(8)
            lastGlyph(typed)?.let { icon = it }
        }, tr("Нажмите и выберите на клавиатуре", "Tap and pick one on the keyboard"), Modifier.fillMaxWidth())
        Spacer(Modifier.height(16.dp))
        Btn(if (isNew) tr("Добавить в ритуал", "Add to the ritual") else tr("Сохранить", "Save"), Modifier.fillMaxWidth(), enabled = name.isNotBlank()) {
            if (isNew) store.addOwnStep(name, icon) else store.editOwnStep(key, name, icon)
            onClose()
        }
        if (!isNew) {
            if (!confirmDelete) Link(tr("Удалить шаг", "Delete the step"), Modifier.align(Alignment.CenterHorizontally)) { confirmDelete = true }
            else Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 8.dp)) {
                Text(tr("Прошлые вечера его не забудут.", "Past evenings keep it."), style = T.small, modifier = Modifier.weight(1f))
                Ghost(tr("Удалить", "Delete"), color = C.rose) { store.removeOwnStep(key); onClose() }
            }
        }
    }
}

@Composable
private fun IconChoice(on: Boolean, onClick: () -> Unit, content: @Composable () -> Unit) {
    Box(
        Modifier.size(48.dp).clip(RoundedCornerShape(12.dp)).background(if (on) Color(0x66D9C8F0) else Color(0x22101528))
            .border(1.dp, if (on) C.moonlight else C.edge, RoundedCornerShape(12.dp)).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { content() }
}

/** The last whole character typed (an emoji may take several chars), or null for nothing. */
private fun lastGlyph(t: String): String? {
    if (t.isBlank()) return null
    val it = android.icu.text.BreakIterator.getCharacterInstance()
    it.setText(t)
    val end = it.last()
    val start = it.previous()
    return if (start == android.icu.text.BreakIterator.DONE) t else t.substring(start, end).takeIf { it.isNotBlank() }
}
