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
import hu.partygames.core.engine.nextCard
import hu.partygames.core.engine.penalties
import hu.partygames.core.engine.plusPoints
import hu.partygames.core.model.Player
import hu.partygames.core.model.PlayerId

object ProvocateurRules {
    const val ROUNDS = "rounds"
    const val SECONDS = "seconds"
}

enum class ProvocateurPhase { INTRO, DEBATE, VOTE }

data class ProvocateurState(
    override val players: List<Player>,
    val deck: List<Card>,
    val order: List<Player>,
    val round: Int = 1,
    val totalRounds: Int,
    val seconds: Int,
    val phase: ProvocateurPhase = ProvocateurPhase.INTRO,
    override val scores: Map<PlayerId, Int> = emptyMap(),
    override val finished: Boolean = false,
) : GameView {
    val provocateur: Player get() = order[(round - 1) % order.size]
    val statement: Card? get() = deck.firstOrNull()
}

sealed interface ProvocateurAction {
    data object StartDebate : ProvocateurAction
    data object EndDebate : ProvocateurAction

    /** Who got the most worked up? Null if everybody stayed cool. */
    data class Vote(val workedUp: PlayerId?) : ProvocateurAction
    data object End : ProvocateurAction
}

class Provocateur(private val cards: List<Card>) :
    GameDefinition<ProvocateurState, ProvocateurAction, ProvocateurState>,
    Redraws<ProvocateurState> {
    override fun redraw(state: ProvocateurState, context: ReduceContext) =
        state.copy(deck = state.deck.nextCard()).takeIf { !state.finished && state.phase == ProvocateurPhase.INTRO }

    override val meta = GameMeta(id = "provocateur", minPlayers = 3, maxPlayers = 20)

    override val rules = RuleSchema(
        listOf(
            RuleSetting.Choice(ProvocateurRules.ROUNDS, listOf(3, 6, 10), default = 6),
            RuleSetting.Choice(ProvocateurRules.SECONDS, listOf(60, 90, 120), default = 60),
            Heat.setting,
        ),
    )

    override fun setup(context: SetupContext): ProvocateurState {
        val deck = cards.dealt(context, context.rules.number(ProvocateurRules.ROUNDS))
        return ProvocateurState(
            players = context.players,
            deck = deck,
            order = context.players.shuffled(context.random),
            totalRounds = minOf(context.rules.number(ProvocateurRules.ROUNDS), deck.size),
            seconds = context.rules.number(ProvocateurRules.SECONDS),
            finished = deck.isEmpty(),
        )
    }

    override fun reduce(
        state: ProvocateurState,
        action: ProvocateurAction,
        context: ReduceContext,
    ): Transition<ProvocateurState> {
        if (state.finished) return Transition(state)
        val phase = state.phase
        return when {
            action == ProvocateurAction.End -> Transition(state.copy(finished = true))

            action == ProvocateurAction.StartDebate && phase == ProvocateurPhase.INTRO ->
                Transition(state.copy(phase = ProvocateurPhase.DEBATE))

            action == ProvocateurAction.EndDebate && phase == ProvocateurPhase.DEBATE ->
                Transition(state.copy(phase = ProvocateurPhase.VOTE))

            action is ProvocateurAction.Vote && phase == ProvocateurPhase.VOTE -> vote(state, action.workedUp)

            else -> Transition(state)
        }
    }

    private fun vote(state: ProvocateurState, workedUp: PlayerId?): Transition<ProvocateurState> {
        val rest = state.deck.drop(1)
        val next = state.copy(
            deck = rest,
            round = minOf(state.round + 1, state.totalRounds),
            phase = ProvocateurPhase.INTRO,
            scores = if (workedUp == null) state.scores else state.scores.plusPoints(state.provocateur.id, 1),
            finished = state.round >= state.totalRounds || rest.isEmpty(),
        )
        // A provocation that falls flat costs the provocateur.
        return Transition(next, penalties(listOf(workedUp ?: state.provocateur.id), 2))
    }

    override fun publicView(state: ProvocateurState) = state

    override fun playerView(state: ProvocateurState, player: PlayerId) = state
}
