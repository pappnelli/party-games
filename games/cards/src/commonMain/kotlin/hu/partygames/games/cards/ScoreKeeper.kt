package hu.partygames.games.cards

import hu.partygames.core.engine.GameDefinition
import hu.partygames.core.engine.GameMeta
import hu.partygames.core.engine.GameView
import hu.partygames.core.engine.ReduceContext
import hu.partygames.core.engine.RuleSchema
import hu.partygames.core.engine.RuleSetting
import hu.partygames.core.engine.SetupContext
import hu.partygames.core.engine.Transition
import hu.partygames.core.engine.penalties
import hu.partygames.core.model.Player
import hu.partygames.core.model.PlayerId

object ScoreRules {
    const val TARGET = "target"
    const val PAIRS = "pairs"

    /** The group's own rule, written in their words. */
    const val OWN = "own"
}

private const val WIN_POINTS = 3
private const val PAIRED_FROM = 4

data class ScoreState(
    override val players: List<Player>,
    /** Who scores together: one player each, or partners sitting opposite. */
    val sides: List<List<Player>>,
    val target: Int,
    val lowestWins: Boolean,
    /** Keys of the house rules that are switched on. */
    val active: Set<String> = emptySet(),
    val own: String? = null,
    /** Points of each side, round by round. */
    val rounds: List<List<Int>> = emptyList(),
    /** The round deleted last, until it is put back or another one is entered. */
    val removed: List<Int>? = null,
    val sips: Map<PlayerId, Int> = emptyMap(),
    override val finished: Boolean = false,
) : GameView {
    val totals: List<Int> get() = sides.indices.map { side -> rounds.sumOf { it[side] } }

    /** Whose turn it is to deal. */
    val dealer: Player get() = players[rounds.size % players.size]

    /** Somebody has reached the target. */
    val over: Boolean get() = target > 0 && totals.any { it >= target }

    /** The sides in front; empty before the first round. */
    val leaders: List<Int>
        get() {
            if (rounds.isEmpty()) return emptyList()
            val best = if (lowestWins) totals.min() else totals.max()
            return sides.indices.filter { totals[it] == best }
        }

    fun sideName(side: Int): String = sides[side].joinToString(" & ") { it.name }

    override val scores: Map<PlayerId, Int>
        get() = if (!finished) {
            emptyMap()
        } else {
            leaders.flatMap { sides[it] }.associate { it.id to WIN_POINTS }
        }
}

sealed interface ScoreAction {
    /** The points of one round, one number per side. */
    data class Enter(val points: List<Int>) : ScoreAction
    data object Undo : ScoreAction

    /** Puts the deleted round back. */
    data object Redo : ScoreAction
    data class Sip(val player: PlayerId) : ScoreAction
    data object End : ScoreAction
}

/** Keeps the score and the house rules of a game played with real cards. */
class ScoreKeeper(val book: Rulebook) : GameDefinition<ScoreState, ScoreAction, ScoreState> {
    override val meta = GameMeta(book.id, book.players.first, book.players.last)

    override val rules = RuleSchema(
        listOfNotNull(
            RuleSetting.Choice(ScoreRules.TARGET, book.targets, book.target),
            RuleSetting.Toggle(ScoreRules.PAIRS, enabledByDefault = true).takeIf { book.pairs },
        ) + book.houseRules.map { RuleSetting.Toggle(it.key, it.on) } +
            RuleSetting.Choice(ScoreRules.OWN, listOf(0), 0, allowsText = true),
    )

    override fun setup(context: SetupContext): ScoreState {
        val players = context.players
        val paired = book.pairs && context.rules.flag(ScoreRules.PAIRS) &&
            players.size >= PAIRED_FROM && players.size % 2 == 0
        val sides = if (paired) {
            val half = players.size / 2
            (0 until half).map { listOf(players[it], players[it + half]) }
        } else {
            players.map { listOf(it) }
        }
        return ScoreState(
            players = players,
            sides = sides,
            target = context.rules.number(ScoreRules.TARGET),
            lowestWins = book.lowestWins,
            active = book.houseRules.map { it.key }.filter { context.rules.flag(it) }.toSet(),
            own = context.rules.text(ScoreRules.OWN),
        )
    }

    override fun reduce(state: ScoreState, action: ScoreAction, context: ReduceContext): Transition<ScoreState> {
        if (state.finished) return Transition(state)
        return when (action) {
            ScoreAction.End -> Transition(state.copy(finished = true))

            ScoreAction.Undo -> Transition(
                state.copy(rounds = state.rounds.dropLast(1), removed = state.rounds.lastOrNull()),
            )

            ScoreAction.Redo -> Transition(
                state.removed?.let { state.copy(rounds = state.rounds + listOf(it), removed = null) } ?: state,
            )

            is ScoreAction.Enter -> Transition(enter(state, action.points).copy(removed = null))

            is ScoreAction.Sip -> Transition(
                state.copy(sips = state.sips + (action.player to (state.sips[action.player] ?: 0) + 1)),
                penalties(listOf(action.player), 1),
            )
        }
    }

    private fun enter(state: ScoreState, points: List<Int>) =
        if (points.size == state.sides.size) state.copy(rounds = state.rounds + listOf(points)) else state

    override fun publicView(state: ScoreState) = state

    override fun playerView(state: ScoreState, player: PlayerId) = state
}
