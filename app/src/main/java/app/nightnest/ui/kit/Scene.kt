package app.nightnest.ui.kit

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.max

/**
 * A full-screen picture cropped to fill the screen, with things placed on it in the picture's own
 * coordinates (0..1), so they stay on the nest or the meadow whatever the phone's shape.
 */
class SceneScope(private val sw: Dp, private val sh: Dp, private val iw: Dp, private val ih: Dp) {
    private val dx = (sw - iw) / 2
    private val dy = (sh - ih) / 2
    fun x(fx: Float): Dp = dx + iw * fx
    fun y(fy: Float): Dp = dy + ih * fy
    /** A size relative to the picture's width. */
    fun w(f: Float): Dp = iw * f
    val screenW get() = sw
    val screenH get() = sh

    /** Places [content] of [size] so its bottom centre sits at (fx, fy) of the picture. */
    @Composable
    fun At(fx: Float, fy: Float, size: Dp, content: @Composable () -> Unit) {
        Box(Modifier.offset(x(fx) - size / 2, y(fy) - size)) { content() }
    }

    /**
     * The front of a bowl on the picture drawn again over what sits in it, so it sits inside, not on top: the part of
     * [picture] below the lower arc of an ellipse [cx] ± [rx] wide, from [side] at its ends down to [bottom] in the middle.
     */
    @Composable
    fun Front(picture: String, cx: Float, rx: Float, side: Float, bottom: Float) {
        val d = LocalDensity.current
        val shape = remember(picture, sw, sh, cx, rx, side, bottom) {
            GenericShape { _, _ ->
                with(d) {
                    val n = 32
                    moveTo(x(cx - rx).toPx(), y(side).toPx())
                    for (i in 0..n) {
                        val t = -1f + 2f * i / n
                        lineTo(x(cx + rx * t).toPx(), y(side + (bottom - side) * kotlin.math.sqrt(1f - t * t)).toPx())
                    }
                    lineTo(x(cx + rx).toPx(), y(bottom + .08f).toPx())
                    lineTo(x(cx - rx).toPx(), y(bottom + .08f).toPx())
                    close()
                }
            }
        }
        Pic(picture, Modifier.fillMaxSize().clip(shape), scale = ContentScale.Crop)
    }

    /** Where the arc of [Front] runs at [fx]. */
    fun rim(fx: Float, cx: Float, rx: Float, side: Float, bottom: Float): Float {
        val t = ((fx - cx) / rx).coerceIn(-1f, 1f)
        return side + (bottom - side) * kotlin.math.sqrt(1f - t * t)
    }

    /** Places [content] centred at (fx, fy). */
    @Composable
    fun Centre(fx: Float, fy: Float, size: Dp, content: @Composable () -> Unit) {
        Box(Modifier.offset(x(fx) - size / 2, y(fy) - size / 2)) { content() }
    }
}

@Composable
fun Scene(picture: String, aspect: Float = 941f / 1672f, modifier: Modifier = Modifier, alpha: Float = 1f, content: @Composable SceneScope.() -> Unit) {
    BoxWithConstraints(modifier.fillMaxSize()) {
        val sw = maxWidth; val sh = maxHeight
        // ContentScale.Crop: scale so the picture covers the screen
        val k = max(sw.value / aspect, sh.value)
        val ih = k.dp
        val iw = (k * aspect).dp
        Pic(picture, Modifier.fillMaxSize(), scale = ContentScale.Crop, alpha = alpha)
        SceneScope(sw, sh, iw, ih).content()
    }
}
