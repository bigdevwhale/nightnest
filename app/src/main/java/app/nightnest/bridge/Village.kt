package app.nightnest.bridge

import android.annotation.SuppressLint
import android.content.ContentProvider
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.database.Cursor
import android.net.Uri
import android.os.Bundle
import android.os.ParcelFileDescriptor
import app.nightnest.App
import app.nightnest.BuildConfig
import app.nightnest.data.Store
import app.nightnest.domain.Bestiary
import app.nightnest.domain.Creature
import app.nightnest.domain.Engine
import app.nightnest.domain.Family
import app.nightnest.domain.Lang
import app.nightnest.domain.World
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.ZoneId

/**
 * The bridge to Lingvale, the village where the pets of all the -ling apps live together.
 *
 * Lingvale asks through ContentResolver.call() and nobody else gets an answer: the caller must be Lingvale signed
 * with its release key (a debug or demo build also answers a Lingvale built with the same debug key).
 * Protocol v2, the same in every -ling app:
 *  - "hello"    → {v}
 *  - "snapshot" → {json}: the residents, the creatures, the nights and naps, the last week's nights
 *  - "art"      → {bytes}: one picture from res/drawable-nodpi (pet_*, egg_*, bg_*)
 *  - "backup"   (extras {fd}: a file open for writing) → {ok, name}: writes the same copy of the nest the settings save
 *  - "restore"  (extras {fd}: a file open for reading) → {ok, error}: loads such a file in place of the nest, as the
 *    settings' import does; error is "bad" when it isn't a copy of the nest
 * Only "restore" changes anything here, and Lingvale asks the player before it calls it.
 */
class VillageProvider : ContentProvider() {
    override fun onCreate() = true

    override fun call(method: String, arg: String?, extras: Bundle?): Bundle? {
        val ctx = context ?: return null
        if (!trusted(ctx)) throw SecurityException("Only Lingvale may ask")
        return when (method) {
            "hello" -> Bundle().apply { putInt("v", VERSION) }
            "snapshot" -> Bundle().apply { putString("json", snapshot(store(ctx).now(), LocalDate.now().toEpochDay()) { has(ctx, it) }.toString()) }
            "art" -> art(ctx, arg)
            "backup" -> backup(ctx, extras)
            "restore" -> restore(ctx, extras)
            else -> null
        }
    }

    @Suppress("DEPRECATION")
    private fun fd(extras: Bundle?): ParcelFileDescriptor? = extras?.getParcelable("fd")

    private fun backup(ctx: Context, extras: Bundle?): Bundle {
        val fd = fd(extras) ?: return Bundle().apply { putBoolean("ok", false) }
        val ok = runCatching {
            val text = store(ctx).export()
            ParcelFileDescriptor.AutoCloseOutputStream(fd).use { it.write(text.toByteArray()) }
        }.onFailure { runCatching { fd.close() } }.isSuccess
        return Bundle().apply { putBoolean("ok", ok); putString("name", "nightnest.json") }
    }

    private fun restore(ctx: Context, extras: Bundle?): Bundle {
        val fd = fd(extras) ?: return Bundle().apply { putBoolean("ok", false); putString("error", "bad") }
        val ok = try {
            val text = ParcelFileDescriptor.AutoCloseInputStream(fd).use { it.readBytes().toString(Charsets.UTF_8) }
            isNest(text) && store(ctx).import(text)
        } catch (e: Exception) {
            runCatching { fd.close() }; false
        }
        return Bundle().apply { putBoolean("ok", ok); if (!ok) putString("error", "bad") }
    }

    private fun trusted(ctx: Context): Boolean {
        val pkg = callingPackage ?: return false
        if (pkg != HUB && !pkg.startsWith("$HUB.")) return false
        val pm = ctx.packageManager
        if (HUB_CERTS.any { pm.hasSigningCertificate(pkg, it, PackageManager.CERT_INPUT_SHA256) }) return true
        return BuildConfig.DEBUG && pm.checkSignatures(pkg, ctx.packageName) == PackageManager.SIGNATURE_MATCH
    }

    @SuppressLint("DiscouragedApi")
    private fun id(ctx: Context, name: String) = ctx.resources.getIdentifier(name, "drawable", ctx.packageName)

    private fun has(ctx: Context, name: String) = id(ctx, name) != 0

    private fun art(ctx: Context, name: String?): Bundle? {
        if (name == null || !ART.matches(name)) return null
        val id = id(ctx, name)
        if (id == 0) return null
        return Bundle().apply { putByteArray("bytes", ctx.resources.openRawResource(id).use { it.readBytes() }) }
    }

    /** The provider can be asked before the application has finished starting; wait for it a little. */
    private fun store(ctx: Context): Store {
        repeat(100) {
            runCatching { return (ctx.applicationContext as App).store }
            Thread.sleep(30)
        }
        error("not ready")
    }

    override fun query(uri: Uri, projection: Array<out String>?, selection: String?, selectionArgs: Array<out String>?, sortOrder: String?): Cursor? = null
    override fun getType(uri: Uri): String? = null
    override fun insert(uri: Uri, values: ContentValues?): Uri? = null
    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?) = 0
    override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<out String>?) = 0

    companion object {
        const val VERSION = 2
        const val HUB = "app.lingvale"
        /** SHA-256 of Lingvale's certificates: our release key (GitHub) and the key Google Play signs it with. */
        private val HUB_CERTS = listOf(
            hex("CEF40A1786896D829CFA53115693AC9A53FC0349EAB84BAF64EFA648592D1ABF"),
            hex("6C264B7D86407B8DD761F54A065D5EE47815209358E9A7D448737E0AE1535752"),
        )
        private val ART = Regex("""pet_[a-z]+_[0-5]|egg_[a-z]+|bg_[a-z_]+""")
        private const val DAY = 86_400_000L
        private fun hex(s: String) = ByteArray(s.length / 2) { s.substring(it * 2, it * 2 + 2).toInt(16).toByte() }

        /** A copy of the nest as Store.export writes it: a JSON object with the nest's own fields (an empty nest is "{}"). */
        fun isNest(text: String): Boolean {
            val o = runCatching { JSONObject(text) }.getOrNull() ?: return false
            val known = setOf("nights", "naps", "creatures", "eggs", "settings", "nextId")
            return o.length() == 0 || o.keys().asSequence().any { it in known }
        }

        /** The village counts 0 egg, 1 baby, 2 youngster, 3 grown, 4 master; here 0 young, 1 growing, 2 grown, an elder after a year. */
        fun villageStage(c: Creature, today: Long) = when { c.elder(today) -> 4; else -> c.stage + 1 }

        /**
         * The picture: 0 hatchling, 1 young (only the first species have it, the others show the grown one), 2 grown,
         * 5 the traveller while it is away on a journey. [has] tells whether a picture is in the app.
         */
        fun frame(c: Creature, has: (String) -> Boolean): Int = when {
            c.trip != null -> 5
            c.stage == 0 -> 0
            c.stage == 1 && has("pet_${c.species}_1") -> 1
            else -> 2
        }

        private fun epochDay(t: Long) = java.time.Instant.ofEpochMilli(t).atZone(ZoneId.systemDefault()).toLocalDate().toEpochDay()
        private fun at(day: Long) = LocalDate.ofEpochDay(day).atTime(9, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

        private fun dur(min: Int, ru: Boolean): String {
            val h = min / 60; val m = min % 60
            return if (ru) (if (h > 0) "$h ч " else "") + "$m мин" else (if (h > 0) "$h h " else "") + "$m min"
        }

        /**
         * Everything Lingvale shows of the nest: the residents still here (not gone up into the sky), the nights and naps
         * by day, the last week's nights. The favourite and the most grown residents at home walk in the village.
         */
        fun snapshot(w: World, today: Long, has: (String) -> Boolean = { true }): JSONObject {
            val here = w.creatures.filter { it.here }
            val team = here.filter { it.trip == null }
                .sortedWith(compareByDescending<Creature> { it.fav }.thenByDescending { it.home }.thenByDescending { it.growth }.thenBy { it.born })
                .take(3).map { it.id }
            val petsJson = JSONArray()
            for (c in here) {
                val stage = c.stage
                val from = when (stage) { 0 -> 0; 1 -> Engine.YOUNG; else -> Engine.GROWN }
                val to = when (stage) { 0 -> Engine.YOUNG; 1 -> Engine.GROWN; else -> 0 }
                val born = at(c.born)
                petsJson.put(JSONObject()
                    .put("id", c.id).put("species", c.species).put("name", c.name)
                    .put("stage", villageStage(c, today)).put("progress", if (to == 0) 1.0 else (c.growth - from).toDouble() / (to - from))
                    .put("slot", team.indexOf(c.id)).put("shiny", c.sp.family == Family.GREAT)
                    .put("frame", frame(c, has))
                    .put("found", born).put("hatched", born))
            }
            val speciesJson = JSONArray()
            Bestiary.all.forEach { s ->
                speciesJson.put(JSONObject().put("id", s.key).put("ru", s.ru).put("en", s.en).put("color", COLORS[s.family] ?: "#4A5A9E")
                    .put("aboutRu", s.aboutRu).put("aboutEn", s.aboutEn).put("rare", s.family == Family.WANDER || s.family == Family.GREAT))
            }
            // a day counts the night that ended that morning and the naps; the minutes are those slept
            val n = HashMap<Long, Int>(); val min = HashMap<Long, Int>()
            for (x in w.nights) { n[x.day] = (n[x.day] ?: 0) + 1; min[x.day] = (min[x.day] ?: 0) + x.minutes.coerceAtLeast(0) }
            for (x in w.naps) { n[x.day] = (n[x.day] ?: 0) + 1; min[x.day] = (min[x.day] ?: 0) + x.minutes }
            val daysJson = JSONArray()
            n.toSortedMap().forEach { (d, c) -> if (d > today - 400) daysJson.put(JSONObject().put("d", d).put("n", c).put("min", min[d] ?: 0)) }
            val eventsJson = JSONArray()
            val events = w.nights.filter { it.day > today - 8 }.map { x ->
                val who = w.creature(x.hatched)
                val (ru, en) = if (who != null) "Ночь ${dur(x.minutes, true)}, вылупился ${who.name}" to "A night of ${dur(x.minutes, false)}, ${who.name} hatched"
                    else "Ночь ${dur(x.minutes, true)}" to "A night of ${dur(x.minutes, false)}"
                Triple(x.wake.takeIf { it > 0 && epochDay(it) == x.day } ?: at(x.day), x.minutes.coerceAtLeast(0), ru to en)
            } + w.naps.filter { it.day > today - 8 }.map { x ->
                Triple(at(x.day) + 5 * 3_600_000L, x.minutes, "Дневной сон, ${dur(x.minutes, true)}" to "A nap of ${dur(x.minutes, false)}")
            }
            for ((at, m, t) in events.sortedBy { it.first }) eventsJson.put(JSONObject().put("at", at).put("min", m).put("ru", t.first).put("en", t.second))
            return JSONObject()
                .put("v", VERSION).put("app", "nightnest").put("version", BuildConfig.VERSION_NAME)
                .put("ru", Lang.ru).put("scene", "bg_morning")
                .put("pets", petsJson).put("species", speciesJson).put("days", daysJson).put("events", eventsJson)
        }

        /** A colour for each family, for its creatures' names in the village. */
        private val COLORS = mapOf(
            Family.LUNE to "#6A7FC0", Family.DOWN to "#B08A9E", Family.GLIM to "#D08A3A", Family.MIST to "#5E9AA8",
            Family.NIGHT to "#4A3E7A", Family.NAP to "#6F8F4E", Family.CLEAR to "#3E8FB0", Family.KNIT to "#B4573A",
            Family.WANDER to "#8A6A4A", Family.GREAT to "#C49A2E",
        )
    }
}
