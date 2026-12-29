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
import hu.partygames.core.engine.toggle
import hu.partygames.core.model.Player
import hu.partygames.core.model.PlayerId
import kotlin.random.Random

object SpinnerRules {
    const val ROUNDS = "rounds"
    const val RULE_LENGTH = "ruleLength"

    /** A [RULE_LENGTH] that does not count rounds: the rule stays until the next one is drawn. */
    const val UNTIL_NEXT = 0
}

/** A temporary rule on screen; [roundsLeft] is [SpinnerRules.UNTIL_NEXT] when the next rule ends it. */
data class ActiveRule(val card: Card, val names: List<String>, val roundsLeft: Int)

data class SpinnerState(
    override val players: List<Player>,
    val deck: List<Card>,
    val round: Int,
    val totalRounds: Int,
    /** Random players who fill the {1}, {2} places of the card. */
    val cast: List<Player>,
    /** How many cards so far have named somebody: it says whose turn it is to act. */
    val named: Int = 0,
    val selected: Set<PlayerId> = emptySet(),
    val activeRules: List<ActiveRule> = emptyList(),
    val ruleLength: Int,
    override val finished: Boolean = false,
) : GameView {
    val card: Card? get() = deck.firstOrNull()
}

sealed interface SpinnerAction {
    data class Toggle(val player: PlayerId) : SpinnerAction
    data object Next : SpinnerAction
    data object Skip : SpinnerAction
    data object End : SpinnerAction
}

/** The host screen dictates the pace: drink-ifs, dares, short rules and lightning rounds. */
class Spinner(private val cards: List<Card>) :
    GameDefinition<SpinnerState, SpinnerAction, SpinnerState>,
    Redraws<SpinnerState> {
    override fun redraw(state: SpinnerState, context: ReduceContext): SpinnerState? {
        if (state.finished || state.deck.size < 2) return null
        return state.copy(deck = state.deck.nextCard(), selected = emptySet())
    }

    override val meta = GameMeta(id = "spinner", minPlayers = 2, maxPlayers = 20)

    override val rules = RuleSchema(
        listOf(
            RuleSetting.Choice(SpinnerRules.ROUNDS, listOf(15, 30, 50), default = 30),
            RuleSetting.Choice(SpinnerRules.RULE_LENGTH, listOf(2, 3, 5, SpinnerRules.UNTIL_NEXT), default = 3),
            Heat.setting,
        ),
    )

    override fun setup(context: SetupContext): SpinnerState {
        val deck = cards.dealt(context, context.rules.number(SpinnerRules.ROUNDS))
        return SpinnerState(
            players = context.players,
            deck = deck,
            round = 1,
            totalRounds = minOf(context.rules.number(SpinnerRules.ROUNDS), deck.size),
            cast = cast(context.players, 0, context.random),
            ruleLength = context.rules.number(SpinnerRules.RULE_LENGTH),
            finished = deck.isEmpty(),
        )
    }

    override fun reduce(state: SpinnerState, action: SpinnerAction, context: ReduceContext): Transition<SpinnerState> {
        if (state.finished) return Transition(state)
        return when (action) {
            is SpinnerAction.Toggle -> Transition(state.copy(selected = state.selected.toggle(action.player)))

            SpinnerAction.Next -> next(state, context)

            SpinnerAction.Skip -> Transition(
                state.copy(deck = state.deck.drop(1), selected = emptySet(), finished = state.deck.size <= 1),
            )

            SpinnerAction.End -> Transition(state.copy(finished = true))
        }
    }

    private val Card.namesSomebody: Boolean get() = "{1" in text.hu

    /** The one who has to act goes round the table; the others on the card are drawn. */
    private fun cast(players: List<Player>, turn: Int, random: Random): List<Player> {
        val actor = players[turn % players.size]
        return listOf(actor) + (players - actor).shuffled(random)
    }

    private fun next(state: SpinnerState, context: ReduceContext): Transition<SpinnerState> {
        val card = state.card ?: return Transition(state.copy(finished = true))
        val isRule = "rule" in card.tags
        val older = if (state.ruleLength == SpinnerRules.UNTIL_NEXT) {
            if (isRule) emptyList() else state.activeRules
        } else {
            state.activeRules.map { it.copy(roundsLeft = it.roundsLeft - 1) }.filter { it.roundsLeft > 0 }
        }
        val started = if (isRule) {
            listOf(ActiveRule(card, state.cast.map { it.name }, state.ruleLength))
        } else {
            emptyList()
        }
        val rest = state.deck.drop(1)
        // Only a card with a name on it uses up a turn, so the names really alternate.
        val named = state.named + if (card.namesSomebody) 1 else 0
        val next = state.copy(
            named = named,
            deck = rest,
            round = minOf(state.round + 1, state.totalRounds),
            cast = cast(state.players, named, context.random),
            selected = emptySet(),
            activeRules = older + started,
            finished = state.round >= state.totalRounds || rest.isEmpty(),
        )
        return Transition(next, penalties(state.selected, 2))
    }

    override fun publicView(state: SpinnerState) = state

    override fun playerView(state: SpinnerState, player: PlayerId) = state
}
