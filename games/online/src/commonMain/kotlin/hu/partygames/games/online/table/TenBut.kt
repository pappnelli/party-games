package hu.partygames.games.online.table

import hu.partygames.core.content.Card
import hu.partygames.core.engine.ReduceContext
import hu.partygames.core.engine.SetupContext
import hu.partygames.core.engine.Transition
import hu.partygames.core.engine.penalties
import hu.partygames.core.model.PlayerId
import kotlin.math.abs
import kotlin.math.roundToInt

private const val LOW = 1
private const val HIGH = 10

data class TenData(val ideas: List<Card>, val flaw: String = "", val ratings: Map<PlayerId, Int> = emptyMap())

/** "A ten, but…": one player writes the catch, everyone rates; the closest to the average scores. */
class TenBut(private val ideas: List<Card>) : TableGame<TenData>() {
    override val meta = meta("ten-but", 3)
    override val rules = schema(rounds(5, 8, 12, default = 8))

    override fun deal(context: SetupContext): Pair<TenData, Int> {
        val deck = ideas.shuffledFor(context)
        return TenData(deck) to if (deck.isEmpty()) 0 else context.rules.number(TableRules.ROUNDS)
    }

    override fun open(state: TableState<TenData>, context: ReduceContext) =
        Opening(state.data.copy(flaw = "", ratings = emptyMap()), "write")

    override fun expected(state: TableState<TenData>): Set<PlayerId> = when (state.step) {
        "write" -> setOf(state.turn.id)
        "rate" -> state.ids.toSet()
        else -> emptySet()
    }

    override fun accepts(state: TableState<TenData>, player: PlayerId, values: List<String>): Boolean =
        if (state.step == "write") {
            values.firstOrNull()?.isNotBlank() == true
        } else {
            values.firstOrNull()?.toIntOrNull() in LOW..HIGH
        }

    override fun resolve(state: TableState<TenData>, context: ReduceContext): Transition<TableState<TenData>> {
        if (state.step == "write") {
            // Nobody wrote anything: the idea shown on screen is used.
            val flaw = state.inputs[state.turn.id]?.first()?.trim() ?: state.data.ideas.of(state.round).text.hu
            return state.copy(data = state.data.copy(flaw = flaw), step = "rate").becomes()
        }
        val ratings = state.inputs.mapValues { it.value.first().toInt() }
        val average = if (ratings.isEmpty()) 0.0 else ratings.values.average()
        val distance = ratings.mapValues { abs(it.value - average) }
        val closest = distance.filterValues { it == distance.values.minOrNull() }.keys
        val farthest = distance.filterValues { it == distance.values.maxOrNull() }.keys - closest
        return state.copy(data = state.data.copy(ratings = ratings), step = "reveal")
            .plus(closest.each(1))
            .becomes(penalties(farthest, 1))
    }

    override fun render(state: TableState<TenData>, viewer: PlayerId?): TableView {
        val author = state.turn.name
        val idea = state.data.ideas.of(state.round).text
        val view = table(state, title = same("10/10 … ${state.data.flaw}"))
        return when (state.step) {
            "write" -> view.copy(
                title = text("Tízes, de…", "A ten, but…"),
                info = text("$author írja a „de…” részt.", "$author writes the “but…”."),
                secret = if (viewer == state.turn.id) {
                    listOf(text("Ötlet: ${idea.hu}", "Idea: ${idea.en}"))
                } else {
                    emptyList()
                },
                task = Task.Write(listOf(text("…de", "…but"))),
            )

            "rate" -> view.copy(
                info = text("Hányast adsz így?", "What is the score now?"),
                task = Task.Rate(LOW, HIGH),
            )

            else -> {
                val ratings = state.data.ratings
                val average = if (ratings.isEmpty()) 0 else ratings.values.average().roundToInt()
                view.copy(
                    info = text("Átlag: $average", "Average: $average"),
                    board = ratings.entries.sortedByDescending { it.value }
                        .map { Line(same("${state.name(it.key)}: ${it.value}"), strong = it.value == average) },
                )
            }
        }
    }
}
