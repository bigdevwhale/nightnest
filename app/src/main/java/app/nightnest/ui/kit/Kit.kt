package app.nightnest.ui.kit

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

// ——— surfaces ———

/** Dark velvet with a thin gold rule: a label laid over a night picture. */
fun Modifier.velvet(corner: Dp = 14.dp, fill: Color = C.velvet) = this
    .shadow(4.dp, RoundedCornerShape(corner), ambientColor = Color(0x88000000), spotColor = Color(0x88000000))
    .clip(RoundedCornerShape(corner))
    .background(fill)
    .border(1.dp, C.edge, RoundedCornerShape(corner))

/** Cream paper for the book screens. */
fun Modifier.paper(corner: Dp = 10.dp) = this
    .clip(RoundedCornerShape(corner))
    .background(C.paper)
    .border(1.dp, C.paperEdge, RoundedCornerShape(corner))

// ——— buttons ———

/** The main button: a disc of moonlight with a soft sheen and dark lettering. */
@Composable
fun Btn(text: String, modifier: Modifier = Modifier, enabled: Boolean = true, color: Color = C.moonlight, onClick: () -> Unit) {
    Box(
        modifier
            .heightIn(min = 52.dp)
            .alpha(if (enabled) 1f else 0.45f)
            .shadow(6.dp, RoundedCornerShape(26.dp), ambientColor = color, spotColor = color)
            .clip(RoundedCornerShape(26.dp))
            .background(Brush.linearGradient(listOf(Color(0xFFF7EBDD), color, Color(0xFFB9A6EA), Color(0xFFE9C6E2))))
            .border(1.dp, Color(0x66FFFFFF), RoundedCornerShape(26.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 22.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) { Text(text, style = T.btn.copy(color = C.night), textAlign = TextAlign.Center) }
}

/** The second button: velvet with a thin rule. */
@Composable
fun Ghost(text: String, modifier: Modifier = Modifier, enabled: Boolean = true, color: Color = C.cream, onClick: () -> Unit) {
    Box(
        modifier
            .heightIn(min = 48.dp)
            .alpha(if (enabled) 1f else 0.4f)
            .clip(RoundedCornerShape(24.dp))
            .background(Color(0x55101528))
            .border(1.dp, C.edge, RoundedCornerShape(24.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) { Text(text, style = T.btn.copy(color = color), textAlign = TextAlign.Center) }
}

/** A round icon button on a velvet disc, for over pictures. */
@Composable
fun Round(ic: Ic, modifier: Modifier = Modifier, size: Dp = 46.dp, badge: Boolean = false, onClick: () -> Unit) {
    Box(modifier.size(size)) {
        Box(Modifier.size(size).velvet(size / 2).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
            Icon(ic, C.cream, size * (if (ic.painted != null) 0.46f else 0.48f))
        }
        if (badge) Box(Modifier.align(Alignment.TopEnd).size(11.dp).clip(CircleShape).background(C.moonlight).border(1.5.dp, C.night, CircleShape))
    }
}

/** An icon over a word, for the nest's bottom row. */
@Composable
fun Tool(ic: Ic, text: String, modifier: Modifier = Modifier, badge: Boolean = false, lines: Int = 1, onClick: () -> Unit) {
    Column(
        modifier.clip(RoundedCornerShape(14.dp)).clickable(onClick = onClick).padding(vertical = 4.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box {
            Box(Modifier.size(48.dp).velvet(24.dp), contentAlignment = Alignment.Center) { Icon(ic, C.cream, 22.dp) }
            if (badge) Box(Modifier.align(Alignment.TopEnd).size(11.dp).clip(CircleShape).background(C.moonlight).border(1.5.dp, C.night, CircleShape))
        }
        Spacer(Modifier.height(3.dp))
        Text(text, style = T.tiny.copy(color = C.cream), textAlign = TextAlign.Center, maxLines = lines)
    }
}

@Composable
fun Link(text: String, modifier: Modifier = Modifier, color: Color = C.cream2, onClick: () -> Unit) {
    Text(text, style = T.small.copy(color = color), modifier = modifier.clip(RoundedCornerShape(8.dp)).clickable(onClick = onClick).padding(horizontal = 10.dp, vertical = 10.dp))
}

/** A word to pick, lit when chosen. */
@Composable
fun Chip(text: String, on: Boolean, modifier: Modifier = Modifier, onPaper: Boolean = false, onClick: () -> Unit) {
    val bg = when { on && onPaper -> C.moonDeep.copy(alpha = 0.28f); on -> Color(0xCC4A3F86); onPaper -> C.paper2; else -> Color(0xC01A1640) }
    val fg = when { onPaper -> C.ink; else -> C.cream }
    Box(
        modifier.heightIn(min = 38.dp).clip(RoundedCornerShape(19.dp)).background(bg)
            .border(1.dp, if (on) C.moonlight.copy(alpha = 0.8f) else if (onPaper) C.paperEdge else C.edge, RoundedCornerShape(19.dp))
            .clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) { Text(text, style = T.small.copy(color = fg), maxLines = 1) }
}

// ——— top bar, sheet, field ———

@Composable
fun TopBar(title: String = "", sub: String = "", onPaper: Boolean = false, right: @Composable () -> Unit = {}, onBack: () -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 56.dp), verticalAlignment = Alignment.CenterVertically) {
        Round(Ic.BACK, size = 42.dp, onClick = onBack)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            if (title.isNotEmpty()) Text(title, style = T.title.copy(color = if (onPaper) C.ink else C.cream), maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (sub.isNotEmpty()) Text(sub, style = T.small.copy(color = if (onPaper) C.ink2 else C.cream2), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        right()
    }
}

/** A page from below over a dim scrim. Back or a tap on the scrim closes it. */
@Composable
fun BoxScope.Sheet(open: Boolean, onClose: () -> Unit, scroll: Boolean = false, content: @Composable ColumnScope.() -> Unit) {
    if (open) BackHandler(onBack = onClose)
    AnimatedVisibility(open, enter = fadeIn(), exit = fadeOut()) {
        Box(Modifier.fillMaxSize().background(C.scrim).clickable(remember { MutableInteractionSource() }, null, onClick = onClose))
    }
    AnimatedVisibility(open, modifier = Modifier.align(Alignment.BottomCenter), enter = slideInVertically { it }, exit = slideOutVertically { it }) {
        Column(
            Modifier
                .fillMaxWidth()
                .imePadding()
                .clip(RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp))
                .moonWash()
                .border(1.dp, Brush.verticalGradient(listOf(Color(0x99D9C8F0), C.edge.copy(alpha = 0.4f))), RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp))
                .clickable(remember { MutableInteractionSource() }, null) {}
                .navigationBarsPadding()
                .then(if (scroll) Modifier.verticalScroll(rememberScrollState()) else Modifier)
                .padding(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 16.dp),
        ) {
            Box(Modifier.align(Alignment.CenterHorizontally).width(42.dp).height(4.dp).clip(CircleShape).background(C.edge))
            Spacer(Modifier.height(12.dp))
            content()
        }
    }
}

/**
 * Moonlit watercolour behind a sheet: the night deepening downwards, a pale wash of moonlight
 * pooled at the top corner, a second softer bloom, and a fine dust of stars.
 */
fun Modifier.moonWash() = drawBehind {
    drawRect(Brush.verticalGradient(listOf(Color(0xFF2E2662), C.night2, C.night)))
    drawCircle(Brush.radialGradient(listOf(Color(0x3DD9C8F0), Color(0x14D9C8F0), Color.Transparent),
        center = Offset(size.width * 0.82f, 0f), radius = size.width * 0.62f), size.width * 0.62f, Offset(size.width * 0.82f, 0f))
    drawCircle(Brush.radialGradient(listOf(Color(0x1F8C7FD0), Color.Transparent),
        center = Offset(size.width * 0.1f, size.height * 0.35f), radius = size.width * 0.5f), size.width * 0.5f, Offset(size.width * 0.1f, size.height * 0.35f))
    drawCircle(Brush.radialGradient(listOf(Color(0x1AD08CB8), Color.Transparent),
        center = Offset(size.width * 0.95f, size.height * 0.9f), radius = size.width * 0.55f), size.width * 0.55f, Offset(size.width * 0.95f, size.height * 0.9f))
    val rnd = java.util.Random(7)
    repeat(36) {
        val x = rnd.nextFloat() * size.width; val y = rnd.nextFloat() * size.height
        val a = 0.12f + rnd.nextFloat() * 0.35f
        drawCircle(Color(0xFFF7F0E6).copy(alpha = a), (0.6f + rnd.nextFloat() * 1.1f) * density, Offset(x, y))
    }
}

/** A writing line. */
@Composable
fun Field(
    value: String, onChange: (String) -> Unit, hint: String, modifier: Modifier = Modifier, style: TextStyle = T.body,
    single: Boolean = true, lines: Int = 6, done: ImeAction = ImeAction.Done, onDone: () -> Unit = {},
    focus: androidx.compose.ui.focus.FocusRequester? = null,
) {
    Box(
        modifier.clip(RoundedCornerShape(14.dp)).background(Color(0x33000000)).border(1.dp, C.edge, RoundedCornerShape(14.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp),
    ) {
        if (value.isEmpty()) Text(hint, style = style.copy(color = C.faint))
        var tfv by remember { mutableStateOf(TextFieldValue(value, TextRange(value.length))) }
        if (tfv.text != value) tfv = TextFieldValue(value, TextRange(value.length))
        BasicTextField(
            tfv, { tfv = it; if (it.text != value) onChange(it.text) },
            // a written page takes the whole frame, so a tap anywhere in it starts writing
            Modifier.fillMaxWidth().then(if (single) Modifier else Modifier.fillMaxHeight()).then(if (focus != null) Modifier.focusRequester(focus) else Modifier), textStyle = style, singleLine = single, maxLines = if (single) 1 else lines,
            cursorBrush = SolidColor(C.moonlight),
            // a multi-line field keeps the Enter key for new paragraphs (#22)
            keyboardOptions = if (single) KeyboardOptions(imeAction = done) else KeyboardOptions(capitalization = androidx.compose.ui.text.input.KeyboardCapitalization.Sentences),
            keyboardActions = if (single) KeyboardActions(onAny = { onDone() }) else KeyboardActions(),
        )
    }
}

@Composable
fun Hint(text: String, modifier: Modifier = Modifier, color: Color = C.cream2) {
    Text(text, style = T.italic.copy(color = color), modifier = modifier.widthIn(max = 420.dp), textAlign = TextAlign.Center)
}

/** A header in small capitals between parts of a page. */
@Composable
fun Section(title: String, modifier: Modifier = Modifier, color: Color = C.cream2) {
    Text(title.uppercase(), style = T.tiny.copy(letterSpacing = T.tiny.fontSize * 0.14f, color = color), modifier = modifier.padding(top = 14.dp, bottom = 6.dp))
}

/** Growth shown as three moons: new, half, full. */
@Composable
fun Moons(stage: Int, progress: Float, modifier: Modifier = Modifier, color: Color = C.moon) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        for (i in 0..2) {
            val fill = when { i < stage -> 1f; i == stage -> progress; else -> 0f }
            Canvas(Modifier.size(16.dp)) {
                val r = size.minDimension / 2
                drawCircle(color.copy(alpha = 0.25f), r)
                if (fill > 0f) drawArc(color, -90f, 360f * fill.coerceIn(0f, 1f), true)
                drawCircle(color.copy(alpha = 0.7f), r, style = Stroke(1.2f))
            }
        }
    }
}

fun lerp(a: Color, b: Color, t: Float) = Color(a.red + (b.red - a.red) * t, a.green + (b.green - a.green) * t, a.blue + (b.blue - a.blue) * t, a.alpha + (b.alpha - a.alpha) * t)

// ——— icons ———

/**
 * Icons. Those with a meaning are painted (Codex: res/drawable-nodpi/ic_<name>); the plain signs
 * (back, arrows, close, check, plus, minus) stay as pen lines, crisp at any size and in any colour.
 */
enum class Ic(val painted: String? = null) {
    BACK, LEFT, RIGHT, CLOSE, CHECK, PLUS, MINUS,
    HELP("help"), BOOK("book"), ISLES("isles"), MAP("map"), SKY("sky"), CALENDAR("calendar"), GEAR("gear"), MOON("moon"),
    SUN("sun"), NAP("nap"), SOUND("sound"), TRAVEL("travel"), KIN("kin"), STAR("star"), EGG("egg"), SHARE("share"),
    IMPORT("import"), EXPORT("export"), GLOBE("globe"), BUG("bug"), IDEA("idea"), CHAT("chat"), HEART("heart"),
    BELL("bell"), MIC("mic"), PEN("pen"), TRASH("trash"), HOME("home"),
}

@Composable
fun Icon(ic: Ic, color: Color, size: Dp = 22.dp, modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    val img = ic.painted?.let { remember(it) { Art.get(ctx, "ic_$it") } }
    if (img != null) {
        androidx.compose.foundation.Image(img, null, modifier.size(size * 1.45f), contentScale = ContentScale.Fit)
        return
    }
    Canvas(modifier.size(size)) { drawIcon(ic, color) }
}

private fun DrawScope.drawIcon(ic: Ic, color: Color) {
    val u = size.minDimension / 24f
    val st = Stroke(width = 1.9f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
    fun line(vararg pts: Float) {
        val p = Path().apply { moveTo(pts[0] * u, pts[1] * u); var i = 2; while (i < pts.size) { lineTo(pts[i] * u, pts[i + 1] * u); i += 2 } }
        drawPath(p, color, style = st)
    }
    when (ic) {
        Ic.BACK -> line(15f, 5f, 8f, 12f, 15f, 19f)
        Ic.LEFT -> line(14f, 6f, 8f, 12f, 14f, 18f)
        Ic.RIGHT -> line(10f, 6f, 16f, 12f, 10f, 18f)
        Ic.PLUS -> { line(12f, 5f, 12f, 19f); line(5f, 12f, 19f, 12f) }
        Ic.MINUS -> line(5f, 12f, 19f, 12f)
        Ic.CLOSE -> { line(6f, 6f, 18f, 18f); line(18f, 6f, 6f, 18f) }
        Ic.CHECK -> line(5f, 12.5f, 10f, 17f, 19f, 7f)
        else -> drawCircle(color, 8f * u, Offset(12f * u, 12f * u), style = st)
    }
}

/** A moon of the right phase (0 new .. 0.5 full .. 1 new), drawn with a soft glow. */
@Composable
fun MoonPhase(phase: Double, modifier: Modifier, glow: Boolean = true) {
    Canvas(modifier) {
        val r = size.minDimension / 2 * 0.62f
        val c = Offset(size.width / 2, size.height / 2)
        val lit = C.moon
        if (glow) drawCircle(Brush.radialGradient(listOf(Color(0x40F7F0E6), Color(0x00F7F0E6)), center = c, radius = r * 2.4f), r * 2.4f, c)
        drawCircle(Color(0x33F7F0E6), r, c)
        // the lit part: a half disc plus or minus an ellipse
        val p = phase.coerceIn(0.0, 1.0)
        val waxing = p < 0.5
        val k = kotlin.math.cos(2 * Math.PI * p).toFloat() // 1 new, -1 full
        val path = Path()
        val steps = 48
        for (i in 0..steps) {
            val a = -Math.PI / 2 + Math.PI * i / steps
            val x = (kotlin.math.cos(a) * r).toFloat()
            val y = (kotlin.math.sin(a) * r).toFloat()
            val px = if (waxing) c.x + x else c.x - x
            if (i == 0) path.moveTo(px, c.y + y) else path.lineTo(px, c.y + y)
        }
        for (i in steps downTo 0) {
            val a = -Math.PI / 2 + Math.PI * i / steps
            val x = (kotlin.math.cos(a) * r * k).toFloat()
            val y = (kotlin.math.sin(a) * r).toFloat()
            val px = if (waxing) c.x + x else c.x - x
            path.lineTo(px, c.y + y)
        }
        path.close()
        drawPath(path, lit)
    }
}

/** A small horizontal list of things fitting one row without scroll, else wrapping (no extra libs). */
@Composable
fun Wrap(modifier: Modifier = Modifier, gap: Dp = 8.dp, content: @Composable () -> Unit) {
    androidx.compose.foundation.layout.FlowRow(modifier, horizontalArrangement = Arrangement.spacedBy(gap), verticalArrangement = Arrangement.spacedBy(gap)) { content() }
}

@Suppress("unused") private fun Modifier.underline(on: Boolean, color: Color) = drawBehind { if (on) drawLine(color, Offset(8f, size.height - 4f), Offset(size.width - 8f, size.height - 4f), 3f, StrokeCap.Round) }

/** Which screen tips were closed. Per phone, a convenience only: a lost list just shows the tips again. */
private object Tips {
    private var seen: MutableSet<String>? = null
    fun seen(ctx: android.content.Context): MutableSet<String> = seen ?: ctx.getSharedPreferences("tips", 0).getStringSet("seen", emptySet())!!.toMutableSet().also { seen = it }
    fun close(ctx: android.content.Context, key: String) {
        val s = seen(ctx); s += key
        ctx.getSharedPreferences("tips", 0).edit().putStringSet("seen", s.toSet()).apply()
    }
}

/** A small tip at the top of a screen: one or two lines, closed with a cross and never shown again. */
@Composable
fun Tip(key: String, text: String, modifier: Modifier = Modifier, onPaper: Boolean = false) {
    if (Still.on) return
    val ctx = androidx.compose.ui.platform.LocalContext.current
    var open by androidx.compose.runtime.remember(key) { androidx.compose.runtime.mutableStateOf(key !in Tips.seen(ctx)) }
    if (!open) return
    val ink = if (onPaper) C.ink2 else C.cream2
    androidx.compose.foundation.layout.Row(
        modifier.fillMaxWidth().padding(vertical = 4.dp)
            .background(if (onPaper) Color(0x14000000) else Color(0x99161433), RoundedCornerShape(12.dp))
            .padding(start = 12.dp, top = 7.dp, bottom = 7.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text, style = T.tiny.copy(color = ink), modifier = Modifier.weight(1f))
        Text("✕", style = T.small.copy(color = ink), modifier = Modifier.clip(RoundedCornerShape(12.dp))
            .clickable { Tips.close(ctx, key); open = false }.padding(horizontal = 10.dp, vertical = 4.dp))
    }
}
