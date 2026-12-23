package app.nightnest.ui.book

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.nightnest.domain.Card
import app.nightnest.domain.Places
import app.nightnest.domain.Postcards
import app.nightnest.domain.World
import app.nightnest.domain.date
import app.nightnest.domain.tr
import app.nightnest.ui.kit.C
import app.nightnest.ui.kit.CreaturePic
import app.nightnest.ui.kit.Pic
import app.nightnest.ui.kit.Still
import app.nightnest.ui.kit.T
import app.nightnest.ui.kit.ink

/** A postcard to hold: a tap turns it over, and there is a letter on the back (#27). */
@Composable
fun PostcardView(w: World, card: Card, modifier: Modifier = Modifier) {
    var back by rememberSaveable(card.place, card.day, card.by) { mutableStateOf(false) }
    val turn by animateFloatAsState(if (back) 180f else 0f, tween(if (Still.on) 0 else 520), label = "turn")
    Box(
        modifier.fillMaxWidth().aspectRatio(1.25f).testTag("postcard")
            .graphicsLayer { rotationY = turn; cameraDistance = 14f * density }
            .clickable(remember { MutableInteractionSource() }, null, onClickLabel = tr("Перевернуть", "Turn over"), role = Role.Button) { back = !back },
    ) {
        if (turn <= 90f) Pic(Postcards.picture(w, card), Modifier.fillMaxSize().clip(RoundedCornerShape(8.dp)).border(5.dp, Color(0xFFF3ECE2), RoundedCornerShape(8.dp)), scale = ContentScale.Crop)
        // the back is drawn mirrored, so it reads right once the card has turned
        else Back(w, card, Modifier.graphicsLayer { rotationY = 180f })
    }
}

@Composable
private fun Back(w: World, card: Card, modifier: Modifier) {
    val from = w.creature(card.by)
    val today = java.time.LocalDate.now().toEpochDay()
    val rule = Color(0xFFB9A992)
    Row(modifier.fillMaxSize().clip(RoundedCornerShape(8.dp)).background(Color(0xFFF3ECE2)).padding(horizontal = 14.dp, vertical = 12.dp)) {
        Column(Modifier.weight(1f).fillMaxHeight()) {
            val text = Postcards.letter(w, card)
            Text(text, style = T.name.ink().copy(fontSize = 17.sp, lineHeight = 21.sp), overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            if (from != null) Text(from.name, style = T.h3.ink(Color(0xFF6B4A7C)), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.align(Alignment.End).rotate(-3f))
        }
        Canvas(Modifier.padding(horizontal = 10.dp).width(1.dp).fillMaxHeight()) { drawLine(rule, Offset.Zero, Offset(0f, size.height), 1.dp.toPx()) }
        Column(Modifier.width(96.dp).fillMaxHeight(), horizontalAlignment = Alignment.End) {
            Box {
                // the stamp: the sender's portrait on the view, with a perforated edge
                Box(Modifier.size(62.dp, 72.dp).background(Color.White).padding(3.dp)) {
                    Pic(Postcards.picture(Places.of(card.place), 0), Modifier.fillMaxSize(), scale = ContentScale.Crop, alpha = .55f)
                    if (from != null) CreaturePic(from, 54.dp, Modifier.align(Alignment.BottomCenter), breathe = false)
                    Canvas(Modifier.fillMaxSize()) {
                        drawRect(rule, style = androidx.compose.ui.graphics.drawscope.Stroke(1.2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 2.dp.toPx()))))
                    }
                }
                Postmark(Modifier.align(Alignment.BottomStart).size(52.dp).graphicsLayer { translationX = -26.dp.toPx(); translationY = 16.dp.toPx() })
            }
            Spacer(Modifier.weight(1f))
            for (line in listOf(tr("Ночному гнезду", "To the Nightnest"), tr(Places.of(card.place).ru, Places.of(card.place).en), date(card.day, today))) {
                Text(line, style = T.tiny.ink(C.ink2), textAlign = TextAlign.Start, modifier = Modifier.fillMaxWidth().padding(top = 5.dp))
                Box(Modifier.fillMaxWidth().padding(top = 2.dp).background(rule).size(1.dp))
            }
        }
    }
}

/** A round cancellation with three waves; no words, the date is on the lines below. */
@Composable
private fun Postmark(modifier: Modifier) {
    val ink = Color(0x885E5276)
    Canvas(modifier) {
        val st = androidx.compose.ui.graphics.drawscope.Stroke(1.2.dp.toPx())
        val r = size.minDimension / 2
        drawCircle(ink, r * .92f, style = st)
        drawCircle(ink, r * .62f, style = st)
        // a young moon in the middle
        drawArc(ink, 60f, 240f, false, Offset(r * .72f, r * .68f), androidx.compose.ui.geometry.Size(r * .6f, r * .6f), style = st)
    }
}
