package hu.partygames.ui.app

import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableStateMapOf
import hu.partygames.core.engine.RuleSetting
import hu.partygames.core.model.RuleBundle

/** The group's own rules for every game, stored under "game/rule" keys. */
@Stable
@Suppress("TooManyFunctions")
class HouseRules {
    private val numbers = mutableStateMapOf<String, Int>()
    private val texts = mutableStateMapOf<String, String>()

    fun value(game: String, setting: RuleSetting): Int = numbers["$game/${setting.key}"] ?: setting.default

    fun set(game: String, rule: String, value: Int) {
        numbers["$game/$rule"] = value
    }

    fun text(game: String, rule: String): String = texts["$game/$rule"].orEmpty()

    fun setText(game: String, rule: String, text: String) {
        if (text.isEmpty()) texts.remove("$game/$rule") else texts["$game/$rule"] = text
    }

    /** Replaces the game's rules with a saved set. */
    fun apply(game: String, bundle: RuleBundle) {
        reset(game)
        bundle.numbers.forEach { (rule, value) -> set(game, rule, value) }
        bundle.texts.forEach { (rule, words) -> setText(game, rule, words) }
    }

    fun reset(game: String) {
        numbers.keys.filter { it.startsWith("$game/") }.forEach { numbers.remove(it) }
        texts.keys.filter { it.startsWith("$game/") }.forEach { texts.remove(it) }
    }

    fun numbersOf(game: String): Map<String, Int> = of(game, numbers.toMap())

    fun textsOf(game: String): Map<String, String> = of(game, texts.toMap())

    fun allNumbers(): Map<String, Int> = numbers.toMap()

    fun allTexts(): Map<String, String> = texts.toMap()

    fun load(savedNumbers: Map<String, Int>, savedTexts: Map<String, String>) {
        numbers.clear()
        numbers.putAll(savedNumbers)
        texts.clear()
        texts.putAll(savedTexts)
    }

    private fun <T> of(game: String, all: Map<String, T>): Map<String, T> =
        all.filterKeys { it.startsWith("$game/") }.mapKeys { it.key.removePrefix("$game/") }
}
