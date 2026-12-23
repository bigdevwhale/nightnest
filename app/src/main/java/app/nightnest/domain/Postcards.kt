package app.nightnest.domain

/**
 * The postcards from journeys (#27): every place has three views, and each view its own few lines on the back.
 * The view comes from the card's turn among the cards of its place, so nothing new is saved and older cards differ too.
 */
object Postcards {
    const val VIEWS = 3

    fun view(w: World, card: Card): Int {
        val at = w.cards.indexOf(card).let { if (it < 0) w.cards.size else it }
        return w.cards.take(at).count { it.place == card.place } % VIEWS
    }

    fun picture(place: Place, view: Int) = "postcard_${place.index}" + if (view == 0) "" else "_$view"
    fun picture(w: World, card: Card) = picture(Places.of(card.place), view(w, card))

    /** The newest card from [place], for the map. */
    fun latest(w: World, place: String): Card? = w.cards.lastOrNull { it.place == place }

    /** What is written on the back: a few lines about the view, then a word in the sender's own manner. */
    fun letter(w: World, card: Card): String {
        val lines = letters[card.place] ?: letters.getValue(Places.of(card.place).key)
        val (ru, en) = lines[view(w, card)]
        val trait = w.creature(card.by)?.let { Trait.of(it.trait) }
        // every other card ends in the sender's own way, the rest with one of the common farewells
        val turn = (card.day + card.by).mod(byeAll.size * 2)
        val bye = if (trait != null && turn % 2 == 0) byTrait.getValue(trait) else byeAll[turn / 2]
        return tr(ru, en) + "\n" + tr(bye.first, bye.second)
    }

    private val letters: Map<String, List<Pair<String, String>>> = mapOf(
        "marsh" to listOf(
            "Светлячки тут летают так низко, что светят прямо под лапы. Камыши всю ночь шепчутся, но секретов не выдают."
                to "The fireflies fly so low that they light the way under my paws. The reeds whisper all night but keep their secrets.",
            "Иду по мосткам на цыпочках: туман ещё спит. Доски поскрипывают, будто спрашивают, кто там."
                to "I tiptoe along the planks: the fog is still asleep. The boards creak as if asking who is there.",
            "На островке растёт старая ива. Она смотрится в воду, а оттуда на неё глядит вторая такая же."
                to "An old willow grows on a tiny island. It looks into the water, and another just like it looks back."),
        "river" to listOf(
            "Луна лежит прямо на воде. Река такая сонная, что даже не пытается её унести."
                to "The moon lies right on the water. The river is so drowsy it doesn't even try to carry it away.",
            "Нашлась пустая лодка. Она никуда не плывёт, только покачивается. Лучшая кровать на свете."
                to "I found an empty boat. It isn't going anywhere, it just rocks. The best bed in the world.",
            "Сижу на каменном мосту. Под ним плывёт туман, и кажется, что мост тоже куда-то плывёт."
                to "I'm sitting on a stone bridge. The fog drifts under it, and it feels as if the bridge drifts too."),
        "forest" to listOf(
            "Здесь такие деревья, что корни у них как одеяло со складками. Уже нашлась складка по размеру."
                to "The trees here have roots like a blanket with folds. I have already found a fold my size.",
            "На поляне лежит бревно, всё в грибах. Луна светит только на него, как ночник."
                to "There is a log in the clearing, all covered in mushrooms. The moon shines on it alone, like a night lamp.",
            "Идёт тихий дождь. Ручей его слушает и повторяет каждое слово."
                to "It is raining softly. The stream listens and repeats every word."),
        "lavender" to listOf(
            "Пахнет так, что глаза закрываются сами. Письмо пишется третий раз: два прошлых заснули на середине."
                to "The smell makes my eyes close by themselves. This is my third try: the last two letters fell asleep halfway.",
            "У края поля стоит старый колодец. Если шепнуть в него «спокойной ночи», он ответит тем же."
                to "An old well stands at the edge of the field. Whisper “good night” into it, and it says the same back.",
            "На рассвете лаванда серая, а потом цвет возвращается по одному кустику. Стоило не поспать ради этого."
                to "At dawn the lavender is grey, and then the colour comes back bush by bush. It was worth staying up for."),
        "tea" to listOf(
            "Холмы причёсаны ровными рядами. С утра тут всё в тумане, как чай с молоком."
                to "The hills are combed into neat rows. In the morning it is all misty, like tea with milk.",
            "На крыльце чайного домика всю ночь горит фонарик. Говорят, это для тех, кто идёт издалека. Значит, и для меня."
                to "A lantern burns all night on the tea house porch. They say it is for those who come from afar. So it is for me too.",
            "Дождь идёт мелкий и тёплый. Чай здесь заваривается прямо на склоне."
                to "The rain is fine and warm. The tea here brews right on the slope."),
        "lighthouse" to listOf(
            "Маяк всю ночь водит лучом по морю, будто гладит его. Море мурлычет."
                to "All night the lighthouse moves its beam over the sea as if stroking it. The sea purrs.",
            "Отсюда маяк маленький, как спичка. А под старой лодкой сухо и не дует: ночую здесь."
                to "From here the lighthouse is as small as a match. And under the old boat it is dry and calm: I'm staying here.",
            "Здесь снег. Он летит в луч маяка и на секунду становится золотым."
                to "It is snowing. The flakes fly into the lighthouse beam and turn golden for a second."),
        "tundra" to listOf(
            "Небо сегодня зелёное и шевелится, как занавеска. Наверное, там кто-то открыл окно."
                to "The sky is green tonight and it moves like a curtain. Someone up there must have opened a window.",
            "Вокруг на много дней ни души, и вдруг домик с тёплым окошком. Пустили погреться."
                to "Not a soul for days around, and then a hut with a warm little window. They let me in to get warm.",
            "Озеро замёрзло и держит на себе все звёзды. Хожу осторожно, чтобы не наступить."
                to "The lake has frozen and holds all the stars. I walk carefully so as not to step on them."),
        "dunes" to listOf(
            "Днём песок убегает из-под лап, а ночью спит. По спящему идти легче."
                to "By day the sand runs from under my paws, and at night it sleeps. Sleeping sand is easier to walk on.",
            "Три пальмы, лужица и луна в ней. Пью воду осторожно, чтобы луну не проглотить."
                to "Three palms, a pool and the moon in it. I drink carefully so as not to swallow the moon.",
            "Скоро взойдёт солнце, и у каждого столбика уже есть длинная тень. Моя длиннее всех!"
                to "The sun will be up soon, and every pole already has a long shadow. Mine is the longest!"),
        "peaks" to listOf(
            "Облака отсюда похожи на перину. Очень хочется прыгнуть, но нельзя: они не для этого."
                to "From here the clouds look like a feather bed. I want to jump so much, but that is not what they are for.",
            "Тропинка узкая, зато на перевале стоит пирамидка из камней. Мой камешек теперь тоже там."
                to "The path is narrow, but there is a little pile of stones at the pass. My pebble is there now too.",
            "Высоко в горах есть озеро. Луна приходит к нему одна, когда никто не смотрит. Я не смотрю."
                to "There is a lake high in the mountains. The moon comes to it alone, when nobody is looking. I'm not looking."),
        "whales" to listOf(
            "Киты поют так низко, что слышно животом. Кажется, это была колыбельная для меня."
                to "The whales sing so low that you hear it with your belly. I think one lullaby was for me.",
            "Кит помахал хвостом. Машу в ответ, но у меня получается не так красиво."
                to "A whale waved its tail. I'm waving back, but mine doesn't look as grand.",
            "На рассвете кит выдохнул целое облачко. Оно ещё долго висело над морем и никуда не спешило."
                to "At dawn a whale breathed out a whole little cloud. It hung over the sea for a long time, in no hurry."),
        "ice" to listOf(
            "Льдины тихо звенят, как чашки в буфете, когда по дому кто-то ходит ночью."
                to "The ice floes chime softly, like cups in a cupboard when someone walks about the house at night.",
            "Здесь есть ворота изо льда. За ними то же море, но кажется, что другое. Проверяю уже пятый раз."
                to "There is a gate made of ice here. Behind it is the same sea, but it feels like another. I've checked five times.",
            "На причале горит фонарь, а вокруг медленно падает снег. Корабля не жду, просто тут хорошо."
                to "A lantern burns on the pier and snow falls slowly around it. I'm not waiting for a ship, it is just nice here."),
        "falls" to listOf(
            "Звёзды падают прямо в водопад и гаснут с тихим «пш». Желаний уже не хватает."
                to "The stars fall right into the waterfall and go out with a quiet “psh”. I'm running out of wishes.",
            "За водопадом есть пещера. Вода там как стеклянная занавеска, а за ней всё небо."
                to "There is a cave behind the waterfall. The water is like a glass curtain, with the whole sky behind it.",
            "Внизу вода тихая, и видно, как звёзды падают снизу вверх. Не верится, но так и есть."
                to "The water below is calm, and you can see the stars falling upwards. Hard to believe, but it is so."),
    )

    private val byeAll = listOf(
        "Скоро буду дома." to "I'll be home soon.",
        "Берегите моё место в гнезде!" to "Keep my place in the nest!",
        "Очень скучаю по нашему гнезду." to "I miss our nest very much.",
        "Обнимаю всех сразу, у кого сколько лап." to "A hug to everyone, however many paws you have.",
        "Спите сладко, а я расскажу остальное дома." to "Sleep tight, I'll tell you the rest at home.",
        "Везу вам кое-что. Что – пока тайна." to "I'm bringing you something. What it is – a secret for now.",
    )

    private val byTrait: Map<Trait, Pair<String, String>> = mapOf(
        Trait.EARLY to ("Пишу на рассвете, пока все спят." to "Writing at dawn while everyone is asleep."),
        Trait.OWL to ("Пишу глубокой ночью: днём тут скучно." to "Writing in the dead of night: days are dull here."),
        Trait.SLEEPY to ("Дальше не пишу: зева-а-аю." to "I'll stop here: ya-a-awn."),
        Trait.READER to ("Книга дочитана, начинаю с начала." to "I finished my book, so I'm starting it again."),
        Trait.TEA to ("Чай здесь хороший, но дома вкуснее." to "The tea is good here, but better at home."),
        Trait.DREAMER to ("А может, мне всё это снится?" to "Or maybe I'm dreaming it all?"),
        Trait.BRAVE to ("Было немножко страшно, но уже нет." to "It was a little scary, but not any more."),
        Trait.STEADY to ("Вернусь точно в срок, как обещано." to "I'll be back right on time, as promised."),
        Trait.NAPPER to ("Вздремну полчасика – и в дорогу." to "A half-hour nap, and then I'm off."),
        Trait.TRAVELLER to ("Знаю ещё одно место неподалёку. Загляну на обратном пути." to "I know one more place nearby. I'll look in on the way back."),
        Trait.CALM to ("У меня всё хорошо. Просто хотелось, чтобы вы знали." to "All is well with me. I just wanted you to know."),
    )
}
