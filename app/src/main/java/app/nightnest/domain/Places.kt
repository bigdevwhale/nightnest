package app.nightnest.domain

/**
 * The far places of the land of dreams, where grown creatures go on journeys.
 * Index = the postcard picture (postcard_<i>). x, y: where it is on the map picture (0..1).
 */
class Place(
    val key: String, val index: Int, val ru: String, val en: String,
    /** Days on the road, there and back. */
    val days: Int,
    /** Logged nights needed before the path opens. */
    val opens: Int,
    /** The wanderer that lives there, or "". */
    val wanderer: String,
    val x: Float, val y: Float,
    val aboutRu: String, val aboutEn: String,
) {
    val name get() = tr(ru, en)
    val about get() = tr(aboutRu, aboutEn)
}

object Places {
    val all = listOf(
        Place("marsh", 0, "Туманное болото", "Misty Marsh", 2, 0, "reedwalker", .42f, .42f, "Камыши, светлячки и тихая вода.", "Reeds, fireflies and still water."),
        Place("river", 1, "Сонная река", "Drowsy River", 2, 3, "ripple", .52f, .62f, "Течёт так медленно, что под неё засыпают.", "Flows so slowly it lulls you to sleep."),
        Place("forest", 2, "Старый лес", "Old Wood", 3, 7, "", .52f, .25f, "Деревья здесь помнят всех, кто спал под ними.", "The trees remember everyone who slept beneath them."),
        Place("lavender", 3, "Лавандовые поля", "Lavender Fields", 3, 14, "", .22f, .51f, "Запах здесь такой, что зевают даже камни.", "It smells so sweet that even the stones yawn."),
        Place("tea", 4, "Чайные холмы", "Tea Hills", 3, 21, "mistgoat", .26f, .67f, "Отсюда привозят вечерний чай.", "The evening tea comes from here."),
        Place("lighthouse", 5, "Маяк на краю сна", "Lighthouse at the Edge of Sleep", 4, 30, "", .85f, .39f, "Светит тем, кто никак не может уснуть.", "Shines for those who cannot fall asleep."),
        Place("tundra", 6, "Тундра под сиянием", "Tundra under the Lights", 5, 45, "aurorakin", .17f, .11f, "Небо здесь всю ночь переливается.", "The sky shimmers here all night long."),
        Place("dunes", 7, "Лунные дюны", "Moon Dunes", 5, 60, "dunekin", .78f, .73f, "Песок под луной серебряный.", "The sand is silver under the moon."),
        Place("peaks", 8, "Облачные вершины", "Cloud Peaks", 6, 90, "peakling", .50f, .07f, "Выше облаков, туда, где тихо.", "Above the clouds, where it is quiet."),
        Place("whales", 9, "Китовое море", "Sea of Whales", 6, 120, "", .80f, .53f, "Ночью киты поют колыбельные.", "At night the whales sing lullabies."),
        Place("ice", 10, "Ледяное море", "Frozen Sea", 7, 180, "floe", .84f, .15f, "Льдины тихо звенят друг о друга.", "Ice floes chime softly against each other."),
        Place("falls", 11, "Звёздный водопад", "Starfall Cliff", 7, 365, "", .17f, .27f, "Сюда падают звёзды. Дорога открывается через год.", "Stars fall here. The path opens after a year."),
    )

    fun of(key: String) = all.firstOrNull { it.key == key } ?: all.first()
    fun home(wanderer: String) = all.firstOrNull { it.wanderer == wanderer }
}

/** Little things creatures bring home from journeys; they hang in the nest. Index = decor_<i>. */
object Decor {
    class Item(val index: Int, val ru: String, val en: String) { val name get() = tr(ru, en) }

    val all = listOf(
        Item(0, "Гирлянда фонариков", "String of lanterns"),
        Item(1, "Музыка ветра", "Wind chime"),
        Item(2, "Чайничек", "Teapot"),
        Item(3, "Лоскутное одеяло", "Patchwork quilt"),
        Item(4, "Гамачок", "Little hammock"),
        Item(5, "Грибной ночник", "Mushroom lamp"),
        Item(6, "Банка светлячков", "Jar of fireflies"),
        Item(7, "Музыкальная шкатулка", "Music box"),
        Item(8, "Гора подушек", "Pile of pillows"),
        Item(9, "Книги со свечой", "Books and a candle"),
        Item(10, "Подзорная труба", "Telescope"),
        Item(11, "Колокольчик", "Little bell"),
    )
}
