package hu.partygames.games.online.table

import hu.partygames.core.content.Card
import hu.partygames.core.content.Grade
import hu.partygames.core.content.LocalizedText
import hu.partygames.core.content.dealt
import hu.partygames.core.engine.ReduceContext
import hu.partygames.core.engine.SetupContext
import hu.partygames.core.engine.Transition
import hu.partygames.core.engine.penalties
import hu.partygames.core.model.PlayerId
import hu.partygames.games.online.normalise

private const val MAX_PUZZLE = 40
private const val MAX_GUESS = 60

data class EmojiData(
    val deck: List<Card>,
    val titles: Map<PlayerId, LocalizedText> = emptyMap(),
    /** In the order they are guessed. */
    val puzzles: List<Pair<PlayerId, String>> = emptyList(),
    val guesses: Map<PlayerId, String> = emptyMap(),
    val right: Set<PlayerId> = emptySet(),
)

/**
 * "Emoji puzzle" over several phones: everyone gets a secret title and spells it in emojis, then the others
 * guess them one by one. Steps "compose", "guess:N", "shown:N".
 */
// One function for each step the table takes; splitting the game would only hide the rules.
@Suppress("TooManyFunctions")
class EmojiNet(private val cards: List<Card>) : TableGame<EmojiData>() {
    override val meta = meta("emoji-puzzle", 3, 12)
    override fun swap(state: TableState<EmojiData>, context: ReduceContext): EmojiData? {
        val cards = state.data.deck.swapped(state.round)?.takeIf { state.step == "compose" } ?: return null
        return reopened(state, state.data.copy(deck = cards), context)
    }

    override val rules = schema(Grade.steady)

    override fun deal(context: SetupContext): Pair<EmojiData, Int> {
        val deck = cards.dealt(context, context.players.size)
        return EmojiData(deck) to if (deck.size < context.players.size) 0 else 1
    }

    override fun open(state: TableState<EmojiData>, context: ReduceContext): Opening<EmojiData> {
        // Cards are "emojis|title"; only the title is needed, the emojis are the players' job.
        val titles = state.ids.zip(state.data.deck).associate { (player, card) ->
            val text = card.text
            player to LocalizedText(text.hu.substringAfter('|'), text.en.substringAfter('|'))
        }
        return Opening(EmojiData(state.data.deck, titles), "compose")
    }

    private fun number(state: TableState<EmojiData>) = state.step.substringAfter(':').toInt()

    override fun expected(state: TableState<EmojiData>): Set<PlayerId> = when (state.step.substringBefore(':')) {
        "compose" -> state.ids.toSet()
        "guess" -> (state.ids - state.data.puzzles[number(state)].first).toSet()
        else -> emptySet()
    }

    override fun accepts(state: TableState<EmojiData>, player: PlayerId, values: List<String>): Boolean =
        values.firstOrNull()?.isNotBlank() == true

    override fun resolve(state: TableState<EmojiData>, context: ReduceContext): Transition<TableState<EmojiData>> {
        if (state.step == "compose") {
            val puzzles = state.inputs.map { (player, values) -> player to values.first().trim().take(MAX_PUZZLE) }
                .shuffled(context.random)
            val data = state.data.copy(puzzles = puzzles)
            // With nothing to guess the game is over.
            return state.copy(data = data, step = "guess:0", finished = puzzles.isEmpty()).becomes()
        }
        return judge(state)
    }

    private fun judge(state: TableState<EmojiData>): Transition<TableState<EmojiData>> {
        val index = number(state)
        val author = state.data.puzzles[index].first
        val title = state.data.titles.getValue(author)
        val accepted = setOf(normalise(title.hu), normalise(title.en))
        val guesses = state.inputs.mapValues { it.value.first().trim().take(MAX_GUESS) }
        val right = guesses.filterValues { normalise(it) in accepted }.keys
        // The author scores when the puzzle could be solved; if nobody could, the author drinks.
        val points = right.each(1) + if (right.isEmpty()) emptyMap() else mapOf(author to 1)
        val data = state.data.copy(guesses = guesses, right = right)
        return state.copy(data = data, step = "shown:$index")
            .plus(points)
            .becomes(if (right.isEmpty()) penalties(listOf(author), 1) else emptyList())
    }

    override fun proceed(state: TableState<EmojiData>, context: ReduceContext): Transition<TableState<EmojiData>>? {
        val next = number(state) + 1
        return if (next < state.data.puzzles.size) state.copy(step = "guess:$next").becomes() else null
    }

    override fun render(state: TableState<EmojiData>, viewer: PlayerId?): TableView =
        if (state.step == "compose") composing(state, viewer) else solving(state)

    private fun composing(state: TableState<EmojiData>, viewer: PlayerId?): TableView {
        val secret = viewer?.let { state.data.titles[it] }?.let { title ->
            listOf(text("A címed: ${title.hu}", "Your title: ${title.en}"))
        }
        return table(state, title = text("Rakd ki emojikkal!", "Spell it in emojis!")).copy(
            secret = secret.orEmpty(),
            task = Task.Write(listOf(text("Csak emojik", "Emojis only")), MAX_PUZZLE),
        )
    }

    private fun solving(state: TableState<EmojiData>): TableView {
        val (author, puzzle) = state.data.puzzles[number(state)]
        val view = table(state, title = same(puzzle))
        if (state.step.startsWith("guess")) {
            return view.copy(
                info = text("Mit rakott ki ${state.name(author)}?", "What did ${state.name(author)} spell?"),
                task = Task.Write(listOf(text("A tipped", "Your guess")), MAX_GUESS),
            )
        }
        val board = state.data.guesses.map { (player, guess) ->
            Line(same("${state.name(player)}: $guess"), strong = player in state.data.right)
        }
        return view.copy(info = state.data.titles.getValue(author), board = board)
    }
}
