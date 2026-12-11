package hu.partygames.games.quick

import hu.partygames.core.engine.GameDefinition
import hu.partygames.core.engine.GameMeta
import hu.partygames.core.engine.GameView
import hu.partygames.core.engine.ReduceContext
import hu.partygames.core.engine.RuleSchema
import hu.partygames.core.engine.RuleSetting
import hu.partygames.core.engine.SetupContext
import hu.partygames.core.engine.Transition
import hu.partygames.core.engine.penalties
import hu.partygames.core.engine.plusPoints
import hu.partygames.core.model.Player
import hu.partygames.core.model.PlayerId

object FastestRules {
    const val ROUNDS = "rounds"
}

enum class FastestPhase { READY, WAIT, GO, RESULT }

data class FastestState(
    override val players: List<Player>,
    /** How long the screen stays red; chosen when the round is armed. */
    val delayMillis: Long = 0,
    val winner: Player? = null,
    val falseStart: Player? = null,
    val round: Int = 1,
    val totalRounds: Int,
    val phase: FastestPhase = FastestPhase.READY,
    override val scores: Map<PlayerId, Int> = emptyMap(),
    override val finished: Boolean = false,
) : GameView

sealed interface FastestAction {
    data object Arm : FastestAction
    data object Go : FastestAction
    data class Tap(val player: PlayerId) : FastestAction
    data object Next : FastestAction
    data object End : FastestAction
}

/** Everyone has a corner of the screen; the first tap after the signal wins. */
class FastestHand : GameDefinition<FastestState, FastestAction, FastestState> {
    override val meta = GameMeta(id = "fastest-hand", minPlayers = 2, maxPlayers = 4)

    override val rules = RuleSchema(listOf(RuleSetting.Choice(FastestRules.ROUNDS, listOf(5, 10, 15), default = 5)))

    override fun setup(context: SetupContext) =
        FastestState(players = context.players, totalRounds = context.rules.number(FastestRules.ROUNDS))

    override fun reduce(state: FastestState, action: FastestAction, context: ReduceContext): Transition<FastestState> {
        if (state.finished) return Transition(state)
        val phase = state.phase
        return when {
            action == FastestAction.End -> Transition(state.copy(finished = true))

            action == FastestAction.Arm && phase == FastestPhase.READY ->
                Transition(state.copy(phase = FastestPhase.WAIT, delayMillis = context.random.nextLong(1500, 6000)))

            action == FastestAction.Go && phase == FastestPhase.WAIT ->
                Transition(state.copy(phase = FastestPhase.GO))

            action is FastestAction.Tap -> tap(state, action.player)

            action == FastestAction.Next && phase == FastestPhase.RESULT -> Transition(next(state))

            else -> Transition(state)
        }
    }

    private fun tap(state: FastestState, id: PlayerId): Transition<FastestState> {
        val player = state.players.firstOrNull { it.id == id } ?: return Transition(state)
        return when (state.phase) {
            FastestPhase.WAIT -> Transition(
                state.copy(phase = FastestPhase.RESULT, falseStart = player),
                penalties(listOf(id), 2),
            )

            FastestPhase.GO -> Transition(
                state.copy(phase = FastestPhase.RESULT, winner = player, scores = state.scores.plusPoints(id, 1)),
                penalties(state.players.map { it.id } - id, 1),
            )

            else -> Transition(state)
        }
    }

    private fun next(state: FastestState) = state.copy(
        winner = null,
        falseStart = null,
        phase = FastestPhase.READY,
        round = minOf(state.round + 1, state.totalRounds),
        finished = state.round >= state.totalRounds,
    )

    override fun publicView(state: FastestState) = state

    override fun playerView(state: FastestState, player: PlayerId) = state
}
