package app.nightnest.domain

/** What a journey brought home (#20), read from its postcard; older postcards are matched to the finds by day, traveller and place. */
object Journeys {
    fun finds(w: World, card: Card): List<Find> {
        if (card.finds.isNotEmpty()) return card.finds.filter { it.kind != "card" }
        val decor = w.decorGot.filter { (_, g) -> g.day == card.day && g.by == card.by && g.place == card.place }.keys.sorted().map { Find("decor", it.toString()) }
        val eggs = w.eggs.filter { it.got == card.day && it.by == card.by && it.from == card.place }.map { Find("egg", it.kind) }
        return decor + eggs
    }

    fun title(f: Find): String? = when (f.kind) {
        "decor" -> f.value.toIntOrNull()?.let { i -> Decor.all.firstOrNull { it.index == i } }?.let { "«${it.name}»" }
        "egg" -> when (f.value) {
            "wander" -> tr("яйцо странника", "a wanderer's egg")
            "kin" -> tr("яйцо рода", "a kin egg")
            else -> tr("яйцо: ", "an egg: ") + Family.of(f.value).title.lowercase()
        }
        else -> null
    }
}
