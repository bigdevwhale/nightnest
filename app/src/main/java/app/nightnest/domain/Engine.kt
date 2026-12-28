package app.nightnest.domain

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.abs
import kotlin.random.Random

/** What a night was, read from its times, the ritual and the dream. */
data class Facts(
    val minutes: Int,
    /** Bedtime as minutes from the previous midnight: 23:30 = 1410, 00:40 = 1480. */
    val bedAt: Int,
    val regular: Boolean,
    val long: Boolean,
    val ritual: Boolean,
    val dream: Boolean,
    val late: Boolean,
    val hard: Boolean,
    val early: Boolean,
    val lucid: Boolean = false,
) {
    val perfect get() = regular && long && !hard
}

/** The morning's news after a night is written down. */
data class Report(
    val night: Night,
    val hatched: Creature,
    val why: String,
    /** Creatures that reached a new stage (id → new stage). */
    val grew: List<Pair<Long, Int>>,
    val great: Creature? = null,
    val guest: Creature? = null,
    val festival: Festival? = null,
    val comeback: Boolean = false,
    val stars: List<String> = emptyList(),
    val isle: DreamTag? = null,
    val fogBefore: Float = 0f,
    val fogAfter: Float = 0f,
    /** Those hatched under a sitting resident this morning, each with its sitter (#29). */
    val brood: List<Pair<Creature, Long>> = emptyList(),
)

/** What you tell the nest in the morning. */
data class Morning(
    val bed: Long, val wake: Long, val quality: Int, val feel: Int,
    val dream: String = "", val tags: List<String> = emptyList(), val ritual: List<String> = emptyList(),
    val egg: Long = 0, val source: String = "hand", val lucid: Boolean = false,
    val latency: Int = Latency.NONE, val factors: List<String> = emptyList(),
    val wakings: Int = 0, val awake: Int = 0, val up: Boolean = false, val noDream: Boolean = false,
    val mood: String = "",
)

/**
 * The rules of the nest. Pure: a World and a day in, a World out, so the demo can replay years of nights.
 * Nobody here ever starves, dies or runs away; a bad night only brings a knitkin.
 */
object Engine {
    const val NEST = 7
    const val YOUNG = 6
    const val GROWN = 20
    const val GREAT_NIGHTS = 365
    const val MAX_TRIPS = 3
    /** Warmth an egg needs under a sitting resident: a night gives 2, a night of enough sleep 3 – so three nights, or two good ones. */
    const val WARM = 6
    /** With more eggs than this in the basket two residents may sit at once. */
    const val MANY_EGGS = 5

    var zone: ZoneId = ZoneId.systemDefault()

    fun dayOf(t: Long): Long = Instant.ofEpochMilli(t).atZone(zone).toLocalDate().toEpochDay()
    fun clock(t: Long): Int { val z = Instant.ofEpochMilli(t).atZone(zone); return z.hour * 60 + z.minute }
    /** Epoch millis of [min] minutes on [day] (local). */
    fun at(day: Long, min: Int): Long = LocalDate.ofEpochDay(day).atStartOfDay(zone).toInstant().toEpochMilli() + min * 60_000L
    /** Evening minutes run past midnight: 00:40 is 1480, 23:30 is 1410. */
    fun eve(min: Int) = if (min < 12 * 60) min + 1440 else min

    // ——— reading a night ———

    fun facts(n: Night, s: Settings): Facts {
        val minutes = n.minutes
        val bedAt = eve(clock(n.bed))
        val usual = eve(s.bedMin)
        val shift = s.mode == "shift"
        val regular = if (shift) abs(minutes - s.target) <= 45 else abs(bedAt - usual) <= 30
        val late = !shift && bedAt >= 24 * 60 + 30
        val hard = if (s.mode == "baby") n.quality <= 1 else n.quality <= 2 || minutes < s.target - 90
        return Facts(
            minutes = minutes, bedAt = bedAt, regular = regular, long = minutes >= s.target,
            ritual = n.ritual.size >= 2, dream = n.dream.isNotBlank(), late = late, hard = hard,
            early = !shift && bedAt <= 22 * 60 + 30, lucid = n.lucid,
        )
    }

    /** Whether a night feeds a family (makes it grow). */
    fun feeds(f: Family, x: Facts): Boolean = when (f) {
        Family.LUNE -> x.regular && !x.late
        Family.NIGHT -> x.late && !x.hard
        Family.DOWN -> x.long
        Family.GLIM -> x.ritual
        Family.MIST -> x.dream
        Family.CLEAR -> x.lucid
        Family.KNIT -> true
        Family.NAP -> false
        Family.WANDER, Family.GREAT -> true
    }

    // ——— the nest ———

    /** Who lives in the nest now: up to seven, favourites first. */
    fun residents(w: World): List<Creature> =
        w.creatures.filter { it.home && it.free }.sortedWith(compareByDescending<Creature> { it.fav }.thenByDescending { it.id }).take(NEST)

    const val SEATS = 3

    /**
     * The residents who sit in the nest in sight (#13): the ones picked first, then the others as before, never one
     * sent to the hollow; the favourite takes the middle seat.
     */
    fun sitting(w: World): List<Creature> {
        val res = residents(w).filter { it.id !in w.hidden }
        val picked = w.shown.mapNotNull { id -> res.firstOrNull { it.id == id } }
        return (picked + res.filter { it !in picked }).take(SEATS).sortedByDescending { it.fav }
    }

    /** Sends a resident out into sight, or into the hollow. */
    fun setShown(w: World, id: Long, on: Boolean): World =
        if (on) w.copy(shown = (listOf(id) + (w.shown - id)).take(NEST), hidden = w.hidden - id)
        else w.copy(shown = w.shown - id, hidden = w.hidden + id)

    fun gifts(w: World): Set<Gift> = residents(w).map { it.sp.gift }.toSet()

    /** Families raised faster by a GROW resident. */
    private fun raised(w: World): Set<Family> = residents(w).filter { it.sp.gift == Gift.GROW }.map { it.sp.family }.toSet()

    fun owned(w: World): Set<String> = w.creatures.map { it.species }.toSet()

    fun complete(w: World, f: Family): Boolean { val o = owned(w); return Bestiary.family(f).all { it.key in o } }

    /** 0..1: how thick the fog of missed sleep is over the nest, from the last week of logged nights. */
    fun fog(w: World, today: Long): Float {
        val s = w.settings
        var debt = 0.0
        for (n in w.nights) {
            val ago = today - n.day
            if (ago !in 0..6) continue
            val miss = (s.target - n.minutes).coerceAtLeast(0)
            debt += miss * (if (ago <= 2) 1.0 else 0.6)
        }
        var f = (debt / 600.0).coerceIn(0.0, 1.0).toFloat()
        if (Gift.FOG in gifts(w)) f *= 0.5f
        if (s.mode == "baby") f *= 0.3f
        return f
    }

    private fun recent(w: World, today: Long, n: Int = 7) = w.nights.filter { today - it.day in 0 until n }

    // ——— the morning ———

    /** Names that are still "someone's": in the nest, a favourite, or hatched within the last year.
     *  A name whose owner left long ago may come back – a nest lasts for years. */
    fun namesInUse(w: World, today: Long): Set<String> =
        w.creatures.filter { it.home || it.fav || today - it.born < 365 }.map { it.name }.toSet()

    fun morning(w0: World, m: Morning, today: Long, rnd: Random = Random(today * 7919 + w0.nextId)): Pair<World, Report> {
        var w = tick(w0, today)
        val fogBefore = fog(w, today)
        val night = Night(
            day = today, bed = m.bed, wake = m.wake, quality = m.quality, feel = m.feel,
            dream = m.dream.trim(), tags = m.tags, ritual = m.ritual, source = m.source, lucid = m.lucid,
            latency = m.latency, factors = m.factors, wakings = m.wakings, awake = m.awake, up = m.up, noDream = m.noDream && m.dream.isBlank(), mood = if (m.noDream) "" else m.mood,
        )
        val x = facts(night, w.settings)
        val lastBefore = w.nights.filter { it.day < today }.maxOfOrNull { it.day }
        val comeback = lastBefore != null && today - lastBefore > 14
        w = w.copy(nights = (w.nights.filter { it.day != today } + night).sortedBy { it.day })
        val gifts = gifts(w)

        // the egg: the one laid in the evening, else a plain one
        val eggId = if (m.egg != 0L) m.egg else w.evening?.egg ?: 0L
        val egg = w.eggs.firstOrNull { it.id == eggId && it.sitter == 0L }
        if (egg != null) w = w.copy(eggs = w.eggs.filter { it.id != egg.id })

        // growth of everyone at home, before the newcomer arrives
        val grew = mutableListOf<Pair<Long, Int>>()
        val res = residents(w).map { it.id }.toSet()
        val raised = raised(w)
        val dreamLucky = if (x.dream && Gift.DREAM in gifts && res.isNotEmpty()) res.random(rnd) else -1L
        w = w.copy(creatures = w.creatures.map { c ->
            if (c.id !in res) return@map c
            val fam = c.sp.family
            var inc = 0
            if (feeds(fam, x)) inc += 2
            if (fam == Family.KNIT && x.hard) inc += 1
            if (fam in raised && feeds(fam, x)) inc += 1
            if (c.fav) inc += 1
            if (x.hard && Gift.CALM in gifts) inc = maxOf(inc, 1)
            if (c.id == dreamLucky) inc += 1
            if (inc == 0) return@map c
            val n = c.copy(growth = c.growth + inc)
            if (n.stage != c.stage) grew += n.id to n.stage
            n
        })

        // the newcomer
        val festival = Festival.of(today)?.takeIf { "${it.key}:${LocalDate.ofEpochDay(today).year}" !in w.festivals }
        val (sp, why) = choose(w, egg, x, today, rnd)
        val colour = Colour.PLAIN
        val trait = if (egg?.kind == "kin") inherit(w, egg, rnd) else trait(night, x, rnd)
        val name = Names.pick(rnd, namesInUse(w, today))
        val home = residents(w).size < NEST
        val kinGen = egg?.parents?.mapNotNull { w.creature(it)?.gen }?.maxOrNull()?.plus(1) ?: 1
        val baby = Creature(
            id = w.nextId, species = sp.key, name = name, born = today, colour = colour.key, trait = trait.key,
            mark = Tags.island(m.tags)?.name ?: "", gen = kinGen, parents = egg?.parents ?: emptyList(), home = home,
            festival = festival?.let { "${it.key}:${LocalDate.ofEpochDay(today).year}" } ?: "",
        )
        w = w.copy(
            creatures = w.creatures + baby, nextId = w.nextId + 1,
            nights = w.nights.map { if (it.day == today) it.copy(hatched = baby.id) else it },
        )
        if (festival != null) w = w.copy(festivals = w.festivals + ("${festival.key}:${LocalDate.ofEpochDay(today).year}" to today))

        // the eggs under sitting residents: each morning warms them once, however often it is written down
        w = w.copy(eggs = w.eggs.map { if (it.sitter != 0L && it.warmed != today) it.copy(warmth = it.warmth + if (x.long) 3 else 2, warmed = today) else it })
        val brood = mutableListOf<Pair<Creature, Long>>()
        for (e in w.eggs.filter { it.sitter != 0L && it.warmth >= WARM }) {
            val (kind, _) = choose(w, e, x, today, rnd)
            val little = Creature(
                id = w.nextId, species = kind.key, name = Names.pick(rnd, namesInUse(w, today)), born = today, colour = Colour.PLAIN.key,
                trait = (if (e.kind == "kin") inherit(w, e, rnd) else trait(night, x, rnd)).key,
                gen = e.parents.mapNotNull { w.creature(it)?.gen }.maxOrNull()?.plus(1) ?: 1, parents = e.parents, home = residents(w).size < NEST,
            )
            w = w.copy(creatures = w.creatures + little, nextId = w.nextId + 1, eggs = w.eggs - e)
            brood += little to e.sitter
        }

        // the egg of the year
        var great: Creature? = null
        val warm = if (Gift.GREAT in gifts && x.regular && x.long) 2 else 1
        w = w.copy(warmth = w.warmth + warm)
        if (w.warmth >= GREAT_NIGHTS) {
            val g = Bestiary.great[w.greatHatched % Bestiary.great.size]
            great = Creature(
                id = w.nextId, species = g.key, name = g.name, born = today,
                colour = Colour.PLAIN.key,
                trait = Trait.CALM.key, home = residents(w).size < NEST,
            )
            w = w.copy(creatures = w.creatures + great, nextId = w.nextId + 1, warmth = w.warmth - GREAT_NIGHTS, greatHatched = w.greatHatched + 1)
        }

        // this week's guest
        var guest: Creature? = null
        val g = w.guest
        if (g != null && !g.stayed && g.week == monday(today)) {
            val need = if (Gift.GUEST in gifts) 2 else 3
            val steady = w.nights.count { it.day >= g.week && it.day <= today && facts(it, w.settings).regular }
            if (steady >= need) {
                guest = Creature(
                    id = w.nextId, species = g.species, name = Names.pick(rnd, namesInUse(w, today)), born = today,
                    colour = Colour.PLAIN.key, trait = Trait.TRAVELLER.key, home = residents(w).size < NEST,
                )
                w = w.copy(creatures = w.creatures + guest, nextId = w.nextId + 1, guest = g.copy(stayed = true))
            }
        }

        // back after a long break: the nest is glad, and a wanderer's egg waits
        if (comeback) w = w.copy(comebacks = w.comebacks + 1, eggs = w.eggs + Egg(w.nextId, "wander", today, from = "comeback"), nextId = w.nextId + 1)

        w = w.copy(evening = null)
        val (w2, lit) = Constellations.update(w, today)
        w = w2
        return w to Report(
            night = w.night(today)!!, hatched = baby, why = why, grew = grew, great = great, guest = guest, festival = festival,
            comeback = comeback, stars = lit, isle = Tags.island(m.tags),
            fogBefore = fogBefore, fogAfter = fog(w, today), brood = brood,
        )
    }

    /** Which species hatches, and why, in plain words. */
    private fun choose(w: World, egg: Egg?, x: Facts, today: Long, rnd: Random): Pair<Species, String> {
        val owned = owned(w)
        when (egg?.kind) {
            "kin" -> {
                val ps = egg.parents.mapNotNull { w.creature(it) }
                if (ps.isNotEmpty()) {
                    var sp = ps.random(rnd).sp
                    if (sp.family in Family.HATCHING && rnd.nextFloat() < 0.1f) sp = pick(Bestiary.family(sp.family).filter { it.rarity != Rarity.RARE }, owned, rnd)
                    return sp to tr("Из яйца рода: родители – ", "From a kin egg: parents ") + ps.joinToString(tr(" и ", " and ")) { it.name } + "."
                }
            }
            "wander" -> {
                val local = Bestiary.wanderers.filter { it.place == egg.from || it.key == Places.of(egg.from).wanderer }
                val sp = if (local.isNotEmpty() && rnd.nextFloat() < 0.7f) pick(local, owned, rnd) else pick(Bestiary.wanderers, owned, rnd)
                return sp to tr("Из яйца странника.", "From a wanderer's egg.")
            }
        }
        val fixed = egg?.kind?.let { k -> Family.HATCHING.firstOrNull { it.key == k } }?.takeIf { Bestiary.family(it).isNotEmpty() }
        val fam = fixed ?: family(w, x, rnd)
        val lucky = Gift.LUCK in gifts(w) && rnd.nextFloat() < 0.15f
        val pool = Bestiary.family(fam).filter { it.rarity != Rarity.RARE || lucky || rare(w, fam, x, today) }
        val sp = pick(pool, owned, rnd)
        val why = when {
            fixed != null -> tr("Из яйца семьи «${fam.ru}».", "From a ${fam.en} egg.")
            sp.rarity == Rarity.RARE -> sp.hint
            else -> fam.why
        }
        return sp to why
    }

    /** Species not met yet come first: while a family has new ones, only they hatch. */
    private fun pick(all: List<Species>, owned: Set<String>, rnd: Random): Species {
        val pool = all.filter { it.key !in owned }.ifEmpty { all }
        val weights = pool.map { s ->
            val base = when (s.rarity) { Rarity.COMMON -> 5.0; Rarity.UNCOMMON -> 2.5; Rarity.RARE -> 4.0 }
            base * (if (s.key in owned) 1.0 else 2.0)
        }
        var r = rnd.nextDouble() * weights.sum()
        for ((i, s) in pool.withIndex()) { r -= weights[i]; if (r <= 0) return s }
        return pool.last()
    }

    private fun family(w: World, x: Facts, rnd: Random): Family {
        val c = mutableListOf<Pair<Family, Double>>()
        if (x.regular && !x.late) c += Family.LUNE to 1.0
        if (x.late && !x.hard) c += Family.NIGHT to (if (x.regular) 1.2 else 0.8)
        if (x.long) c += Family.DOWN to 1.0
        if (x.ritual) c += Family.GLIM to 1.0
        if (x.dream) c += Family.MIST to 1.2
        // a lucid dream is rare and hard-won: the clearlings nearly always answer it
        if (x.lucid) c += Family.CLEAR to 4.0
        if (x.hard) c += Family.KNIT to 3.0
        if (c.isEmpty()) return if (rnd.nextBoolean()) Family.KNIT else listOf(Family.LUNE, Family.DOWN, Family.GLIM).random(rnd)
        val owned = owned(w)
        val weighted = c.filter { (f, _) -> Bestiary.family(f).isNotEmpty() }.ifEmpty { listOf(Family.KNIT to 1.0) }.map { (f, k) ->
            val fam = Bestiary.family(f)
            val missing = fam.count { it.key !in owned } / fam.size.toDouble()
            f to k * (1 + 0.6 * missing)
        }
        var r = rnd.nextDouble() * weighted.sumOf { it.second }
        for ((f, k) in weighted) { r -= k; if (r <= 0) return f }
        return weighted.last().first
    }

    /** The rare one of each family comes after a good week. */
    fun rare(w: World, f: Family, x: Facts, today: Long): Boolean {
        val week = recent(w, today).map { facts(it, w.settings) }
        return when (f) {
            Family.LUNE -> week.count { it.regular && !it.late } >= 6
            Family.DOWN -> week.count { it.long } >= 5
            Family.GLIM -> week.count { it.ritual } >= 5
            Family.MIST -> week.count { it.dream } >= 3
            Family.NIGHT -> week.count { it.late && !it.hard } >= 4
            Family.NAP -> w.naps.size >= 20
            Family.CLEAR -> recent(w, today, 30).count { it.lucid } >= 3
            Family.KNIT -> x.hard && x.ritual
            else -> false
        }
    }


    private fun trait(n: Night, x: Facts, rnd: Random): Trait {
        val t = buildList {
            if (x.hard) add(Trait.BRAVE)
            if (x.dream) add(Trait.DREAMER)
            if (x.early) add(Trait.EARLY)
            if (x.late) add(Trait.OWL)
            if (x.long && x.minutes >= 9 * 60) add(Trait.SLEEPY)
            if (Step.READ.name in n.ritual) add(Trait.READER)
            if (Step.TEA.name in n.ritual) add(Trait.TEA)
            if (x.regular) add(Trait.STEADY)
        }
        return if (t.isEmpty()) Trait.CALM else t.random(rnd)
    }

    private fun inherit(w: World, egg: Egg, rnd: Random): Trait =
        egg.parents.mapNotNull { w.creature(it) }.map { Trait.of(it.trait) }.randomOrNull(rnd) ?: Trait.CALM

    // ——— the day: travellers, guests ———

    /** What happens with time alone: travellers come home, a new guest arrives each week. */
    fun tick(w0: World, today: Long, rnd: Random = Random(today * 31 + w0.nextId)): World {
        var w = w0
        val wk = monday(today)
        if (w.guest?.week != wk) {
            val owned = owned(w)
            val pool = Bestiary.wanderers.filter { it.rarity != Rarity.RARE || w.nights.size > 60 }
            val sp = pool.filter { it.key !in owned }.ifEmpty { pool }.random(Random(wk))
            w = w.copy(guest = Guest(sp.key, wk))
        }
        val back = w.creatures.filter { it.trip != null && today >= it.trip.back }
        if (back.isEmpty()) return w
        val gifts = gifts(w)
        val returns = mutableListOf<Return>()
        var eggs = w.eggs
        var decor = w.decor
        var decorGot = w.decorGot
        var cards = w.cards
        var next = w.nextId
        for (c in back) {
            val p = Places.of(c.trip!!.place)
            val finds = mutableListOf(Find("card", p.key))
            repeat(1 + (if (Gift.FIND in gifts) 1 else 0)) {
                val r = rnd.nextFloat()
                val missing = Decor.all.map { it.index }.filter { it !in decor }
                when {
                    missing.isNotEmpty() && r < 0.4f -> { val d = missing.random(rnd); decor = decor + d; decorGot = decorGot + (d to Got(today, c.id, p.key)); finds += Find("decor", d.toString()) }
                    r < (if (p.wanderer.isNotEmpty()) 0.6f else 0.75f) -> {
                        val f = (Family.HATCHING - Family.CLEAR).random(rnd); eggs = eggs + Egg(next++, f.key, today, from = p.key, by = c.id); finds += Find("egg", f.key)
                    }
                    else -> { eggs = eggs + Egg(next++, "wander", today, from = p.key, by = c.id); finds += Find("egg", "wander") }
                }
            }
            cards = cards + Card(p.key, today, c.id, finds.toList())
            returns += Return(c.id, p.key, finds, today)
        }
        val ids = back.map { it.id }.toSet()
        w = w.copy(
            creatures = w.creatures.map { if (it.id in ids) it.copy(trip = null, trips = it.trips + 1) else it },
            eggs = eggs, decor = decor, decorGot = decorGot, cards = cards, nextId = next, returns = w.returns + returns,
        )
        return Constellations.update(w, today).first
    }

    // ——— things you do ———

    fun tripDays(w: World, p: Place) = (p.days - if (Gift.TRAVEL in gifts(w)) 1 else 0).coerceAtLeast(1)

    // ——— a resident on an egg (#29) ———

    fun seats(w: World) = if (w.eggs.size > MANY_EGGS) 2 else 1
    fun sitters(w: World) = w.eggs.count { it.sitter != 0L }
    fun canSit(w: World, c: Creature) = c.free && c.stage == 2 && c.sp.family != Family.GREAT && w.eggUnder(c.id) == null

    /** Seats a grown resident on an egg from the basket; an egg laid for tonight stays the night's. */
    fun sit(w: World, egg: Long, id: Long): World {
        val c = w.creature(id) ?: return w
        val e = w.eggs.firstOrNull { it.id == egg } ?: return w
        if (e.sitter != 0L || w.evening?.egg == egg || sitters(w) >= seats(w) || !canSit(w, c)) return w
        return w.copy(eggs = w.eggs.map { if (it.id == egg) it.copy(sitter = id) else it })
    }

    /** The resident gets up; the egg keeps its warmth for the next one. */
    fun unsit(w: World, egg: Long): World = w.copy(eggs = w.eggs.map { if (it.id == egg) it.copy(sitter = 0) else it })

    /** The fewest and the most nights an egg still needs. */
    fun nightsLeft(e: Egg): IntRange { val r = (WARM - e.warmth).coerceAtLeast(1); return (r + 2) / 3..(r + 1) / 2 }

    fun canTravel(w: World, c: Creature) = c.free && w.eggUnder(c.id) == null && c.stage == 2 && c.sp.family != Family.GREAT && w.creatures.count { it.trip != null } < MAX_TRIPS

    fun send(w: World, id: Long, place: Place, today: Long): World {
        val c = w.creature(id) ?: return w
        if (!canTravel(w, c) || w.nights.size < place.opens) return w
        val days = tripDays(w, place)
        return w.copy(creatures = w.creatures.map { if (it.id == id) it.copy(trip = Trip(place.key, today, today + days)) else it })
    }

    /** The kin eggs of [id] still waiting to hatch (#23). */
    fun kinEggs(w: World, id: Long): List<Egg> = w.eggs.filter { it.kind == "kin" && id in it.parents }

    fun children(w: World, id: Long): List<Creature> = w.creatures.filter { id in it.parents }

    /** The other residents a [Gift.GROW] of [c] helps to grow (#24). */
    fun raisedBy(w: World, c: Creature): List<Creature> = residents(w).filter { it.id != c.id && it.sp.family == c.sp.family }

    fun kinRest(w: World) = if (Gift.KIN in gifts(w)) 21 else 28

    fun canKin(w: World, c: Creature, today: Long) = c.free && c.stage == 2 && c.sp.family != Family.GREAT && today - c.kinAt >= kinRest(w)

    /** Two grown creatures weave a nest together: a kin egg goes to the basket. */
    fun kin(w: World, a: Long, b: Long, today: Long): World {
        val ca = w.creature(a) ?: return w
        val cb = w.creature(b) ?: return w
        if (a == b || !canKin(w, ca, today) || !canKin(w, cb, today)) return w
        val w2 = w.copy(
            creatures = w.creatures.map { if (it.id == a || it.id == b) it.copy(kinAt = today) else it },
            eggs = w.eggs + Egg(w.nextId, "kin", today, parents = listOf(a, b)),
            nextId = w.nextId + 1,
        )
        return Constellations.update(w2, today).first
    }

    fun nap(w0: World, minutes: Int, today: Long): Pair<World, Egg?> {
        var w = w0.copy(naps = w0.naps + Nap(today, minutes))
        val res = residents(w).filter { it.sp.family == Family.NAP }.map { it.id }.toSet()
        w = w.copy(creatures = w.creatures.map { if (it.id in res) it.copy(growth = it.growth + 2) else it })
        val every = if (Gift.NAP in gifts(w)) 2 else 3
        var egg: Egg? = null
        if (w.naps.size % every == 0) {
            egg = Egg(w.nextId, Family.NAP.key, today, from = "nap")
            w = w.copy(eggs = w.eggs + egg, nextId = w.nextId + 1)
        }
        return Constellations.update(w, today).first to egg
    }

    /** Moves a creature into the nest (another goes out to the valley if the nest is full) or out of it. */
    fun setHome(w: World, id: Long, home: Boolean): World {
        val c = w.creature(id) ?: return w
        if (!home) return w.copy(creatures = w.creatures.map { if (it.id == id) it.copy(home = false, fav = false) else it })
        val res = residents(w)
        val out = if (res.size >= NEST && c !in res) res.filter { !it.fav }.minByOrNull { it.id } ?: res.last() else null
        return w.copy(creatures = w.creatures.map {
            when (it.id) { id -> it.copy(home = true); out?.id -> it.copy(home = false); else -> it }
        })
    }

    fun setFav(w: World, id: Long): World {
        val c = w.creature(id) ?: return w
        val on = !c.fav
        val w2 = if (on && !c.home) setHome(w, id, true) else w
        return w2.copy(creatures = w2.creatures.map { if (it.id == id) it.copy(fav = on) else it.copy(fav = if (on) false else it.fav) })
    }

    fun toSky(w: World, id: Long, today: Long): World {
        val w2 = w.copy(creatures = w.creatures.map { if (it.id == id) it.copy(star = today, home = false, fav = false, trip = null) else it }, eggs = w.eggs.map { if (it.sitter == id) it.copy(sitter = 0) else it })
        return Constellations.update(w2, today).first
    }

    /** A night written for a past day from the chronicle: no hatching, it only counts. */
    fun addPast(w: World, n: Night, today: Long): World {
        val w2 = w.copy(nights = (w.nights.filter { it.day != n.day } + n).sortedBy { it.day })
        return Constellations.update(w2, today).first
    }

    /** A dream written later takes the night off the empty island (#10, #15). */
    fun editNight(w: World, n: Night): World = w.copy(nights = w.nights.map { if (it.day == n.day) n.copy(hatched = it.hatched, noDream = n.noDream && n.dream.isBlank()) else it })

    fun deleteNight(w: World, day: Long): World = w.copy(nights = w.nights.filter { it.day != day })

    // ——— the morning screen's guess ———

    /** A best guess of last night: the evening button, else your usual times. */
    fun guess(w: World, today: Long): Pair<Long, Long> {
        val s = w.settings
        val bed = w.evening?.bed?.takeIf { it > 0 } ?: at(today - 1, 0) + eve(s.bedMin) * 60_000L
        val now = System.currentTimeMillis()
        val usualWake = at(today, s.wakeMin)
        val wake = if (now - bed in 3 * 3_600_000L..16 * 3_600_000L) now else usualWake
        return bed to wake.coerceAtLeast(bed + 30 * 60_000L)
    }

    /**
     * Last night out of sleep sessions (start to end, epoch millis), as a watch or a sleep app writes them:
     * overlapping sessions from several apps and short wakings up to an hour apart join into one stretch,
     * clipped to 18:00 the evening before .. 14:00 on [today]; the longest stretch of an hour or more wins.
     */
    fun healthNight(sessions: List<Pair<Long, Long>>, today: Long): Pair<Long, Long>? {
        val from = at(today - 1, 18 * 60)
        val to = at(today, 14 * 60)
        val spans = sessions.map { (a, b) -> maxOf(a, from) to minOf(b, to) }.filter { it.second > it.first }.sortedBy { it.first }
        val joined = mutableListOf<Pair<Long, Long>>()
        for (s in spans) {
            val last = joined.lastOrNull()
            if (last != null && s.first - last.second <= 3_600_000L) joined[joined.size - 1] = last.first to maxOf(last.second, s.second)
            else joined += s
        }
        return joined.filter { it.second - it.first >= 3_600_000L }.maxByOrNull { it.second - it.first }
    }

    /** Which morning a night that started now would end on. */
    fun morningOf(t: Long): Long { val d = dayOf(t); return if (clock(t) >= 12 * 60) d + 1 else d }

    fun years(w: World, today: Long): Int = w.firstDay?.let { ((today - it) / 365).toInt() } ?: 0
}
