package hu.partygames.games.roles

import hu.partygames.core.content.Card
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
import kotlin.math.abs

object FrequencyRules {
    const val ROUNDS = "rounds"
    const val ZONES = "zones"

    /** How daring the scales are: as the party is set, or one level picked for this game. */
    const val HEAT = "heat"
    const val AS_PARTY = 0
    const val LIGHT = 1
    const val PERSONAL = 2
    const val SPICY = 3
}

enum class FrequencyPhase { PASS, SECRET, GUESS, REVEAL }

data class FrequencyState(
    override val players: List<Player>,
    /** Each card reads "one end|other end". */
    val deck: List<Card>,
    val target: Int?,
    val guess: Int = 50,
    val points: Int = 0,
    val round: Int = 1,
    val totalRounds: Int,
    /** Greatest distance that still earns 4, 3 and 2 points. */
    val zones: List<Int>,
    val phase: FrequencyPhase = FrequencyPhase.PASS,
    override val teamScore: Int = 0,
    override val finished: Boolean = false,
) : GameView {
    val spectrum: Card? get() = deck.firstOrNull()
    val psychic: Player get() = players[(round - 1) % players.size]
}

sealed interface FrequencyAction {
    data object ShowTarget : FrequencyAction
    data object HideTarget : FrequencyAction
    data class Turn(val position: Int) : FrequencyAction
    data object Lock : FrequencyAction
    data object Next : FrequencyAction
    data object End : FrequencyAction
}

/** One player knows where the target is between two extremes and gives a clue; the team turns the dial. */
class Frequency(private val cards: List<Card>) :
    GameDefinition<FrequencyState, FrequencyAction, FrequencyState>,
    Redraws<FrequencyState> {
    override fun redraw(state: FrequencyState, context: ReduceContext) =
        state.copy(deck = state.deck.nextCard(), target = context.random.nextInt(101)).takeIf {
            !state.finished &&
                state.phase <= FrequencyPhase.SECRET
        }

    override val meta = GameMeta(id = "frequency", minPlayers = 2, maxPlayers = 20)

    override val rules = RuleSchema(
        listOf(
            RuleSetting.Choice(FrequencyRules.ROUNDS, listOf(5, 8, 12), default = 8),
            RuleSetting.Choice(FrequencyRules.ZONES, listOf(0, 1, 2), default = 1),
            RuleSetting.Choice(
                FrequencyRules.HEAT,
                listOf(
                    FrequencyRules.AS_PARTY,
                    FrequencyRules.LIGHT,
                    FrequencyRules.PERSONAL,
                    FrequencyRules.SPICY,
                ),
                default = FrequencyRules.AS_PARTY,
            ),
        ),
    )

    override fun setup(context: SetupContext): FrequencyState {
        val deck = picked(context).shuffled(context.random)
        return FrequencyState(
            players = context.players,
            deck = deck,
            target = context.random.nextInt(101),
            totalRounds = minOf(context.rules.number(FrequencyRules.ROUNDS), deck.size),
            zones = ZONE_SIZES[context.rules.number(FrequencyRules.ZONES)],
            finished = deck.isEmpty(),
        )
    }

    private fun picked(context: SetupContext): List<Card> {
        val fitting = cards.fitting(context.profile)
        val heat = context.rules.number(FrequencyRules.HEAT)
        return fitting.filter {
            when (heat) {
                FrequencyRules.LIGHT -> it.spice == 0
                FrequencyRules.PERSONAL -> it.spice == 1
                FrequencyRules.SPICY -> it.spice >= 2
                else -> true
            }
        }.ifEmpty { fitting }
    }

    override fun reduce(
        state: FrequencyState,
        action: FrequencyAction,
        context: ReduceContext,
    ): Transition<FrequencyState> {
        if (state.finished) return Transition(state)
        val phase = state.phase
        return when {
            action == FrequencyAction.End -> Transition(state.copy(finished = true))

            action == FrequencyAction.ShowTarget && phase == FrequencyPhase.PASS ->
                Transition(state.copy(phase = FrequencyPhase.SECRET))

            action == FrequencyAction.HideTarget && phase == FrequencyPhase.SECRET ->
                Transition(state.copy(phase = FrequencyPhase.GUESS))

            action is FrequencyAction.Turn && phase == FrequencyPhase.GUESS ->
                Transition(state.copy(guess = action.position.coerceIn(0, 100)))

            action == FrequencyAction.Lock && phase == FrequencyPhase.GUESS -> lock(state)

            action == FrequencyAction.Next && phase == FrequencyPhase.REVEAL -> Transition(next(state, context))

            else -> Transition(state)
        }
    }

    private fun lock(state: FrequencyState): Transition<FrequencyState> {
        val distance = abs((state.target ?: return Transition(state)) - state.guess)
        val zone = state.zones.indexOfFirst { distance <= it }
        val points = if (zone < 0) 0 else 4 - zone
        val next = state.copy(points = points, teamScore = state.teamScore + points, phase = FrequencyPhase.REVEAL)
        return Transition(next, if (points == 0) penalties(listOf(state.psychic.id), 2) else emptyList())
    }

    private fun next(state: FrequencyState, context: ReduceContext): FrequencyState {
        val rest = state.deck.drop(1)
        return state.copy(
            deck = rest,
            target = context.random.nextInt(101),
            guess = 50,
            points = 0,
            phase = FrequencyPhase.PASS,
            round = minOf(state.round + 1, state.totalRounds),
            finished = state.round >= state.totalRounds || rest.isEmpty(),
        )
    }

    override fun publicView(state: FrequencyState) =
        if (state.phase == FrequencyPhase.SECRET || state.phase == FrequencyPhase.REVEAL) {
            state
        } else {
            state.copy(target = null)
        }

    override fun playerView(state: FrequencyState, player: PlayerId) =
        if (player == state.psychic.id) state else publicView(state)

    private companion object {
        val ZONE_SIZES = listOf(listOf(3, 8, 14), listOf(5, 12, 20), listOf(8, 17, 28))
    }
}
