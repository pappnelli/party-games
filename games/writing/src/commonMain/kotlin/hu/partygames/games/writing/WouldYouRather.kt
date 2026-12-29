package hu.partygames.games.writing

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
import hu.partygames.core.model.Player
import hu.partygames.core.model.PlayerId

object RatherRules {
    const val ROUNDS = "rounds"
    const val ANONYMOUS = "anonymous"
}

enum class RatherPhase { PASS, CHOOSE, RESULT }

/** A card reads "option A|option B". */
data class RatherState(
    override val players: List<Player>,
    val deck: List<Card>,
    val voter: Int = 0,
    /** True: voted for the first option. */
    val votes: Map<PlayerId, Boolean> = emptyMap(),
    val anonymous: Boolean,
    val round: Int = 1,
    val totalRounds: Int,
    val phase: RatherPhase = RatherPhase.PASS,
    override val finished: Boolean = false,
) : GameView {
    val card: Card? get() = deck.firstOrNull()
    val first: Int get() = votes.values.count { it }
    val second: Int get() = votes.size - first
}

sealed interface RatherAction {
    data object Start : RatherAction
    data class Choose(val first: Boolean) : RatherAction
    data object Next : RatherAction
    data object End : RatherAction
}

class WouldYouRather(private val cards: List<Card>) :
    GameDefinition<RatherState, RatherAction, RatherState>,
    Redraws<RatherState> {
    override fun redraw(state: RatherState, context: ReduceContext) = state.copy(deck = state.deck.nextCard()).takeIf {
        !state.finished && state.phase != RatherPhase.RESULT &&
            state.votes.isEmpty()
    }

    override val meta = GameMeta(id = "would-you-rather", minPlayers = 3, maxPlayers = 20)

    override val rules = RuleSchema(
        listOf(
            RuleSetting.Choice(RatherRules.ROUNDS, listOf(5, 10, 15), default = 5),
            RuleSetting.Toggle(RatherRules.ANONYMOUS, enabledByDefault = false),
            Heat.setting,
        ),
    )

    override fun setup(context: SetupContext): RatherState {
        val deck = cards.dealt(context, context.rules.number(RatherRules.ROUNDS))
        return RatherState(
            players = context.players,
            deck = deck,
            anonymous = context.rules.flag(RatherRules.ANONYMOUS),
            totalRounds = minOf(context.rules.number(RatherRules.ROUNDS), deck.size),
            finished = deck.isEmpty(),
        )
    }

    override fun reduce(state: RatherState, action: RatherAction, context: ReduceContext): Transition<RatherState> {
        if (state.finished) return Transition(state)
        val phase = state.phase
        return when {
            action == RatherAction.End -> Transition(state.copy(finished = true))

            action == RatherAction.Start && phase == RatherPhase.PASS ->
                Transition(state.copy(phase = RatherPhase.CHOOSE))

            action is RatherAction.Choose && phase == RatherPhase.CHOOSE -> choose(state, action.first)

            action == RatherAction.Next && phase == RatherPhase.RESULT -> Transition(next(state))

            else -> Transition(state)
        }
    }

    private fun choose(state: RatherState, first: Boolean): Transition<RatherState> {
        val votes = state.votes + (state.players[state.voter].id to first)
        if (votes.size < state.players.size) {
            return Transition(state.copy(votes = votes, voter = state.voter + 1, phase = RatherPhase.PASS))
        }
        val result = state.copy(votes = votes, phase = RatherPhase.RESULT)
        // The minority pays; a tie costs nothing.
        val minority = if (result.first == result.second) null else result.first < result.second
        return Transition(result, penalties(votes.filterValues { it == minority }.keys, 1))
    }

    private fun next(state: RatherState): RatherState {
        val rest = state.deck.drop(1)
        return state.copy(
            deck = rest,
            voter = 0,
            votes = emptyMap(),
            phase = RatherPhase.PASS,
            round = minOf(state.round + 1, state.totalRounds),
            finished = state.round >= state.totalRounds || rest.isEmpty(),
        )
    }

    /** Votes stay secret until everyone has voted. */
    override fun publicView(state: RatherState) =
        if (state.phase == RatherPhase.RESULT) state else state.copy(votes = emptyMap())

    override fun playerView(state: RatherState, player: PlayerId) = publicView(state)
}
