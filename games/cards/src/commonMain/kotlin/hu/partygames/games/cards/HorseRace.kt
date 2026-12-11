package hu.partygames.games.cards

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

object HorseRules {
    const val LENGTH = "length"
    const val SETBACKS = "setbacks"
}

enum class RacePhase { BETTING, RACING, FINISH }

data class Bet(val suit: Int, val sips: Int)

data class RaceState(
    override val players: List<Player>,
    val deck: List<PlayingCard>,
    val length: Int,
    /** Side cards that push a horse back, one per step of the track; empty when switched off. */
    val setbacks: List<PlayingCard>,
    val bets: Map<PlayerId, Bet> = emptyMap(),
    val positions: List<Int> = List(4) { 0 },
    val revealed: Int = 0,
    val card: PlayingCard? = null,
    val setback: PlayingCard? = null,
    val phase: RacePhase = RacePhase.BETTING,
    override val scores: Map<PlayerId, Int> = emptyMap(),
    override val finished: Boolean = false,
) : GameView {
    val bettor: Player? get() = players.getOrNull(bets.size)
    val winner: Int? get() = positions.indexOfFirst { it >= length }.takeIf { it >= 0 }
}

sealed interface RaceAction {
    data class Place(val suit: Int, val sips: Int) : RaceAction
    data object Draw : RaceAction
    data object Next : RaceAction
    data object End : RaceAction
}

/** Everyone bets sips on a suit; cards move the four aces along the track. */
class HorseRace : GameDefinition<RaceState, RaceAction, RaceState> {
    override val meta = GameMeta(id = "horse-race", minPlayers = 2, maxPlayers = 20)

    override val rules = RuleSchema(
        listOf(
            RuleSetting.Choice(HorseRules.LENGTH, listOf(5, 7, 9), default = 7),
            RuleSetting.Toggle(HorseRules.SETBACKS, enabledByDefault = true),
        ),
    )

    override fun setup(context: SetupContext): RaceState {
        val deck = deckWithoutAces(context.random)
        val length = context.rules.number(HorseRules.LENGTH)
        val sides = if (context.rules.flag(HorseRules.SETBACKS)) length - 1 else 0
        return RaceState(
            players = context.players,
            deck = deck.drop(sides),
            setbacks = deck.take(sides),
            length = length,
        )
    }

    private fun deckWithoutAces(random: kotlin.random.Random) =
        (2..13).flatMap { rank -> (0..3).map { PlayingCard(rank, it) } }.shuffled(random)

    override fun reduce(state: RaceState, action: RaceAction, context: ReduceContext): Transition<RaceState> {
        if (state.finished) return Transition(state)
        return when {
            action == RaceAction.End -> Transition(state.copy(finished = true))
            action is RaceAction.Place && state.phase == RacePhase.BETTING -> Transition(place(state, action))
            action == RaceAction.Draw && state.phase == RacePhase.RACING -> draw(state, context)
            action == RaceAction.Next && state.phase == RacePhase.FINISH -> Transition(state.copy(finished = true))
            else -> Transition(state)
        }
    }

    private fun place(state: RaceState, action: RaceAction.Place): RaceState {
        val bettor = state.bettor
        if (bettor == null || action.suit !in 0..3 || action.sips !in 1..5) return state
        val bets = state.bets + (bettor.id to Bet(action.suit, action.sips))
        return state.copy(bets = bets, phase = if (bets.size == state.players.size) RacePhase.RACING else state.phase)
    }

    private fun draw(state: RaceState, context: ReduceContext): Transition<RaceState> {
        val deck = state.deck.ifEmpty { deckWithoutAces(context.random) }
        val card = deck.first()
        val moved = state.positions.moved(card.suit, 1)
        // When every horse has passed a step, its side card is turned and one horse falls back.
        val turn = state.revealed < state.setbacks.size && moved.min() > state.revealed
        val setback = if (turn) state.setbacks[state.revealed] else null
        val next = state.copy(
            deck = deck.drop(1),
            card = card,
            setback = setback,
            revealed = if (turn) state.revealed + 1 else state.revealed,
            positions = if (setback == null) moved else moved.moved(setback.suit, -1),
        )
        return if (next.winner == null) Transition(next) else finish(next)
    }

    private fun List<Int>.moved(horse: Int, by: Int) =
        mapIndexed { index, position -> if (index == horse) (position + by).coerceAtLeast(0) else position }

    /** Losers drink their bet; winners score it and hand out twice as much. */
    private fun finish(state: RaceState): Transition<RaceState> {
        val winner = state.winner
        var scores = state.scores
        val effects = state.bets.flatMap { (id, bet) ->
            if (bet.suit == winner) {
                scores = scores.plusPoints(id, bet.sips)
                emptyList()
            } else {
                penalties(listOf(id), bet.sips)
            }
        }
        return Transition(state.copy(phase = RacePhase.FINISH, scores = scores), effects)
    }

    override fun publicView(state: RaceState) = state

    override fun playerView(state: RaceState, player: PlayerId) = state
}
