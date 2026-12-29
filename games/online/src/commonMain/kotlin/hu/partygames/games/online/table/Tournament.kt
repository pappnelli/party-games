package hu.partygames.games.online.table

import hu.partygames.core.content.Card
import hu.partygames.core.content.Heat
import hu.partygames.core.content.dealt
import hu.partygames.core.engine.Bracket
import hu.partygames.core.engine.ReduceContext
import hu.partygames.core.engine.SetupContext
import hu.partygames.core.engine.Transition
import hu.partygames.core.engine.penalties
import hu.partygames.core.model.PlayerId

private const val MAX_ANSWER = 60
private const val CHAMPION_POINTS = 2
private const val BET_POINTS = 2

data class Nomination(val author: PlayerId, val answer: String)

data class TournamentData(
    val questions: List<Card>,
    val entries: List<Nomination> = emptyList(),
    /** Indices of [entries]. */
    val bracket: Bracket<Int> = Bracket(emptyList()),
    val bets: Map<PlayerId, Int> = emptyMap(),
    /** Votes of the last match, per side. */
    val count: Pair<Int, Int> = 0 to 0,
    val last: Pair<Int, Int>? = null,
    val winner: Int = 0,
    val matches: Int = 0,
)

/**
 * "Knockout": everyone answers, the answers meet one against one, and everyone has bet on the champion.
 * Steps "write", "bet", "match:N", "result:N", "champion".
 */
@Suppress("TooManyFunctions") // One function per hook of the template.
class Tournament(private val cards: List<Card>) : TableGame<TournamentData>() {
    override val meta = meta("tournament", 3, 16)
    override fun swap(state: TableState<TournamentData>, context: ReduceContext): TournamentData? {
        val cards = state.data.questions.swapped(state.round)?.takeIf { state.step == "write" } ?: return null
        return state.data.copy(questions = cards)
    }

    override val rules = schema(rounds(1, 3, 5, default = 3), Heat.setting)

    override fun deal(context: SetupContext): Pair<TournamentData, Int> {
        val questions = cards.dealt(context, context.rules.number(TableRules.ROUNDS))
        return TournamentData(questions) to minOf(context.rules.number(TableRules.ROUNDS), questions.size)
    }

    override fun open(state: TableState<TournamentData>, context: ReduceContext) =
        Opening(TournamentData(state.data.questions), "write")

    private fun TableState<TournamentData>.kind() = step.substringBefore(':')

    /** Nobody votes on a match with their own answer in it, unless there is nobody else. */
    private fun voters(state: TableState<TournamentData>): Set<PlayerId> {
        val match = state.data.bracket.match ?: return emptySet()
        val authors = setOf(state.data.entries[match.first].author, state.data.entries[match.second].author)
        return (state.ids - authors).toSet().ifEmpty { state.ids.toSet() }
    }

    override fun expected(state: TableState<TournamentData>): Set<PlayerId> = when (state.kind()) {
        "write", "bet" -> state.ids.toSet()
        "match" -> voters(state)
        else -> emptySet()
    }

    private fun bettable(state: TableState<TournamentData>, player: PlayerId) =
        state.data.entries.indices.filter { state.data.entries[it].author != player }

    override fun accepts(state: TableState<TournamentData>, player: PlayerId, values: List<String>): Boolean =
        when (state.kind()) {
            "write" -> values.firstOrNull()?.isNotBlank() == true
            "bet" -> values.choice(bettable(state, player).size) != null
            else -> values.choice(2) != null
        }

    override fun resolve(
        state: TableState<TournamentData>,
        context: ReduceContext,
    ): Transition<TableState<TournamentData>> = when (state.kind()) {
        "write" -> enter(state, context)

        "bet" -> {
            val bets = state.inputs.mapValues { (player, values) -> bettable(state, player)[values.first().toInt()] }
            state.copy(data = state.data.copy(bets = bets), step = "match:0").becomes()
        }

        else -> decide(state, context)
    }

    private fun enter(
        state: TableState<TournamentData>,
        context: ReduceContext,
    ): Transition<TableState<TournamentData>> {
        val entries = state.inputs.map { (player, values) ->
            Nomination(player, values.first().trim().take(MAX_ANSWER))
        }.shuffled(context.random)
        val data = state.data.copy(entries = entries, bracket = Bracket(entries.indices.toList()))
        // With a single answer there is nothing to play.
        return state.copy(data = data, step = if (entries.size < 2) "champion" else "bet").becomes()
    }

    private fun decide(
        state: TableState<TournamentData>,
        context: ReduceContext,
    ): Transition<TableState<TournamentData>> {
        val match = state.data.bracket.match!!
        val first = state.inputs.values.count { it.first() == "0" }
        val second = state.inputs.size - first
        // A tie is settled by the toss of a coin.
        val left = first > second || (first == second && context.random.nextBoolean())
        val winner = if (left) match.first else match.second
        val data = state.data.copy(
            bracket = state.data.bracket.winner(winner),
            count = first to second,
            last = match,
            winner = winner,
            matches = state.data.matches + 1,
        )
        return state.copy(data = data, step = "result:${data.matches}")
            .plus(mapOf(data.entries[winner].author to 1))
            .becomes()
    }

    override fun proceed(
        state: TableState<TournamentData>,
        context: ReduceContext,
    ): Transition<TableState<TournamentData>>? {
        val champion = state.data.bracket.champion
        return when {
            state.kind() != "result" -> null
            champion == null -> state.copy(step = "match:${state.data.matches}").becomes()
            else -> crown(state, champion)
        }
    }

    private fun crown(state: TableState<TournamentData>, champion: Int): Transition<TableState<TournamentData>> {
        val author = state.data.entries[champion].author
        val right = state.data.bets.filterValues { it == champion }.keys
        val points = right.each(BET_POINTS).toMutableMap()
        points[author] = (points[author] ?: 0) + CHAMPION_POINTS
        val wrong = state.data.bets.keys - right
        return state.copy(step = "champion").plus(points).becomes(penalties(wrong.toList(), 1))
    }

    private fun answer(state: TableState<TournamentData>, index: Int) = same(state.data.entries[index].answer)

    override fun render(state: TableState<TournamentData>, viewer: PlayerId?): TableView {
        val question = state.data.questions.of(state.round).text
        val view = table(state, title = question)
        return when (state.kind()) {
            "write" -> view.copy(task = Task.Write(listOf(text("A nevezésed", "Your entry")), MAX_ANSWER))

            "bet" -> view.copy(
                info = text("Melyik fog nyerni? Tippelj!", "Which one will win? Place your bet!"),
                task = viewer?.let { player -> Task.Pick(bettable(state, player).map { answer(state, it) }) },
                board = state.data.entries.indices.map { Line(answer(state, it)) },
            )

            "match" -> match(state, viewer, view)

            "result" -> result(state, view)

            else -> champion(state, view)
        }
    }

    private fun match(state: TableState<TournamentData>, viewer: PlayerId?, view: TableView): TableView {
        val (first, second) = state.data.bracket.match!!
        val options = listOf(answer(state, first), answer(state, second))
        val left = state.data.bracket.left
        return view.copy(
            info = text("Melyik a jobb? Még $left van versenyben.", "Which is better? $left still in."),
            task = viewer?.takeIf { it in voters(state) }?.let { Task.Pick(options) },
            board = options.map { Line(it) },
        )
    }

    private fun result(state: TableState<TournamentData>, view: TableView): TableView {
        val (first, second) = state.data.last!!
        val (a, b) = state.data.count
        fun line(index: Int, votes: Int) = Line(
            answer(state, index),
            listOf(text("$votes szavazat", "$votes votes")),
            strong = index == state.data.winner,
        )
        return view.copy(info = text("Továbbjut:", "Going through:"), board = listOf(line(first, a), line(second, b)))
    }

    private fun champion(state: TableState<TournamentData>, view: TableView): TableView {
        val index = state.data.bracket.champion ?: return view.copy(info = text("Kevés a nevezés.", "Too few."))
        val entry = state.data.entries[index]
        val right = state.data.bets.filterValues { it == index }.keys
        val names = state.names(right).ifEmpty { "–" }
        return view.copy(
            info = text("A bajnok:", "The champion:"),
            board = listOf(
                Line(same(entry.answer), listOf(same(state.name(entry.author))), strong = true),
                Line(text("Eltalálta: $names", "Guessed it: $names")),
            ),
        )
    }
}
