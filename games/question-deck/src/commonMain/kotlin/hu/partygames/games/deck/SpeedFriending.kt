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
import hu.partygames.core.model.Player
import hu.partygames.core.model.PlayerId

object SpeedFriendingRules {
    const val ROUNDS = "rounds"
    const val SECONDS = "seconds"
}

data class FriendingState(
    override val players: List<Player>,
    val deck: List<Card>,
    /** Seating order that rotates between rounds. */
    val circle: List<Player>,
    val seconds: Int,
    val round: Int = 1,
    val totalRounds: Int,
    val talking: Boolean = false,
    override val finished: Boolean = false,
) : GameView {
    val question: Card? get() = deck.firstOrNull()

    /** Round-robin pairs; with an odd number of people the last pair becomes a trio. */
    val groups: List<List<Player>>
        get() {
            val half = circle.size / 2
            val pairs = (0 until half).map { listOf(circle[it], circle[circle.size - 1 - it]) }
            return if (circle.size % 2 == 0) pairs else pairs.dropLast(1) + listOf(pairs.last() + circle[half])
        }
}

sealed interface FriendingAction {
    data object Start : FriendingAction
    data object Next : FriendingAction
    data object End : FriendingAction
}

class SpeedFriending(private val cards: List<Card>) :
    GameDefinition<FriendingState, FriendingAction, FriendingState>,
    Redraws<FriendingState> {
    override fun redraw(state: FriendingState, context: ReduceContext) =
        state.copy(deck = state.deck.nextCard()).takeIf { !state.finished && !state.talking }

    override val meta = GameMeta(id = "speed-friending", minPlayers = 4, maxPlayers = 20)

    override val rules = RuleSchema(
        listOf(
            RuleSetting.Choice(SpeedFriendingRules.SECONDS, listOf(120, 180, 300), default = 180),
            RuleSetting.Choice(SpeedFriendingRules.ROUNDS, listOf(3, 5, 8), default = 5),
            Heat.setting,
        ),
    )

    override fun setup(context: SetupContext): FriendingState {
        val deck = cards.dealt(context, context.rules.number(SpeedFriendingRules.ROUNDS))
        return FriendingState(
            players = context.players,
            deck = deck,
            circle = context.players.shuffled(context.random),
            seconds = context.rules.number(SpeedFriendingRules.SECONDS),
            totalRounds = minOf(context.rules.number(SpeedFriendingRules.ROUNDS), deck.size),
            finished = deck.isEmpty(),
        )
    }

    override fun reduce(
        state: FriendingState,
        action: FriendingAction,
        context: ReduceContext,
    ): Transition<FriendingState> {
        if (state.finished) return Transition(state)
        return Transition(
            when (action) {
                FriendingAction.Start -> state.copy(talking = true)
                FriendingAction.Next -> next(state)
                FriendingAction.End -> state.copy(finished = true)
            },
        )
    }

    private fun next(state: FriendingState): FriendingState {
        val rest = state.deck.drop(1)
        // One person stays put and everyone else moves one seat along.
        val circle = state.circle
        val rotated = listOf(circle.first(), circle.last()) + circle.subList(1, circle.size - 1)
        return state.copy(
            deck = rest,
            circle = rotated,
            talking = false,
            round = minOf(state.round + 1, state.totalRounds),
            finished = state.round >= state.totalRounds || rest.isEmpty(),
        )
    }

    override fun publicView(state: FriendingState) = state

    override fun playerView(state: FriendingState, player: PlayerId) = state
}
