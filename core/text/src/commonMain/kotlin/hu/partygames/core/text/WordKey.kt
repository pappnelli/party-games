package hu.partygames.core.text

/** Decides whether two words typed by players count as the same word. */
object WordKey {
    private const val MIN_STEM = 3
    private const val ACCENTED = "áéíóöőúüű"
    private const val PLAIN = "aeiooouuu"
    private const val VOWELS = "aeiou"

    /** Frequent Hungarian and English endings, longest first. Written without accents. */
    private val ENDINGS = listOf("eket", "okat", "akat", "es", "ok", "ek", "ak", "ot", "et", "at", "k", "t", "s")

    /** Lower case, letters and digits only, no accents. */
    fun plain(text: String): String = text.lowercase()
        .filter { it.isLetterOrDigit() }
        .map { char -> ACCENTED.indexOf(char).let { if (it < 0) char else PLAIN[it] } }
        .joinToString("")

    /**
     * [plain] with a plural or object ending and the last vowel cut off, so that "alma", "almák" and
     * "apple", "apples" each give one key.
     */
    fun of(text: String): String {
        val word = plain(text)
        val ending = ENDINGS.firstOrNull { word.endsWith(it) && word.length - it.length >= MIN_STEM }
        val stem = if (ending == null) word else word.dropLast(ending.length)
        return if (stem.length > MIN_STEM && stem.last() in VOWELS) stem.dropLast(1) else stem
    }
}
