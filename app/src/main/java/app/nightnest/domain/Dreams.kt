package app.nightnest.domain

/**
 * What a dream was about. Each tag is a floating island picture (isle_<index>).
 * Words found in the dream text suggest tags by themselves.
 */
enum class DreamTag(val index: Int, val ru: String, val en: String, val words: List<String>) {
    SEA(0, "Вода", "Water", listOf("мор", "вод", "рек", "озер", "плав", "лодк", "волн", "дожд", "sea", "water", "river", "lake", "swim", "boat", "wave", "rain", "ocean")),
    FLIGHT(1, "Полёт", "Flying", listOf("лета", "полёт", "полет", "небо", "облак", "крыль", "fly", "flew", "flying", "sky", "cloud", "wing")),
    HOME(2, "Дом", "Home", listOf("дом", "квартир", "комнат", "кухн", "home", "house", "room", "kitchen", "flat")),
    SCHOOL(3, "Школа", "School", listOf("школ", "урок", "экзам", "учител", "универ", "school", "lesson", "exam", "teacher", "class")),
    FOREST(4, "Лес", "Forest", listOf("лес", "дерев", "грибы", "forest", "wood", "tree")),
    CITY(5, "Город", "City", listOf("город", "улиц", "метро", "магазин", "city", "street", "town", "shop", "subway")),
    MOUNTAINS(6, "Горы", "Mountains", listOf("гор", "скал", "вершин", "mountain", "cliff", "peak", "hill")),
    ROAD(7, "Дорога", "Journey", listOf("поезд", "дорог", "машин", "самол", "вокзал", "аэропорт", "автобус", "train", "road", "car", "plane", "bus", "station", "airport", "travel")),
    PEOPLE(8, "Люди", "People", listOf("друз", "праздн", "мама", "папа", "семь", "свадьб", "гост", "friend", "party", "mum", "mom", "dad", "family", "wedding", "guest")),
    ANIMALS(9, "Звери", "Animals", listOf("кот", "кошк", "собак", "пёс", "лошад", "звер", "птиц", "cat", "dog", "horse", "animal", "bird")),
    DARK(10, "Страх", "Fear", listOf("страш", "бежал", "гнал", "погон", "темн", "монстр", "кошмар", "scary", "chase", "ran", "dark", "monster", "nightmare", "afraid")),
    LOST(11, "Блуждание", "Lost", listOf("потерял", "заблуд", "искал", "опаздыв", "не мог найти", "lost", "looking for", "late", "couldn't find", "search")),
    FOOD(12, "Еда", "Food", listOf("ел", "еда", "торт", "пирог", "ужин", "обед", "eat", "food", "cake", "pie", "dinner", "lunch")),
    SNOW(13, "Зима", "Winter", listOf("снег", "зим", "лёд", "лед", "мороз", "snow", "winter", "ice", "frost")),
    LOVE(14, "Любовь", "Love", listOf("люб", "поцел", "свидан", "обним", "love", "kiss", "date", "hug")),
    PAST(15, "Детство", "Childhood", listOf("детств", "бабушк", "дедушк", "дача", "маленьк", "childhood", "grandma", "grandpa", "little", "kid"));

    val title get() = tr(ru, en)

    companion object {
        fun of(key: String) = entries.firstOrNull { it.name == key }

        /** Tags whose words appear in the text, most likely first (at most three). */
        fun guess(text: String): List<DreamTag> {
            val t = text.lowercase()
            if (t.isBlank()) return emptyList()
            return entries.map { tag -> tag to tag.words.count { w -> t.contains(w) } }
                .filter { it.second > 0 }.sortedByDescending { it.second }.take(3).map { it.first }
        }
    }
}

/** Steps of the evening ritual (ritual_<index> pictures). */
enum class Step(val index: Int, val ru: String, val en: String) {
    TEA(0, "Чай без кофеина", "Caffeine-free tea"),
    STRETCH(1, "Растяжка", "Stretching"),
    SHOWER(2, "Тёплый душ", "Warm shower"),
    READ(3, "Книга на бумаге", "A paper book"),
    PHONE(4, "Телефон в сторону", "Phone away"),
    BREATHE(5, "Дыхание 4-7-8", "4-7-8 breathing"),
    JOURNAL(6, "Три строчки о дне", "Three lines about the day"),
    LAVENDER(7, "Запах лаванды", "Lavender scent"),
    WINDOW(8, "Проветрить", "Air the room"),
    SOCKS(9, "Тёплые носки", "Warm socks"),
    LAMP(10, "Приглушить свет", "Dim the lights"),
    MASK(11, "Маска для сна", "Sleep mask"),
    INTENT(12, "Намерение заметить сон", "Intention to notice the dream");

    val title get() = tr(ru, en)

    companion object {
        fun of(key: String) = entries.firstOrNull { it.name == key }
        val DEFAULT = listOf(TEA, PHONE, LAMP, READ)
    }
}

/** Your own ritual steps and sleep factors are kept by their words, behind this prefix: "my:Таблетки". */
object Own {
    const val PREFIX = "my:"
    fun key(text: String) = PREFIX + text.trim().replace(Regex("\\s+"), " ").take(40)
    fun text(key: String) = key.removePrefix(PREFIX)
    fun isOwn(key: String) = key.startsWith(PREFIX)
}

/** Icons to pick for a step of your own, besides the painted ritual pictures and any emoji typed in. */
val STEP_EMOJI = listOf("💊", "🧘", "🙏", "🛁", "🎧", "🕯️", "🍵", "📿", "🦷", "🧴", "💧", "🥛", "🚶", "🎵", "📖", "✍️", "🧸", "🐈", "🌿", "🍎", "📵", "🌙", "💤", "❤️")

/** A ritual step's name, built-in or your own. */
fun stepTitle(key: String) = Step.of(key)?.title ?: Own.text(key)

/** How a dream felt, apart from what it was about: shown as the glow over its island and counted against the nights. */
enum class DreamMood(val ru: String, val en: String, val colour: Long) {
    CALM("Спокойный", "Calm", 0xFF7FB5B0),
    JOY("Радостный", "Joyful", 0xFFE8BE6A),
    ANXIOUS("Тревожный", "Anxious", 0xFF8C93B8),
    SCARY("Страшный", "Scary", 0xFFB0607E),
    STRANGE("Странный", "Strange", 0xFFB9A6EA);

    val title get() = tr(ru, en)
    /** Anxious or scary: the dreams worth watching against the nights. */
    val tense get() = this == ANXIOUS || this == SCARY

    companion object {
        fun of(key: String) = entries.firstOrNull { it.name == key }
    }
}

/** What touched a night; [good] ones help (#17): an evening walk counts as much as a late coffee. */
enum class Factor(val ru: String, val en: String, val good: Boolean = false) {
    ILL("Болезнь", "Illness"),
    PAIN("Боль", "Pain"),
    MIGRAINE("Мигрень", "Migraine"),
    ALCOHOL("Алкоголь", "Alcohol"),
    COFFEE("Кофе вечером", "Coffee late"),
    FOOD("Поздний ужин", "A late meal"),
    WORRY("Тревога", "Worry"),
    NOISE("Шум", "Noise"),
    STUFFY("Душно или жарко", "Stuffy or hot"),
    SCREEN("Экран допоздна", "Screens late"),
    WOKEN("Будили", "Woken up"),
    AWAY("Чужая кровать", "A strange bed"),
    WALK("Вечерняя прогулка", "An evening walk", true),
    SPORT("Спорт днём", "Exercise in the day", true),
    BATH("Тёплый душ или ванна", "A warm shower or bath", true),
    AIR("Проветрили спальню", "Aired the bedroom", true),
    CALM("Спокойный вечер", "A quiet evening", true);

    val title get() = tr(ru, en)

    companion object {
        fun of(key: String) = entries.firstOrNull { it.name == key }
    }
}

/** A factor's name, built-in or your own. */
fun factorTitle(key: String) = Factor.of(key)?.title ?: Own.text(key)

/** How long it took to fall asleep: a few rough answers are easier in the morning than a number. */
object Latency {
    /** Not noted. */
    const val NONE = -1
    val CHOICES = listOf(5, 15, 30, 60, 90)
    fun title(min: Int) = when {
        min <= 5 -> tr("Сразу", "At once")
        min <= 15 -> tr("Минут 15", "About 15 min")
        min <= 30 -> tr("Полчаса", "Half an hour")
        min <= 60 -> tr("Около часа", "About an hour")
        else -> tr("Дольше часа", "Over an hour")
    }
}

/**
 * A dream's tags (#5), kept by key: a broad one is a [DreamTag] name ("SEA") and grows an island; one of your own inside
 * it is "SEA/Бассейн" and grows on the same island; one of your own on its own is an [Own] key ("my:Работа").
 */
object Tags {
    fun category(key: String): DreamTag? = if (Own.isOwn(key)) null else DreamTag.of(key.substringBefore('/'))
    fun title(key: String): String = when {
        Own.isOwn(key) -> Own.text(key)
        '/' in key -> key.substringAfter('/')
        else -> DreamTag.of(key)?.title ?: key
    }
    fun isSub(key: String) = !Own.isOwn(key) && '/' in key
    fun sub(cat: DreamTag, text: String) = cat.name + "/" + text.trim().replace(Regex("\\s+"), " ").take(30)
    /** The island a dream grows: its first broad tag, or the one a tag of its own sits inside. */
    fun island(tags: List<String>): DreamTag? = tags.firstNotNullOfOrNull { category(it) }
    /** Tags of your own written before, newest first, to pick again. */
    fun known(w: World): List<String> = w.nights.sortedByDescending { it.day }.flatMap { it.tags }.filter { isSub(it) || Own.isOwn(it) }.distinct()
    /** Turns [key] on or off: a broad tag takes its own ones with it, an own one brings its broad one. */
    fun toggle(tags: List<String>, key: String): List<String> = when {
        key in tags && category(key)?.name == key -> tags.filter { it != key && !(isSub(it) && it.substringBefore('/') == key) }
        key in tags -> tags - key
        isSub(key) -> { val c = key.substringBefore('/'); (if (c in tags) tags else tags + c) + key }
        else -> tags + key
    }
}
