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

object SketchRules {
    const val ROUNDS = "rounds"
    const val SECONDS = "seconds"

    /** Number of lines allowed; 0 means no limit. */
    const val LINES = "lines"
}

/** How the word has to be shown. */
enum class Technique { DRAW, MIME, DESCRIBE, AIR }

enum class SketchPhase { PASS, SECRET, PERFORM, JUDGE }

data class SketchState(
    override val players: List<Player>,
    val deck: List<Card>,
    val technique: Technique,
    val teams: Boolean,
    val strokes: List<Stroke> = emptyList(),
    val seconds: Int,
    val lines: Int,
    val turn: Int = 0,
    val totalTurns: Int,
    val phase: SketchPhase = SketchPhase.PASS,
    /** The agreed teams in their order of playing; empty when they simply alternate round the table. */
    val sides: List<List<PlayerId>> = emptyList(),
    override val scores: Map<PlayerId, Int> = emptyMap(),
    override val finished: Boolean = false,
) : GameView {
    val card: Card? get() = deck.firstOrNull()

    /** The teams take turns, and so do the members within each. */
    val performer: Player
        get() {
            val side = sides.getOrNull(if (sides.isEmpty()) 0 else turn % sides.size)
                ?: return players[turn % players.size]
            val next = side[turn / sides.size % side.size]
            return players.first { it.id == next }
        }
    val linesLeft: Int? get() = if (lines == 0) null else lines - strokes.size

    /** Without agreed teams there are two, alternating around the table. */
    fun team(player: Player): Int =
        if (sides.isEmpty()) players.indexOf(player) % 2 else sides.indexOfFirst { player.id in it }
}

sealed interface SketchAction {
    data object Show : SketchAction
    data object Start : SketchAction
    data class Draw(val stroke: Stroke) : SketchAction
    data object TimeUp : SketchAction

    /** Who guessed it; null if nobody did. */
    data class Guessed(val player: PlayerId?) : SketchAction
    data object End : SketchAction
}

/**
 * Quick doodles (a few lines, a few seconds, everyone for themselves) and, with [teams],
 * an Activity-like game where the word is drawn, mimed or described for your own team. With [air] the
 * word is drawn in front of the camera, without a line limit.
 */
class Sketch(private val cards: List<Card>, private val teams: Boolean, private val air: Boolean = false) :
    GameDefinition<SketchState, SketchAction, SketchState>,
    Redraws<SketchState> {
    override fun redraw(state: SketchState, context: ReduceContext) =
        state.copy(deck = state.deck.nextCard()).takeIf { !state.finished && state.phase <= SketchPhase.SECRET }

    override val meta = GameMeta(
        id = when {
            air -> "air-draw"
            teams -> "activity"
            else -> "quick-sketch"
        },
        minPlayers = if (teams) 4 else 2,
        maxPlayers = 20,
    )

    private val slow = teams || air

    override val rules = RuleSchema(
        listOfNotNull(
            RuleSetting.Choice(
                SketchRules.SECONDS,
                if (slow) listOf(30, 60, 90) else listOf(10, 20, 30),
                default = if (slow) 60 else 10,
            ),
            RuleSetting.Choice(SketchRules.LINES, listOf(0, 3, 5, 8), default = if (teams) 0 else 5)
                .takeUnless { air },
            RuleSetting.Choice(SketchRules.ROUNDS, listOf(1, 2, 3), default = 2),
            Grade.setting,
        ),
    )

    override fun setup(context: SetupContext): SketchState {
        // Whoever opens the game is first in the first team.
        val seats = context.players.map { it.id }
        val sides = if (!teams) {
            emptyList()
        } else {
            context.teams.map { it.sortedBy(seats::indexOf) }
                .sortedBy { seats.indexOf(it.first()) }
        }
        val turns = if (sides.isEmpty()) seats.size else sides.size * sides.maxOf { it.size }
        val total = turns * context.rules.number(SketchRules.ROUNDS)
        val deck = cards.dealt(context, total)
        return SketchState(
            players = context.players,
            deck = deck,
            technique = technique(context.random),
            teams = teams,
            seconds = context.rules.number(SketchRules.SECONDS),
            lines = if (air) 0 else context.rules.number(SketchRules.LINES),
            sides = sides,
            totalTurns = total,
            finished = deck.isEmpty(),
        )
    }

    private fun technique(random: kotlin.random.Random) = when {
        air -> Technique.AIR
        teams -> listOf(Technique.DRAW, Technique.MIME, Technique.DESCRIBE).random(random)
        else -> Technique.DRAW
    }

    // A flat table of "this action in this phase"; splitting it would only hide the rules.
    @Suppress("CyclomaticComplexMethod")
    override fun reduce(state: SketchState, action: SketchAction, context: ReduceContext): Transition<SketchState> {
        if (state.finished) return Transition(state)
        val phase = state.phase
        return when {
            action == SketchAction.End -> Transition(state.copy(finished = true))

            action == SketchAction.Show && phase == SketchPhase.PASS ->
                Transition(state.copy(phase = SketchPhase.SECRET))

            action == SketchAction.Start && phase == SketchPhase.SECRET ->
                Transition(state.copy(phase = SketchPhase.PERFORM))

            action is SketchAction.Draw && phase == SketchPhase.PERFORM -> Transition(draw(state, action.stroke))

            action == SketchAction.TimeUp && phase == SketchPhase.PERFORM ->
                Transition(state.copy(phase = SketchPhase.JUDGE))

            action is SketchAction.Guessed && (phase == SketchPhase.PERFORM || phase == SketchPhase.JUDGE) ->
                guessed(state, action.player, context)

            else -> Transition(state)
        }
    }

    private fun draw(state: SketchState, stroke: Stroke) =
        if (state.linesLeft == 0) state else state.copy(strokes = state.strokes + stroke)

    private fun guessed(state: SketchState, guesser: PlayerId?, context: ReduceContext): Transition<SketchState> {
        val performer = state.performer
        val winners = when {
            guesser == null -> emptyList()

            // In teams the whole team of the performer scores.
            teams -> state.players.filter { state.team(it) == state.team(performer) }.map { it.id }

            else -> listOf(guesser, performer.id)
        }
        val next = state.copy(
            deck = state.deck.drop(1) + state.deck.take(1),
            technique = technique(context.random),
            strokes = emptyList(),
            turn = state.turn + 1,
            phase = SketchPhase.PASS,
            scores = winners.fold(state.scores) { scores, id -> scores.plusPoints(id, 1) },
            finished = state.turn + 1 >= state.totalTurns,
        )
        return Transition(next, if (guesser == null) penalties(listOf(performer.id), 1) else emptyList())
    }

    override fun publicView(state: SketchState) = state

    override fun playerView(state: SketchState, player: PlayerId) = state
}
