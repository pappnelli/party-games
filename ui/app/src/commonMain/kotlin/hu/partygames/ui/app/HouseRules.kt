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

    /** What a saved set of [game] would hold now: the rules kept under [key] and the chosen twists. */
    fun bundle(name: String, game: String, key: String = game): RuleBundle {
        val twists = twistKey(game)
        return RuleBundle(
            name,
            game,
            numbersOf(key) + numbersOf(twists).mapKeys { TWIST + it.key },
            // Written even when no twist is chosen: that tells it apart from a set saved before there were twists.
            textsOf(key) + (textsOf(twists) + (TWIST_ON to text(twists, ON))).mapKeys { TWIST + it.key },
        )
    }

    /** True while nothing has changed since [bundle] was applied. */
    fun matches(key: String, bundle: RuleBundle): Boolean {
        val now = bundle(bundle.name, bundle.game, key)
        val withTwists = bundle.hasTwists
        fun <T> Map<String, T>.compared() = if (withTwists) this else filterKeys { !it.startsWith(TWIST) }
        val texts = now.texts.compared().filterValues { it.isNotEmpty() }
        return bundle.numbers == now.numbers.compared() && bundle.texts.filterValues { it.isNotEmpty() } == texts
    }

    /** Replaces the game's rules with a saved set; an old set without twists leaves the chosen ones. */
    fun apply(key: String, bundle: RuleBundle) {
        reset(key)
        val twists = twistKey(bundle.game)
        if (bundle.hasTwists) reset(twists)
        bundle.numbers.forEach { (rule, value) ->
            if (rule.startsWith(TWIST)) set(twists, rule.removePrefix(TWIST), value) else set(key, rule, value)
        }
        bundle.texts.forEach { (rule, words) ->
            val twist = rule.startsWith(TWIST)
            if (twist) setText(twists, rule.removePrefix(TWIST), words) else setText(key, rule, words)
        }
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

    private val RuleBundle.hasTwists get() = TWIST + TWIST_ON in texts

    companion object {
        /** Where the chosen twists of a game are kept, apart from the rules the game itself reads. */
        fun twistKey(game: String) = "twist:$game"

        /** The rule that lists the chosen twists. */
        const val ON = "on"
        private const val TWIST = "twist/"
        private const val TWIST_ON = ON
    }
}
