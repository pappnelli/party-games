package hu.partygames.games.online.table

import hu.partygames.core.engine.ReduceContext
import hu.partygames.core.engine.RuleSetting
import hu.partygames.core.engine.SetupContext
import hu.partygames.core.engine.Transition
import hu.partygames.core.engine.penalties
import hu.partygames.core.model.PlayerId
import kotlin.math.abs
import kotlin.math.max

private const val COLUMNS = 10
private const val ROWS = 7
private const val NEAR = 2
private const val FAR = 4

object ShadeRules {
    const val LABELS = "labels"
}

data class ShadeData(
    val labels: Boolean,
    val target: Int = 0,
    val clue: String = "",
    val marks: Map<PlayerId, Int> = emptyMap(),
)

/** One player describes a colour in a word or two, the others point at it on the grid. */
class Shades : TableGame<ShadeData>() {
    override val meta = meta("shades", 3, 12)

    /** Labels name every cell (A1, B2…), so nobody has to rely on telling colours apart. */
    override val rules = schema(rounds(4, 6, 10, default = 6), RuleSetting.Toggle(ShadeRules.LABELS, false))

    override fun deal(context: SetupContext) =
        ShadeData(context.rules.flag(ShadeRules.LABELS)) to context.rules.number(TableRules.ROUNDS)

    override fun open(state: TableState<ShadeData>, context: ReduceContext) = Opening(
        state.data.copy(target = context.random.nextInt(COLUMNS * ROWS), clue = "", marks = emptyMap()),
        "clue",
    )

    override fun expected(state: TableState<ShadeData>): Set<PlayerId> = when (state.step) {
        "clue" -> setOf(state.turn.id)
        "mark" -> state.ids.toSet() - state.turn.id
        else -> emptySet()
    }

    override fun accepts(state: TableState<ShadeData>, player: PlayerId, values: List<String>): Boolean =
        if (state.step == "clue") {
            values.firstOrNull()?.isNotBlank() == true
        } else {
            values.choice(COLUMNS * ROWS) != null
        }

    /** How many rings of cells away. */
    private fun distance(a: Int, b: Int) = max(abs(a % COLUMNS - b % COLUMNS), abs(a / COLUMNS - b / COLUMNS))

    override fun resolve(state: TableState<ShadeData>, context: ReduceContext): Transition<TableState<ShadeData>> {
        if (state.step == "clue") {
            val clue = state.inputs[state.turn.id]?.first()?.trim().orEmpty()
            return state.copy(data = state.data.copy(clue = clue), step = "mark").becomes()
        }
        val marks = state.inputs.mapValues { it.value.choice(COLUMNS * ROWS)!! }
        val points = marks.mapValues { (_, cell) -> max(0, NEAR + 1 - distance(cell, state.data.target)) }
        val scorers = points.filterValues { it > 0 }
        val lost = marks.filterValues { distance(it, state.data.target) >= FAR }.keys
        return state.copy(data = state.data.copy(marks = marks), step = "reveal")
            .plus(scorers + (state.turn.id to scorers.size))
            .becomes(penalties(lost, 1))
    }

    private fun grid(state: TableState<ShadeData>, target: Int?, marks: Map<Int, String> = emptyMap()) =
        ColourGrid(COLUMNS, ROWS, state.data.labels, target, marks)

    override fun render(state: TableState<ShadeData>, viewer: PlayerId?): TableView {
        val giver = state.turn
        val view = table(state)
        return when (state.step) {
            "clue" -> view.copy(
                title = text("${giver.name} egy színt ír körül", "${giver.name} describes a colour"),
                info = text("Egy-két szó, színnév nélkül!", "A word or two, no colour names!"),
                grid = if (viewer == giver.id) grid(state, state.data.target) else null,
                task = Task.Write(listOf(text("Körülírás", "Clue")), maxLength = 30),
            )

            "mark" -> view.copy(
                title = same(state.data.clue),
                info = text("Melyik színre gondolt?", "Which colour is it?"),
                task = Task.Colour(grid(state, null)),
            )

            else -> {
                val marks = state.data.marks.entries.groupBy({ it.value }, { state.name(it.key) })
                view.copy(
                    title = same(state.data.clue),
                    grid = grid(state, state.data.target, marks.mapValues { it.value.joinToString() }),
                )
            }
        }
    }
}
