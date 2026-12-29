package hu.partygames.games.roles

import hu.partygames.core.content.Card
import hu.partygames.core.content.Grade
import hu.partygames.core.content.dealt
import hu.partygames.core.content.fitting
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

object SpyRules {
    const val ROUNDS = "rounds"
    const val SECONDS = "seconds"
}

enum class SpyPhase { DEAL, TALK, VOTE, GUESS, RESULT }

/** A location card reads "Beach: lifeguard, tourist, ...": the place and the roles there. */
data class SpyState(
    override val players: List<Player>,
    val deck: List<Card>,
    /** Every place that can come up, so the spy has something to guess from. */
    val places: List<Card>,
    val spy: PlayerId?,
    val dealing: Dealing = Dealing(),
    val starter: Player,
    val accused: Player? = null,
    val spyWon: Boolean = false,
    val placeVisible: Boolean = false,
    val seconds: Int,
    val round: Int = 1,
    val totalRounds: Int,
    val phase: SpyPhase = SpyPhase.DEAL,
    override val scores: Map<PlayerId, Int> = emptyMap(),
    override val finished: Boolean = false,
) : GameView {
    val place: Card? get() = deck.firstOrNull()
}

sealed interface SpyAction {
    data object Peek : SpyAction
    data object Hide : SpyAction
    data object GoVote : SpyAction

    /** The spy reveals themselves to guess the place. */
    data object SpyGuesses : SpyAction
    data class Accuse(val player: PlayerId) : SpyAction
    data class Guess(val correct: Boolean) : SpyAction
    data object Next : SpyAction
    data object End : SpyAction
}

class Spy(private val cards: List<Card>) :
    GameDefinition<SpyState, SpyAction, SpyState>,
    Redraws<SpyState> {
    override fun redraw(state: SpyState, context: ReduceContext) = state.copy(deck = state.deck.nextCard()).takeIf {
        !state.finished && state.phase == SpyPhase.DEAL &&
            state.dealing == Dealing()
    }

    override val meta = GameMeta(id = "spy", minPlayers = 3, maxPlayers = 8)

    override val rules = RuleSchema(
        listOf(
            RuleSetting.Choice(SpyRules.ROUNDS, listOf(3, 5, 8), default = 3),
            RuleSetting.Choice(SpyRules.SECONDS, listOf(240, 360, 480), default = 360),
            Grade.setting,
        ),
    )

    override fun setup(context: SetupContext): SpyState {
        val places = cards.fitting(context.profile)
        val deck = cards.dealt(context, context.rules.number(SpyRules.ROUNDS))
        return SpyState(
            players = context.players,
            deck = deck,
            places = places,
            spy = context.players.random(context.random).id,
            starter = context.players.random(context.random),
            seconds = context.rules.number(SpyRules.SECONDS),
            totalRounds = minOf(context.rules.number(SpyRules.ROUNDS), deck.size),
            finished = deck.isEmpty(),
        )
    }

    // A flat table of "this action in this phase"; splitting it would only hide the rules.
    @Suppress("CyclomaticComplexMethod")
    override fun reduce(state: SpyState, action: SpyAction, context: ReduceContext): Transition<SpyState> {
        if (state.finished) return Transition(state)
        val phase = state.phase
        return when {
            action == SpyAction.End -> Transition(state.copy(finished = true))

            action == SpyAction.Peek && phase == SpyPhase.DEAL -> Transition(state.copy(dealing = state.dealing.show()))

            action == SpyAction.Hide && phase == SpyPhase.DEAL && state.dealing.showing -> Transition(hide(state))

            action == SpyAction.GoVote && phase == SpyPhase.TALK -> Transition(state.copy(phase = SpyPhase.VOTE))

            action == SpyAction.SpyGuesses && phase == SpyPhase.TALK ->
                Transition(state.copy(phase = SpyPhase.GUESS))

            action is SpyAction.Accuse && phase == SpyPhase.VOTE -> accuse(state, action.player)

            action is SpyAction.Guess && phase == SpyPhase.GUESS -> finishRound(state, spyWins = action.correct)

            action == SpyAction.Next && phase == SpyPhase.RESULT -> Transition(next(state, context))

            else -> Transition(state)
        }
    }

    private fun hide(state: SpyState): SpyState {
        val next = state.dealing.hide(state.players)
        return if (next == null) state.copy(phase = SpyPhase.TALK) else state.copy(dealing = next)
    }

    private fun accuse(state: SpyState, id: PlayerId): Transition<SpyState> {
        val accused = state.players.firstOrNull { it.id == id } ?: return Transition(state)
        return finishRound(state.copy(accused = accused), spyWins = id != state.spy)
    }

    private fun finishRound(state: SpyState, spyWins: Boolean): Transition<SpyState> {
        val spy = state.spy ?: return Transition(state)
        val others = state.players.map { it.id } - spy
        val scores = if (spyWins) {
            state.scores.plusPoints(spy, 2)
        } else {
            others.fold(state.scores) { scores, id -> scores.plusPoints(id, 1) }
        }
        val next = state.copy(spyWon = spyWins, phase = SpyPhase.RESULT, scores = scores)
        return Transition(next, if (spyWins) penalties(others, 1) else penalties(listOf(spy), 3))
    }

    private fun next(state: SpyState, context: ReduceContext): SpyState {
        val rest = state.deck.drop(1)
        return state.copy(
            deck = rest,
            spy = state.players.random(context.random).id,
            dealing = Dealing(),
            starter = state.players.random(context.random),
            accused = null,
            spyWon = false,
            phase = SpyPhase.DEAL,
            round = minOf(state.round + 1, state.totalRounds),
            finished = state.round >= state.totalRounds || rest.isEmpty(),
        )
    }

    override fun publicView(state: SpyState): SpyState = when {
        state.phase == SpyPhase.DEAL && state.dealing.showing ->
            playerView(state, state.dealing.peeker(state.players).id)

        state.phase == SpyPhase.RESULT -> state.copy(placeVisible = true)

        state.phase == SpyPhase.GUESS -> state.copy(placeVisible = false)

        else -> state.copy(spy = null, placeVisible = false)
    }

    override fun playerView(state: SpyState, player: PlayerId): SpyState =
        state.copy(spy = state.spy.takeIf { it == player }, placeVisible = player != state.spy)
}
