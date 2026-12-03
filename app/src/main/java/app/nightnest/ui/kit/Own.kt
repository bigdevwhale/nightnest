package app.nightnest.ui.kit

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import kotlinx.coroutines.delay
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * "+ your own": a chip that opens into a short writing line. Done on the keyboard or the tick adds the words;
 * empty words just close it again.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AddChip(label: String, hint: String, onAdd: (String) -> Unit) {
    var open by remember { mutableStateOf(false) }
    var text by remember { mutableStateOf("") }
    fun finish() { if (text.isNotBlank()) onAdd(text.trim()); text = ""; open = false }
    if (!open) {
        Chip("+ $label", false) { open = true }
        return
    }
    val focus = remember { FocusRequester() }
    val bring = remember { BringIntoViewRequester() }
    LaunchedEffect(Unit) {
        runCatching { focus.requestFocus() }
        // once the keyboard has slid up, make sure the line is above it
        delay(400)
        runCatching { bring.bringIntoView() }
    }
    Row(Modifier.bringIntoViewRequester(bring).padding(bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Field(text, { text = it.take(40) }, hint, Modifier.widthIn(min = 160.dp, max = 240.dp), style = T.small, onDone = { finish() }, focus = focus)
        Spacer(Modifier.width(6.dp))
        Round(Ic.CHECK, size = 38.dp) { finish() }
    }
}

/** A chip of your own making: tap to pick it, the cross to forget it. */
@Composable
fun OwnChip(text: String, on: Boolean, onClick: () -> Unit, onRemove: () -> Unit) {
    val shape = RoundedCornerShape(19.dp)
    Row(
        Modifier.heightIn(min = 38.dp).clip(shape).background(if (on) Color(0x47B9A6EA) else Color(0x30100C28))
            .border(1.dp, if (on) C.moonlight.copy(alpha = 0.8f) else C.edge, shape),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text, style = T.small.copy(color = C.cream), maxLines = 1,
            modifier = Modifier.clickable(onClick = onClick).padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp))
        Text("✕", style = T.tiny.copy(color = C.cream2),
            modifier = Modifier.clip(CircleShape).clickable(onClick = onRemove).padding(start = 4.dp, end = 12.dp, top = 8.dp, bottom = 8.dp))
    }
}

/** A ritual step's picture: the painted one, the icon chosen for a step of your own (a picture or an emoji), else a star. */
@Composable
fun StepIcon(key: String, icons: Map<String, String>, size: androidx.compose.ui.unit.Dp, modifier: Modifier = Modifier) {
    val icon = app.nightnest.domain.Step.of(key)?.let { "ritual_${it.index}" } ?: icons[key].orEmpty()
    androidx.compose.foundation.layout.Box(modifier.size(size), contentAlignment = Alignment.Center) {
        when {
            icon.startsWith("ritual_") -> Pic(icon, Modifier.size(size))
            icon.isNotBlank() -> Text(icon, style = T.body.copy(fontSize = (size.value * 0.62f).sp))
            else -> Icon(Ic.STAR, C.cream, size * 0.6f)
        }
    }
}
