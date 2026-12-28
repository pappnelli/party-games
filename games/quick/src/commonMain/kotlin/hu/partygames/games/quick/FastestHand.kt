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
    const val TASKS = "tasks"
    const val LEVEL = "level"

    /** [TASKS]: a new task every round, or only red and green. */
    const val MIXED = 0
    const val CLASSIC = 1
}

/** How long one picture stays, from the easy level to the hard one. */
private val Beats = listOf(1900L, 1500L, 1100L)

enum class FastestPhase { READY, WAIT, GO, RESULT }

data class FastestState(
    override val players: List<Player>,
    /** How long until the next picture, or until green; chosen when the round is armed. */
    val delayMillis: Long = 0,
    val winner: Player? = null,
    val falseStart: Player? = null,
    val round: Int = 1,
    val totalRounds: Int,
    val phase: FastestPhase = FastestPhase.READY,
    override val scores: Map<PlayerId, Int> = emptyMap(),
    override val finished: Boolean = false,
    val level: Int = 1,
    val classic: Boolean = false,
    /** Null until the round is armed. */
    val signal: Signal? = null,
    /** Which picture of the signal is on screen. */
    val step: Int = 0,
) : GameView {
    val picture: Stimulus? get() = signal?.pictures?.getOrNull(step)
}

sealed interface FastestAction {
    data object Arm : FastestAction
    data object Go : FastestAction
    data class Tap(val player: PlayerId) : FastestAction
    data object Next : FastestAction
    data object End : FastestAction
}

/** Everyone has a corner of the screen; the first tap after the picture that fits the task wins. */
class FastestHand : GameDefinition<FastestState, FastestAction, FastestState> {
    override val meta = GameMeta(id = "fastest-hand", minPlayers = 2, maxPlayers = 4)

    override val rules = RuleSchema(
        listOf(
            RuleSetting.Choice(FastestRules.ROUNDS, listOf(5, 10, 15), default = 5),
            RuleSetting.Choice(FastestRules.TASKS, listOf(FastestRules.MIXED, FastestRules.CLASSIC), default = 0),
            RuleSetting.Choice(FastestRules.LEVEL, listOf(0, 1, 2), default = 1),
        ),
    )

    override fun setup(context: SetupContext) = FastestState(
        players = context.players,
        totalRounds = context.rules.number(FastestRules.ROUNDS),
        level = context.rules.number(FastestRules.LEVEL),
        classic = context.rules.number(FastestRules.TASKS) == FastestRules.CLASSIC,
    )

    override fun reduce(state: FastestState, action: FastestAction, context: ReduceContext): Transition<FastestState> {
        if (state.finished) return Transition(state)
        val phase = state.phase
        return when {
            action == FastestAction.End -> Transition(state.copy(finished = true))
            action == FastestAction.Arm && phase == FastestPhase.READY -> Transition(arm(state, context))
            action == FastestAction.Go && phase == FastestPhase.WAIT -> Transition(advance(state))
            action is FastestAction.Tap -> tap(state, action.player)
            action == FastestAction.Next && phase == FastestPhase.RESULT -> Transition(next(state))
            else -> Transition(state)
        }
    }

    private fun arm(state: FastestState, context: ReduceContext): FastestState {
        val signal = signal(state.players, state.level, state.classic, state.signal?.kind, context.random)
        val delay = if (signal.pictures.isEmpty()) context.random.nextLong(1500, 6000) else Beats[state.level]
        return state.copy(phase = FastestPhase.WAIT, signal = signal, step = 0, delayMillis = delay)
    }

    /** The next picture; green once the one that fits is up. */
    private fun advance(state: FastestState): FastestState {
        val last = state.signal?.pictures.orEmpty().lastIndex
        if (last < 0) return state.copy(phase = FastestPhase.GO)
        val step = state.step + 1
        return state.copy(step = step, phase = if (step >= last) FastestPhase.GO else FastestPhase.WAIT)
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
        step = 0,
        round = minOf(state.round + 1, state.totalRounds),
        finished = state.round >= state.totalRounds,
    )

    override fun publicView(state: FastestState) = state

    override fun playerView(state: FastestState, player: PlayerId) = state
}
