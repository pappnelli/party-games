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
import hu.partygames.core.engine.toggle
import hu.partygames.core.model.Player
import hu.partygames.core.model.PlayerId

object BusRules {
    const val ROWS = "rows"
    const val BUS = "bus"
}

enum class BusPhase { GUESS, ANSWER, PYRAMID, BUS, ARRIVED }

/** The four guesses of the first round, and the bus ride's higher or lower. */
enum class BusGuess { RED, BLACK, HIGHER, LOWER, INSIDE, OUTSIDE, SPADES, HEARTS, DIAMONDS, CLUBS }

/** Aces are high. */
val PlayingCard.value: Int get() = if (rank == 1) 14 else rank

private val PlayingCard.red: Boolean get() = suit == 1 || suit == 2

data class BusState(
    override val players: List<Player>,
    val deck: List<PlayingCard>,
    val hands: Map<PlayerId, List<PlayingCard>> = emptyMap(),
    val turn: Int = 0,
    /** 0..3: which of the four guesses is being asked. */
    val question: Int = 0,
    val card: PlayingCard? = null,
    val correct: Boolean = false,
    /** Players chosen to drink. */
    val selected: Set<PlayerId> = emptySet(),
    /** Number of cards per pyramid row, bottom row first, flattened to a row value per card. */
    val pyramid: List<Int>,
    val step: Int = 0,
    val rider: Player? = null,
    val busLength: Int,
    val streak: Int = 0,
    val falls: Int = 0,
    val phase: BusPhase = BusPhase.GUESS,
    override val finished: Boolean = false,
) : GameView {
    val player: Player get() = players[turn]
    val rowValue: Int get() = pyramid.getOrElse(step - 1) { 0 }

    /** Who holds a card of the rank just turned up in the pyramid. */
    val matching: Map<Player, Int>
        get() = players.associateWith { player -> hands[player.id].orEmpty().count { it.rank == card?.rank } }
            .filterValues { it > 0 }
}

sealed interface BusAction {
    data class Guess(val guess: BusGuess) : BusAction
    data class Toggle(val player: PlayerId) : BusAction
    data object Next : BusAction
    data object End : BusAction
}

// One function per stage of the game.
@Suppress("TooManyFunctions")
class Bus : GameDefinition<BusState, BusAction, BusState> {
    override val meta = GameMeta(id = "bus", minPlayers = 2, maxPlayers = 8)

    override val rules = RuleSchema(
        listOf(
            RuleSetting.Choice(BusRules.ROWS, listOf(3, 4, 5), default = 4),
            RuleSetting.Choice(BusRules.BUS, listOf(3, 5, 7), default = 5),
        ),
    )

    override fun setup(context: SetupContext): BusState {
        val rows = context.rules.number(BusRules.ROWS)
        return BusState(
            players = context.players,
            deck = freshDeck(context.random),
            pyramid = (1..rows).flatMap { value -> List(rows - value + 1) { value } },
            busLength = context.rules.number(BusRules.BUS),
        )
    }

    private fun freshDeck(random: kotlin.random.Random) =
        (1..13).flatMap { rank -> (0..3).map { PlayingCard(rank, it) } }.shuffled(random)

    override fun reduce(state: BusState, action: BusAction, context: ReduceContext): Transition<BusState> {
        if (state.finished) return Transition(state)
        // The deck is refilled whenever it runs low, so a long ride never stops.
        val ready = if (state.deck.isEmpty()) state.copy(deck = freshDeck(context.random)) else state
        return when (action) {
            BusAction.End -> Transition(state.copy(finished = true))
            is BusAction.Guess -> guess(ready, action.guess)
            is BusAction.Toggle -> Transition(ready.copy(selected = ready.selected.toggle(action.player)))
            BusAction.Next -> next(ready)
        }
    }

    private fun guess(state: BusState, guess: BusGuess): Transition<BusState> = when (state.phase) {
        BusPhase.GUESS -> firstRound(state, guess)
        BusPhase.BUS -> ride(state, guess)
        else -> Transition(state)
    }

    private fun firstRound(state: BusState, guess: BusGuess): Transition<BusState> {
        val card = state.deck.first()
        val hand = state.hands[state.player.id].orEmpty()
        val allowed = when (state.question) {
            0 -> listOf(BusGuess.RED, BusGuess.BLACK)
            1 -> listOf(BusGuess.HIGHER, BusGuess.LOWER)
            2 -> listOf(BusGuess.INSIDE, BusGuess.OUTSIDE)
            else -> listOf(BusGuess.SPADES, BusGuess.HEARTS, BusGuess.DIAMONDS, BusGuess.CLUBS)
        }
        if (guess !in allowed) return Transition(state)
        val correct = isRight(guess, card, hand)
        val next = state.copy(
            deck = state.deck.drop(1),
            hands = state.hands + (state.player.id to hand + card),
            card = card,
            correct = correct,
            phase = BusPhase.ANSWER,
        )
        return Transition(next, if (correct) emptyList() else penalties(listOf(state.player.id), state.question + 1))
    }

    private fun isRight(guess: BusGuess, card: PlayingCard, hand: List<PlayingCard>): Boolean {
        val values = hand.map { it.value }
        return when (guess) {
            BusGuess.RED -> card.red
            BusGuess.BLACK -> !card.red
            BusGuess.HIGHER -> card.value > values.last()
            BusGuess.LOWER -> card.value < values.last()
            BusGuess.INSIDE -> card.value > values.take(2).min() && card.value < values.take(2).max()
            BusGuess.OUTSIDE -> card.value < values.take(2).min() || card.value > values.take(2).max()
            else -> card.suit == guess.ordinal - BusGuess.SPADES.ordinal
        }
    }

    private fun next(state: BusState): Transition<BusState> = when (state.phase) {
        BusPhase.ANSWER -> Transition(nextGuess(state), penalties(state.selected, state.question + 1))
        BusPhase.PYRAMID -> Transition(turnPyramid(state), penalties(state.selected, state.rowValue))
        BusPhase.ARRIVED -> Transition(state.copy(finished = true))
        else -> Transition(state)
    }

    private fun nextGuess(state: BusState): BusState {
        val cleared = state.copy(card = null, selected = emptySet(), phase = BusPhase.GUESS)
        return when {
            state.turn + 1 < state.players.size -> cleared.copy(turn = state.turn + 1)
            state.question < LAST_QUESTION -> cleared.copy(turn = 0, question = state.question + 1)
            else -> turnPyramid(cleared.copy(phase = BusPhase.PYRAMID))
        }
    }

    /** Turns the next pyramid card; matched cards leave the hands. */
    private fun turnPyramid(state: BusState): BusState {
        val hands = state.hands.mapValues { (_, hand) -> hand.filter { it.rank != state.card?.rank } }
        val cleared = state.copy(hands = hands, selected = emptySet())
        if (state.step >= state.pyramid.size) return boardBus(cleared)
        return cleared.copy(card = state.deck.first(), deck = state.deck.drop(1), step = state.step + 1)
    }

    /** Whoever is left with the most cards rides the bus. */
    private fun boardBus(state: BusState): BusState {
        val rider = state.players.maxBy { state.hands[it.id].orEmpty().size }
        return state.copy(rider = rider, card = state.deck.first(), deck = state.deck.drop(1), phase = BusPhase.BUS)
    }

    private fun ride(state: BusState, guess: BusGuess): Transition<BusState> {
        val previous = state.card
        val rider = state.rider
        val valid = guess == BusGuess.HIGHER || guess == BusGuess.LOWER
        if (previous == null || rider == null || !valid) return Transition(state)
        val card = state.deck.first()
        val right = isRight(guess, card, listOf(previous))
        val streak = if (right) state.streak + 1 else 0
        val falls = if (right) state.falls else state.falls + 1
        val next = state.copy(
            deck = state.deck.drop(1),
            card = card,
            correct = right,
            streak = streak,
            falls = falls,
            // Mercy rule: nobody rides forever.
            phase = if (streak >= state.busLength || falls >= MAX_FALLS) BusPhase.ARRIVED else BusPhase.BUS,
        )
        return Transition(next, if (right) emptyList() else penalties(listOf(rider.id), 1))
    }

    override fun publicView(state: BusState) = state

    override fun playerView(state: BusState, player: PlayerId) = state

    private companion object {
        const val LAST_QUESTION = 3
        const val MAX_FALLS = 8
    }
}
