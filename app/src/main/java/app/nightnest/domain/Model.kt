package app.nightnest.domain

import kotlinx.serialization.Serializable

/** One night, keyed by the morning it ended on (epoch day). Times are epoch millis. */
@Serializable
data class Night(
    val day: Long,
    val bed: Long,
    val wake: Long,
    /** How the night went, 1 (badly) .. 5 (wonderfully). */
    val quality: Int = 3,
    /** How you feel in the morning, 1..5. */
    val feel: Int = 3,
    val dream: String = "",
    val tags: List<String> = emptyList(),
    /** Evening ritual steps kept (Step names, or Own keys for your own steps). */
    val ritual: List<String> = emptyList(),
    /** Minutes it took to fall asleep, roughly; Latency.NONE when not noted. */
    val latency: Int = Latency.NONE,
    /** What else touched the night (Factor names or Own keys): a fever, noise, a late coffee. */
    val factors: List<String> = emptyList(),
    /** The creature that hatched that morning. */
    val hatched: Long = 0,
    /** hand · evening (the "going to bed" button) · screen (guessed from the phone's screen) · health (from Health Connect). */
    val source: String = "hand",
    /** A lucid dream: in the dream it was clear that it was a dream. */
    val lucid: Boolean = false,
    /** Times woken in the night (#16); 0 when not noted. */
    val wakings: Int = 0,
    /** Minutes lain awake in the night in all, roughly (#16). */
    val awake: Int = 0,
    /** Got up in the night and did something (#16). */
    val up: Boolean = false,
    /** «Nothing was dreamt» (#10): an empty island, not a forgotten dream. */
    val noDream: Boolean = false,
    /** How the dream felt, apart from what it was about: a [DreamMood] name, "" when not noted. */
    val mood: String = "",
) {
    /** From going to bed to getting up. */
    val inBed get() = ((wake - bed) / 60_000L).toInt()
    /** Sleep itself (#14): time in bed less falling asleep and lying awake in the night. */
    val minutes get() = Sleep.asleep(inBed, latency, awake)
}

/** Sleep out of time in bed (#14, #16). */
object Sleep {
    fun asleep(inBed: Int, latency: Int, awake: Int) = (inBed - latency.coerceAtLeast(0) - awake.coerceAtLeast(0)).coerceAtLeast(inBed.coerceAtLeast(0) / 4)
    /** Rough answers for lying awake in the night, minutes. */
    val AWAKE = listOf(5, 15, 30, 60, 90, 120)
    fun awakeTitle(min: Int) = when {
        min <= 5 -> tr("Сразу снова уснули", "Fell asleep again at once")
        min <= 15 -> tr("Минут 15", "About 15 min")
        min <= 30 -> tr("Полчаса", "Half an hour")
        min <= 60 -> tr("Около часа", "About an hour")
        min <= 90 -> tr("Полтора часа", "An hour and a half")
        else -> tr("Два часа и больше", "Two hours or more")
    }
}

@Serializable
data class Nap(val day: Long, val minutes: Int)

@Serializable
data class Trip(val place: String, val left: Long, val back: Long)

@Serializable
data class Creature(
    val id: Long,
    val species: String,
    val name: String,
    /** Epoch day it hatched. */
    val born: Long,
    val colour: String = "plain",
    val trait: String = "calm",
    /** The dream tag of its birth night, if a dream was written. */
    val mark: String = "",
    val growth: Int = 0,
    /** Generation: 1 for the hatched from nights, parents' + 1 for kin. */
    val gen: Int = 1,
    val parents: List<Long> = emptyList(),
    /** Lives in the nest (one of its seven places) rather than in the valley around. */
    val home: Boolean = true,
    val fav: Boolean = false,
    val trip: Trip? = null,
    /** Epoch day it went up into the sky as a star; 0 while it is here. */
    val star: Long = 0,
    /** Epoch day it last made a kin egg. */
    val kinAt: Long = -999,
    /** "midwinter:2027" when born on a festival night. */
    val festival: String = "",
    val trips: Int = 0,
) {
    val sp get() = Bestiary.of(species)
    val stage get() = when { growth < Engine.YOUNG -> 0; growth < Engine.GROWN -> 1; else -> 2 }
    fun elder(today: Long) = stage == 2 && today - born >= 365
    val here get() = star == 0L
    val free get() = here && trip == null
}

/** An egg waiting in the basket. kind: a family key, "wander" or "kin". */
@Serializable
/**
 * An egg in the basket. [from] is a place key, "nap" or "comeback"; [by] the creature that brought it from a journey.
 * [sitter] is the resident hatching it (0 = no one, #29), [warmth] what it has gathered so far, [warmed] the last morning it did.
 */
data class Egg(
    val id: Long, val kind: String, val got: Long, val parents: List<Long> = emptyList(), val from: String = "", val by: Long = 0,
    val sitter: Long = 0, val warmth: Int = 0, val warmed: Long = 0,
)

/** When and by whom a trinket came home. */
@Serializable
data class Got(val day: Long, val by: Long, val place: String)

/** A postcard sent from a far place; [finds] – all the journey brought home (#20; older cards have none written). */
@Serializable
data class Card(val place: String, val day: Long, val by: Long, val finds: List<Find> = emptyList())

/** Something brought home: decor (index), an egg (kind) or a postcard (place). */
@Serializable
data class Find(val kind: String, val value: String)

/** A traveller back from a journey, waiting to be greeted. */
@Serializable
data class Return(val creature: Long, val place: String, val finds: List<Find>, val day: Long)

/** The evening in progress: the egg laid, the ritual steps done, the time you went to bed (0 = not yet). */
@Serializable
data class Evening(
    val day: Long, val egg: Long = 0, val ritual: List<String> = emptyList(), val bed: Long = 0,
    /** Woken in the night and noted right then (#16): since when awake now (0 – asleep), how often, minutes awake, a dream jotted down. */
    val awakeAt: Long = 0, val wakings: Int = 0, val awake: Int = 0, val dream: String = "",
    /** Dreams jotted down at night, one per waking (#21); [dream] is the single one older saves kept. */
    val dreams: List<String> = emptyList(),
) {
    val jotted get() = (listOf(dream) + dreams).filter { it.isNotBlank() }
}

/** This week's guest from far away; it stays after enough steady nights. */
@Serializable
data class Guest(val species: String, val week: Long, val stayed: Boolean = false)

@Serializable
data class Settings(
    /** Usual bedtime and wake time, minutes of the day. */
    val bedMin: Int = 23 * 60,
    val wakeMin: Int = 7 * 60,
    /** How much sleep you need, minutes. */
    val target: Int = 8 * 60,
    /** The steps shown in the evening: Step names and Own keys. */
    val ritual: List<String> = Step.DEFAULT.map { it.name },
    /** Ritual steps you made yourself (Own keys), kept even while switched off. */
    val ownSteps: List<String> = emptyList(),
    /** The picture of each step of your own: a painted one ("ritual_3") or an emoji. */
    val ownIcons: Map<String, String> = emptyMap(),
    /** Things that touch your sleep that you named yourself (Own keys). */
    val ownFactors: List<String> = emptyList(),
    /** Those of [ownFactors] that help sleep (#17); the rest get in the way. */
    val goodFactors: List<String> = emptyList(),
    /** normal · shift (shift work: steady = steady length) · baby (a little one at home: broken nights are no one's fault). */
    val mode: String = "normal",
    val remind: Boolean = true,
    /** Guess bed and wake times from the phone's screen (usage access). */
    val auto: Boolean = false,
    /** Take bed and wake times from Health Connect's sleep sessions (a watch, a band, a sleep app). */
    val health: Boolean = false,
    val sound: String = "rain",
    val soundMin: Int = 30,
    val onboarded: Boolean = false,
)

@Serializable
data class World(
    /** Residents picked to sit in sight, the latest first (#13). */
    val shown: List<Long> = emptyList(),
    /** Residents sent to sleep in the hollow, out of sight. */
    val hidden: Set<Long> = emptySet(),
    val nights: List<Night> = emptyList(),
    val naps: List<Nap> = emptyList(),
    val creatures: List<Creature> = emptyList(),
    val eggs: List<Egg> = emptyList(),
    val cards: List<Card> = emptyList(),
    val decor: List<Int> = emptyList(),
    /** Trinket index → who brought it and when (older saves have none). */
    val decorGot: Map<Int, Got> = emptyMap(),
    /** Constellation id → epoch day it lit up. */
    val stars: Map<String, Long> = emptyMap(),
    /** "midwinter:2027" → epoch day. */
    val festivals: Map<String, Long> = emptyMap(),
    val settings: Settings = Settings(),
    val evening: Evening? = null,
    /** A nap in progress: when it began (0 = none) and the minutes set on the timer. */
    val napStart: Long = 0,
    val napMin: Int = 0,
    val guest: Guest? = null,
    val returns: List<Return> = emptyList(),
    /** Nights the egg of the year has been warmed since the last great one hatched. */
    val warmth: Int = 0,
    val greatHatched: Int = 0,
    val comebacks: Int = 0,
    val nextId: Long = 1,
) {
    fun creature(id: Long) = creatures.firstOrNull { it.id == id }
    /** The egg this creature is hatching, if any (#29). */
    fun eggUnder(id: Long) = eggs.firstOrNull { it.sitter == id && id != 0L }
    fun night(day: Long) = nights.firstOrNull { it.day == day }
    val firstDay get() = nights.minOfOrNull { it.day }
}
