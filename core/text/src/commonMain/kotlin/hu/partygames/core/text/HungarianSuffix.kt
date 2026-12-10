package hu.partygames.core.text

/** Attaches Hungarian case endings to player names, following vowel harmony. */
object HungarianSuffix {
    private const val BACK = "aáoóuú"
    private const val NEUTRAL = "iíé"
    private const val FRONT = "eöőüű"
    private const val VOWELS = BACK + NEUTRAL + FRONT
    private val DIGRAPHS = listOf("cs", "dz", "gy", "ly", "ny", "sz", "ty", "zs")

    /** "-nak/-nek": Anna → Annának, Péter → Péternek. */
    fun dative(name: String): String =
        lengthenFinalVowel(name) + if (isBack(name)) "nak" else "nek"

    /** "-val/-vel" with assimilation: Anna → Annával, Péter → Péterrel, Balázs → Balázzsal. */
    fun instrumental(name: String): String {
        val lower = name.lowercase()
        val vowel = if (isBack(name)) "a" else "e"
        val last = lower.lastOrNull() ?: return name
        if (last in VOWELS) return lengthenFinalVowel(name) + "v${vowel}l"
        val digraph = DIGRAPHS.firstOrNull { lower.endsWith(it) }
        return when {
            digraph != null -> name.dropLast(2) + name[name.length - 2] + name.takeLast(2) + "${vowel}l"
            lower.length > 1 && lower[lower.length - 2] == last -> name + "${vowel}l"
            else -> name + name.last() + "${vowel}l"
        }
    }

    private fun isBack(name: String): Boolean {
        // i, í, é are neutral: they let an earlier back vowel decide (Zsófi → Zsófinak).
        val decisive = name.lowercase().lastOrNull { it in BACK || it in FRONT }
        return decisive != null && decisive in BACK
    }

    private fun lengthenFinalVowel(name: String): String = when (name.lastOrNull()) {
        'a' -> name.dropLast(1) + 'á'
        'e' -> name.dropLast(1) + 'é'
        else -> name
    }
}
