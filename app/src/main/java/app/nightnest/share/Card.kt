package app.nightnest.share

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import app.nightnest.R
import app.nightnest.domain.Creature
import app.nightnest.domain.Moon
import app.nightnest.domain.Engine
import app.nightnest.domain.Night
import app.nightnest.domain.hm
import app.nightnest.domain.hours
import app.nightnest.domain.World
import app.nightnest.domain.date
import app.nightnest.domain.dur
import app.nightnest.domain.tr
import app.nightnest.ui.kit.Art
import app.nightnest.ui.kit.Pose
import java.io.File

/**
 * A postcard of one creature, drawn straight onto a bitmap: the night sky in a thin paper frame,
 * the creature large in a warm glow, its name, kind, the night it hatched and its gift.
 */
object Card {
    private const val W = 1080
    private const val H = 1350

    private fun pic(ctx: Context, name: String) = ctx.resources.getIdentifier(name, "drawable", ctx.packageName).takeIf { it != 0 }
        ?.let { BitmapFactory.decodeResource(ctx.resources, it, BitmapFactory.Options().apply { inScaled = false }) }

    /** The night sky darkening towards the words, in a thin double frame, signed at the foot. */
    private fun backdrop(ctx: Context, cv: Canvas, darkFrom: Float) {
        fun pic(name: String) = pic(ctx, name)
        // the sky, cropped to fill
        pic("bg_stars")?.let { bg ->
            val k = maxOf(W / bg.width.toFloat(), H / bg.height.toFloat())
            val sw = (W / k).toInt(); val sh = (H / k).toInt()
            val sx = (bg.width - sw) / 2; val sy = ((bg.height - sh) * 0.2f).toInt()
            cv.drawBitmap(bg, Rect(sx, sy, sx + sw, sy + sh), Rect(0, 0, W, H), Paint(Paint.FILTER_BITMAP_FLAG))
        } ?: cv.drawColor(0xFF161433.toInt())
        // darker towards the words
        cv.drawRect(0f, 0f, W.toFloat(), H.toFloat(), Paint().apply {
            shader = LinearGradient(0f, H * darkFrom, 0f, H.toFloat(), 0x00161433, 0xF0161433.toInt(), Shader.TileMode.CLAMP)
        })
        // a thin paper frame
        val m = 42f
        cv.drawRoundRect(RectF(m, m, W - m, H - m), 36f, 36f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE; strokeWidth = 3f; color = 0xCCF7F0E6.toInt()
        })
        cv.drawRoundRect(RectF(m + 14, m + 14, W - m - 14, H - m - 14), 26f, 26f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE; strokeWidth = 1.5f; color = 0x66F7F0E6
        })
        val sp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { typeface = font(ctx, R.font.kurale); textSize = 34f; color = 0x99F7F0E6.toInt(); textAlign = Paint.Align.CENTER }
        cv.drawText(tr("Ночное гнездо", "Nightnest"), W / 2f, H - M - 40f, sp)
    }

    private const val M = 42f
    private fun font(ctx: Context, id: Int) = ResourcesCompat.getFont(ctx, id) ?: Typeface.SERIF

    fun creature(ctx: Context, w: World, c: Creature, today: Long): Bitmap {
        val bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888)
        val cv = Canvas(bmp)
        fun pic(name: String) = pic(ctx, name)
        backdrop(ctx, cv, 0.35f)

        // the creature in a warm glow
        val cx = W / 2f; val cy = 440f
        cv.drawCircle(cx, cy, 360f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(cx, cy, 360f, intArrayOf(0x55D4C2F5, 0x22D4C2F5, 0x00D4C2F5), floatArrayOf(0f, 0.55f, 1f), Shader.TileMode.CLAMP)
        })
        val pose = if (c.stage == 2) Pose.GROWN else c.stage
        pic(Art.pet(ctx, c.species, pose))?.let { p ->
            val box = if (c.stage == 0) 400f else 540f
            val k = box / maxOf(p.width, p.height)
            val pw = p.width * k; val ph = p.height * k
            val bottom = cy + 280f
            cv.drawBitmap(p, null, RectF(cx - pw / 2, bottom - ph, cx + pw / 2, bottom), Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG))
        }

        // the words
        val display = ResourcesCompat.getFont(ctx, R.font.kurale) ?: Typeface.SERIF
        val serif = ResourcesCompat.getFont(ctx, R.font.serif_italic) ?: Typeface.SERIF
        val sans = ResourcesCompat.getFont(ctx, R.font.sans_regular) ?: Typeface.SANS_SERIF
        val sansM = ResourcesCompat.getFont(ctx, R.font.sans_medium) ?: Typeface.SANS_SERIF
        var y = 770f
        y = text(cv, c.name, display, 96f, 0xFFF0EAF4.toInt(), y)
        y = text(cv, c.sp.name + " · " + c.sp.family.title, sansM, 38f, 0xFFD4C2F5.toInt(), y + 6)
        val n = w.night(c.born)
        val born = tr("Вылупление: ", "Hatched ") + date(c.born, today) + " · " + Moon.name(c.born - 1) +
            (n?.let { tr(", после ", ", after ") + dur(it.minutes) + tr(" сна", " of sleep") } ?: "")
        y = text(cv, born, sans, 32f, 0xFFBDB4D2.toInt(), y + 22)
        y = text(cv, tr("Дар: ", "Gift: ") + c.sp.gift.title.lowercase(), sans, 32f, 0xFFBDB4D2.toInt(), y + 6)
        text(cv, "«" + c.sp.about + "»", serif, 34f, 0xFFF7F0E6.toInt(), y + 22)
        return bmp
    }

    /** Which postcard: a creature, or the nights of a period (30, 365 or 0 for all time). */
    sealed interface Post {
        data class Of(val id: Long) : Post
        data class Nights(val period: Int) : Post
    }

    fun draw(ctx: Context, w: World, p: Post, today: Long): Bitmap? = when (p) {
        is Post.Of -> w.creature(p.id)?.let { creature(ctx, w, it, today) }
        is Post.Nights -> nights(ctx, w, p.period, today)
    }

    fun caption(w: World, p: Post, today: Long): String = when (p) {
        is Post.Of -> w.creature(p.id)?.let { caption(it) } ?: ""
        is Post.Nights -> {
            val ns = picked(w, p.period, today)
            tr("Мои ночи ", "My nights ") + periodName(p.period) +
                (if (ns.isEmpty()) "." else tr(": в среднем ", ": ") + dur(ns.map { it.minutes }.average().toInt()) + tr(" сна.", " of sleep on average.")) +
                tr(" Из Ночного гнезда.", " From Nightnest.")
        }
    }

    private fun periodName(period: Int) = when (period) {
        30 -> tr("за 30 дней", "· 30 days"); 365 -> tr("за год", "· a year"); else -> tr("за всё время", "· all time")
    }

    private fun picked(w: World, period: Int, today: Long): List<Night> {
        val from = if (period == 0) Long.MIN_VALUE else today - period
        return w.nights.filter { it.day > from }.sortedBy { it.day }
    }

    /**
     * The nights of a period: a resident asleep at the top, the average night large,
     * bed and waking, a small chart of the nights against the target, and three counts.
     */
    fun nights(ctx: Context, w: World, period: Int, today: Long): Bitmap {
        val bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888)
        val cv = Canvas(bmp)
        backdrop(ctx, cv, 0.18f)
        val display = font(ctx, R.font.kurale)
        val sans = ResourcesCompat.getFont(ctx, R.font.sans_regular) ?: Typeface.SANS_SERIF
        val sansM = ResourcesCompat.getFont(ctx, R.font.sans_medium) ?: Typeface.SANS_SERIF
        val pearl = 0xFFF0EAF4.toInt(); val lilac = 0xFFD4C2F5.toInt(); val dim = 0xFFBDB4D2.toInt()
        val ns = picked(w, period, today)
        val s = w.settings
        val cx = W / 2f

        // a resident asleep in a pool of moonlight
        cv.drawCircle(cx, 220f, 200f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(cx, 220f, 200f, intArrayOf(0x44D4C2F5, 0x00D4C2F5), null, Shader.TileMode.CLAMP)
        })
        Engine.residents(w).firstOrNull()?.let { c -> pic(ctx, Art.pet(ctx, c.species, Pose.ASLEEP)) }?.let { p ->
            val k = 230f / maxOf(p.width, p.height)
            val pw = p.width * k; val ph = p.height * k
            cv.drawBitmap(p, null, RectF(cx - pw / 2, 330f - ph, cx + pw / 2, 330f), Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG))
        }
        var y = text(cv, tr("Мои ночи ", "My nights ") + periodName(period), display, 62f, pearl, 350f)
        if (ns.isEmpty()) {
            text(cv, tr("Ночей пока не записано.", "No nights written yet."), sans, 36f, dim, y + 60)
            return bmp
        }
        val facts = ns.map { Engine.facts(it, s) }
        val avg = ns.map { it.minutes }.average().toInt()
        y = text(cv, dur(avg), display, 120f, lilac, y + 18)
        y = text(cv, tr("в среднем за ночь · норма ", "an average night · target ") + hours(s.target), sans, 32f, dim, y - 4)

        // bed · up · steady
        val bed = ns.map { Engine.eve(Engine.clock(it.bed)) }.average().toInt()
        val wake = ns.map { Engine.clock(it.wake) }.average().toInt()
        val steady = facts.count { it.regular } * 100 / ns.size
        val cols = listOf(tr("отбой", "bed") to hm(bed), tr("подъём", "up") to hm(wake), tr("ровных ночей", "steady nights") to "$steady%")
        val top = y + 40
        val lab = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { typeface = sans; textSize = 30f; color = dim; textAlign = Paint.Align.CENTER }
        val big = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { typeface = sansM; textSize = 54f; color = pearl; textAlign = Paint.Align.CENTER }
        cols.forEachIndexed { i, (l, v) ->
            val x = 110f + (W - 220f) * (i + 0.5f) / 3
            cv.drawText(v, x, top + 52, big)
            cv.drawText(l, x, top + 96, lab)
        }

        // the nights against the target: one bar a night for a month, one a month otherwise
        val bars: List<Int> = if (period == 30) ns.map { it.minutes }
        else ns.groupBy { java.time.LocalDate.ofEpochDay(it.day).withDayOfMonth(1) }.toSortedMap().values.toList().takeLast(24).map { l -> l.map { it.minutes }.average().toInt() }
        val cTop = top + 150; val cBot = cTop + 230f
        val left = 120f; val right = W - 120f
        val lo = 240f; val hi = maxOf(bars.max().toFloat(), s.target + 60f)
        fun yOf(v: Float) = cBot - (cBot - cTop) * ((v - lo) / (hi - lo)).coerceIn(0.03f, 1f)
        val step = (right - left) / bars.size
        val bw = (step - 6f).coerceIn(4f, 40f)
        val barPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        bars.forEachIndexed { i, v ->
            val x = left + step * i + (step - bw) / 2
            val yy = yOf(v.toFloat())
            barPaint.shader = LinearGradient(0f, yy, 0f, cBot, 0xFFE9D9FA.toInt(), 0x88A996E0.toInt(), Shader.TileMode.CLAMP)
            cv.drawRoundRect(RectF(x, yy, x + bw, cBot), bw / 2, bw / 2, barPaint)
        }
        val ty = yOf(s.target.toFloat())
        cv.drawLine(left - 10, ty, right + 10, ty, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xCCF7F0E6.toInt(); strokeWidth = 3f; pathEffect = android.graphics.DashPathEffect(floatArrayOf(14f, 10f), 0f)
        })

        // three counts
        val dreams = ns.count { it.dream.isNotBlank() }
        val hatched = ns.count { it.hatched != 0L }
        val enough = facts.count { it.long } * 100 / ns.size
        val line = tr("выспались в $enough% ночей · снов записано: $dreams · вылупилось: $hatched",
            "enough sleep $enough% of nights · dreams written: $dreams · hatched: $hatched")
        text(cv, line, sans, 32f, dim, cBot + 50)
        return bmp
    }


    /** Centred, wrapped text from [top]; returns the bottom. */
    private fun text(cv: Canvas, s: String, tf: Typeface, size: Float, color: Int, top: Float): Float {
        val p = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { typeface = tf; textSize = size; this.color = color }
        val width = W - 2 * 110
        val l = StaticLayout.Builder.obtain(s, 0, s.length, p, width).setAlignment(Layout.Alignment.ALIGN_CENTER).setMaxLines(3).build()
        cv.save(); cv.translate(110f, top); l.draw(cv); cv.restore()
        return top + l.height
    }

    /** Saves the card to the cache and opens the system share sheet. */
    fun share(ctx: Context, bmp: Bitmap, text: String) {
        val dir = File(ctx.cacheDir, "share").apply { mkdirs() }
        val f = File(dir, "nightnest.png")
        f.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        val uri = FileProvider.getUriForFile(ctx, ctx.packageName + ".files", f)
        val send = Intent(Intent.ACTION_SEND).setType("image/png")
            .putExtra(Intent.EXTRA_STREAM, uri).putExtra(Intent.EXTRA_TEXT, text)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        send.clipData = ClipData.newRawUri(null, uri)
        ctx.startActivity(Intent.createChooser(send, tr("Поделиться", "Share")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    fun caption(c: Creature) =
        tr("${c.name} – ${c.sp.name.lowercase()} из моего Ночного гнезда.", "${c.name}, a ${c.sp.name} from my Nightnest.")
}
