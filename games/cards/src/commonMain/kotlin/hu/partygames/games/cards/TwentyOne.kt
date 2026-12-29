package hu.partygames.games.cards

import hu.partygames.core.content.Card
import hu.partygames.core.content.Grade
import hu.partygames.core.content.dealt
import hu.partygames.core.engine.GameDefinition
import hu.partygames.core.engine.GameMeta
import hu.partygames.core.engine.GameView
import hu.partygames.core.engine.ReduceContext
import hu.partygames.core.engine.RuleSchema
import hu.partygames.core.engine.SetupContext
import hu.partygames.core.engine.Transition
import hu.partygames.core.engine.penalties
import hu.partygames.core.model.Player
import hu.partygames.core.model.PlayerId

data class TwentyOneState(
    override val players: List<Player>,
    val ideas: List<Card>,
    /** Rules the group has added, newest last. */
    val houseRules: List<String> = emptyList(),
    val mistakes: Map<PlayerId, Int> = emptyMap(),
    /** Someone just said 21 and is making up a rule. */
    val inventor: Player? = null,
    override val finished: Boolean = false,
) : GameView {
    val idea: Card? get() = ideas.firstOrNull()
}

sealed interface TwentyOneAction {
    data class Mistake(val player: PlayerId) : TwentyOneAction
    data class Reached(val player: PlayerId) : TwentyOneAction
    data object OtherIdea : TwentyOneAction
    data class AddRule(val text: String) : TwentyOneAction
    data object End : TwentyOneAction
}

/** About how many rules a game sees; only for spreading the levels over it. */
private const val IDEAS_A_GAME = 9

/** A companion for counting to 21 out loud: it remembers the rules and the slip-ups. */
class TwentyOne(private val cards: List<Card>) : GameDefinition<TwentyOneState, TwentyOneAction, TwentyOneState> {
    override val meta = GameMeta(id = "twenty-one", minPlayers = 3, maxPlayers = 20)

    override val rules = RuleSchema(listOf(Grade.setting))

    override fun setup(context: SetupContext) =
        TwentyOneState(players = context.players, ideas = cards.dealt(context, IDEAS_A_GAME))

    override fun reduce(
        state: TwentyOneState,
        action: TwentyOneAction,
        context: ReduceContext,
    ): Transition<TwentyOneState> {
        if (state.finished) return Transition(state)
        return when (action) {
            TwentyOneAction.End -> Transition(state.copy(finished = true))

            is TwentyOneAction.Mistake -> Transition(
                state.copy(mistakes = state.mistakes + (action.player to (state.mistakes[action.player] ?: 0) + 1)),
                penalties(listOf(action.player), 1),
            )

            is TwentyOneAction.Reached -> Transition(
                state.copy(inventor = state.players.firstOrNull { it.id == action.player }),
                penalties(listOf(action.player), 2),
            )

            TwentyOneAction.OtherIdea -> Transition(state.copy(ideas = state.ideas.drop(1) + state.ideas.take(1)))

            is TwentyOneAction.AddRule -> Transition(addRule(state, action.text))
        }
    }

    private fun addRule(state: TwentyOneState, text: String) = if (state.inventor == null || text.isBlank()) {
        state
    } else {
        state.copy(houseRules = state.houseRules + text.trim(), inventor = null)
    }

    override fun publicView(state: TwentyOneState) = state

    override fun playerView(state: TwentyOneState, player: PlayerId) = state
}
