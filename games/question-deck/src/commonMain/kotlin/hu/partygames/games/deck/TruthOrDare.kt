package hu.partygames.games.deck

import hu.partygames.core.content.Card
import hu.partygames.core.content.Heat
import hu.partygames.core.content.dealt
import hu.partygames.core.engine.GameDefinition
import hu.partygames.core.engine.GameMeta
import hu.partygames.core.engine.GameView
import hu.partygames.core.engine.Redraws
import hu.partygames.core.engine.ReduceContext
import hu.partygames.core.engine.RuleSchema
import hu.partygames.core.engine.RuleSetting
import hu.partygames.core.engine.SetupContext
import hu.partygames.core.engine.Transition
import hu.partygames.core.engine.penalties
import hu.partygames.core.engine.plusPoints
import hu.partygames.core.model.Player
import hu.partygames.core.model.PlayerId

object TruthOrDareRules {
    const val ROUNDS = "rounds"
}

data class TruthOrDareState(
    override val players: List<Player>,
    val truths: List<Card>,
    val dares: List<Card>,
    val turn: Int = 0,
    val totalTurns: Int,
    val chosenTruth: Boolean? = null,
    override val scores: Map<PlayerId, Int> = emptyMap(),
    override val finished: Boolean = false,
) : GameView {
    val current: Player get() = players[turn % players.size]
    val card: Card? get() = chosenTruth?.let { if (it) truths.firstOrNull() else dares.firstOrNull() }
}

sealed interface TruthOrDareAction {
    data class Choose(val truth: Boolean) : TruthOrDareAction
    data object Done : TruthOrDareAction
    data object Refuse : TruthOrDareAction
    data object Skip : TruthOrDareAction
    data object End : TruthOrDareAction
}

class TruthOrDare(private val cards: List<Card>) :
    GameDefinition<TruthOrDareState, TruthOrDareAction, TruthOrDareState>,
    Redraws<TruthOrDareState> {
    override fun redraw(state: TruthOrDareState, context: ReduceContext): TruthOrDareState? {
        val pile = if (state.chosenTruth == true) state.truths else state.dares
        return if (state.finished || state.card == null || pile.size < 2) null else discard(state)
    }

    override val meta = GameMeta(id = "truth-or-dare", minPlayers = 2, maxPlayers = 20)

    override val rules = RuleSchema(
        listOf(RuleSetting.Choice(TruthOrDareRules.ROUNDS, listOf(1, 3, 5), default = 3), Heat.setting),
    )

    override fun setup(context: SetupContext): TruthOrDareState {
        val turns = context.players.size * context.rules.number(TruthOrDareRules.ROUNDS)
        val (truths, dares) = cards.partition { "truth" in it.tags }.toList().map { pile ->
            // About half of the turns go to each pile.
            pile.dealt(context, (turns + 1) / 2)
        }
        return TruthOrDareState(
            players = context.players,
            truths = truths,
            dares = dares,
            totalTurns = turns,
            finished = truths.isEmpty() || dares.isEmpty(),
        )
    }

    override fun reduce(
        state: TruthOrDareState,
        action: TruthOrDareAction,
        context: ReduceContext,
    ): Transition<TruthOrDareState> {
        if (state.finished) return Transition(state)
        val answering = state.card != null
        return when {
            action == TruthOrDareAction.End -> Transition(state.copy(finished = true))

            action is TruthOrDareAction.Choose && !answering -> Transition(state.copy(chosenTruth = action.truth))

            action == TruthOrDareAction.Done && answering ->
                Transition(nextTurn(state).copy(scores = state.scores.plusPoints(state.current.id, 1)))

            action == TruthOrDareAction.Refuse && answering ->
                Transition(nextTurn(state), penalties(listOf(state.current.id), 3))

            action == TruthOrDareAction.Skip -> Transition(discard(state))

            else -> Transition(state)
        }
    }

    /** Moves the shown card to the bottom of its pile. */
    private fun discard(state: TruthOrDareState): TruthOrDareState = when (state.chosenTruth) {
        true -> state.copy(truths = state.truths.drop(1) + state.truths.take(1))
        false -> state.copy(dares = state.dares.drop(1) + state.dares.take(1))
        null -> state
    }

    private fun nextTurn(state: TruthOrDareState) = discard(state).copy(
        turn = state.turn + 1,
        chosenTruth = null,
        finished = state.turn + 1 >= state.totalTurns,
    )

    override fun publicView(state: TruthOrDareState) = state

    override fun playerView(state: TruthOrDareState, player: PlayerId) = state
}
