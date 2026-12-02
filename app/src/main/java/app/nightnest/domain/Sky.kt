package app.nightnest.domain

import java.time.LocalDate
import java.time.MonthDay

/** The real moon, the seasons and the yearly nights the nest keeps. */
object Moon {
    private const val SYNODIC = 29.530588853
    /** A known new moon: 2000-01-06 18:14 UTC, as an epoch day with a fraction. */
    private const val NEW = 10957.0 + 5.0 + 18.233 / 24.0

    /** Age of the moon in days on the evening of [day] (0 = new, ~14.8 = full). */
    fun age(day: Long): Double {
        val a = ((day + 0.9 - NEW) % SYNODIC)
        return if (a < 0) a + SYNODIC else a
    }

    /** 0..1: 0 new, 0.5 full. */
    fun phase(day: Long) = age(day) / SYNODIC

    fun isFull(day: Long) = kotlin.math.abs(age(day) - SYNODIC / 2) < 1.0
    fun isNew(day: Long) = age(day) < 1.0 || age(day) > SYNODIC - 1.0

    fun name(day: Long): String {
        val p = phase(day)
        return when {
            p < 0.03 || p > 0.97 -> tr("новолуние", "new moon")
            p < 0.22 -> tr("молодой месяц", "young crescent")
            p < 0.28 -> tr("первая четверть", "first quarter")
            p < 0.47 -> tr("луна растёт", "waxing moon")
            p < 0.53 -> tr("полнолуние", "full moon")
            p < 0.72 -> tr("луна убывает", "waning moon")
            p < 0.78 -> tr("последняя четверть", "last quarter")
            else -> tr("старый месяц", "old crescent")
        }
    }
}

enum class Season(val key: String) { SPRING("spring"), SUMMER("summer"), AUTUMN("autumn"), WINTER("winter");
    companion object {
        fun of(day: Long): Season = when (LocalDate.ofEpochDay(day).monthValue) { 3, 4, 5 -> SPRING; 6, 7, 8 -> SUMMER; 9, 10, 11 -> AUTUMN; else -> WINTER }
    }
}

/**
 * Nights of the year. A night logged on one of them stamps the creature born that morning
 * with the festival's colour and the year, so every year adds new ones to the collection.
 */
enum class Festival(val key: String, val ru: String, val en: String, val month: Int, val dayOfMonth: Int, val colour: Colour, val textRu: String, val textEn: String) {
    NEWYEAR("newyear", "Новогодняя ночь", "New Year's night", 1, 1, Colour.GOLD, "Первая ночь года.", "The first night of the year."),
    EQUINOX_SPRING("spring", "Весеннее равноденствие", "Spring equinox", 3, 21, Colour.ROSE, "Ночь и день поровну, дальше ночи короче.", "Night and day are equal; from now on nights are shorter."),
    SOLSTICE_SUMMER("midsummer", "Самая короткая ночь", "The shortest night", 6, 21, Colour.EMBER, "Летнее солнцестояние.", "The summer solstice."),
    PERSEIDS("perseids", "Ночь звездопада", "Night of falling stars", 8, 13, Colour.STAR, "Персеиды: больше всего падающих звёзд.", "The Perseids: the most falling stars."),
    EQUINOX_AUTUMN("autumn", "Осеннее равноденствие", "Autumn equinox", 9, 23, Colour.EMBER, "Ночь и день поровну, дальше ночи длиннее.", "Night and day are equal; from now on nights are longer."),
    SOLSTICE_WINTER("midwinter", "Самая длинная ночь", "The longest night", 12, 22, Colour.FROST, "Зимнее солнцестояние. Главная ночь гнезда.", "The winter solstice. The nest's own night.");

    val title get() = tr(ru, en)
    val text get() = tr(textRu, textEn)

    companion object {
        /** The festival whose night ends on the morning of [day] (that morning or the next). */
        fun of(day: Long): Festival? {
            val d = LocalDate.ofEpochDay(day)
            return entries.firstOrNull {
                val f = MonthDay.of(it.month, it.dayOfMonth).atYear(d.year)
                d == f || d == f.plusDays(1)
            }
        }
    }
}
