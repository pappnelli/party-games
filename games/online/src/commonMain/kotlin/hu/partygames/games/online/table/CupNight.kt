package hu.partygames.games.online.table

import hu.partygames.core.content.LocalizedText
import hu.partygames.core.engine.Bracket
import hu.partygames.core.engine.ReduceContext
import hu.partygames.core.engine.RuleSetting
import hu.partygames.core.engine.SetupContext
import hu.partygames.core.engine.Transition
import hu.partygames.core.engine.penalties
import hu.partygames.core.model.PlayerId

object CupRules {
    const val TEAM = "team"
}

private const val WIN_POINTS = 1
private const val CUP_POINTS = 3
private const val LOSER_SIPS = 2

data class CupData(
    val size: Int,
    val teams: List<List<PlayerId>> = emptyList(),
    val bracket: Bracket<Int> = Bracket(emptyList()),
    /** Winner and loser of each match played. */
    val results: List<Pair<Int, Int>> = emptyList(),
)

/**
 * The scorekeeper of a beer pong or flip cup tournament: takes the agreed teams or draws them, and draws the
 * bracket; the matches are played at a real table and whoever holds the phone taps the winner. Steps "match:N"
 * and "cup".
 */
class CupNight : TableGame<CupData>() {
    override val meta = meta("cup-night", 2)
    override val rules = schema(RuleSetting.Choice(CupRules.TEAM, listOf(1, 2, 3, 4), default = 2))

    override fun deal(context: SetupContext) = CupData(context.rules.number(CupRules.TEAM), context.teams) to 1

    override fun open(state: TableState<CupData>, context: ReduceContext): Opening<CupData> {
        val count = maxOf(2, state.players.size / state.data.size)
        val shuffled = state.ids.shuffled(context.random)
        val teams = state.data.teams.ifEmpty {
            (0 until count).map { team -> shuffled.filterIndexed { index, _ -> index % count == team } }
        }
        val data = state.data.copy(teams = teams, bracket = Bracket(teams.indices.toList()))
        return Opening(data, "match:0")
    }

    private fun playing(state: TableState<CupData>) = state.data.bracket.match != null

    override fun expected(state: TableState<CupData>): Set<PlayerId> =
        if (playing(state)) state.ids.toSet() else emptySet()

    override fun accepts(state: TableState<CupData>, player: PlayerId, values: List<String>): Boolean =
        values.choice(2) != null

    /** The first tap decides. */
    override fun receive(
        state: TableState<CupData>,
        send: TableAction.Send,
        context: ReduceContext,
    ): Transition<TableState<CupData>> {
        val side = send.values.choice(2)
        return if (!playing(state) || side == null) Transition(state) else decide(state, side)
    }

    /** Closing without a winner only happens to an impatient host: the first team goes on. */
    override fun resolve(state: TableState<CupData>, context: ReduceContext) = decide(state, 0)

    private fun decide(state: TableState<CupData>, side: Int): Transition<TableState<CupData>> {
        val (first, second) = state.data.bracket.match!!
        val winner = if (side == 0) first else second
        val loser = if (side == 0) second else first
        val teams = state.data.teams
        val data = state.data.copy(
            bracket = state.data.bracket.winner(winner),
            results = state.data.results + (winner to loser),
        )
        val champion = data.bracket.champion
        val points = teams[winner].each(if (champion == null) WIN_POINTS else CUP_POINTS)
        val step = if (champion == null) "match:${data.results.size}" else "cup"
        return state.copy(data = data, step = step, inputs = emptyMap())
            .plus(points)
            .becomes(penalties(teams[loser], LOSER_SIPS))
    }

    private fun team(state: TableState<CupData>, index: Int): LocalizedText = same(state.names(state.data.teams[index]))

    override fun render(state: TableState<CupData>, viewer: PlayerId?): TableView {
        val data = state.data
        val played = data.results.map { (winner, loser) ->
            val won = team(state, winner).hu
            val lost = team(state, loser).hu
            Line(text("győztes: $won · $lost", "winner: $won · $lost"))
        }
        val match = data.bracket.match
        if (match == null) {
            val champion = data.bracket.champion!!
            return table(state, title = text("A kupa gazdája:", "The cup goes to:")).copy(
                board = listOf(Line(team(state, champion), strong = true)) + played,
            )
        }
        val (first, second) = match
        val teams = data.teams.indices.map { index ->
            val names = team(state, index).hu
            Line(text("${index + 1}. csapat: $names", "Team ${index + 1}: $names"))
        }
        val a = team(state, first).hu
        val b = team(state, second).hu
        return table(state, title = same("$a\nvs\n$b")).copy(
            info = text("Játsszátok le, aztán koppintsatok a győztesre!", "Play it, then tap the winners!"),
            choices = listOf(team(state, first), team(state, second)),
            board = if (played.isEmpty()) teams else played,
        )
    }
}
