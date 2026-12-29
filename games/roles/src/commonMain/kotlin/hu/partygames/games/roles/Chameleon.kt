package hu.partygames.games.roles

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

object ChameleonRules {
    const val ROUNDS = "rounds"
}

enum class ChameleonPhase { PASS, SECRET, DISCUSS, VOTE, GUESS, RESULT }

/** A topic card reads "Animals: lion, zebra, ..." in both languages, with the words in the same order. */
fun String.topicName(): String = substringBefore(':').trim()

fun String.topicWords(): List<String> = substringAfter(':').split(',').map { it.trim() }

data class ChameleonState(
    override val players: List<Player>,
    val deck: List<Card>,
    val chameleon: PlayerId?,
    val secretWord: Int?,
    /** Whose turn it is to peek at their secret. */
    val peeking: Int = 0,
    val starter: Player,
    val accused: Player? = null,
    val chameleonWon: Boolean = false,
    val round: Int = 1,
    val totalRounds: Int,
    val phase: ChameleonPhase = ChameleonPhase.PASS,
    override val scores: Map<PlayerId, Int> = emptyMap(),
    override val finished: Boolean = false,
) : GameView {
    val topic: Card? get() = deck.firstOrNull()
    val peeker: Player get() = players[peeking]
}

sealed interface ChameleonAction {
    data object Peek : ChameleonAction
    data object Hide : ChameleonAction
    data object GoVote : ChameleonAction
    data class Accuse(val player: PlayerId) : ChameleonAction

    /** The caught chameleon guessed the secret word out loud. */
    data class Guess(val correct: Boolean) : ChameleonAction
    data object Next : ChameleonAction
    data object End : ChameleonAction
}

class Chameleon(private val cards: List<Card>) :
    GameDefinition<ChameleonState, ChameleonAction, ChameleonState>,
    Redraws<ChameleonState> {
    override fun redraw(state: ChameleonState, context: ReduceContext) = state.deck.nextCard().let { deck ->
        state.copy(deck = deck, secretWord = context.random.nextInt(deck.first().text.en.topicWords().size))
    }.takeIf { !state.finished && state.phase <= ChameleonPhase.SECRET && state.peeking == 0 }

    override val meta = GameMeta(id = "chameleon", minPlayers = 3, maxPlayers = 12)

    override val rules = RuleSchema(
        listOf(RuleSetting.Choice(ChameleonRules.ROUNDS, listOf(3, 5, 8), default = 5), Grade.setting),
    )

    override fun setup(context: SetupContext): ChameleonState {
        val deck = cards.dealt(context, context.rules.number(ChameleonRules.ROUNDS))
        return ChameleonState(
            players = context.players,
            deck = deck,
            chameleon = context.players.random(context.random).id,
            secretWord = deck.firstOrNull()?.let { context.random.nextInt(it.text.en.topicWords().size) },
            starter = context.players.random(context.random),
            totalRounds = minOf(context.rules.number(ChameleonRules.ROUNDS), deck.size),
            finished = deck.isEmpty(),
        )
    }

    // A flat table of "this action in this phase"; splitting it would only hide the rules.
    @Suppress("CyclomaticComplexMethod")
    override fun reduce(
        state: ChameleonState,
        action: ChameleonAction,
        context: ReduceContext,
    ): Transition<ChameleonState> {
        if (state.finished) return Transition(state)
        val phase = state.phase
        return when {
            action == ChameleonAction.End -> Transition(state.copy(finished = true))

            action == ChameleonAction.Peek && phase == ChameleonPhase.PASS ->
                Transition(state.copy(phase = ChameleonPhase.SECRET))

            action == ChameleonAction.Hide && phase == ChameleonPhase.SECRET -> Transition(hide(state))

            action == ChameleonAction.GoVote && phase == ChameleonPhase.DISCUSS ->
                Transition(state.copy(phase = ChameleonPhase.VOTE))

            action is ChameleonAction.Accuse && phase == ChameleonPhase.VOTE -> accuse(state, action.player)

            action is ChameleonAction.Guess && phase == ChameleonPhase.GUESS -> guess(state, action.correct)

            action == ChameleonAction.Next && phase == ChameleonPhase.RESULT -> Transition(next(state, context))

            else -> Transition(state)
        }
    }

    private fun hide(state: ChameleonState) = if (state.peeking + 1 < state.players.size) {
        state.copy(peeking = state.peeking + 1, phase = ChameleonPhase.PASS)
    } else {
        state.copy(phase = ChameleonPhase.DISCUSS)
    }

    private fun accuse(state: ChameleonState, id: PlayerId): Transition<ChameleonState> {
        val accused = state.players.firstOrNull { it.id == id }
        val chameleon = state.chameleon
        return when {
            accused == null || chameleon == null -> Transition(state)
            id == chameleon -> Transition(state.copy(accused = accused, phase = ChameleonPhase.GUESS))
            else -> escape(state, accused, chameleon)
        }
    }

    /** The wrong person was accused: the chameleon got away with it. */
    private fun escape(state: ChameleonState, accused: Player, chameleon: PlayerId): Transition<ChameleonState> {
        val next = state.copy(
            accused = accused,
            chameleonWon = true,
            phase = ChameleonPhase.RESULT,
            scores = state.scores.plusPoints(chameleon, 2),
        )
        return Transition(next, penalties(state.others(chameleon), 1))
    }

    private fun guess(state: ChameleonState, correct: Boolean): Transition<ChameleonState> {
        val chameleon = state.chameleon ?: return Transition(state)
        val others = state.others(chameleon)
        val scores = if (correct) {
            state.scores.plusPoints(chameleon, 1)
        } else {
            others.fold(state.scores) { scores, id -> scores.plusPoints(id, 1) }
        }
        val next = state.copy(chameleonWon = correct, phase = ChameleonPhase.RESULT, scores = scores)
        return Transition(next, if (correct) penalties(others, 1) else penalties(listOf(chameleon), 3))
    }

    private fun ChameleonState.others(chameleon: PlayerId) = players.map { it.id } - chameleon

    private fun next(state: ChameleonState, context: ReduceContext): ChameleonState {
        val rest = state.deck.drop(1)
        return state.copy(
            deck = rest,
            chameleon = state.players.random(context.random).id,
            secretWord = rest.firstOrNull()?.let { context.random.nextInt(it.text.en.topicWords().size) },
            peeking = 0,
            starter = state.players.random(context.random),
            accused = null,
            chameleonWon = false,
            phase = ChameleonPhase.PASS,
            round = minOf(state.round + 1, state.totalRounds),
            finished = state.round >= state.totalRounds || rest.isEmpty(),
        )
    }

    /** Each peek shows either the word or "you are the chameleon", never both. */
    override fun publicView(state: ChameleonState): ChameleonState = when (state.phase) {
        ChameleonPhase.SECRET -> playerView(state, state.peeker.id)
        ChameleonPhase.GUESS -> state.copy(secretWord = null)
        ChameleonPhase.RESULT -> state
        else -> state.copy(chameleon = null, secretWord = null)
    }

    override fun playerView(state: ChameleonState, player: PlayerId): ChameleonState =
        if (player == state.chameleon) state.copy(secretWord = null) else state.copy(chameleon = null)
}
