package hu.partygames.games.online.table

import hu.partygames.core.content.Card
import hu.partygames.core.content.Heat
import hu.partygames.core.content.dealt
import hu.partygames.core.engine.ReduceContext
import hu.partygames.core.engine.RuleSetting
import hu.partygames.core.engine.SetupContext
import hu.partygames.core.engine.Transition
import hu.partygames.core.model.PlayerId

data class FriendingData(
    val deck: List<Card>,
    val seconds: Int,
    val groups: List<List<PlayerId>> = emptyList(),
    /** The profile cards: what a partner could be asked about. */
    val facts: Map<PlayerId, Map<String, String>> = emptyMap(),
)

/** New pairs every round; each phone shows who to find and what to talk about. */
class FriendingNet(private val questions: List<Card>) : TableGame<FriendingData>() {
    override val meta = meta("speed-friending", 4)
    override fun swap(state: TableState<FriendingData>, context: ReduceContext): FriendingData? {
        val cards = state.data.deck.swapped(state.round)?.takeIf { state.step == "talk" } ?: return null
        return state.data.copy(deck = cards)
    }
    override val rules = schema(
        rounds(3, 5, 8, default = 5),
        RuleSetting.Choice(TableRules.SECONDS, listOf(120, 180, 300), 180),
        Heat.setting,
    )

    override fun deal(context: SetupContext): Pair<FriendingData, Int> {
        val deck = questions.dealt(context, context.rules.number(TableRules.ROUNDS))
        return FriendingData(deck, context.rules.number(TableRules.SECONDS), facts = context.answers()) to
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

    /** One question about each partner who filled in a profile card; a new one every round. */
    private fun starters(state: TableState<FriendingData>, partners: List<PlayerId>) = partners.mapNotNull { partner ->
        val known = ProfileQuestions.filter { it.key in state.data.facts[partner].orEmpty() }
        known.takeIf { it.isNotEmpty() }?.let {
            val ask = it[(state.round - 1) % it.size].about.fill("name", state.name(partner))
            text("Kérdezd meg: ${ask.hu}", "Ask: ${ask.en}")
        }
    }

    override fun render(state: TableState<FriendingData>, viewer: PlayerId?): TableView {
        val group = state.data.groups.firstOrNull { viewer in it }
        val partners = group?.let { it - setOfNotNull(viewer) }
        val secret = partners?.let {
            listOf(text("Beszélgess vele: ${state.names(it)}", "Talk to: ${state.names(it)}")) + starters(state, it)
        }
        return table(state, title = state.data.deck.of(state.round).text).copy(
            secret = secret.orEmpty(),
            board = state.data.groups.map { Line(same(state.names(it))) },
            seconds = state.data.seconds,
        )
    }
}
