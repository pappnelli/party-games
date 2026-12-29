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

object InsiderRules {
    const val ROUNDS = "rounds"
    const val SECONDS = "seconds"
}

enum class InsiderPhase { DEAL, QUESTIONS, VOTE, RESULT }

data class InsiderState(
    override val players: List<Player>,
    val deck: List<Card>,
    val master: Player,
    val insider: PlayerId?,
    val dealing: Dealing = Dealing(),
    val accused: Player? = null,
    val wordFound: Boolean = false,
    val seconds: Int,
    val round: Int = 1,
    val totalRounds: Int,
    val phase: InsiderPhase = InsiderPhase.DEAL,
    /** Hidden from the shared screen while people ask questions. */
    val wordVisible: Boolean = false,
    override val scores: Map<PlayerId, Int> = emptyMap(),
    override val finished: Boolean = false,
) : GameView {
    val word: Card? get() = deck.firstOrNull()
}

sealed interface InsiderAction {
    data object Peek : InsiderAction
    data object Hide : InsiderAction
    data object Found : InsiderAction
    data object TimeUp : InsiderAction
    data class Accuse(val player: PlayerId) : InsiderAction
    data object Next : InsiderAction
    data object End : InsiderAction
}

class Insider(private val cards: List<Card>) :
    GameDefinition<InsiderState, InsiderAction, InsiderState>,
    Redraws<InsiderState> {
    override fun redraw(state: InsiderState, context: ReduceContext) = state.copy(deck = state.deck.nextCard()).takeIf {
        !state.finished && state.phase == InsiderPhase.DEAL &&
            state.dealing == Dealing()
    }

    override val meta = GameMeta(id = "insider", minPlayers = 4, maxPlayers = 12)

    override val rules = RuleSchema(
        listOf(
            RuleSetting.Choice(InsiderRules.ROUNDS, listOf(3, 5, 8), default = 3),
            RuleSetting.Choice(InsiderRules.SECONDS, listOf(120, 180, 300), default = 180),
            Grade.setting,
        ),
    )

    override fun setup(context: SetupContext): InsiderState {
        val deck = cards.dealt(context, context.rules.number(InsiderRules.ROUNDS))
        val order = context.players.shuffled(context.random)
        return InsiderState(
            players = context.players,
            deck = deck,
            master = order[0],
            insider = order[1].id,
            seconds = context.rules.number(InsiderRules.SECONDS),
            totalRounds = minOf(context.rules.number(InsiderRules.ROUNDS), deck.size),
            finished = deck.isEmpty(),
        )
    }

    // A flat table of "this action in this phase"; splitting it would only hide the rules.
    @Suppress("CyclomaticComplexMethod")
    override fun reduce(state: InsiderState, action: InsiderAction, context: ReduceContext): Transition<InsiderState> {
        if (state.finished) return Transition(state)
        val phase = state.phase
        return when {
            action == InsiderAction.End -> Transition(state.copy(finished = true))

            action == InsiderAction.Peek && phase == InsiderPhase.DEAL ->
                Transition(state.copy(dealing = state.dealing.show()))

            action == InsiderAction.Hide && phase == InsiderPhase.DEAL && state.dealing.showing ->
                Transition(hide(state))

            action == InsiderAction.Found && phase == InsiderPhase.QUESTIONS ->
                Transition(state.copy(wordFound = true, phase = InsiderPhase.VOTE))

            action == InsiderAction.TimeUp && phase == InsiderPhase.QUESTIONS ->
                // Nobody found the word: everyone loses.
                Transition(state.copy(phase = InsiderPhase.RESULT), penalties(state.players.map { it.id }, 1))

            action is InsiderAction.Accuse && phase == InsiderPhase.VOTE -> accuse(state, action.player)

            action == InsiderAction.Next && phase == InsiderPhase.RESULT -> Transition(next(state, context))

            else -> Transition(state)
        }
    }

    private fun hide(state: InsiderState): InsiderState {
        val next = state.dealing.hide(state.players)
        return if (next == null) state.copy(phase = InsiderPhase.QUESTIONS) else state.copy(dealing = next)
    }

    private fun accuse(state: InsiderState, id: PlayerId): Transition<InsiderState> {
        val accused = state.players.firstOrNull { it.id == id }
        val insider = state.insider
        if (accused == null || insider == null || id == state.master.id) return Transition(state)
        val others = state.players.map { it.id } - insider
        val caught = id == insider
        val scores = if (caught) {
            others.fold(state.scores) { scores, player -> scores.plusPoints(player, 1) }
        } else {
            state.scores.plusPoints(insider, 2)
        }
        val next = state.copy(accused = accused, phase = InsiderPhase.RESULT, scores = scores)
        return Transition(next, if (caught) penalties(listOf(insider), 3) else penalties(others, 1))
    }

    private fun next(state: InsiderState, context: ReduceContext): InsiderState {
        val rest = state.deck.drop(1)
        val order = state.players.shuffled(context.random)
        return state.copy(
            deck = rest,
            master = order[0],
            insider = order[1].id,
            dealing = Dealing(),
            accused = null,
            wordFound = false,
            phase = InsiderPhase.DEAL,
            round = minOf(state.round + 1, state.totalRounds),
            finished = state.round >= state.totalRounds || rest.isEmpty(),
        )
    }

    override fun publicView(state: InsiderState): InsiderState = when {
        state.phase == InsiderPhase.DEAL && state.dealing.showing ->
            playerView(state, state.dealing.peeker(state.players).id)

        state.phase == InsiderPhase.RESULT -> state.copy(wordVisible = true)

        else -> state.copy(insider = null, wordVisible = false)
    }

    /** The master and the insider know the word; only the insider knows who the insider is. */
    override fun playerView(state: InsiderState, player: PlayerId): InsiderState = state.copy(
        insider = state.insider.takeIf { it == player },
        wordVisible = player == state.master.id || player == state.insider,
    )
}
