package hu.partygames.games.drawing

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

object FakeArtistRules {
    const val ROUNDS = "rounds"
    const val LAPS = "laps"
}

enum class FakePhase { PASS, SECRET, DRAW, VOTE, GUESS, RESULT }

/** A card reads "Animals: giraffe": everyone sees the category, the fake artist not the word. */
data class FakeArtistState(
    override val players: List<Player>,
    val deck: List<Card>,
    val fake: PlayerId?,
    val peeking: Int = 0,
    val wordVisible: Boolean = false,
    val strokes: List<Stroke> = emptyList(),
    val laps: Int,
    val accused: Player? = null,
    val fakeWon: Boolean = false,
    val round: Int = 1,
    val totalRounds: Int,
    val phase: FakePhase = FakePhase.PASS,
    override val scores: Map<PlayerId, Int> = emptyMap(),
    override val finished: Boolean = false,
) : GameView {
    val card: Card? get() = deck.firstOrNull()
    val peeker: Player get() = players[peeking]

    /** Whose line is next. */
    val artist: Player get() = players[strokes.size % players.size]
}

sealed interface FakeArtistAction {
    data object Peek : FakeArtistAction
    data object Hide : FakeArtistAction
    data class Draw(val stroke: Stroke) : FakeArtistAction
    data class Accuse(val player: PlayerId) : FakeArtistAction
    data class Guess(val correct: Boolean) : FakeArtistAction
    data object Next : FakeArtistAction
    data object End : FakeArtistAction
}

/** Everyone adds one line to the same picture; one of them has no idea what it is. */
class FakeArtist(private val cards: List<Card>) :
    GameDefinition<FakeArtistState, FakeArtistAction, FakeArtistState>,
    Redraws<FakeArtistState> {
    override fun redraw(state: FakeArtistState, context: ReduceContext) =
        state.copy(deck = state.deck.nextCard()).takeIf {
            !state.finished && state.phase <= FakePhase.SECRET &&
                state.peeking == 0
        }

    override val meta = GameMeta(id = "fake-artist", minPlayers = 4, maxPlayers = 10)

    override val rules = RuleSchema(
        listOf(
            RuleSetting.Choice(FakeArtistRules.ROUNDS, listOf(2, 3, 5), default = 3),
            RuleSetting.Choice(FakeArtistRules.LAPS, listOf(1, 2, 3), default = 2),
            Grade.setting,
        ),
    )

    override fun setup(context: SetupContext): FakeArtistState {
        val deck = cards.dealt(context, context.rules.number(FakeArtistRules.ROUNDS))
        return FakeArtistState(
            players = context.players,
            deck = deck,
            fake = context.players.random(context.random).id,
            laps = context.rules.number(FakeArtistRules.LAPS),
            totalRounds = minOf(context.rules.number(FakeArtistRules.ROUNDS), deck.size),
            finished = deck.isEmpty(),
        )
    }

    // A flat table of "this action in this phase"; splitting it would only hide the rules.
    @Suppress("CyclomaticComplexMethod")
    override fun reduce(
        state: FakeArtistState,
        action: FakeArtistAction,
        context: ReduceContext,
    ): Transition<FakeArtistState> {
        if (state.finished) return Transition(state)
        val phase = state.phase
        return when {
            action == FakeArtistAction.End -> Transition(state.copy(finished = true))

            action == FakeArtistAction.Peek && phase == FakePhase.PASS ->
                Transition(state.copy(phase = FakePhase.SECRET))

            action == FakeArtistAction.Hide && phase == FakePhase.SECRET -> Transition(hide(state))

            action is FakeArtistAction.Draw && phase == FakePhase.DRAW -> Transition(draw(state, action.stroke))

            action is FakeArtistAction.Accuse && phase == FakePhase.VOTE -> accuse(state, action.player)

            action is FakeArtistAction.Guess && phase == FakePhase.GUESS -> finish(state, fakeWins = action.correct)

            action == FakeArtistAction.Next && phase == FakePhase.RESULT -> Transition(next(state, context))

            else -> Transition(state)
        }
    }

    private fun hide(state: FakeArtistState) = if (state.peeking + 1 < state.players.size) {
        state.copy(peeking = state.peeking + 1, phase = FakePhase.PASS)
    } else {
        state.copy(phase = FakePhase.DRAW)
    }

    private fun draw(state: FakeArtistState, stroke: Stroke): FakeArtistState {
        val strokes = state.strokes + stroke.copy(color = state.strokes.size % state.players.size)
        val done = strokes.size >= state.players.size * state.laps
        return state.copy(strokes = strokes, phase = if (done) FakePhase.VOTE else FakePhase.DRAW)
    }

    private fun accuse(state: FakeArtistState, id: PlayerId): Transition<FakeArtistState> {
        val accused = state.players.firstOrNull { it.id == id } ?: return Transition(state)
        val next = state.copy(accused = accused)
        return if (id == state.fake) {
            Transition(next.copy(phase = FakePhase.GUESS))
        } else {
            finish(next, fakeWins = true)
        }
    }

    private fun finish(state: FakeArtistState, fakeWins: Boolean): Transition<FakeArtistState> {
        val fake = state.fake ?: return Transition(state)
        val others = state.players.map { it.id } - fake
        val scores = if (fakeWins) {
            state.scores.plusPoints(fake, 2)
        } else {
            others.fold(state.scores) { scores, id -> scores.plusPoints(id, 1) }
        }
        val next = state.copy(fakeWon = fakeWins, phase = FakePhase.RESULT, scores = scores)
        return Transition(next, if (fakeWins) penalties(others, 1) else penalties(listOf(fake), 3))
    }

    private fun next(state: FakeArtistState, context: ReduceContext): FakeArtistState {
        val rest = state.deck.drop(1)
        return state.copy(
            deck = rest,
            fake = state.players.random(context.random).id,
            peeking = 0,
            strokes = emptyList(),
            accused = null,
            fakeWon = false,
            phase = FakePhase.PASS,
            round = minOf(state.round + 1, state.totalRounds),
            finished = state.round >= state.totalRounds || rest.isEmpty(),
        )
    }

    override fun publicView(state: FakeArtistState): FakeArtistState = when (state.phase) {
        FakePhase.SECRET -> playerView(state, state.peeker.id)
        FakePhase.RESULT -> state.copy(wordVisible = true)
        FakePhase.GUESS -> state.copy(wordVisible = false)
        else -> state.copy(fake = null, wordVisible = false)
    }

    override fun playerView(state: FakeArtistState, player: PlayerId): FakeArtistState =
        state.copy(fake = state.fake.takeIf { it == player }, wordVisible = player != state.fake)
}
