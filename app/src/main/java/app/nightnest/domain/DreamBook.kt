package app.nightnest.domain

/**
 * The dream book (#7): about a hundred and twenty things that come in dreams, each read four ways – in the spirit of
 * Miller's old omens, of Freud, of Jung and of Russian folk signs. The readings are told in our own words, for fun:
 * assets/dreambook.tsv, one thing a line: id, name ru/en, word starts ru/en, then the four readings ru/en.
 */
class DreamBook(val entries: List<Entry>) {
    class Entry(val id: String, val nameRu: String, val nameEn: String, val stems: List<String>, val readings: List<Pair<String, String>>) {
        val name get() = tr(nameRu, nameEn)
        fun reading(book: Int) = readings[book].let { tr(it.first, it.second) }

        /** Whether [text] (already lowercase, ё as е) has a word starting with one of the stems; "кот$" is the whole word. */
        fun foundIn(text: String): Boolean = stems.any { s ->
            val whole = s.endsWith('$')
            val stem = s.removeSuffix("$").replace('ё', 'е')
            if (stem.isEmpty()) return@any false
            var i = text.indexOf(stem)
            while (i >= 0) {
                val startOk = i == 0 || !text[i - 1].isLetter()
                val end = i + stem.length
                val endOk = !whole || end == text.length || !text[end].isLetter()
                if (startOk && endOk) return@any true
                i = text.indexOf(stem, i + 1)
            }
            false
        }
    }

    /** What of the book is in a dream, in the order it comes up in the text. */
    fun find(dream: String): List<Entry> {
        val t = dream.lowercase().replace('ё', 'е')
        return entries.filter { it.foundIn(t) }
    }

    /** A word looked up by hand: by the things' names and by the dream words. */
    fun search(query: String): List<Entry> {
        val q = query.trim().lowercase().replace('ё', 'е')
        if (q.length < 2) return emptyList()
        return entries.filter { e ->
            e.nameRu.lowercase().replace('ё', 'е').contains(q) || e.nameEn.lowercase().contains(q) || e.foundIn(q) ||
                e.stems.any { it.removeSuffix("$").replace('ё', 'е').startsWith(q) }
        }
    }

    companion object {
        /** The four readings, in the order of the columns. */
        val BOOKS get() = listOf(tr("Миллер", "Miller"), tr("Фрейд", "Freud"), tr("Юнг", "Jung"), tr("Народные приметы", "Folk omens"))

        fun parse(tsv: String): DreamBook = DreamBook(tsv.lineSequence().mapNotNull { line ->
            val f = line.split('\t')
            if (f.size < 13) return@mapNotNull null
            val ru = f[3].split(',').map { it.trim().lowercase() }.filter { it.isNotEmpty() }
            val en = f[4].split(',').map { it.trim().lowercase() }.filter { it.isNotEmpty() }
            Entry(f[0], f[1], f[2], ru + en, listOf(f[5] to f[6], f[7] to f[8], f[9] to f[10], f[11] to f[12]))
        }.toList())
    }
}
