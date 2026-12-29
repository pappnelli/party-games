package hu.partygames.games.online.table

import hu.partygames.core.content.Card
import hu.partygames.core.content.Grade
import hu.partygames.core.content.dealt
import hu.partygames.core.engine.ReduceContext
import hu.partygames.core.engine.RuleSetting
import hu.partygames.core.engine.SetupContext
import hu.partygames.core.engine.Transition
import hu.partygames.core.engine.penalties
import hu.partygames.core.model.PlayerId
import hu.partygames.core.text.WordKey

private const val CATEGORIES = 4
private const val UNIQUE = 10
private const val SHARED = 5

/** Letters that start plenty of words in both Hungarian and English. */
private const val LETTERS = "ABCDEFGHIKLMNOPRSTV"

/** One word somebody wrote that passed the automatic check. */
data class Entry(val player: PlayerId, val category: Int, val word: String)

data class CountryData(
    val deck: List<Card>,
    val seconds: Int,
    val letter: Char = 'A',
    val categories: List<Card> = emptyList(),
    val written: Map<PlayerId, List<String>> = emptyMap(),
    val entries: List<Entry> = emptyList(),
    val rejected: Set<Entry> = emptySet(),
)

/** A letter, some categories, a clock. The others may reject a doubtful word. Best in one language. */
class CountryCity(private val categories: List<Card>) : TableGame<CountryData>() {
    override val meta = meta("country-city", 2)
    override fun swap(state: TableState<CountryData>, context: ReduceContext): CountryData? {
        val cards = state.data.deck.swapped(state.round)?.takeIf { state.step == "write" } ?: return null
        return reopened(state, state.data.copy(deck = cards), context)
    }
    override val rules = schema(
        rounds(3, 5, 8, default = 3),
        RuleSetting.Choice(TableRules.SECONDS, listOf(60, 90, 120), 90),
        Grade.steady,
    )

    override fun deal(context: SetupContext): Pair<CountryData, Int> {
        val deck = categories.dealt(context, CATEGORIES)
        val rounds = if (deck.size < CATEGORIES) 0 else context.rules.number(TableRules.ROUNDS)
        return CountryData(deck, context.rules.number(TableRules.SECONDS)) to rounds
    }

    override fun open(state: TableState<CountryData>, context: ReduceContext): Opening<CountryData> {
        val data = state.data.copy(
            letter = LETTERS.random(context.random),
            categories = state.data.deck.shuffled(context.random).take(CATEGORIES),
            written = emptyMap(),
            entries = emptyList(),
            rejected = emptySet(),
        )
        return Opening(data, "write")
    }

    private fun disputable(data: CountryData, player: PlayerId) = data.entries.filter { it.player != player }

    override fun expected(state: TableState<CountryData>): Set<PlayerId> = when (state.step) {
        "write" -> state.ids.toSet()
        "check" -> state.ids.filter { disputable(state.data, it).isNotEmpty() }.toSet()
        else -> emptySet()
    }

    // Empty fields and "I reject nothing" are both fine.
    override fun accepts(state: TableState<CountryData>, player: PlayerId, values: List<String>): Boolean = true

    private fun starts(word: String, letter: Char) = WordKey.plain(word).firstOrNull() == letter.lowercaseChar()

    override fun resolve(state: TableState<CountryData>, context: ReduceContext): Transition<TableState<CountryData>> {
        if (state.step == "write") {
            val entries = state.inputs.flatMap { (player, words) ->
                words.take(CATEGORIES).mapIndexedNotNull { category, word ->
                    Entry(player, category, word.trim()).takeIf { starts(word, state.data.letter) }
                }
            }
            val data = state.data.copy(written = state.inputs, entries = entries)
            val checked = state.copy(data = data, step = "check")
            return if (entries.isEmpty()) scored(checked, emptySet()) else checked.becomes()
        }
        val votes = state.inputs.flatMap { (player, values) ->
            val options = disputable(state.data, player)
            values.mapNotNull { value -> value.toIntOrNull()?.let { options.getOrNull(it) } }
        }.groupingBy { it }.eachCount()
        // Rejected when more than half of the others say no.
        return scored(state, votes.filterValues { it * 2 > state.players.size - 1 }.keys)
    }

    private fun points(entry: Entry, valid: List<Entry>): Int {
        val same = valid.count { it.category == entry.category && WordKey.of(it.word) == WordKey.of(entry.word) }
        return if (same == 1) UNIQUE else SHARED
    }

    private fun scored(state: TableState<CountryData>, rejected: Set<Entry>): Transition<TableState<CountryData>> {
        val valid = state.data.entries - rejected
        val gained = state.ids.associateWith { player ->
            valid.filter { it.player == player }.sumOf { points(it, valid) }
        }
        val worst = gained.filterValues { it == gained.values.min() && it < gained.values.max() }.keys
        return state.copy(data = state.data.copy(rejected = rejected), step = "reveal")
            .plus(gained)
            .becomes(penalties(worst, 1))
    }

    override fun render(state: TableState<CountryData>, viewer: PlayerId?): TableView {
        val data = state.data
        val view = table(state, title = same("${data.letter}"))
        val names = data.categories.map { it.text }
        return when (state.step) {
            "write" -> view.copy(
                info = text("Mindegyik kezdődjön ezzel a betűvel!", "Each must start with this letter!"),
                task = Task.Write(names, maxLength = 30, optional = true),
                seconds = data.seconds,
            )

            "check" -> view.copy(
                info = text("Jelöld, amit nem fogadsz el, aztán küldd!", "Tick what you reject, then send!"),
                task = viewer?.let { player ->
                    Task.Pick(
                        disputable(data, player).map {
                            val category = names[it.category]
                            text("${category.hu}: ${it.word}", "${category.en}: ${it.word}")
                        },
                        count = 0,
                    )
                },
            )

            else -> view.copy(
                board = names.mapIndexed { index, category ->
                    val words = data.entries.filter { it.category == index }.map { entry ->
                        val value = if (entry in data.rejected) 0 else points(entry, data.entries - data.rejected)
                        same("${state.name(entry.player)}: ${entry.word} (+$value)")
                    }
                    Line(category, words, strong = true)
                },
            )
        }
    }
}
