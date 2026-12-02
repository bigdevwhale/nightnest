package app.nightnest.ui.kit

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.BitmapFactory
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import app.nightnest.domain.Colour
import app.nightnest.domain.Creature

/** Screens are drawn still (no breathing) for renders and screenshots. */
object Still { @Volatile var on = false }

/** Pictures from res/drawable-nodpi by name, decoded once. */
object Art {
    /** Newer species have four frames (hatchling, grown, asleep, traveller): the young and the morning stretch fall back to the grown one. */
    fun pet(ctx: Context, species: String, pose: Int): String {
        val name = "pet_${species}_$pose"
        return if (pose == 1 || pose == 4) { if (get(ctx, name) != null) name else "pet_${species}_2" } else name
    }

    private val cache = HashMap<String, ImageBitmap?>()

    @SuppressLint("DiscouragedApi")
    @Synchronized fun get(ctx: Context, name: String): ImageBitmap? = cache.getOrPut(name) {
        val id = ctx.resources.getIdentifier(name, "drawable", ctx.packageName)
        if (id == 0) null else BitmapFactory.decodeResource(ctx.resources, id, BitmapFactory.Options().apply { inScaled = false })?.asImageBitmap()
    }
}

@Composable
fun Pic(name: String, modifier: Modifier = Modifier, scale: ContentScale = ContentScale.Fit, alpha: Float = 1f, filter: ColorFilter? = null, align: Alignment = Alignment.Center) {
    val ctx = LocalContext.current
    val img = remember(name) { Art.get(ctx, name) } ?: return
    Image(img, null, modifier, contentScale = scale, alpha = alpha, colorFilter = filter, alignment = align)
}

/** The frames on every creature's sheet. */
object Pose {
    const val HATCHLING = 0
    const val YOUNG = 1
    const val GROWN = 2
    const val ASLEEP = 3
    const val MORNING = 4
    const val TRAVEL = 5
    fun of(c: Creature) = c.stage.coerceIn(0, 2)
}

private fun matrix(sat: Float, r: Float, g: Float, b: Float, add: Float = 0f): ColorFilter {
    val m = ColorMatrix().apply { setToSaturation(sat) }
    val v = m.values.copyOf()
    val k = floatArrayOf(r, g, b)
    for (row in 0..2) {
        for (col in 0..2) v[row * 5 + col] *= k[row]
        v[row * 5 + 4] += add
    }
    return ColorFilter.colorMatrix(ColorMatrix(v))
}

/** A creature's colour is the same picture, tinted. */
fun tint(c: Colour): ColorFilter? = when (c) {
    Colour.PLAIN -> null
    Colour.SPRING -> matrix(1.05f, 1.03f, 1.06f, 0.96f)
    Colour.SUMMER -> matrix(1.2f, 1.05f, 1.02f, 0.92f)
    Colour.AUTUMN -> matrix(1.05f, 1.1f, 0.96f, 0.8f)
    Colour.WINTER -> matrix(0.7f, 0.96f, 1.0f, 1.1f)
    Colour.MOON -> matrix(0.2f, 1.02f, 1.05f, 1.16f, 14f)
    Colour.DARK -> matrix(0.55f, 0.6f, 0.64f, 0.82f)
    Colour.GOLD -> matrix(0.25f, 1.25f, 1.05f, 0.62f, 8f)
    Colour.STAR -> matrix(0.45f, 0.82f, 0.86f, 1.25f)
    Colour.FROST -> matrix(0.3f, 0.92f, 1.04f, 1.25f, 12f)
    Colour.EMBER -> matrix(1.15f, 1.2f, 0.9f, 0.72f)
    Colour.ROSE -> matrix(0.9f, 1.15f, 0.95f, 1.02f)
}

val Shadow = ColorFilter.tint(Color(0xFF0D1222), BlendMode.SrcIn)

/** A creature from its sheet, in its colour; it breathes slowly unless the screen is still. */
@Composable
fun Critter(
    species: String, pose: Int, size: Dp, modifier: Modifier = Modifier, colour: Colour = Colour.PLAIN,
    silhouette: Boolean = false, alpha: Float = 1f, breathe: Boolean = true, elder: Boolean = false,
) {
    val k = if (breathe && !Still.on && pose != Pose.TRAVEL) {
        val t = rememberInfiniteTransition(label = "breath")
        val v by t.animateFloat(1f, if (pose == Pose.ASLEEP) 1.035f else 1.018f, infiniteRepeatable(tween(if (pose == Pose.ASLEEP) 2800 else 1900, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "k")
        v
    } else 1f
    Box(modifier.size(size), contentAlignment = Alignment.BottomCenter) {
        if (elder && !silhouette) {
            Canvas(Modifier.size(size)) {
                drawCircle(Brush.radialGradient(listOf(Color(0x55F7F0E6), Color(0x00F7F0E6)), center = Offset(this.size.width / 2, this.size.height * 0.55f), radius = this.size.minDimension * 0.55f))
            }
        }
        val ctx = LocalContext.current
        Pic(
            remember(species, pose) { Art.pet(ctx, species, pose) },
            Modifier.size(size).alpha(alpha).graphicsLayer { scaleY = k; transformOrigin = TransformOrigin(0.5f, 1f) },
            filter = if (silhouette) Shadow else null,
        )
    }
}

@Composable
fun CreaturePic(c: Creature, size: Dp, modifier: Modifier = Modifier, pose: Int = Pose.of(c), today: Long = 0, breathe: Boolean = true) {
    Critter(c.species, pose, size, modifier, Colour.of(c.colour), breathe = breathe, elder = today > 0 && c.elder(today))
}

/** A few faint stars around a starry creature. */
@Composable
fun Sparkles(modifier: Modifier) {
    Canvas(modifier) {
        val pts = listOf(.15f to .3f, .85f to .25f, .78f to .7f, .2f to .78f, .5f to .08f)
        for ((x, y) in pts) {
            val c = Offset(size.width * x, size.height * y)
            val r = size.minDimension * 0.025f
            drawCircle(Color(0xCCD4C2F5), r, c)
            drawCircle(Color(0x33D4C2F5), r * 3, c)
        }
    }
}

/** An egg: e.g. egg_lune, egg_kin, egg_shell. */
@Composable
fun EggPic(kind: String, size: Dp, modifier: Modifier = Modifier, alpha: Float = 1f) {
    Pic("egg_${if (kind.isEmpty()) "plain" else kind}", modifier.size(size), alpha = alpha)
}
