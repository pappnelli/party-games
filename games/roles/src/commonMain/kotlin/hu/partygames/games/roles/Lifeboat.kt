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

object LifeboatRules {
    const val ROUNDS = "rounds"
    const val SECONDS = "seconds"
}

enum class LifeboatPhase { SCENARIO, SPEECH, VOTE, RESULT }

data class LifeboatState(
    override val players: List<Player>,
    val scenarios: List<Card>,
    val roles: List<Card>,
    val speaker: Int = 0,
    val saved: Player? = null,
    val round: Int = 1,
    val totalRounds: Int,
    val seconds: Int,
    val phase: LifeboatPhase = LifeboatPhase.SCENARIO,
    override val scores: Map<PlayerId, Int> = emptyMap(),
    override val finished: Boolean = false,
) : GameView {
    val scenario: Card? get() = scenarios.firstOrNull()
    val speakingPlayer: Player get() = players[speaker]

    /** The role or item a player has to argue with this round. */
    fun roleOf(index: Int): Card = roles[index % roles.size]
}

sealed interface LifeboatAction {
    data object Begin : LifeboatAction
    data object NextSpeaker : LifeboatAction
    data class Save(val player: PlayerId) : LifeboatAction
    data object Next : LifeboatAction
    data object End : LifeboatAction
}

/** "Save your skin": argue why you deserve the last place. */
class Lifeboat(private val cards: List<Card>) :
    GameDefinition<LifeboatState, LifeboatAction, LifeboatState>,
    Redraws<LifeboatState> {
    override fun redraw(state: LifeboatState, context: ReduceContext) =
        state.copy(scenarios = state.scenarios.nextCard()).takeIf {
            !state.finished &&
                state.phase == LifeboatPhase.SCENARIO
        }

    override val meta = GameMeta(id = "lifeboat", minPlayers = 3, maxPlayers = 12)

    override val rules = RuleSchema(
        listOf(
            RuleSetting.Choice(LifeboatRules.SECONDS, listOf(30, 45, 60), default = 30),
            RuleSetting.Choice(LifeboatRules.ROUNDS, listOf(1, 3, 5), default = 3),
            Grade.steady,
        ),
    )

    override fun setup(context: SetupContext): LifeboatState {
        val (scenarios, roles) = cards.dealt(context, context.rules.number(LifeboatRules.ROUNDS))
            .partition { "scenario" in it.tags }
        return LifeboatState(
            players = context.players,
            scenarios = scenarios,
            roles = roles,
            totalRounds = minOf(context.rules.number(LifeboatRules.ROUNDS), scenarios.size),
            seconds = context.rules.number(LifeboatRules.SECONDS),
            finished = scenarios.isEmpty() || roles.isEmpty(),
        )
    }

    override fun reduce(
        state: LifeboatState,
        action: LifeboatAction,
        context: ReduceContext,
    ): Transition<LifeboatState> {
        if (state.finished) return Transition(state)
        val phase = state.phase
        return when {
            action == LifeboatAction.End -> Transition(state.copy(finished = true))

            action == LifeboatAction.Begin && phase == LifeboatPhase.SCENARIO ->
                Transition(state.copy(phase = LifeboatPhase.SPEECH, speaker = 0))

            action == LifeboatAction.NextSpeaker && phase == LifeboatPhase.SPEECH -> Transition(
                if (state.speaker + 1 < state.players.size) {
                    state.copy(speaker = state.speaker + 1)
                } else {
                    state.copy(phase = LifeboatPhase.VOTE)
                },
            )

            action is LifeboatAction.Save && phase == LifeboatPhase.VOTE -> save(state, action.player)

            action == LifeboatAction.Next && phase == LifeboatPhase.RESULT -> Transition(next(state, context))

            else -> Transition(state)
        }
    }

    private fun save(state: LifeboatState, id: PlayerId): Transition<LifeboatState> {
        val saved = state.players.firstOrNull { it.id == id } ?: return Transition(state)
        val next = state.copy(saved = saved, phase = LifeboatPhase.RESULT, scores = state.scores.plusPoints(id, 1))
        return Transition(next, penalties(state.players.map { it.id } - id, 1))
    }

    private fun next(state: LifeboatState, context: ReduceContext): LifeboatState {
        val rest = state.scenarios.drop(1)
        return state.copy(
            scenarios = rest,
            roles = state.roles.shuffled(context.random),
            speaker = 0,
            saved = null,
            phase = LifeboatPhase.SCENARIO,
            round = minOf(state.round + 1, state.totalRounds),
            finished = state.round >= state.totalRounds || rest.isEmpty(),
        )
    }

    override fun publicView(state: LifeboatState) = state

    override fun playerView(state: LifeboatState, player: PlayerId) = state
}
