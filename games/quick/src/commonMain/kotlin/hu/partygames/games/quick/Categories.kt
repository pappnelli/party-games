package hu.partygames.games.quick

import hu.partygames.core.content.Card
import hu.partygames.core.content.Grade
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

object CategoriesRules {
    const val ROUNDS = "rounds"
    const val SECONDS = "seconds"
}

enum class CategoriesPhase { READY, PLAYING, ROUND_OVER }

data class CategoriesState(
    override val players: List<Player>,
    val deck: List<Card>,
    /** Players still in the round; the first one is next to speak. */
    val alive: List<Player>,
    val turn: Int = 0,
    val round: Int = 1,
    val totalRounds: Int,
    /** Thinking time per turn; 0 means no limit. */
    val seconds: Int,
    val phase: CategoriesPhase = CategoriesPhase.READY,
    override val scores: Map<PlayerId, Int> = emptyMap(),
    override val finished: Boolean = false,
) : GameView {
    val current: Player get() = alive.first()
    val topic: Card? get() = deck.firstOrNull()
}

sealed interface CategoriesAction {
    data object Start : CategoriesAction
    data object Said : CategoriesAction

    /** Stuck, too slow or repeated a word. */
    data object Out : CategoriesAction
    data object Next : CategoriesAction
    data object End : CategoriesAction
}

class Categories(private val cards: List<Card>) :
    GameDefinition<CategoriesState, CategoriesAction, CategoriesState>,
    Redraws<CategoriesState> {
    override fun redraw(state: CategoriesState, context: ReduceContext) =
        state.copy(deck = state.deck.nextCard()).takeIf { !state.finished && state.phase == CategoriesPhase.READY }

    override val meta = GameMeta(id = "categories", minPlayers = 2, maxPlayers = 20)

    override val rules = RuleSchema(
        listOf(
            RuleSetting.Choice(CategoriesRules.SECONDS, listOf(0, 5, 10), default = 10),
            RuleSetting.Choice(CategoriesRules.ROUNDS, listOf(3, 5, 10), default = 5),
            Grade.setting,
        ),
    )

    override fun setup(context: SetupContext): CategoriesState {
        val deck = cards.dealt(context, context.rules.number(CategoriesRules.ROUNDS))
        return CategoriesState(
            players = context.players,
            deck = deck,
            alive = context.players.shuffled(context.random),
            totalRounds = minOf(context.rules.number(CategoriesRules.ROUNDS), deck.size),
            seconds = context.rules.number(CategoriesRules.SECONDS),
            finished = deck.isEmpty(),
        )
    }

    override fun reduce(
        state: CategoriesState,
        action: CategoriesAction,
        context: ReduceContext,
    ): Transition<CategoriesState> {
        if (state.finished) return Transition(state)
        val playing = state.phase == CategoriesPhase.PLAYING
        return when {
            action == CategoriesAction.End -> Transition(state.copy(finished = true))

            action == CategoriesAction.Start && state.phase == CategoriesPhase.READY ->
                Transition(state.copy(phase = CategoriesPhase.PLAYING))

            action == CategoriesAction.Said && playing ->
                Transition(state.copy(alive = state.alive.drop(1) + state.current, turn = state.turn + 1))

            action == CategoriesAction.Out && playing -> out(state)

            action == CategoriesAction.Next && state.phase == CategoriesPhase.ROUND_OVER -> Transition(next(state))

            else -> Transition(state)
        }
    }

    private fun out(state: CategoriesState): Transition<CategoriesState> {
        val left = state.alive.drop(1)
        val won = left.size == 1
        val next = state.copy(
            alive = left,
            turn = state.turn + 1,
            phase = if (won) CategoriesPhase.ROUND_OVER else state.phase,
            scores = if (won) state.scores.plusPoints(left.single().id, 1) else state.scores,
        )
        return Transition(next, penalties(listOf(state.current.id), 2))
    }

    /** The winner of the last round starts the next one. */
    private fun next(state: CategoriesState): CategoriesState {
        val rest = state.deck.drop(1)
        val winner = state.players.indexOfFirst { it.id == state.current.id }
        return state.copy(
            deck = rest,
            alive = state.players.drop(winner) + state.players.take(winner),
            phase = CategoriesPhase.READY,
            round = minOf(state.round + 1, state.totalRounds),
            finished = state.round >= state.totalRounds || rest.isEmpty(),
        )
    }

    override fun publicView(state: CategoriesState) = state

    override fun playerView(state: CategoriesState, player: PlayerId) = state
}
