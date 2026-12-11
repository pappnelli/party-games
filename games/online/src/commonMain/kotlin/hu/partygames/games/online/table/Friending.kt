package hu.partygames.games.online.table

import hu.partygames.core.content.Card
import hu.partygames.core.engine.ReduceContext
import hu.partygames.core.engine.RuleSetting
import hu.partygames.core.engine.SetupContext
import hu.partygames.core.engine.Transition
import hu.partygames.core.model.PlayerId

data class FriendingData(val deck: List<Card>, val seconds: Int, val groups: List<List<PlayerId>> = emptyList())

/** New pairs every round; each phone shows who to find and what to talk about. */
class FriendingNet(private val questions: List<Card>) : TableGame<FriendingData>() {
    override val meta = meta("speed-friending", 4)
    override val rules = schema(
        rounds(3, 5, 8, default = 5),
        RuleSetting.Choice(TableRules.SECONDS, listOf(120, 180, 300), 180),
    )

    override fun deal(context: SetupContext): Pair<FriendingData, Int> {
        val deck = questions.shuffledFor(context)
        return FriendingData(deck, context.rules.number(TableRules.SECONDS)) to
            if (deck.isEmpty()) 0 else context.rules.number(TableRules.ROUNDS)
    }

    /** Round-robin: one player stays, the others rotate. With an odd count three talk together. */
    private fun pairs(players: List<PlayerId>, round: Int): List<List<PlayerId>> {
        val rest = players.drop(1)
        val shift = (round - 1) % rest.size
        val circle = listOf(players.first()) + rest.drop(shift) + rest.take(shift)
        val pairs = (0 until circle.size / 2).map { listOf(circle[it], circle[circle.lastIndex - it]) }
        return if (circle.size % 2 == 0) pairs else pairs.dropLast(1) + listOf(pairs.last() + circle[circle.size / 2])
    }

    override fun open(state: TableState<FriendingData>, context: ReduceContext) =
        Opening(state.data.copy(groups = pairs(state.ids, state.round)), "talk")

    override fun expected(state: TableState<FriendingData>): Set<PlayerId> = emptySet()

    override fun resolve(
        state: TableState<FriendingData>,
        context: ReduceContext,
    ): Transition<TableState<FriendingData>> = Transition(state)

    override fun render(state: TableState<FriendingData>, viewer: PlayerId?): TableView {
        val group = state.data.groups.firstOrNull { viewer in it }
        val partners = group?.let { state.names(it - setOfNotNull(viewer)) }
        return table(state, title = state.data.deck.of(state.round).text).copy(
            secret = partners?.let { listOf(text("Beszélgess vele: $it", "Talk to: $it")) }.orEmpty(),
            board = state.data.groups.map { Line(same(state.names(it))) },
            seconds = state.data.seconds,
        )
    }
}
