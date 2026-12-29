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

object ParanoiaRules {
    const val ROUNDS = "rounds"
}

enum class ParanoiaPhase { PASS, SECRET, COIN, RESULT }

data class ParanoiaState(
    override val players: List<Player>,
    val deck: List<Card>,
    val asker: Player,
    val phase: ParanoiaPhase = ParanoiaPhase.PASS,
    val named: Player? = null,
    val revealed: Boolean = false,
    val round: Int = 1,
    val totalRounds: Int,
    override val finished: Boolean = false,
) : GameView {
    val question: Card? get() = deck.firstOrNull()
}

sealed interface ParanoiaAction {
    data object ShowQuestion : ParanoiaAction
    data class Name(val player: PlayerId) : ParanoiaAction
    data object FlipCoin : ParanoiaAction
    data object PayToKnow : ParanoiaAction
    data object Next : ParanoiaAction
    data object End : ParanoiaAction
}

/** A whispered question: everyone hears the answer, only a coin decides if they hear the question. */
class Paranoia(private val cards: List<Card>) :
    GameDefinition<ParanoiaState, ParanoiaAction, ParanoiaState>,
    Redraws<ParanoiaState> {
    override fun redraw(state: ParanoiaState, context: ReduceContext) =
        state.copy(deck = state.deck.nextCard()).takeIf { !state.finished && state.phase <= ParanoiaPhase.SECRET }

    override val meta = GameMeta(id = "paranoia", minPlayers = 3, maxPlayers = 20)

    override val rules = RuleSchema(
        listOf(RuleSetting.Choice(ParanoiaRules.ROUNDS, listOf(6, 12, 24), default = 12), Heat.setting),
    )

    override fun setup(context: SetupContext): ParanoiaState {
        val deck = cards.dealt(context, context.rules.number(ParanoiaRules.ROUNDS))
        return ParanoiaState(
            players = context.players,
            deck = deck,
            asker = context.players.random(context.random),
            totalRounds = minOf(context.rules.number(ParanoiaRules.ROUNDS), deck.size),
            finished = deck.isEmpty(),
        )
    }

    // A flat table of "this action in this phase"; splitting it would only hide the rules.
    @Suppress("CyclomaticComplexMethod")
    override fun reduce(
        state: ParanoiaState,
        action: ParanoiaAction,
        context: ReduceContext,
    ): Transition<ParanoiaState> {
        if (state.finished) return Transition(state)
        val phase = state.phase
        return when {
            action == ParanoiaAction.End -> Transition(state.copy(finished = true))

            action == ParanoiaAction.ShowQuestion && phase == ParanoiaPhase.PASS ->
                Transition(state.copy(phase = ParanoiaPhase.SECRET))

            action is ParanoiaAction.Name && phase == ParanoiaPhase.SECRET -> Transition(name(state, action.player))

            action == ParanoiaAction.FlipCoin && phase == ParanoiaPhase.COIN ->
                Transition(state.copy(revealed = context.random.nextBoolean(), phase = ParanoiaPhase.RESULT))

            action == ParanoiaAction.PayToKnow && phase == ParanoiaPhase.RESULT && !state.revealed ->
                Transition(state.copy(revealed = true), penalties(listOfNotNull(state.named?.id), 2))

            action == ParanoiaAction.Next && phase == ParanoiaPhase.RESULT -> Transition(next(state))

            else -> Transition(state)
        }
    }

    private fun name(state: ParanoiaState, id: PlayerId): ParanoiaState {
        val named = state.players.firstOrNull { it.id == id && it.id != state.asker.id } ?: return state
        return state.copy(named = named, phase = ParanoiaPhase.COIN)
    }

    private fun next(state: ParanoiaState): ParanoiaState {
        val rest = state.deck.drop(1)
        return state.copy(
            deck = rest,
            asker = state.named ?: state.asker,
            named = null,
            revealed = false,
            phase = ParanoiaPhase.PASS,
            round = minOf(state.round + 1, state.totalRounds),
            finished = state.round >= state.totalRounds || rest.isEmpty(),
        )
    }

    // The question is only visible to the asker, or to everyone once revealed.
    override fun publicView(state: ParanoiaState) =
        if (state.phase == ParanoiaPhase.SECRET || state.revealed) state else state.copy(deck = emptyList())

    override fun playerView(state: ParanoiaState, player: PlayerId) =
        if (player == state.asker.id) state else publicView(state)
}
