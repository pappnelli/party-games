package hu.partygames.games.online.table

import hu.partygames.core.content.Card
import hu.partygames.core.content.Grade
import hu.partygames.core.content.dealt
import hu.partygames.core.engine.ReduceContext
import hu.partygames.core.engine.RuleSetting
import hu.partygames.core.engine.SetupContext
import hu.partygames.core.engine.Transition
import hu.partygames.core.model.PlayerId

private const val LINES = "lines"

/** More than anybody draws in the time; the camera lifts the pen often. */
private const val AIR_LINES = 100

data class ScribbleData(
    val deck: List<Card>,
    val seconds: Int,
    val lines: Int,
    val art: List<Ink> = emptyList(),
    val guesses: List<Pair<PlayerId, String>> = emptyList(),
    val winner: PlayerId? = null,
)

/**
 * A few lines and a few seconds to draw something odd while the others watch: steps "draw", "guess",
 * "judge" (the artist picks who got it) and "show". Everybody draws in turn.
 */
@Suppress("TooManyFunctions") // One function per hook of the template.
class QuickSketchNet(private val cards: List<Card>, private val air: Boolean = false) : TableGame<ScribbleData>() {
    override val meta = meta(if (air) "air-draw" else "quick-sketch", 3, 12)
    override fun swap(state: TableState<ScribbleData>, context: ReduceContext): ScribbleData? {
        val cards = state.data.deck.swapped(state.round)?.takeIf { state.step == "draw" } ?: return null
        return state.data.copy(deck = cards)
    }
    override val rules = if (air) {
        schema(
            rounds(1, 2, 3, default = 1),
            RuleSetting.Choice(TableRules.SECONDS, listOf(30, 60, 90), default = 60),
            Grade.setting,
        )
    } else {
        schema(
            rounds(1, 2, 3, default = 1),
            RuleSetting.Choice(TableRules.SECONDS, listOf(10, 20, 30), default = 20),
            RuleSetting.Choice(LINES, listOf(3, 5, 10), default = 5),
            Grade.setting,
        )
    }

    override fun deal(context: SetupContext): Pair<ScribbleData, Int> {
        val deck = cards.dealt(context, context.rules.number(TableRules.ROUNDS) * context.players.size)
        val lines = if (air) AIR_LINES else context.rules.number(LINES)
        val data = ScribbleData(deck, context.rules.number(TableRules.SECONDS), lines)
        return data to if (deck.isEmpty()) 0 else context.rules.number(TableRules.ROUNDS) * context.players.size
    }

    override fun open(state: TableState<ScribbleData>, context: ReduceContext) =
        Opening(ScribbleData(state.data.deck, state.data.seconds, state.data.lines), "draw")

    override fun expected(state: TableState<ScribbleData>): Set<PlayerId> = when (state.step) {
        "draw", "judge" -> setOf(state.turn.id)
        "guess" -> state.ids.toSet() - state.turn.id
        else -> emptySet()
    }

    override fun pen(state: TableState<ScribbleData>, player: PlayerId) =
        if (state.step == "draw") Pen(state.data.lines, live = true) else null

    override fun accepts(state: TableState<ScribbleData>, player: PlayerId, values: List<String>): Boolean =
        when (state.step) {
            "draw" -> values == listOf(DONE)
            "guess" -> values.firstOrNull()?.isNotBlank() == true
            else -> values.choice(state.data.guesses.size + 1) != null
        }

    override fun resolve(state: TableState<ScribbleData>, context: ReduceContext) = when (state.step) {
        "draw" -> state.copy(data = state.data.copy(art = state.sheets.values.flatten()), step = "guess").becomes()

        "guess" -> {
            val guesses = state.inputs.map { (player, values) -> player to values.first().trim() }
            state.copy(data = state.data.copy(guesses = guesses), step = "judge").becomes()
        }

        else -> judged(state)
    }

    /** The last choice, one past the guesses, is "nobody". */
    private fun judged(state: TableState<ScribbleData>): Transition<TableState<ScribbleData>> {
        val choice = state.inputs.values.firstOrNull()?.first()?.toInt()
        val winner = choice?.let { state.data.guesses.getOrNull(it)?.first }
        val points = winner?.let { mapOf(it to 1, state.turn.id to 1) }.orEmpty()
        return state.copy(data = state.data.copy(winner = winner), step = "show").plus(points).becomes()
    }

    private fun card(state: TableState<ScribbleData>) = state.data.deck.of(state.round).text

    override fun render(state: TableState<ScribbleData>, viewer: PlayerId?): TableView = when (state.step) {
        "draw" -> drawing(state, viewer)
        "guess" -> guessing(state, viewer)
        "judge" -> judging(state, viewer)
        else -> shown(state)
    }

    private fun drawing(state: TableState<ScribbleData>, viewer: PlayerId?): TableView {
        val name = state.turn.name
        val view = table(state, title = text("$name rajzol", "$name is drawing")).copy(seconds = state.data.seconds)
        val sheet = state.sheets[state.turn.id].orEmpty()
        return if (viewer == state.turn.id) {
            view.copy(secret = listOf(card(state)), task = Task.Draw(sheet, state.data.lines, live = true, air = air))
        } else {
            view.copy(drawing = Drawing(sheet))
        }
    }

    private fun guessing(state: TableState<ScribbleData>, viewer: PlayerId?): TableView {
        val view = table(state, title = text("Mi ez?", "What is it?")).copy(drawing = Drawing(state.data.art))
        val task = viewer?.takeIf { it != state.turn.id }?.let { Task.Write(listOf(text("A tipped", "Your guess"))) }
        val secret = if (viewer == state.turn.id) listOf(card(state)) else emptyList()
        return view.copy(task = task, secret = secret)
    }

    private fun judging(state: TableState<ScribbleData>, viewer: PlayerId?): TableView {
        val name = state.turn.name
        val view = table(state, title = text("$name dönt: ki találta el?", "$name decides: who got it?"))
        val options = state.data.guesses.map { (player, guess) -> same("${state.name(player)}: $guess") } +
            text("Senki", "Nobody")
        return view.copy(
            drawing = Drawing(state.data.art),
            task = viewer?.takeIf { it == state.turn.id }?.let { Task.Pick(options) },
            secret = if (viewer == state.turn.id) listOf(card(state)) else emptyList(),
            board = state.data.guesses.map { (player, guess) -> Line(same(guess), listOf(same(state.name(player)))) },
        )
    }

    private fun shown(state: TableState<ScribbleData>): TableView {
        val winner = state.data.winner
        val info = winner?.let { text("Eltalálta: ${state.name(it)}", "Got it: ${state.name(it)}") }
            ?: text("Senki nem találta el.", "Nobody got it.")
        return table(state, title = card(state), info = info).copy(drawing = Drawing(state.data.art, replay = true))
    }
}
