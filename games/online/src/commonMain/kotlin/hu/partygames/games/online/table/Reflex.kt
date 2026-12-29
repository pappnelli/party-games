package hu.partygames.games.online.table

import hu.partygames.core.engine.ReduceContext
import hu.partygames.core.engine.RuleSetting
import hu.partygames.core.engine.SetupContext
import hu.partygames.core.engine.Transition
import hu.partygames.core.engine.penalties
import hu.partygames.core.model.PlayerId
import hu.partygames.games.quick.GRACE_MILLIS
import hu.partygames.games.quick.PICTURE_MILLIS
import hu.partygames.games.quick.Signal
import hu.partygames.games.quick.signal

private const val MIN_WAIT = 2000L
private const val MAX_WAIT = 6000L
private const val EARLY_WEIGHT = 2

data class ReflexData(
    val level: Int = 1,
    val classic: Boolean = false,
    val goAt: Long = 0,
    val signal: Signal? = null,
    val reactions: Map<PlayerId, Long> = emptyMap(),
)

/**
 * Fastest hand over the network. Every phone knows the server's clock, so all turn green at the same
 * moment and the press time, not the arrival time, decides.
 */
class ReflexNet : TableGame<ReflexData>() {
    override val meta = meta("fastest-hand", 2)
    override val rules = schema(
        rounds(5, 10, 15, default = 5),
        RuleSetting.Choice("tasks", listOf(0, 1), default = 0),
        RuleSetting.Choice("level", listOf(0, 1, 2), default = 1),
    )

    override fun deal(context: SetupContext) = ReflexData(
        level = context.rules.number("level"),
        classic = context.rules.number("tasks") == 1,
    ) to context.rules.number(TableRules.ROUNDS)

    override fun open(state: TableState<ReflexData>, context: ReduceContext): Opening<ReflexData> {
        val data = state.data
        val next = signal(state.players, data.level, data.classic, data.signal?.kind, context.random)
        val row = PICTURE_MILLIS * next.fits.coerceAtLeast(0)
        val goAt = context.now + context.random.nextLong(MIN_WAIT, MAX_WAIT) + row
        return Opening(data.copy(goAt = goAt, signal = next, reactions = emptyMap()), "go")
    }

    override fun expected(state: TableState<ReflexData>): Set<PlayerId> =
        if (state.step == "go") state.ids.toSet() else emptySet()

    override fun resolve(state: TableState<ReflexData>, context: ReduceContext): Transition<TableState<ReflexData>> {
        val reactions = state.times.mapValues { it.value - state.data.goAt }
        // With pictures the right one goes by, and a press after it is as wrong as one before it.
        val pictured = !state.data.signal?.pictures.isNullOrEmpty()
        val window = if (pictured) PICTURE_MILLIS + GRACE_MILLIS else Long.MAX_VALUE
        val fair = reactions.filterValues { it in 0..window }
        val early = reactions.keys - fair.keys
        val winner = fair.minByOrNull { it.value }?.key
        val slowest = fair.maxByOrNull { it.value }?.key?.takeIf { fair.size > 1 }
        return state.copy(data = state.data.copy(reactions = reactions), step = "reveal")
            .plus(listOfNotNull(winner).each(1))
            .becomes(penalties(early, EARLY_WEIGHT) + penalties(listOfNotNull(slowest), 1))
    }

    override fun render(state: TableState<ReflexData>, viewer: PlayerId?): TableView {
        val view = table(state, title = text("Csapj le!", "Slam It!"))
        val signal = state.data.signal
        if (state.step == "go" && signal != null) {
            val pictured = signal.pictures.isNotEmpty()
            return view.copy(
                info = if (pictured) {
                    text("Csak a feladatnak megfelelőre koppints!", "Tap only on the one that fits!")
                } else {
                    text("Várd meg a zöldet!", "Wait for green!")
                },
                task = Task.Buzz(state.data.goAt, signal.task, signal.pictures, PICTURE_MILLIS, signal.fits),
            )
        }
        val pictured = !state.data.signal?.pictures.isNullOrEmpty()
        val ranking = state.data.reactions.entries.sortedBy { if (it.value < 0) Long.MAX_VALUE else it.value }
        return view.copy(
            board = ranking.mapIndexed { index, (player, millis) ->
                val name = state.name(player)
                val missed = millis < 0 || (pictured && millis > PICTURE_MILLIS + GRACE_MILLIS)
                val line = if (missed) {
                    text("$name: elsiette!", "$name: wrong moment!")
                } else {
                    same("$name: $millis ms")
                }
                Line(line, strong = index == 0 && millis >= 0)
            },
        )
    }
}
