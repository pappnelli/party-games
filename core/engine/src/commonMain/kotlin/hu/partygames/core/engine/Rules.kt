package hu.partygames.core.engine

/** House rules are data, so the editor UI can be generated from the schema (TERV 3.4). */
sealed interface RuleSetting {
    val key: String
    val default: Int

    data class Toggle(override val key: String, val enabledByDefault: Boolean) : RuleSetting {
        override val default: Int get() = if (enabledByDefault) 1 else 0
    }

    /** @param allowsText the players may also describe this rule in their own words. */
    data class Choice(
        override val key: String,
        val options: List<Int>,
        override val default: Int,
        val allowsText: Boolean = false,
    ) : RuleSetting {
        init {
            require(default in options) { "Default of '$key' must be one of the options" }
        }
    }
}

data class RuleSet(private val values: Map<String, Int>, private val texts: Map<String, String> = emptyMap()) {
    fun number(key: String): Int = requireNotNull(values[key]) { "Unknown rule '$key'" }

    /** Null where the game has no such rule. */
    fun find(key: String): Int? = values[key]
    fun flag(key: String): Boolean = number(key) == 1

    /** The players' own wording of a rule, if they wrote one. */
    fun text(key: String): String? = texts[key]
}

data class RuleSchema(val settings: List<RuleSetting> = emptyList()) {
    /** Fills in defaults and silently drops unknown or invalid values (e.g. from an old saved rule set). */
    fun resolve(overrides: Map<String, Int> = emptyMap(), texts: Map<String, String> = emptyMap()): RuleSet {
        val values = settings.associate { setting ->
            val value = overrides[setting.key]
            val valid = when (setting) {
                is RuleSetting.Toggle -> value == 0 || value == 1
                is RuleSetting.Choice -> value in setting.options
            }
            setting.key to if (valid) value!! else setting.default
        }
        val writable = settings.filterIsInstance<RuleSetting.Choice>().filter { it.allowsText }.map { it.key }.toSet()
        return RuleSet(values, texts.filter { (key, text) -> key in writable && text.isNotBlank() })
    }
}
