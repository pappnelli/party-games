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
import hu.partygames.core.engine.penalties
import hu.partygames.core.engine.plusPoints
import hu.partygames.core.engine.toggle
import hu.partygames.core.model.Player
import hu.partygames.core.model.PlayerId

object AlibiRules {
    const val PREPARE = "prepare"
    const val QUESTIONS = "questions"
    const val TOLERANCE = "tolerance"
}

object AlibiTags {
    const val CASE = "case"
    const val QUESTION = "question"
}

enum class AlibiPhase { CASE, PREPARE, QUESTION, JUDGE, RESULT }

data class AlibiState(
    override val players: List<Player>,
    val case: Card?,
    val questions: List<Card>,
    val suspects: List<Player>,
    /** 0 or 1: who is being questioned; the other one waits outside. */
    val suspect: Int = 0,
    val question: Int = 0,
    val mismatches: Set<Int> = emptySet(),
    val tolerance: Int,
    val prepareSeconds: Int,
    val phase: AlibiPhase = AlibiPhase.CASE,
    override val scores: Map<PlayerId, Int> = emptyMap(),
    override val finished: Boolean = false,
    val otherCases: List<Card> = emptyList(),
) : GameView {
    val caught: Boolean get() = mismatches.size > tolerance
}

sealed interface AlibiAction {
    data object Continue : AlibiAction
    data object Answered : AlibiAction
    data class Mismatch(val question: Int) : AlibiAction
    data object Verdict : AlibiAction
    data object End : AlibiAction
}

class Alibi(private val cards: List<Card>) :
    GameDefinition<AlibiState, AlibiAction, AlibiState>,
    Redraws<AlibiState> {
    /** Another case while the story is being read. */
    override fun redraw(state: AlibiState, context: ReduceContext): AlibiState? {
        val next = state.otherCases.firstOrNull()
        if (next == null || state.finished || state.phase != AlibiPhase.CASE) return null
        val old = listOfNotNull(state.case)
        return state.copy(case = next, otherCases = state.otherCases.drop(1) + old)
    }

    override val meta = GameMeta(id = "alibi", minPlayers = 3, maxPlayers = 20)

    override val rules = RuleSchema(
        listOf(
            RuleSetting.Choice(AlibiRules.PREPARE, listOf(60, 120, 180), default = 120),
            RuleSetting.Choice(AlibiRules.QUESTIONS, listOf(5, 8, 10), default = 5),
            RuleSetting.Choice(AlibiRules.TOLERANCE, listOf(0, 1, 2, 3), default = 1),
            Grade.setting,
        ),
    )

    override fun setup(context: SetupContext): AlibiState {
        val count = context.rules.number(AlibiRules.QUESTIONS)
        val cases = cards.filter { AlibiTags.CASE in it.tags }.dealt(context, 1)
        val case = cases.firstOrNull()
        val questions = cards.filter { AlibiTags.QUESTION in it.tags }.dealt(context, count).take(count)
        return AlibiState(
            players = context.players,
            case = case,
            otherCases = cases.drop(1),
            questions = questions,
            suspects = context.players.shuffled(context.random).take(2),
            tolerance = context.rules.number(AlibiRules.TOLERANCE),
            prepareSeconds = context.rules.number(AlibiRules.PREPARE),
            finished = case == null || questions.isEmpty(),
        )
    }

    override fun reduce(state: AlibiState, action: AlibiAction, context: ReduceContext): Transition<AlibiState> {
        if (state.finished) return Transition(state)
        val phase = state.phase
        return when {
            action == AlibiAction.End -> Transition(state.copy(finished = true))

            action == AlibiAction.Continue -> Transition(proceed(state))

            action == AlibiAction.Answered && phase == AlibiPhase.QUESTION -> Transition(answered(state))

            action is AlibiAction.Mismatch && phase == AlibiPhase.JUDGE ->
                Transition(state.copy(mismatches = state.mismatches.toggle(action.question)))

            action == AlibiAction.Verdict && phase == AlibiPhase.JUDGE -> verdict(state)

            else -> Transition(state)
        }
    }

    private fun proceed(state: AlibiState) = when (state.phase) {
        AlibiPhase.CASE -> state.copy(phase = AlibiPhase.PREPARE)
        AlibiPhase.PREPARE -> state.copy(phase = AlibiPhase.QUESTION)
        AlibiPhase.RESULT -> state.copy(finished = true)
        else -> state
    }

    private fun answered(state: AlibiState) = when {
        state.question + 1 < state.questions.size -> state.copy(question = state.question + 1)
        state.suspect == 0 -> state.copy(suspect = 1, question = 0)
        else -> state.copy(phase = AlibiPhase.JUDGE)
    }

    private fun verdict(state: AlibiState): Transition<AlibiState> {
        val suspects = state.suspects.map { it.id }
        val others = state.players.map { it.id } - suspects.toSet()
        val winners = if (state.caught) others else suspects
        val next = state.copy(
            phase = AlibiPhase.RESULT,
            scores = winners.fold(state.scores) { scores, id -> scores.plusPoints(id, 1) },
        )
        return Transition(next, penalties(if (state.caught) suspects else others, 2))
    }

    override fun publicView(state: AlibiState) = state

    override fun playerView(state: AlibiState, player: PlayerId) = state
}
