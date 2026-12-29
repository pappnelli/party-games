package hu.partygames.games.quick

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

object FiveSecondsRules {
    const val ROUNDS = "rounds"
    const val SECONDS = "seconds"
    const val MODE = "mode"
    const val TURNS = 0
    const val RACE = 1
}

enum class FivePhase { READY, RUNNING, JUDGE }

data class FiveState(
    override val players: List<Player>,
    val deck: List<Card>,
    val turn: Int = 0,
    val totalTurns: Int,
    val seconds: Int,
    val phase: FivePhase = FivePhase.READY,
    override val scores: Map<PlayerId, Int> = emptyMap(),
    override val finished: Boolean = false,
    /** Everybody at once: whoever is first gets the point. */
    val race: Boolean = false,
) : GameView {
    val current: Player get() = players[turn % players.size]
    val prompt: Card? get() = deck.firstOrNull()
}

sealed interface FiveAction {
    data object Start : FiveAction
    data object TimeUp : FiveAction
    data class Judge(val success: Boolean) : FiveAction

    /** Ends a race; nobody may have made it. */
    data class Win(val player: PlayerId?) : FiveAction
    data object End : FiveAction
}

/** "Name three of ... in five seconds"; the others are the jury. */
class FiveSeconds(
    private val cards: List<Card>,
    private val id: String = "five-seconds",
    private val defaultSeconds: Int = 5,
    private val times: List<Int> = listOf(5, 7, 10, 15),
    private val canRace: Boolean = false,
) : GameDefinition<FiveState, FiveAction, FiveState>,
    Redraws<FiveState> {
    override fun redraw(state: FiveState, context: ReduceContext) =
        state.copy(deck = state.deck.nextCard()).takeIf { !state.finished && state.phase == FivePhase.READY }

    override val meta = GameMeta(id = id, minPlayers = 2, maxPlayers = 20)

    override val rules = RuleSchema(
        listOfNotNull(
            RuleSetting.Choice(
                FiveSecondsRules.MODE,
                listOf(FiveSecondsRules.TURNS, FiveSecondsRules.RACE),
                default = FiveSecondsRules.TURNS,
            ).takeIf { canRace },
            RuleSetting.Choice(FiveSecondsRules.SECONDS, times, default = defaultSeconds),
            RuleSetting.Choice(FiveSecondsRules.ROUNDS, listOf(1, 3, 5), default = 3),
            Grade.setting,
        ),
    )

    override fun setup(context: SetupContext): FiveState {
        val turns = context.players.size * context.rules.number(FiveSecondsRules.ROUNDS)
        val deck = cards.dealt(context, turns)
        return FiveState(
            players = context.players,
            deck = deck,
            totalTurns = turns,
            seconds = context.rules.number(FiveSecondsRules.SECONDS),
            finished = deck.isEmpty(),
            race = canRace && context.rules.number(FiveSecondsRules.MODE) == FiveSecondsRules.RACE,
        )
    }

    override fun reduce(state: FiveState, action: FiveAction, context: ReduceContext): Transition<FiveState> {
        if (state.finished) return Transition(state)
        return when {
            action == FiveAction.End -> Transition(state.copy(finished = true))

            action == FiveAction.Start && state.phase == FivePhase.READY ->
                Transition(state.copy(phase = FivePhase.RUNNING))

            action == FiveAction.TimeUp && state.phase == FivePhase.RUNNING ->
                Transition(state.copy(phase = FivePhase.JUDGE))

            state.phase == FivePhase.READY -> Transition(state)

            else -> verdict(state, action)
        }
    }

    private fun verdict(state: FiveState, action: FiveAction): Transition<FiveState> = when {
        action is FiveAction.Win && state.race -> Transition(
            next(state, action.player?.let { state.scores.plusPoints(it, 1) } ?: state.scores),
        )

        action is FiveAction.Judge && !state.race -> judge(state, action.success)

        else -> Transition(state)
    }

    private fun next(state: FiveState, scores: Map<PlayerId, Int>) = state.copy(
        // The deck goes around, so a long game never runs out.
        deck = state.deck.drop(1) + state.deck.take(1),
        turn = state.turn + 1,
        phase = FivePhase.READY,
        scores = scores,
        finished = state.turn + 1 >= state.totalTurns,
    )

    private fun judge(state: FiveState, success: Boolean): Transition<FiveState> {
        val scores = if (success) state.scores.plusPoints(state.current.id, 1) else state.scores
        return Transition(next(state, scores), if (success) emptyList() else penalties(listOf(state.current.id), 2))
    }

    override fun publicView(state: FiveState) = state

    override fun playerView(state: FiveState, player: PlayerId) = state
}
