package app.nightnest.domain

/**
 * The families of the nest. Seven hatch from ordinary nights (and naps), each from one side of good sleep;
 * wanderers come only from journeys and weekly guests; the great ones hatch from the egg of the year.
 * Every creature is made up for this app: each family is made of its own stuff.
 */
enum class Family(
    val key: String, val ru: String, val en: String,
    val whyRu: String, val whyEn: String,
    val growRu: String, val growEn: String,
    val aboutRu: String, val aboutEn: String,
) {
    LUNE("lune", "Луночки", "Moonlets",
        "Вы легли в своё обычное время – прилетел луночок.", "You went to bed at your usual time – a moonlet came.",
        "Растут, когда вы ложитесь в своё обычное время (±30 минут).", "Grow when you go to bed at your usual time (±30 minutes).",
        "Сотканы из лунного света. Знают время лучше любых часов.", "Woven of moonlight. They know the time better than any clock."),
    DOWN("down", "Пуховички", "Puffkins",
        "Вы выспались – вылупился пуховичок.", "You slept enough – a puffkin hatched.",
        "Растут, когда вы спите не меньше своей нормы.", "Grow when you sleep at least your target.",
        "Сделаны из пуха старых подушек. Очень любят поспать.", "Made of down from old pillows. They love to sleep."),
    GLIM("glim", "Огоньки", "Glimmers",
        "Вы провели вечерний ритуал – пришёл огонёк.", "You kept your evening ritual – a glimmer came.",
        "Растут, когда вы проводите вечерний ритуал (два шага и больше).", "Grow when you keep the evening ritual (two steps or more).",
        "У каждого свой тёплый свет. Они зажигают вечер.", "Each carries a warm light of its own. They light the evening."),
    MIST("mist", "Туманники", "Driftkin",
        "Вы записали сон – из тумана выплыл новый жилец.", "You wrote down a dream – someone floated out of the mist.",
        "Растут, когда вы записываете сны.", "Grow when you write down dreams.",
        "Прозрачные и лёгкие. Плавают между островами снов.", "Clear and light. They float between the dream islands."),
    NIGHT("night", "Полуночники", "Midnighters",
        "Поздняя, но спокойная ночь – ночь полуночника.", "A late but calm night – a night for the midnighters.",
        "Растут, когда вы ложитесь после половины первого и всё равно спите спокойно. Тем, кто всегда ложится поздно, достаются чаще.", "Grow when you go to bed after half past midnight and still sleep calmly. Come more often to those who always go to bed late.",
        "Из ночного бархата со звёздами. Совам здесь рады.", "Made of night velvet with stars. Night owls are welcome here."),
    NAP("nap", "Дремотники", "Dozers",
        "Короткий дневной сон тоже считается.", "A short nap counts too.",
        "Растут от дневного сна. Каждая третья дрёма приносит их яйцо.", "Grow from naps. Every third nap brings their egg.",
        "Пахнут мхом, чаем и солнечным днём.", "They smell of moss, tea and a sunny afternoon."),
    CLEAR("clear", "Прозорки", "Clearlings",
        "Во сне вы поняли, что спите, – прилетела прозорка.", "In the dream you knew you were dreaming – a clearling came.",
        "Растут от осознанных снов – когда во сне становится ясно, что это сон.", "Grow from lucid dreams – when in a dream it becomes clear it is a dream.",
        "Смотрят сквозь сон, как сквозь стекло, и шепчут: «Это сон».", "They look through a dream as through glass and whisper: “This is a dream.”"),
    KNIT("knit", "Вязанки", "Knitkins",
        "Ночь была трудной – к вам пришла вязанка.", "The night was hard – a knitkin came to you.",
        "Растут каждую ночь и больше всего после трудных.", "Grow every night, and most after hard ones.",
        "Связаны из тёплой шерсти. Приходят, когда ночь не задалась.", "Knitted from warm wool. They come when a night went wrong."),
    WANDER("wander", "Странники", "Wanderers",
        "Странник остался в гнезде.", "A wanderer stayed in the nest.",
        "Растут от каждой записанной ночи.", "Grow from every night you log.",
        "Приходят из дальних мест: со странствий ваших жильцов или в гости на неделю.", "They come from far places: from your creatures' journeys or as weekly guests."),
    GREAT("great", "Великие", "Great ones",
        "Яйцо года проснулось.", "The egg of the year woke up.",
        "Растут от каждой записанной ночи.", "Grow from every night you log.",
        "Одно яйцо в год: оно греется 365 записанных ночей.", "One egg a year: it warms for 365 logged nights.");

    val title get() = tr(ru, en)
    val why get() = tr(whyRu, whyEn)
    val grow get() = tr(growRu, growEn)
    val about get() = tr(aboutRu, aboutEn)

    companion object {
        val HATCHING = listOf(LUNE, DOWN, GLIM, MIST, CLEAR, NIGHT, NAP, KNIT)
        val BOOK = HATCHING + WANDER + GREAT
        fun of(key: String) = entries.firstOrNull { it.key == key } ?: DOWN
    }
}

/** Rarity inside a family: common ones come often, the rare one only after a whole good week. */
enum class Rarity { COMMON, UNCOMMON, RARE }

/** What a creature does for the nest while it lives there (the nest has seven places). */
enum class Gift(val ru: String, val en: String, val textRu: String, val textEn: String) {
    GROW("Растит своих", "Raises its kin", "Пока он живёт в гнезде, вся его семья растёт быстрее.", "While it lives in the nest, its whole family grows faster."),
    FOG("Разгоняет туман", "Clears the fog", "Туман недосыпа над гнездом вдвое слабее.", "The fog of missed sleep over the nest is half as thick."),
    TRAVEL("Знает короткие тропы", "Knows short paths", "Странствия идут на день короче.", "Journeys take a day less."),
    FIND("Находчивый", "Finder", "Из странствий приносят на одну находку больше.", "Journeys bring back one more find."),
    LUCK("К удаче", "Lucky", "Редкий вид семьи иногда приходит и без хорошей недели.", "A family's rare species sometimes comes even without a good week."),
    GUEST("Гостеприимный", "Welcoming", "Гостю недели хватит двух ровных ночей вместо трёх.", "The weekly guest stays after two steady nights instead of three."),
    NAP("Дрёма впрок", "Nap saver", "Яйцо дремотника приносит каждая вторая дрёма.", "Every second nap brings a dozer egg."),
    KIN("Хранит род", "Keeps the line", "Вить гнездо можно раз в три недели, а не раз в месяц.", "Kin can nest every three weeks instead of every month."),
    GREAT("Греет яйцо года", "Warms the great egg", "Ровная ночь, когда вы выспались, греет яйцо года вдвое.", "A steady night with enough sleep warms the egg of the year twice."),
    CALM("Утешает", "Comforts", "После трудной ночи все жильцы всё равно растут.", "After a hard night every resident grows anyway."),
    DREAM("Ловит сны", "Dream catcher", "Записанный сон растит ещё и одного случайного жильца.", "A written dream also grows one random resident.");

    val title get() = tr(ru, en)
    val text get() = tr(textRu, textEn)
}

/** What a gift does for the nest, naming whom it helps where that depends on the creature (#24). */
fun Species.giftText(): String = if (gift != Gift.GROW) gift.text
    else tr("Пока живёт в гнезде, вся семья «${family.ru}» растёт там быстрее.", "While it lives in the nest, the whole ${family.en} family grows faster there.")

class Species(
    val key: String, val family: Family, val rarity: Rarity, val gift: Gift,
    val ru: String, val en: String,
    val aboutRu: String, val aboutEn: String,
    /** How to get it, for the bestiary: shown as a hint while it is a silhouette. */
    val hintRu: String = "", val hintEn: String = "",
    /** For wanderers: the journey place they live at. */
    val place: String = "",
) {
    val name get() = tr(ru, en)
    val about get() = tr(aboutRu, aboutEn)
    val hint get() = tr(hintRu, hintEn).ifEmpty { family.why }
}

object Bestiary {
    private val C = Rarity.COMMON
    private val U = Rarity.UNCOMMON
    private val R = Rarity.RARE

    private fun s(k: String, f: Family, r: Rarity, g: Gift, ru: String, en: String, aRu: String, aEn: String, hRu: String = "", hEn: String = "") =
        Species(k, f, r, g, ru, en, aRu, aEn, hRu, hEn)

    private val first = listOf(
        s("sicklet", Family.LUNE, C, Gift.GROW, "Серпик", "Sicklet", "Уши сходятся над головой молодым месяцем.", "Its ears meet over its head like a young moon."),
        s("tocklet", Family.LUNE, C, Gift.GUEST, "Тикуша", "Tocklet", "На животе у неё циферблат, а усы показывают время отбоя.", "A clock dial on her belly, and her whiskers point to bedtime."),
        s("pendulet", Family.LUNE, U, Gift.KIN, "Маятник", "Pendulet", "Качает хвостом туда-сюда, пока все не уснут.", "Swings its tail to and fro until everyone falls asleep."),
        s("phaselet", Family.LUNE, U, Gift.LUCK, "Полумесяц", "Phaselet", "Наполовину светлый, наполовину тёмный, как луна в первой четверти.", "Half light, half dark, like the moon in its first quarter."),
        s("fullmoon", Family.LUNE, R, Gift.GREAT, "Полнолунник", "Fullmooner", "Носит на спине полную луну. Прилетает к тем, кто неделю ложился в одно время.", "Carries a full moon on its back. Comes to those who went to bed at one time all week.",
            "Шесть ровных ночей из последних семи.", "Six steady nights out of the last seven."),
        s("featherbed", Family.DOWN, C, Gift.GROW, "Перинка", "Featherbed", "Мягкая, как перина, и такая же сонная.", "Soft as a feather bed, and just as sleepy."),
        s("bolster", Family.DOWN, C, Gift.FOG, "Валик", "Bolster", "Подкладывает себя под чужие головы.", "Lays itself under other heads."),
        s("downy", Family.DOWN, U, Gift.CALM, "Пушинка", "Downy", "Круглая, как одуванчик. Подуешь – и уснёт.", "Round as a dandelion clock. Blow on it and it sleeps."),
        s("snorelet", Family.DOWN, U, Gift.NAP, "Сопун", "Snorelet", "Хвост у него – ночной колпак с помпоном.", "Its tail is a nightcap with a pompom."),
        s("yawnkin", Family.DOWN, R, Gift.LUCK, "Зевака", "Yawnkin", "Самый пушистый в гнезде. Приходит к тем, кто высыпался пять ночей из семи.", "The fluffiest in the nest. Comes to those who slept enough five nights of seven.",
            "Пять ночей из семи – не меньше нормы.", "Five nights of seven at or above your target."),
        s("wick", Family.GLIM, C, Gift.GROW, "Фитилёк", "Wick", "На макушке у него горит тёплый хохолок.", "A warm tuft glows on top of its head."),
        s("shade", Family.GLIM, C, Gift.FOG, "Абажурник", "Shade", "Воротник светится изнутри, как абажур.", "Its collar glows from within like a lampshade."),
        s("sparkit", Family.GLIM, U, Gift.FIND, "Искрун", "Sparkit", "В шёрстке у него искры, как от печки.", "Sparks in its fur, like from a stove."),
        s("splint", Family.GLIM, U, Gift.TRAVEL, "Лучинка", "Splint", "Тонкий, как лучина. Освещает дорогу хвостом.", "Thin as a splinter. Lights the way with its tail."),
        s("glowbelly", Family.GLIM, R, Gift.GREAT, "Ночничок", "Glowbelly", "Живот у него светится, как бумажный фонарик. Приходит к тем, кто пять вечеров из семи провёл ритуал.", "Its belly glows like a paper lantern. Comes to those who kept the ritual five evenings of seven.",
            "Пять вечерних ритуалов за неделю.", "Five evening rituals in a week."),
        s("shimmer", Family.MIST, C, Gift.GROW, "Марево", "Shimmer", "Вместо лап у него хвост из тумана.", "A tail of mist instead of legs."),
        s("bubbly", Family.MIST, C, Gift.DREAM, "Пузырёк", "Bubbly", "Живёт в пузыре и смотрит сквозь него чужие сны.", "Lives in a bubble and watches dreams through it."),
        s("ribbon", Family.MIST, U, Gift.TRAVEL, "Лента", "Ribbon", "Вьётся между островами снов.", "Winds between the dream islands."),
        s("pearlet", Family.MIST, U, Gift.FIND, "Перламутрик", "Pearlet", "Прячет под раковиной самые светлые сны.", "Hides the brightest dreams under its shell."),
        s("kaleido", Family.MIST, R, Gift.LUCK, "Калейдо", "Kaleido", "Внутри у него плывут маленькие сны. Приходит, если за неделю записано три сна.", "Little dreams drift inside it. Comes when three dreams were written in a week.",
            "Три сна, записанные за неделю.", "Three dreams written in a week."),
        s("stargazer", Family.NIGHT, C, Gift.GROW, "Звездочёт", "Stargazer", "Считает звёзды, а не овец.", "Counts stars, not sheep."),
        s("dusky", Family.NIGHT, C, Gift.GUEST, "Сумрак", "Dusky", "На кончике хвоста у него месяц.", "A crescent on the tip of its tail."),
        s("velvet", Family.NIGHT, U, Gift.CALM, "Бархатка", "Velvet", "Укрывает крыльями-плащом тех, кому не спится.", "Covers the sleepless with its cloak-wings."),
        s("eclipse", Family.NIGHT, U, Gift.KIN, "Затмение", "Eclipse", "Чёрный, с золотым ободком.", "Black, with a golden rim."),
        s("cometkin", Family.NIGHT, R, Gift.TRAVEL, "Кометка", "Cometkin", "За ней тянется светящийся хвост. Приходит к полуночникам, у которых ровная неделя.", "A glowing tail streams behind her. Comes to night owls who had a steady week.",
            "Пять поздних, но ровных ночей за неделю.", "Five late but steady nights in a week."),
        s("leafnap", Family.NAP, C, Gift.GROW, "Листоспал", "Leafnap", "Укрывается листом, как одеялом.", "Covers itself with a leaf like a blanket."),
        s("mossback", Family.NAP, C, Gift.NAP, "Мшистик", "Mossback", "Спит так крепко, что на спине вырос мох.", "Sleeps so soundly that moss grew on its back."),
        s("teaflake", Family.NAP, U, Gift.CALM, "Чаинка", "Teaflake", "Пахнет чаем с чабрецом.", "Smells of thyme tea."),
        s("sunpatch", Family.NAP, U, Gift.FOG, "Солнышко", "Sunpatch", "Ложится только туда, где солнце.", "Lies down only where the sun is."),
        s("cocoonet", Family.NAP, R, Gift.KIN, "Кокон", "Cocoonet", "Заворачивается в свои уши. Приходит к тем, у кого набралось двадцать дрём.", "Wraps itself in its own ears. Comes to those who napped twenty times.",
            "Двадцать дневных дрём.", "Twenty naps."),
        s("yarnball", Family.KNIT, C, Gift.GROW, "Клубочек", "Yarnball", "Если ниточка распустилась, его можно смотать обратно.", "If a thread comes loose, you can wind it back."),
        s("mitten", Family.KNIT, C, Gift.CALM, "Варежка", "Mitten", "Греет, когда ночь была холодной.", "Keeps you warm after a cold night."),
        s("scarfkin", Family.KNIT, U, Gift.FOG, "Шарфик", "Scarfkin", "Длинный, полосатый, обнимает за шею.", "Long, striped, hugs your neck."),
        s("patchy", Family.KNIT, U, Gift.FIND, "Лоскуток", "Patchy", "Сшит из лоскутов разных ночей.", "Sewn from patches of different nights."),
        s("hugwool", Family.KNIT, R, Gift.DREAM, "Обнимашка", "Hugwool", "Большая и тёплая. Приходит, если после трудной ночи вы всё равно провели ритуал.", "Big and warm. Comes when you kept the ritual even after a hard night.",
            "Трудная ночь, но ритуал всё равно был.", "A hard night, but the ritual was kept anyway."),
        s("reedwalker", Family.WANDER, U, Gift.TRAVEL, "Камышник", "Reedwalker", "Шагает по болоту на длинных ногах.", "Strides over the marsh on long legs.", "Живёт на Туманном болоте.", "Lives at the Misty Marsh."),
        s("ripple", Family.WANDER, U, Gift.FIND, "Плёсик", "Ripple", "Шёрстка у него как речная галька.", "Its fur looks like river pebbles.", "Живёт у Сонной реки.", "Lives by the Drowsy River."),
        s("mistgoat", Family.WANDER, U, Gift.GUEST, "Туманорог", "Mistgoat", "Рога у него из тумана.", "Its horns are made of mist.", "Живёт на Чайных холмах.", "Lives on the Tea Hills."),
        s("aurorakin", Family.WANDER, U, Gift.LUCK, "Сияник", "Aurorakin", "Шерсть переливается, как северное сияние.", "Its fur shimmers like northern lights.", "Живёт в тундре под сиянием.", "Lives in the tundra under the lights."),
        s("dunekin", Family.WANDER, U, Gift.TRAVEL, "Барханчик", "Dunekin", "Слышит, как пересыпается песок.", "Hears the sand shift.", "Живёт в Лунных дюнах.", "Lives in the Moon Dunes."),
        s("peakling", Family.WANDER, R, Gift.FIND, "Вершинник", "Peakling", "Носит облако вместо шарфа.", "Wears a cloud for a scarf.", "Живёт на Облачных вершинах.", "Lives on the Cloud Peaks."),
        s("floe", Family.WANDER, R, Gift.FOG, "Льдинка", "Floe", "На спине у неё прозрачные льдинки.", "Clear ice plates on her back.", "Живёт у Ледяного моря.", "Lives by the Frozen Sea."),
        s("moonkeeper", Family.GREAT, R, Gift.GREAT, "Хранитель луны", "Moonkeeper", "Носит луну на спине. Вылупляется из яйца первого года.", "Carries the moon on its back. Hatches from the egg of the first year.",
            "Яйцо года: 365 записанных ночей.", "The egg of the year: 365 logged nights."),
        s("hillsleeper", Family.GREAT, R, Gift.CALM, "Спящий холм", "Hillsleeper", "Спит так давно, что на спине вырос холм. Яйцо второго года.", "Has slept so long a hill grew on its back. The egg of the second year.",
            "Яйцо второго года.", "The egg of the second year."),
        s("starfall", Family.GREAT, R, Gift.LUCK, "Звездопад", "Starfall", "Роняет звёзды с хвоста. Яйцо третьего года.", "Drops stars from its tail. The egg of the third year.",
            "Яйцо третьего года.", "The egg of the third year."),
        s("dawnmane", Family.GREAT, R, Gift.GUEST, "Рассветница", "Dawnmane", "Грива у неё цвета утра. Яйцо четвёртого года.", "Her mane is the colour of morning. The egg of the fourth year.",
            "Яйцо четвёртого года.", "The egg of the fourth year."),
        s("hush", Family.GREAT, R, Gift.FOG, "Тишь", "Hush", "Складывает уши над миром, и становится тихо. Яйцо пятого года.", "Folds its ears over the world and everything goes quiet. The egg of the fifth year.",
            "Яйцо пятого года.", "The egg of the fifth year."),
    )

    /** The first 47 and the newer ones (domain/MoreSpecies.kt, made by tools/bestiary.py). */
    val all: List<Species> = first + MoreSpecies.all

    private val byKey = all.associateBy { it.key }
    fun of(key: String) = byKey[key] ?: all.first()
    fun family(f: Family) = all.filter { it.family == f }
    val great get() = family(Family.GREAT)
    val wanderers get() = family(Family.WANDER)
}

/** How a creature is coloured: from the moon, the season, a festival or a perfect night. Art is tinted in code. */
enum class Colour(val key: String, val ru: String, val en: String, val rare: Boolean = false) {
    PLAIN("plain", "Обычный", "Plain"),
    SPRING("spring", "Весенний", "Spring"),
    SUMMER("summer", "Летний", "Summer"),
    AUTUMN("autumn", "Осенний", "Autumn"),
    WINTER("winter", "Зимний", "Winter"),
    MOON("moon", "Лунный", "Moon", true),
    DARK("dark", "Новолунный", "New-moon", true),
    GOLD("gold", "Золотой", "Golden", true),
    STAR("star", "Звёздный", "Starry", true),
    FROST("frost", "Морозный", "Frost", true),
    EMBER("ember", "Закатный", "Ember", true),
    ROSE("rose", "Рассветный", "Dawn", true);

    val title get() = tr(ru, en)

    companion object { fun of(key: String) = entries.firstOrNull { it.key == key } ?: PLAIN }
}

/** A trait from the night a creature was born. */
enum class Trait(val key: String, val ru: String, val en: String) {
    EARLY("early", "Ранняя пташка", "Early bird"),
    OWL("owl", "Полуночник", "Night owl"),
    SLEEPY("sleepy", "Любит поспать", "Loves to sleep"),
    READER("reader", "Читает перед сном", "Reads before bed"),
    TEA("tea", "Любит чай", "Loves tea"),
    DREAMER("dreamer", "Мечтатель", "Dreamer"),
    BRAVE("brave", "Стойкий", "Steadfast"),
    STEADY("steady", "Точный, как часы", "Like clockwork"),
    NAPPER("napper", "Любит вздремнуть", "Loves a nap"),
    TRAVELLER("traveller", "Бывалый путник", "Seasoned traveller"),
    CALM("calm", "Спокойный", "Calm");

    val title get() = tr(ru, en)

    companion object { fun of(key: String) = entries.firstOrNull { it.key == key } ?: CALM }
}
