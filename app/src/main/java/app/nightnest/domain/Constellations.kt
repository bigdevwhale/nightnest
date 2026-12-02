package app.nightnest.domain

/** Everything the constellations count, worked out once per check. */
class Stats(w: World, val today: Long) {
    private val facts = w.nights.map { it to Engine.facts(it, w.settings) }
    val nights = w.nights.size
    val dreams = w.nights.count { it.dream.isNotBlank() }
    val lucid = w.nights.count { it.lucid }
    val rituals = facts.count { it.second.ritual }
    val early = facts.count { it.second.early }
    val owls = facts.count { it.second.regular && it.second.late }
    val naps = w.naps.size
    val species = Engine.owned(w)
    val nightSpecies = species.count { Bestiary.of(it).family in Family.HATCHING }
    val wanderers = species.count { Bestiary.of(it).family == Family.WANDER }
    val families = Family.HATCHING.count { Engine.complete(w, it) }
    val gen = w.creatures.maxOfOrNull { it.gen } ?: 0
    val trips = w.creatures.sumOf { it.trips }
    val places = w.cards.map { it.place }.toSet().size
    val festivals = w.festivals.size
    val festYear = w.festivals.keys.groupBy { it.substringAfter(':') }.values.maxOfOrNull { it.size } ?: 0
    val years = Engine.years(w, today)
    val great = w.greatHatched
    val elders = w.creatures.count { it.here && it.elder(today) }
    val stars = w.creatures.count { !it.here }
    val comebacks = w.comebacks
    val kin = w.creatures.count { it.parents.isNotEmpty() } + w.eggs.count { it.kind == "kin" }
    val decor = w.decor.size

    /** The longest run of steady nights on consecutive days. */
    val steadyRun: Int = run {
        var best = 0; var cur = 0; var prev = Long.MIN_VALUE
        for ((n, f) in facts) {
            cur = if (f.regular && n.day == prev + 1) cur + 1 else if (f.regular) 1 else 0
            prev = n.day
            best = maxOf(best, cur)
        }
        best
    }
    val enoughRun: Int = run {
        var best = 0; var cur = 0; var prev = Long.MIN_VALUE
        for ((n, f) in facts) {
            cur = if (f.long && n.day == prev + 1) cur + 1 else if (f.long) 1 else 0
            prev = n.day
            best = maxOf(best, cur)
        }
        best
    }
}

class Constellation(
    val id: String, val group: Int, val ru: String, val en: String, val textRu: String, val textEn: String,
    val need: Int, val count: (Stats) -> Int,
) {
    val name get() = tr(ru, en)
    val text get() = tr(textRu, textEn)
    /** 3..7 stars, from the id. */
    val size get() = 3 + (id.hashCode() and 0x7fffffff) % 5
}

/**
 * The sky over the nest: each long-term milestone lights a constellation. Many need months or years,
 * so the sky keeps filling for as long as you keep the nest.
 */
object Constellations {
    val GROUPS = listOf(
        "Ночи" to "Nights", "Ровный сон" to "Steady sleep", "Сны" to "Dreams", "Существа" to "Creatures",
        "Род и дорога" to "Kin and road", "Годы" to "Years",
    )

    private fun c(id: String, g: Int, ru: String, en: String, tRu: String, tEn: String, need: Int, f: (Stats) -> Int) = Constellation(id, g, ru, en, tRu, tEn, need, f)

    val all: List<Constellation> = listOf(
        c("n1", 0, "Первая ночь", "First night", "Записать первую ночь.", "Log your first night.", 1) { it.nights },
        c("n7", 0, "Неделя", "A week", "Записать 7 ночей.", "Log 7 nights.", 7) { it.nights },
        c("n30", 0, "Месяц", "A month", "Записать 30 ночей.", "Log 30 nights.", 30) { it.nights },
        c("n100", 0, "Сто ночей", "A hundred nights", "Записать 100 ночей.", "Log 100 nights.", 100) { it.nights },
        c("n365", 0, "Год ночей", "A year of nights", "Записать 365 ночей.", "Log 365 nights.", 365) { it.nights },
        c("n1000", 0, "Тысяча ночей", "A thousand nights", "Записать 1000 ночей.", "Log 1000 nights.", 1000) { it.nights },
        c("n2000", 0, "Две тысячи ночей", "Two thousand nights", "Записать 2000 ночей.", "Log 2000 nights.", 2000) { it.nights },
        c("nap10", 0, "Сиеста", "Siesta", "Вздремнуть 10 раз.", "Nap 10 times.", 10) { it.naps },
        c("nap100", 0, "Мастер дрёмы", "Nap master", "Вздремнуть 100 раз.", "Nap 100 times.", 100) { it.naps },
        c("rit30", 0, "Тридцать вечеров", "Thirty evenings", "Провести вечерний ритуал 30 раз.", "Keep the evening ritual 30 times.", 30) { it.rituals },
        c("rit300", 0, "Хранитель вечера", "Keeper of evenings", "Провести вечерний ритуал 300 раз.", "Keep the evening ritual 300 times.", 300) { it.rituals },
        c("s7", 1, "Ровная неделя", "A steady week", "7 ровных ночей подряд.", "7 steady nights in a row.", 7) { it.steadyRun },
        c("s21", 1, "Три недели", "Three weeks", "21 ровная ночь подряд.", "21 steady nights in a row.", 21) { it.steadyRun },
        c("s60", 1, "Часы с луной", "Clock and moon", "60 ровных ночей подряд.", "60 steady nights in a row.", 60) { it.steadyRun },
        c("e7", 1, "Выспался", "Well rested", "7 ночей подряд не меньше нормы.", "7 nights in a row at or above target.", 7) { it.enoughRun },
        c("e30", 1, "Месяц сна", "A month of sleep", "30 ночей подряд не меньше нормы.", "30 nights in a row at or above target.", 30) { it.enoughRun },
        c("early30", 1, "Ранняя пташка", "Early bird", "30 раз лечь до 22:30.", "Go to bed before 22:30 thirty times.", 30) { it.early },
        c("owl30", 1, "Ночная птица", "Night bird", "30 поздних, но ровных ночей.", "30 late but steady nights.", 30) { it.owls },
        c("d1", 2, "Первый сон", "First dream", "Записать сон.", "Write down a dream.", 1) { it.dreams },
        c("d10", 2, "Архипелаг", "Archipelago", "Записать 10 снов.", "Write down 10 dreams.", 10) { it.dreams },
        c("d50", 2, "Море снов", "Sea of dreams", "Записать 50 снов.", "Write down 50 dreams.", 50) { it.dreams },
        c("d200", 2, "Летописец снов", "Dream chronicler", "Записать 200 снов.", "Write down 200 dreams.", 200) { it.dreams },
        c("d500", 2, "Страна снов", "Land of dreams", "Записать 500 снов.", "Write down 500 dreams.", 500) { it.dreams },
        c("l1", 2, "Ясный глаз", "Clear eye", "Осознанный сон: во сне понять, что спите.", "A lucid dream: know in a dream that you are dreaming.", 1) { it.lucid },
        c("l10", 2, "Стеклянный мост", "Glass bridge", "10 осознанных снов.", "10 lucid dreams.", 10) { it.lucid },
        c("l50", 2, "Хозяин снов", "Keeper of dreams", "50 осознанных снов.", "50 lucid dreams.", 50) { it.lucid },
        c("sp5", 3, "Первые жильцы", "First residents", "5 разных видов.", "5 different species.", 5) { it.species.size },
        c("sp15", 3, "Шумное гнездо", "A busy nest", "15 разных видов.", "15 different species.", 15) { it.species.size },
        c("spall", 3, "Все ночные", "All of the night", "Все виды всех ночных семей.", "Every species of every night family.", Bestiary.all.count { it.family in Family.HATCHING }) { it.nightSpecies },
        c("w7", 3, "Все странники", "All wanderers", "Все 7 странников.", "All 7 wanderers.", 7) { it.wanderers },
        c("f1", 3, "Целая семья", "A whole family", "Собрать одну семью целиком.", "Complete one family.", 1) { it.families },
        c("f7", 3, "Семь семей", "Seven families", "Собрать целиком семь семей.", "Complete seven whole families.", 7) { it.families },
        c("sp100", 3, "Сотня видов", "A hundred species", "100 разных видов.", "100 different species.", 100) { it.species.size },
        c("sp200", 3, "Двести видов", "Two hundred species", "200 разных видов.", "200 different species.", 200) { it.species.size },
        c("el1", 3, "Старейшина", "An elder", "Существо прожило в гнезде год.", "A creature lived a year in the nest.", 1) { it.elders },
        c("el10", 3, "Совет старейшин", "Council of elders", "10 старейшин.", "10 elders.", 10) { it.elders },
        c("kin1", 4, "Своё гнездо", "A nest of their own", "Два жильца свили гнездо.", "Two residents nested together.", 1) { it.kin },
        c("g3", 4, "Три колена", "Three generations", "Третье поколение рода.", "A third generation.", 3) { it.gen },
        c("g5", 4, "Пять колен", "Five generations", "Пятое поколение рода.", "A fifth generation.", 5) { it.gen },
        c("g10", 4, "Древний род", "An ancient line", "Десятое поколение рода.", "A tenth generation.", 10) { it.gen },
        c("t1", 4, "Первая дорога", "First road", "Отправить жильца в странствие.", "Send a resident on a journey.", 1) { it.trips },
        c("t25", 4, "Бывалые", "Seasoned", "25 странствий.", "25 journeys.", 25) { it.trips },
        c("t100", 4, "Сто дорог", "A hundred roads", "100 странствий.", "100 journeys.", 100) { it.trips },
        c("pc12", 4, "Все открытки", "Every postcard", "Открытки из всех 12 мест.", "Postcards from all 12 places.", 12) { it.places },
        c("dec12", 4, "Уютное гнездо", "A cosy nest", "Все 12 вещиц для гнезда.", "All 12 things for the nest.", 12) { it.decor },
        c("y1", 5, "Первый год", "First year", "Гнезду год.", "The nest is a year old.", 1) { it.years },
        c("y2", 5, "Второй год", "Second year", "Гнезду два года.", "The nest is two years old.", 2) { it.years },
        c("y3", 5, "Третий год", "Third year", "Гнезду три года.", "The nest is three years old.", 3) { it.years },
        c("y5", 5, "Пять лет", "Five years", "Гнезду пять лет.", "The nest is five years old.", 5) { it.years },
        c("y10", 5, "Десять лет", "Ten years", "Гнезду десять лет.", "The nest is ten years old.", 10) { it.years },
        c("gr1", 5, "Яйцо года", "Egg of the year", "Вылупился первый великий.", "The first great one hatched.", 1) { it.great },
        c("gr5", 5, "Все великие", "All the great ones", "Вылупились все пять великих.", "All five great ones hatched.", 5) { it.great },
        c("fe1", 5, "Праздничная ночь", "A festival night", "Записать праздничную ночь.", "Log a festival night.", 1) { it.festivals },
        c("fe6", 5, "Колесо года", "Wheel of the year", "Все шесть праздничных ночей за один год.", "All six festival nights in one year.", 6) { it.festYear },
        c("fe30", 5, "Хранитель календаря", "Keeper of the calendar", "30 праздничных ночей.", "30 festival nights.", 30) { it.festivals },
        c("cb1", 5, "Возвращение", "Homecoming", "Вернуться после долгого перерыва.", "Come back after a long break.", 1) { it.comebacks },
        c("star1", 5, "Звезда над гнездом", "A star over the nest", "Отпустить жильца в небо.", "Let a resident go up to the sky.", 1) { it.stars },
    )

    fun of(id: String) = all.firstOrNull { it.id == id }

    /** Lights the constellations reached; returns the world and the newly lit ids. */
    fun update(w: World, today: Long): Pair<World, List<String>> {
        val s = Stats(w, today)
        val lit = all.filter { it.id !in w.stars && it.count(s) >= it.need }.map { it.id }
        if (lit.isEmpty()) return w to emptyList()
        return w.copy(stars = w.stars + lit.associateWith { today }) to lit
    }
}
