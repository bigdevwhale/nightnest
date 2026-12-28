package app.nightnest.data

import app.nightnest.domain.DreamTag
import app.nightnest.domain.Engine
import app.nightnest.domain.Lang
import app.nightnest.domain.Morning
import app.nightnest.domain.Places
import app.nightnest.domain.Settings
import app.nightnest.domain.Factor
import app.nightnest.domain.Latency
import app.nightnest.domain.Step
import app.nightnest.domain.World
import kotlin.random.Random

/**
 * Two years of believable nights, replayed through the real rules, for the demo build's screenshots.
 * Weekends run later, one three-week break in the middle, dreams now and then, journeys and kin along the way.
 */
object Demo {
    private val DREAMS_RU = listOf(
        "Летала над морем, внизу были лодки и маяк.", "Опоздала на поезд, бежала по вокзалу и всё равно успела.",
        "Снилась бабушкина дача и пирог с вишней.", "Шла по зимнему лесу, снег скрипел, было совсем не холодно.",
        "Искала ключи в огромном доме с бесконечными комнатами.", "Сдавала экзамен по предмету, которого никогда не учила.",
        "Плыли с друзьями на лодке по тёплой реке.", "За мной гналось что-то тёмное, но я спряталась в библиотеке.",
        "Гуляла по незнакомому городу, все улицы вели к морю.", "Снился рыжий кот, который умел разговаривать.",
        "Поднималась в горы, наверху был туман и чайный домик.", "Большой праздник за длинным столом под фонариками.",
        "Каталась на санках с горы, как в детстве.", "Заблудилась в лабиринте из живой изгороди.",
        "Сидели вдвоём на лавочке под цветущей яблоней.", "Летала над городом ночью, огни внизу как звёзды.",
    )
    private val DREAMS_EN = listOf(
        "Flew over the sea, there were boats and a lighthouse below.", "Missed a train, ran through the station and made it anyway.",
        "Dreamt of grandma's cottage and a cherry pie.", "Walked through a winter forest, the snow crunched, it wasn't cold at all.",
        "Looked for my keys in a huge house with endless rooms.", "Sat an exam in a subject I had never studied.",
        "Rowed with friends down a warm river in a boat.", "Something dark chased me, but I hid in a library.",
        "Walked through a strange city where every street led to the sea.", "Dreamt of a ginger cat that could talk.",
        "Climbed a mountain, at the top there was mist and a tea house.", "A big party at a long table under lanterns.",
        "Sledged down a hill like when I was little.", "Got lost in a hedge maze.",
        "Sat together on a bench under a blossoming apple tree.", "Flew over the city at night, the lights below like stars.",
    )

    fun world(today: Long): World {
        val rnd = Random(2027)
        var w = World(settings = Settings(bedMin = 23 * 60 + 15, wakeMin = 7 * 60 + 15, target = 7 * 60 + 45, onboarded = true))
        val start = today - 730
        val breakFrom = today - 400
        val dreams = if (Lang.ru) DREAMS_RU else DREAMS_EN
        for (day in start until today) {
            if (day in breakFrom until breakFrom + 20) continue
            if (rnd.nextFloat() < 0.07f) { w = Engine.tick(w, day); continue }
            val dow = java.time.LocalDate.ofEpochDay(day).dayOfWeek.value
            val weekend = dow == 6 || dow == 7
            // getting steadier over the two years
            val drift = ((day - start) / 730.0)
            val sd = 45 - 25 * drift
            val bedMin = (23 * 60 + 15 + gauss(rnd) * sd + if (weekend) 55 else 0).toInt()
            val length = (7 * 60 + 40 + gauss(rnd) * 40 + if (weekend) 50 else 0).toInt().coerceIn(240, 640)
            val bed = Engine.at(day - 1, 0) + bedMin * 60_000L
            val wake = bed + length * 60_000L
            val quality = when { length < 360 -> 2; length < 420 -> 3; rnd.nextFloat() < 0.15f -> 2; rnd.nextFloat() < 0.5f -> 4; else -> 5 }
            val ritual = if (rnd.nextFloat() < 0.45f + 0.3f * drift.toFloat()) Step.DEFAULT.shuffled(rnd).take(2 + rnd.nextInt(3)).map { it.name } else emptyList()
            val dream = if (rnd.nextFloat() < 0.3f) dreams[rnd.nextInt(dreams.size)] else ""
            val tags = DreamTag.guess(dream).map { it.name }
            val egg = if (rnd.nextFloat() < 0.4f) w.eggs.firstOrNull()?.id ?: 0L else 0L
            val lucid = dream.isNotEmpty() && rnd.nextFloat() < 0.12f
            // a separate dice, so the rest of the demo's years stay as they were
            val x = kotlin.random.Random(day)
            val latency = if (x.nextFloat() < 0.7f) Latency.CHOICES[(if (ritual.isEmpty()) 1 else 0) + x.nextInt(4)] else Latency.NONE
            val bad = Factor.entries.filter { !it.good }; val good = Factor.entries.filter { it.good }
            val y = kotlin.random.Random(day * 7 + 1)   // one more dice for waking, feeling and the good factors
            val factors = (if (quality <= 2 && x.nextFloat() < 0.6f) listOf(bad.random(x).name) else emptyList()) +
                (if (quality >= 4 && y.nextFloat() < 0.35f) listOf(good.random(y).name) else emptyList())
            val wakings = if (y.nextFloat() < (if (quality <= 2) 0.7f else 0.18f)) 1 + y.nextInt(3) else 0
            val awake = if (wakings > 0) app.nightnest.domain.Sleep.AWAKE[y.nextInt(if (quality <= 2) 5 else 3)] else 0
            val mood = if (dream.isEmpty()) "" else {
                val r = y.nextFloat()
                when {
                    quality <= 2 && r < 0.6f -> if (r < 0.25f) "SCARY" else "ANXIOUS"
                    r < 0.35f -> "CALM"; r < 0.6f -> "JOY"; r < 0.75f -> "STRANGE"; r < 0.85f -> "ANXIOUS"; else -> ""
                }
            }
            val noDream = dream.isEmpty() && y.nextFloat() < 0.05f
            // a few tags of your own, so the tag cloud has something in it
            val ownPool = if (Lang.ru) listOf("my:Работа", "my:Бывшие одноклассники", "my:Опоздания", "SEA/Бассейн", "HOME/Старая квартира", "my:Экзамен по вождению")
                else listOf("my:Work", "my:Old classmates", "my:Running late", "SEA/Pool", "HOME/Old flat", "my:Driving test")
            val own = if (dream.isEmpty() || y.nextFloat() > 0.3f) emptyList() else listOf(ownPool[(y.nextFloat() * y.nextFloat() * ownPool.size).toInt()])
            w = Engine.morning(w, Morning(bed, wake, quality, quality, dream, tags + own, ritual, egg, lucid = lucid, latency = latency, factors = factors,
                wakings = wakings, awake = awake, up = wakings > 0 && y.nextFloat() < 0.3f, noDream = noDream, mood = mood), day, rnd).first
            if (rnd.nextFloat() < 0.12f) w = Engine.nap(w, listOf(20, 30, 45).random(rnd), day).first
            // journeys now and then
            if (rnd.nextFloat() < 0.12f) {
                val open = Places.all.filter { w.nights.size >= it.opens }
                val c = w.creatures.filter { Engine.canTravel(w, it) }.randomOrNull(rnd)
                if (c != null && open.isNotEmpty()) w = Engine.send(w, c.id, open.random(rnd), day)
            }
            // kin once a month or so
            if (rnd.nextFloat() < 0.035f) {
                val ready = w.creatures.filter { Engine.canKin(w, it, day) }.shuffled(rnd)
                if (ready.size >= 2) w = Engine.kin(w, ready[0].id, ready[1].id, day)
            }
            // a few let go to the sky in the second year
            if (day > start + 500 && rnd.nextFloat() < 0.01f) {
                val old = w.creatures.filter { it.here && it.elder(day) && !it.fav }.randomOrNull(rnd)
                if (old != null) w = Engine.toSky(w, old.id, day)
            }
            w = w.copy(returns = w.returns.filter { day - it.day < 2 })
        }
        w = Engine.tick(w, today)
        // a lived-in nest: the youngest few go out to the valley, a favourite stays
        val fav = w.creatures.filter { it.free && it.stage == 2 && it.sp.family == app.nightnest.domain.Family.DOWN }.maxByOrNull { it.growth }
        if (fav != null) w = Engine.setFav(w, fav.id)
        w = w.copy(evening = null)
        // a few eggs in the basket
        for ((k, from) in listOf("wander" to "tea", "nap" to "nap", "mist" to "marsh")) w = w.copy(eggs = w.eggs + app.nightnest.domain.Egg(w.nextId, k, today - 1 - w.eggs.size, from = from), nextId = w.nextId + 1)
        // someone sits on an egg from the basket
        val egg = w.eggs.firstOrNull { it.kind == "wander" } ?: w.eggs.firstOrNull()
        val sitter = w.creatures.filter { Engine.canSit(w, it) && !it.fav && it !in Engine.residents(w) }.maxByOrNull { it.id }
        if (egg != null && sitter != null) w = Engine.sit(w, egg.id, sitter.id)
        return w
    }

    private fun gauss(r: Random): Double {
        val u = r.nextDouble().coerceAtLeast(1e-9); val v = r.nextDouble()
        return kotlin.math.sqrt(-2 * kotlin.math.ln(u)) * kotlin.math.cos(2 * Math.PI * v)
    }
}
