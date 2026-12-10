package hu.partygames.core.text

/** Fills "{1}", "{1:dat}", "{2:inst}" placeholders with player names. */
object NameTemplate {
    private val PLACEHOLDER = Regex("""\{(\d+)(?::(dat|inst))?\}""")

    fun render(template: String, names: List<String>, hungarian: Boolean): String =
        PLACEHOLDER.replace(template) { match ->
            val name = names.getOrNull(match.groupValues[1].toInt() - 1) ?: return@replace match.value
            when {
                !hungarian -> name
                match.groupValues[2] == "dat" -> HungarianSuffix.dative(name)
                match.groupValues[2] == "inst" -> HungarianSuffix.instrumental(name)
                else -> name
            }
        }
}
