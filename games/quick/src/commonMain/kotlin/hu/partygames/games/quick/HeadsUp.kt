package hu.partygames.games.quick

import hu.partygames.core.content.Card
import hu.partygames.core.content.Grade
import hu.partygames.core.content.dealt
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

object HeadsUpRules {
    const val ROUNDS = "rounds"
    const val SECONDS = "seconds"
}

enum class HeadsUpPhase { READY, PLAYING, SUMMARY }

data class HeadsUpState(
    override val players: List<Player>,
    val deck: List<Card>,
    val turn: Int = 0,
    val totalTurns: Int,
    val seconds: Int,
    val phase: HeadsUpPhase = HeadsUpPhase.READY,
    val guessed: Int = 0,
    override val scores: Map<PlayerId, Int> = emptyMap(),
    override val finished: Boolean = false,
) : GameView {
    val guesser: Player get() = players[turn % players.size]
    val word: Card? get() = deck.firstOrNull()
}

sealed interface HeadsUpAction {
    data object Start : HeadsUpAction
    data object Correct : HeadsUpAction
    data object Pass : HeadsUpAction
    data object TimeUp : HeadsUpAction
    data object Next : HeadsUpAction
    data object End : HeadsUpAction
}

/** About how many words a player gets through; only for spreading the levels over the game. */
private const val WORDS_A_TURN = 8

/** The phone is on your forehead; the others describe the word. */
class HeadsUp(private val cards: List<Card>) : GameDefinition<HeadsUpState, HeadsUpAction, HeadsUpState> {
    override val meta = GameMeta(id = "heads-up", minPlayers = 2, maxPlayers = 20)

    override val rules = RuleSchema(
        listOf(
            RuleSetting.Choice(HeadsUpRules.SECONDS, listOf(45, 60, 90), default = 60),
            RuleSetting.Choice(HeadsUpRules.ROUNDS, listOf(1, 2, 3), default = 1),
            Grade.setting,
        ),
    )

    override fun setup(context: SetupContext): HeadsUpState {
        val turns = context.players.size * context.rules.number(HeadsUpRules.ROUNDS)
        val deck = cards.dealt(context, turns * WORDS_A_TURN)
        return HeadsUpState(
            players = context.players,
            deck = deck,
            totalTurns = turns,
            seconds = context.rules.number(HeadsUpRules.SECONDS),
            finished = deck.isEmpty(),
        )
    }

    // A flat table of "this action in this phase"; splitting it would only hide the rules.
    @Suppress("CyclomaticComplexMethod")
    override fun reduce(state: HeadsUpState, action: HeadsUpAction, context: ReduceContext): Transition<HeadsUpState> {
        if (state.finished) return Transition(state)
        val playing = state.phase == HeadsUpPhase.PLAYING
        val rotated = state.deck.drop(1) + state.deck.take(1)
        return when {
            action == HeadsUpAction.End -> Transition(state.copy(finished = true))

            action == HeadsUpAction.Start && state.phase == HeadsUpPhase.READY ->
                Transition(state.copy(phase = HeadsUpPhase.PLAYING, guessed = 0))

            action == HeadsUpAction.Correct && playing -> Transition(
                state.copy(
                    deck = rotated,
                    guessed = state.guessed + 1,
                    scores = state.scores.plusPoints(state.guesser.id, 1),
                ),
            )

            action == HeadsUpAction.Pass && playing -> Transition(state.copy(deck = rotated))

            action == HeadsUpAction.TimeUp && playing -> Transition(
                state.copy(deck = rotated, phase = HeadsUpPhase.SUMMARY),
                // Nobody guessed anything: that costs the guesser.
                if (state.guessed == 0) penalties(listOf(state.guesser.id), 2) else emptyList(),
            )

            action == HeadsUpAction.Next && state.phase == HeadsUpPhase.SUMMARY -> Transition(
                state.copy(
                    turn = state.turn + 1,
                    phase = HeadsUpPhase.READY,
                    finished = state.turn + 1 >= state.totalTurns,
                ),
            )

            else -> Transition(state)
        }
    }

    override fun publicView(state: HeadsUpState) = state

    override fun playerView(state: HeadsUpState, player: PlayerId) = state
}
