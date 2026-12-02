package app.nightnest.domain

import kotlin.random.Random

/** Names for the newly hatched; the owner can rename anyone. */
object Names {
    private val RU = listOf(
        "Пух", "Сёма", "Луня", "Тиша", "Буся", "Дрёма", "Зефир", "Кроха", "Мотя", "Нюша", "Ося", "Плюша", "Соня", "Тоша", "Уголёк",
        "Фея", "Шуша", "Ясик", "Бублик", "Ваниль", "Гуля", "Дося", "Ежевика", "Жужа", "Изюм", "Ириска", "Кнопа", "Лучик", "Маруся",
        "Ночка", "Облачко", "Пирожок", "Ромашка", "Сахарок", "Тучка", "Умка", "Финик", "Хвостик", "Чаёк", "Шпротик", "Юла", "Яшка",
        "Барбарис", "Вишня", "Глаша", "Дымок", "Ёлка", "Звёздочка", "Искорка", "Корица", "Лапуша", "Мята", "Носик", "Орешек",
        "Пломбир", "Рыжик", "Снежок", "Тапок", "Уюта", "Фантик", "Шорох", "Эхо", "Юрик", "Ясь", "Кисель", "Пряник", "Сухарик", "Тимошка",
    )
    private val EN = listOf(
        "Puff", "Moss", "Luna", "Hush", "Bean", "Dozy", "Zephyr", "Pip", "Mochi", "Nell", "Ollie", "Plum", "Sonny", "Toby", "Ember",
        "Fern", "Juniper", "Basil", "Biscuit", "Vanilla", "Clover", "Dot", "Bramble", "Fig", "Hazel", "Toffee", "Button", "Ray", "Maple",
        "Nightie", "Cloud", "Muffin", "Daisy", "Sugar", "Misty", "Wren", "Date", "Tuft", "Chai", "Nutmeg", "Twirl", "Jasper",
        "Berry", "Cherry", "Gus", "Smoky", "Pine", "Star", "Spark", "Cinnamon", "Poppy", "Mint", "Nib", "Acorn",
        "Sorbet", "Ginger", "Snowy", "Slipper", "Cosy", "Wrapper", "Rustle", "Echo", "Pebble", "Sprout", "Jelly", "Crumpet", "Rusk", "Timmy",
    )

    /** Soft two-syllable names for when the hand-picked ones run out: a nest lasts for years. */
    private val MORE_RU: List<String> by lazy {
        val bad = setOf("Дурик", "Дуля", "Тити", "Нуля", "Шашок", "Бутик", "Душа", "Ришок")
        val f = "Бу Ви Ду Ла Лу Ми Му Ни Ну Ри Ру Ти Тю Фи Ша Шу Ю Ня Тя Ко Мо Зу".split(" ")
        val e = "ня ша ся ля сик шок ник тик рик лик ти фа".split(" ")
        f.flatMap { a -> e.map { a + it } }.filter { it !in bad && it !in RU }
    }
    private val MORE_EN: List<String> by lazy {
        val bad = setOf("Pissy", "Titsy", "Tissy", "Bussy", "Butsy", "Ninny", "Pipi", "Kilo", "Pickle", "Tickle", "Buckle", "Nickle", "Tackle", "Penny", "Bonny", "Jumble", "Rumble", "Nimble", "Mossy", "Bossy", "Runny", "Tinny", "Bunny", "Ruffle", "Moppet", "Tippet", "Winkle", "Tinkle", "Milo", "Momo", "Lolo")
        val f = "Bu Mi Lu Pi No Ti Fe Wi Mo Ru Za Bo Do Ki Ni Lo Ju Pe Ta".split(" ")
        val e = "ffle mble nny ppet ssy tsy bbit nkle ckle mo lo pi".split(" ")
        f.flatMap { a -> e.map { a + it } }.filter { it !in bad && it !in EN }
    }

    fun pick(rnd: Random, taken: Set<String>): String {
        val first = if (Lang.ru) RU else EN
        val pool = first.filter { it !in taken }.ifEmpty { if (Lang.ru) MORE_RU else MORE_EN }
        val free = pool.filter { it !in taken }
        return if (free.isNotEmpty()) free[rnd.nextInt(free.size)] else pool[rnd.nextInt(pool.size)] + " " + (2 + rnd.nextInt(8))
    }
}
