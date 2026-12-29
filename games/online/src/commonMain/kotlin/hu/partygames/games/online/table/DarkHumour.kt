package hu.partygames.games.online.table

import hu.partygames.core.content.Card
import hu.partygames.core.content.Heat
import hu.partygames.core.content.dealt
import hu.partygames.core.content.dealtEnough
import hu.partygames.core.engine.ReduceContext
import hu.partygames.core.engine.SetupContext
import hu.partygames.core.engine.Transition
import hu.partygames.core.engine.penalties
import hu.partygames.core.model.PlayerId

private const val HAND = 6

data class HumourData(
    val prompts: List<Card>,
    val pile: List<Card>,
    val hands: Map<PlayerId, List<Card>> = emptyMap(),
    /** Who put which card on the table, in shuffled order. */
    val played: List<Pair<PlayerId, Card>> = emptyList(),
    val votes: Map<PlayerId, Int> = emptyMap(),
)

/** Answer the prompt with a card from your hand; everyone votes for the best one. */
class DarkHumour(private val prompts: List<Card>, private val answers: List<Card>) : TableGame<HumourData>() {
    override val meta = meta("dark-humour", 3, 12)
    override fun swap(state: TableState<HumourData>, context: ReduceContext): HumourData? {
        val cards = state.data.prompts.swapped(state.round)?.takeIf { state.step == "play" } ?: return null
        return state.data.copy(prompts = cards)
    }

    override val rules = schema(rounds(5, 8, 12, default = 8), Heat.setting)

    override fun deal(context: SetupContext): Pair<HumourData, Int> {
        val deck = prompts.dealt(context, context.rules.number(TableRules.ROUNDS))
        val pile = answers.dealtEnough(context, HAND * context.players.size)
        val enough = pile.size >= HAND * context.players.size
        return HumourData(deck, pile) to if (enough) minOf(context.rules.number(TableRules.ROUNDS), deck.size) else 0
    }

    override fun open(state: TableState<HumourData>, context: ReduceContext): Opening<HumourData> {
        // Everyone draws back up to a full hand; used cards go to the bottom of the pile.
        var pile = state.data.pile + state.data.played.map { it.second }
        val hands = state.ids.associateWith { player ->
            val kept = state.data.hands[player].orEmpty() - state.data.played.map { it.second }.toSet()
            val drawn = pile.take(HAND - kept.size)
            pile = pile.drop(drawn.size)
            kept + drawn
        }
        return Opening(state.data.copy(pile = pile, hands = hands, played = emptyList(), votes = emptyMap()), "play")
    }

    private fun others(data: HumourData, voter: PlayerId) = data.played.indices.filter {
        data.played[it].first != voter
    }

    override fun expected(state: TableState<HumourData>): Set<PlayerId> = when (state.step) {
        "play" -> state.ids.toSet()
        "vote" -> state.ids.filter { others(state.data, it).isNotEmpty() }.toSet()
        else -> emptySet()
    }

    override fun accepts(state: TableState<HumourData>, player: PlayerId, values: List<String>): Boolean {
        val size = if (state.step == "play") state.data.hands[player]?.size ?: 0 else others(state.data, player).size
        return values.choice(size) != null
    }

    override fun resolve(state: TableState<HumourData>, context: ReduceContext): Transition<TableState<HumourData>> =
        if (state.step == "play") {
            val played = state.inputs.map { (player, values) ->
                player to state.data.hands.getValue(player)[values.choice(HAND)!!]
            }.shuffled(context.random)
            val next = if (played.size > 1) "vote" else "reveal"
            state.copy(data = state.data.copy(played = played), step = next).becomes()
        } else {
            val votes = state.inputs.mapValues { (voter, values) ->
                others(state.data, voter)[values.choice(state.data.played.size)!!]
            }
            val points = votes.values.groupingBy { state.data.played[it].first }.eachCount()
            val ignored = state.data.played.map { it.first }.filter { it !in points }
            state.copy(data = state.data.copy(votes = votes), step = "reveal")
                .plus(points)
                .becomes(if (votes.isEmpty()) emptyList() else penalties(ignored, 1))
        }

    override fun render(state: TableState<HumourData>, viewer: PlayerId?): TableView {
        val data = state.data
        val view = table(state, title = data.prompts.of(state.round).text)
        return when (state.step) {
            "play" -> view.copy(
                info = text("Válassz egy lapot a kezedből!", "Play a card from your hand!"),
                task = Task.Pick(data.hands[viewer].orEmpty().map { it.text }),
            )

            "vote" -> view.copy(
                info = text("Melyik a legjobb?", "Which one is the best?"),
                task = viewer?.let { voter -> Task.Pick(others(data, voter).map { data.played[it].second.text }) },
                board = data.played.map { Line(it.second.text) },
            )

            else -> view.copy(
                board = data.played.mapIndexed { index, (author, card) ->
                    val fans = data.votes.filterValues { it == index }.keys
                    Line(
                        card.text,
                        listOf(same(state.name(author) + if (fans.isEmpty()) "" else " · + ${state.names(fans)}")),
                        strong = fans.isNotEmpty(),
                    )
                },
            )
        }
    }
}
