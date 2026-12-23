package app.nightnest.domain

/** Which of your creatures the book shows, and in what order; the parts add up. "" means any. */
data class Pick(val where: String = "", val age: String = "", val family: String = "", val sort: String = "new") {
    val any get() = where.isEmpty() && age.isEmpty() && family.isEmpty()

    fun fits(w: World, c: Creature, today: Long): Boolean =
        (family.isEmpty() || c.sp.family.key == family) &&
            when (where) {
                "nest" -> c in Engine.residents(w)
                "valley" -> c.free && c !in Engine.residents(w)
                "away" -> c.trip != null
                "sky" -> !c.here
                // the stars are gone from the nest: they show only when asked for
                else -> c.here
            } &&
            when (age) {
                "little" -> c.stage == 0
                "young" -> c.stage == 1
                "grown" -> c.stage == 2
                "elder" -> c.elder(today)
                else -> true
            }

    fun of(w: World, today: Long): List<Creature> {
        val nest = Engine.residents(w).map { it.id }.toSet()
        // residents are asked for once, not for every creature of a nest years old
        val list = when (where) {
            "nest" -> w.creatures.filter { it.id in nest && copy(where = "").fits(w, it, today) }
            "valley" -> w.creatures.filter { it.free && it.id !in nest && copy(where = "").fits(w, it, today) }
            else -> w.creatures.filter { fits(w, it, today) }
        }
        return when (sort) {
            "old" -> list.sortedBy { it.id }
            "name" -> list.sortedWith(compareBy<Creature> { it.name }.thenBy { it.id })
            "grow" -> list.sortedWith(compareByDescending<Creature> { it.stage < 2 }.thenByDescending { it.growth }.thenByDescending { it.id })
            else -> list.sortedByDescending { it.id }
        }
    }

    companion object {
        val WHERE = listOf("nest", "valley", "away", "sky")
        val AGE = listOf("little", "young", "grown", "elder")
        val SORT = listOf("new", "old", "name", "grow")

        fun title(k: String) = when (k) {
            "nest" -> tr("В гнезде", "In the nest")
            "valley" -> tr("В долине", "In the valley")
            "away" -> tr("В пути", "Away")
            "sky" -> tr("Звёзды", "Stars")
            "little" -> tr("Малыши", "Little ones")
            "young" -> tr("Подростки", "Youngsters")
            "grown" -> tr("Взрослые", "Grown")
            "elder" -> tr("Старейшины", "Elders")
            "new" -> tr("Сначала новые", "Newest first")
            "old" -> tr("Сначала старые", "Oldest first")
            "name" -> tr("По имени", "By name")
            "grow" -> tr("Скоро подрастут", "Growing up soon")
            else -> Family.of(k).title
        }
    }
}
