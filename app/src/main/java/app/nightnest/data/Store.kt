package app.nightnest.data

import android.content.Context
import app.nightnest.domain.Creature
import app.nightnest.domain.Egg
import app.nightnest.domain.Engine
import app.nightnest.domain.Evening
import app.nightnest.domain.Factor
import app.nightnest.domain.Morning
import app.nightnest.domain.Night
import app.nightnest.domain.Own
import app.nightnest.domain.Place
import app.nightnest.domain.Report
import app.nightnest.domain.Settings
import app.nightnest.domain.World
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.Json
import java.io.File
import java.time.LocalDate

/**
 * The whole nest is one small JSON document (nest.json), written after every change.
 * A copy of the previous version is kept as nest.bak in case a write is cut short.
 */
class Store(private val ctx: Context, private val scope: CoroutineScope) {
    private val file = File(ctx.filesDir, "nest.json")
    private val bak = File(ctx.filesDir, "nest.bak")
    private val lock = Mutex()
    private val _world = MutableStateFlow(load())
    val world: StateFlow<World> = _world

    fun now() = _world.value
    fun today(): Long = LocalDate.now().toEpochDay()

    private fun load(): World {
        for (f in listOf(file, bak)) {
            val w = runCatching { JSON.decodeFromString(World.serializer(), f.readText()) }.getOrNull()
            if (w != null) return w
        }
        return World()
    }

    /** Applies a change and saves it. */
    fun update(change: (World) -> World) {
        val w = change(_world.value)
        _world.value = w
        scope.launch(Dispatchers.IO) { save(w) }
    }

    private suspend fun save(w: World) = lock.withLock {
        val text = JSON.encodeToString(World.serializer(), w)
        if (file.exists()) file.copyTo(bak, overwrite = true)
        val tmp = File(ctx.filesDir, "nest.tmp")
        tmp.writeText(text)
        if (!tmp.renameTo(file)) { file.writeText(text); tmp.delete() }
    }

    fun replace(w: World) = update { w }

    fun export(): String = JSON.encodeToString(World.serializer(), _world.value)

    fun import(text: String): Boolean {
        val w = runCatching { JSON.decodeFromString(World.serializer(), text) }.getOrNull() ?: return false
        replace(w); return true
    }

    // ——— actions ———

    fun tick() = update { Engine.tick(it, today()) }

    fun settings(change: (Settings) -> Settings) = update { it.copy(settings = change(it.settings)) }

    /** Adds a ritual step of your own and switches it on; returns its key, or null for empty words. */
    fun addOwnStep(text: String, icon: String = ""): String? {
        if (text.isBlank()) return null
        val k = Own.key(text)
        settings { s ->
            s.copy(ownSteps = if (k in s.ownSteps) s.ownSteps else s.ownSteps + k, ritual = if (k in s.ritual) s.ritual else s.ritual + k,
                ownIcons = if (icon.isBlank()) s.ownIcons - k else s.ownIcons + (k to icon))
        }
        return k
    }

    /** Renames a step of your own and sets its icon. The nights that kept it follow the new name. */
    fun editOwnStep(old: String, text: String, icon: String) {
        if (text.isBlank()) return
        val k = Own.key(text)
        fun swap(l: List<String>) = l.map { if (it == old) k else it }.distinct()
        update { w ->
            val s = w.settings
            w.copy(
                settings = s.copy(ownSteps = swap(s.ownSteps), ritual = swap(s.ritual),
                    ownIcons = (s.ownIcons - old).let { if (icon.isBlank()) it else it + (k to icon) }),
                nights = if (k == old) w.nights else w.nights.map { n -> if (old in n.ritual) n.copy(ritual = swap(n.ritual)) else n },
                evening = w.evening?.let { e -> e.copy(ritual = swap(e.ritual)) },
            )
        }
    }

    /** Forgets a step of your own. Nights that kept it still remember it by its words. */
    fun removeOwnStep(key: String) = settings { s -> s.copy(ownSteps = s.ownSteps - key, ritual = s.ritual - key, ownIcons = s.ownIcons - key) }

    /** Adds a factor of your own; returns its key, or null for empty words. */
    fun addOwnFactor(text: String, good: Boolean = false): String? {
        if (text.isBlank()) return null
        val k = Own.key(text)
        // words that name a factor already on the list pick that one
        Factor.entries.firstOrNull { f -> listOf(f.ru, f.en).any { it.equals(Own.text(k), ignoreCase = true) } }?.let { return it.name }
        settings { s ->
            s.copy(ownFactors = if (k in s.ownFactors) s.ownFactors else s.ownFactors + k,
                goodFactors = if (good) (s.goodFactors + k).distinct() else s.goodFactors - k)
        }
        return k
    }

    /** Woken in the night: the clock of lying awake starts (#16). */
    fun nightWake() = update { w -> w.evening?.takeIf { it.bed > 0 && it.awakeAt == 0L }?.let { w.copy(evening = it.copy(awakeAt = System.currentTimeMillis())) } ?: w }

    /** Back to sleep: the waking is counted, a dream jotted down kept for the morning. */
    fun nightBack(dream: String) = update { w ->
        val e = w.evening ?: return@update w
        val mins = if (e.awakeAt > 0) ((System.currentTimeMillis() - e.awakeAt) / 60_000L).toInt().coerceIn(1, 180) else 0
        w.copy(evening = e.copy(awakeAt = 0, wakings = e.wakings + (if (e.awakeAt > 0) 1 else 0), awake = e.awake + mins, dream = "", dreams = e.jotted + listOfNotNull(dream.trim().takeIf { it.isNotEmpty() })))
    }

    fun removeOwnFactor(key: String) = settings { s -> s.copy(ownFactors = s.ownFactors - key, goodFactors = s.goodFactors - key) }

    fun startEvening(egg: Long) = update { it.copy(evening = Evening(today(), egg = egg, ritual = it.evening?.ritual ?: emptyList())) }

    fun toggleStep(step: String) = update {
        val e = it.evening ?: Evening(today())
        it.copy(evening = e.copy(ritual = if (step in e.ritual) e.ritual - step else e.ritual + step))
    }

    fun layEgg(egg: Long) = update { val e = it.evening ?: Evening(today()); it.copy(evening = e.copy(egg = egg)) }

    fun goToBed() = update { val e = it.evening ?: Evening(today()); it.copy(evening = e.copy(bed = System.currentTimeMillis())) }

    fun notYet() = update { it.copy(evening = it.evening?.copy(bed = 0)) }

    fun morning(m: Morning, day: Long): Report {
        var report: Report? = null
        update { val (w, r) = Engine.morning(it, m, day); report = r; w }
        return report!!
    }

    fun startNap(minutes: Int) = update { it.copy(napStart = System.currentTimeMillis(), napMin = minutes) }
    fun cancelNap() = update { it.copy(napStart = 0, napMin = 0) }

    /** Ends the nap in progress and logs it with the minutes really slept (at least five). */
    fun endNap(): Egg? {
        val w = now()
        if (w.napStart == 0L) return null
        val min = ((System.currentTimeMillis() - w.napStart) / 60_000L).toInt().coerceIn(5, 240)
        update { it.copy(napStart = 0, napMin = 0) }
        return nap(min)
    }

    fun nap(minutes: Int): Egg? {
        var egg: Egg? = null
        update { val (w, e) = Engine.nap(it, minutes, today()); egg = e; w }
        return egg
    }

    fun send(id: Long, p: Place) = update { Engine.send(it, id, p, today()) }
    fun sit(egg: Long, id: Long) = update { Engine.sit(it, egg, id) }
    fun unsit(egg: Long) = update { Engine.unsit(it, egg) }
    fun kin(a: Long, b: Long) = update { Engine.kin(it, a, b, today()) }
    fun setHome(id: Long, home: Boolean) = update { Engine.setHome(it, id, home) }
    fun setShown(id: Long, on: Boolean) = update { Engine.setShown(it, id, on) }
    fun fav(id: Long) = update { Engine.setFav(it, id) }
    fun toSky(id: Long) = update { Engine.toSky(it, id, today()) }
    fun rename(id: Long, name: String) = update { w -> w.copy(creatures = w.creatures.map { if (it.id == id) it.copy(name = name.trim().take(24).ifEmpty { it.name }) else it }) }
    fun greet(r: app.nightnest.domain.Return) = update { w -> w.copy(returns = w.returns - r) }
    fun addPast(n: Night) = update { Engine.addPast(it, n, today()) }
    fun editNight(n: Night) = update { Engine.editNight(it, n) }
    fun deleteNight(day: Long) = update { Engine.deleteNight(it, day) }

    /** The first egg, chosen on the first evening: one of three families. */
    fun firstEgg(kind: String) = update { it.copy(eggs = it.eggs + Egg(it.nextId, kind, today()), nextId = it.nextId + 1) }

    @Suppress("unused") fun creature(id: Long): Creature? = now().creature(id)

    companion object {
        val JSON = Json { ignoreUnknownKeys = true; encodeDefaults = false }
    }
}
