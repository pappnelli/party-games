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

object RiddleRules {
    const val ROUNDS = "rounds"

    /** 0 mixes everything; n takes only the n-th pack. */
    const val PACK = "pack"
}

enum class RiddlePhase { PASS, SHOW, SOLVE }

data class RiddleState(
    override val players: List<Player>,
    val deck: List<Card>,
    /** With a performer, one player sees the card and acts it out (hums it). */
    val hasPerformer: Boolean,
    val turn: Int = 0,
    val totalTurns: Int,
    val phase: RiddlePhase,
    override val scores: Map<PlayerId, Int> = emptyMap(),
    override val finished: Boolean = false,
) : GameView {
    val card: Card? get() = deck.firstOrNull()
    val performer: Player get() = players[turn % players.size]
}

sealed interface RiddleAction {
    data object Show : RiddleAction
    data object Solve : RiddleAction

    /** Who got it first; null if nobody did. */
    data class Solved(val player: PlayerId?) : RiddleAction
    data object End : RiddleAction
}

/** A card to be guessed: a hummed song or an emoji puzzle. */
class Riddle(
    private val id: String,
    private val cards: List<Card>,
    private val hasPerformer: Boolean,
    private val packs: List<String> = emptyList(),
) : GameDefinition<RiddleState, RiddleAction, RiddleState>,
    Redraws<RiddleState> {
    override fun redraw(state: RiddleState, context: ReduceContext) =
        state.copy(deck = state.deck.nextCard()).takeIf { !state.finished && state.phase != RiddlePhase.SOLVE }

    override val meta = GameMeta(id = id, minPlayers = if (hasPerformer) 3 else 2, maxPlayers = 20)

    override val rules = RuleSchema(
        listOfNotNull(
            RuleSetting.Choice(RiddleRules.ROUNDS, listOf(5, 10, 15), default = 10),
            RuleSetting.Choice(RiddleRules.PACK, (0..packs.size).toList(), default = 0).takeIf { packs.isNotEmpty() },
            Grade.setting,
        ),
    )

    private val first = if (hasPerformer) RiddlePhase.PASS else RiddlePhase.SHOW

    override fun setup(context: SetupContext): RiddleState {
        val pack = if (packs.isEmpty()) null else packs.getOrNull(context.rules.number(RiddleRules.PACK) - 1)
        val deck = cards.filter { pack == null || pack in it.tags }
            .dealt(context, context.rules.number(RiddleRules.ROUNDS))
        return RiddleState(
            players = context.players,
            deck = deck,
            hasPerformer = hasPerformer,
            totalTurns = minOf(context.rules.number(RiddleRules.ROUNDS), deck.size),
            phase = first,
            finished = deck.isEmpty(),
        )
    }

    override fun reduce(state: RiddleState, action: RiddleAction, context: ReduceContext): Transition<RiddleState> {
        if (state.finished) return Transition(state)
        val phase = state.phase
        return when {
            action == RiddleAction.End -> Transition(state.copy(finished = true))

            action == RiddleAction.Show && phase == RiddlePhase.PASS ->
                Transition(state.copy(phase = RiddlePhase.SHOW))

            action == RiddleAction.Solve && phase == RiddlePhase.SHOW ->
                Transition(state.copy(phase = RiddlePhase.SOLVE))

            action is RiddleAction.Solved && phase == RiddlePhase.SOLVE -> solved(state, action.player)

            else -> Transition(state)
        }
    }

    private fun solved(state: RiddleState, solver: PlayerId?): Transition<RiddleState> {
        var scores = state.scores
        if (solver != null) {
            scores = scores.plusPoints(solver, 1)
            if (state.hasPerformer) scores = scores.plusPoints(state.performer.id, 1)
        }
        val next = state.copy(
            deck = state.deck.drop(1),
            turn = state.turn + 1,
            phase = first,
            scores = scores,
            finished = state.turn + 1 >= state.totalTurns,
        )
        val failed = solver == null && state.hasPerformer
        return Transition(next, if (failed) penalties(listOf(state.performer.id), 1) else emptyList())
    }

    override fun publicView(state: RiddleState) = state

    override fun playerView(state: RiddleState, player: PlayerId) = state
}
