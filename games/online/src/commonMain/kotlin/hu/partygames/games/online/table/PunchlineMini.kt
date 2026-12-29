package hu.partygames.games.online.table

import hu.partygames.core.content.Card
import hu.partygames.core.content.Heat
import hu.partygames.core.content.dealt
import hu.partygames.core.engine.ReduceContext
import hu.partygames.core.engine.SetupContext
import hu.partygames.core.engine.Transition
import hu.partygames.core.model.PlayerId

/** A punchline somebody wrote; [authors] has several names if they wrote the same. */
data class Joke(val text: String, val authors: List<PlayerId>)

data class PunchData(
    val deck: List<Card>,
    val jokes: List<Joke> = emptyList(),
    val votes: Map<PlayerId, Joke> = emptyMap(),
)

/**
 * The Punchline Duel as one round of the party board: everyone finishes the same line, then votes for
 * somebody else's. Steps: "write", "vote", "show".
 */
@Suppress("TooManyFunctions") // One function per hook of the template.
class PunchlineMini(private val cards: List<Card>) : TableGame<PunchData>() {
    override val meta = meta("punchline", 3)
    override fun swap(state: TableState<PunchData>, context: ReduceContext): PunchData? {
        val cards = state.data.deck.swapped(state.round)?.takeIf { state.step == "write" } ?: return null
        return state.data.copy(deck = cards)
    }

    override val rules = schema(Heat.steady)

    override fun deal(context: SetupContext): Pair<PunchData, Int> {
        val deck = cards.dealt(context, 1)
        return PunchData(deck) to if (deck.isEmpty()) 0 else 1
    }

    override fun open(state: TableState<PunchData>, context: ReduceContext) =
        Opening(PunchData(state.data.deck), "write")

    private fun choices(state: TableState<PunchData>, voter: PlayerId) = state.data.jokes.filter {
        voter !in it.authors
    }

    override fun expected(state: TableState<PunchData>): Set<PlayerId> = when (state.step) {
        "write" -> state.ids.toSet()
        "vote" -> state.ids.filter { choices(state, it).isNotEmpty() }.toSet()
        else -> emptySet()
    }

    override fun accepts(state: TableState<PunchData>, player: PlayerId, values: List<String>): Boolean =
        if (state.step == "write") {
            values.firstOrNull()?.isNotBlank() == true
        } else {
            values.choice(choices(state, player).size) != null
        }

    override fun resolve(state: TableState<PunchData>, context: ReduceContext): Transition<TableState<PunchData>> {
        if (state.step == "vote") return count(state)
        val jokes = state.inputs.entries
            .groupBy { it.value.first().trim().lowercase() }
            .values
            .map { same -> Joke(same.first().value.first().trim(), same.map { it.key }) }
            .shuffled(context.random)
        val data = state.data.copy(jokes = jokes)
        // With a single answer there is nothing to choose between.
        return state.copy(data = data, step = if (jokes.size > 1) "vote" else "show").becomes()
    }

    private fun count(state: TableState<PunchData>): Transition<TableState<PunchData>> {
        val votes = state.inputs.mapValues { (voter, values) -> choices(state, voter)[values.first().toInt()] }
        val points = votes.values.flatMap { it.authors }.groupingBy { it }.eachCount()
        return state.copy(data = state.data.copy(votes = votes), step = "show").plus(points).becomes()
    }

    override fun render(state: TableState<PunchData>, viewer: PlayerId?): TableView {
        val view = table(state, title = state.data.deck.of(1).text)
        return when (state.step) {
            "write" -> view.copy(task = Task.Write(listOf(text("A poénod", "Your punchline"))))

            "vote" -> view.copy(
                info = text("Melyik a legjobb?", "Which one is the best?"),
                task = viewer?.let { voter -> Task.Pick(choices(state, voter).map { same(it.text) }) },
                board = if (viewer == null) state.data.jokes.map { Line(same(it.text)) } else emptyList(),
            )

            else -> view.copy(board = results(state))
        }
    }

    private fun results(state: TableState<PunchData>): List<Line> {
        val votes = state.data.jokes.associateWith { joke -> state.data.votes.filterValues { it == joke }.keys }
        val best = votes.values.maxOfOrNull { it.size } ?: 0
        return votes.entries.sortedByDescending { it.value.size }.map { (joke, voters) ->
            val notes = listOfNotNull(
                same(state.names(joke.authors)),
                voters.takeIf {
                    it.isNotEmpty()
                }?.let { likedBy(state.names(it)) },
            )
            Line(same(joke.text), notes, strong = best > 0 && voters.size == best)
        }
    }
}
