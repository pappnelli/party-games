package hu.partygames.games.online.table

import hu.partygames.core.engine.ReduceContext
import hu.partygames.core.engine.SetupContext
import hu.partygames.core.engine.Transition
import hu.partygames.core.engine.penalties
import hu.partygames.core.model.PlayerId

private const val MIN_WAIT = 2000L
private const val MAX_WAIT = 6000L
private const val EARLY_WEIGHT = 2

data class ReflexData(val goAt: Long = 0, val reactions: Map<PlayerId, Long> = emptyMap())

/**
 * Fastest hand over the network. Every phone knows the server's clock, so all turn green at the same
 * moment and the press time, not the arrival time, decides.
 */
class ReflexNet : TableGame<ReflexData>() {
    override val meta = meta("fastest-hand", 2)
    override val rules = schema(rounds(5, 10, 15, default = 5))

    override fun deal(context: SetupContext) = ReflexData() to context.rules.number(TableRules.ROUNDS)

    override fun open(state: TableState<ReflexData>, context: ReduceContext) =
        Opening(ReflexData(goAt = context.now + context.random.nextLong(MIN_WAIT, MAX_WAIT)), "go")

    override fun expected(state: TableState<ReflexData>): Set<PlayerId> =
        if (state.step == "go") state.ids.toSet() else emptySet()

    override fun resolve(state: TableState<ReflexData>, context: ReduceContext): Transition<TableState<ReflexData>> {
        val reactions = state.times.mapValues { it.value - state.data.goAt }
        val early = reactions.filterValues { it < 0 }.keys
        val fair = reactions.filterValues { it >= 0 }
        val winner = fair.minByOrNull { it.value }?.key
        val slowest = fair.maxByOrNull { it.value }?.key?.takeIf { fair.size > 1 }
        return state.copy(data = state.data.copy(reactions = reactions), step = "reveal")
            .plus(listOfNotNull(winner).each(1))
            .becomes(penalties(early, EARLY_WEIGHT) + penalties(listOfNotNull(slowest), 1))
    }

    override fun render(state: TableState<ReflexData>, viewer: PlayerId?): TableView {
        val view = table(state, title = text("Gyorsabb kéz", "Fastest hand"))
        if (state.step == "go") {
            return view.copy(
                info = text("Várd meg a zöldet!", "Wait for green!"),
                task = Task.Buzz(state.data.goAt),
            )
        }
        val ranking = state.data.reactions.entries.sortedBy { if (it.value < 0) Long.MAX_VALUE else it.value }
        return view.copy(
            board = ranking.mapIndexed { index, (player, millis) ->
                val name = state.name(player)
                val line = if (millis < 0) {
                    text("$name: korai!", "$name: too early!")
                } else {
                    same("$name: $millis ms")
                }
                Line(line, strong = index == 0 && millis >= 0)
            },
        )
    }
}
