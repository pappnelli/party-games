package hu.partygames.games.online.table

import hu.partygames.core.engine.ReduceContext
import hu.partygames.core.engine.RuleSetting
import hu.partygames.core.engine.SetupContext
import hu.partygames.core.engine.Transition
import hu.partygames.core.engine.penalties
import hu.partygames.core.model.PlayerId

private val Suits = listOf(
    text("Kőr", "Hearts"),
    text("Káró", "Diamonds"),
    text("Treff", "Clubs"),
    text("Pikk", "Spades"),
)

private val Stakes = listOf(1, 2, 3, 5)

object RaceNetRules {
    const val LENGTH = "length"
}

data class RaceNetData(
    val length: Int,
    val suits: Map<PlayerId, Int> = emptyMap(),
    val stakes: Map<PlayerId, Int> = emptyMap(),
    val positions: List<Int> = List(Suits.size) { 0 },
    val card: Int? = null,
)

/** Everyone bets on their own phone; the host draws the cards and the race runs on the big screen. */
class RaceNet : TableGame<RaceNetData>() {
    override val meta = meta("horse-race", 2)
    override val rules =
        schema(rounds(1, 3, 5, default = 1), RuleSetting.Choice(RaceNetRules.LENGTH, listOf(5, 7, 9), 7))

    override fun deal(context: SetupContext) =
        RaceNetData(context.rules.number(RaceNetRules.LENGTH)) to context.rules.number(TableRules.ROUNDS)

    override fun open(state: TableState<RaceNetData>, context: ReduceContext) =
        Opening(RaceNetData(state.data.length), "suit")

    override fun expected(state: TableState<RaceNetData>): Set<PlayerId> =
        if (state.step == "suit" || state.step == "stake") state.ids.toSet() else emptySet()

    override fun accepts(state: TableState<RaceNetData>, player: PlayerId, values: List<String>): Boolean =
        values.choice(if (state.step == "suit") Suits.size else Stakes.size) != null

    override fun resolve(state: TableState<RaceNetData>, context: ReduceContext): Transition<TableState<RaceNetData>> {
        val replies = state.inputs.mapValues { it.value.first().toInt() }
        return if (state.step == "suit") {
            state.copy(data = state.data.copy(suits = replies), step = "stake").becomes()
        } else {
            state.copy(data = state.data.copy(stakes = replies.mapValues { Stakes[it.value] }), step = "race").becomes()
        }
    }

    override fun proceed(state: TableState<RaceNetData>, context: ReduceContext): Transition<TableState<RaceNetData>>? {
        if (state.step != "race") return null
        val card = context.random.nextInt(Suits.size)
        val positions = state.data.positions.mapIndexed { suit, at -> if (suit == card) at + 1 else at }
        val data = state.data.copy(positions = positions, card = card)
        return if (positions[card] >= data.length) {
            finish(state.copy(data = data), card)
        } else {
            state.copy(data = data).becomes()
        }
    }

    /** Winners hand out double their stake (as points); the others drink it. */
    private fun finish(state: TableState<RaceNetData>, winner: Int): Transition<TableState<RaceNetData>> {
        val bets = state.data.stakes.filterKeys { it in state.data.suits }
        val (won, lost) = bets.entries.partition { state.data.suits[it.key] == winner }
        return state.copy(step = "finish")
            .plus(won.associate { it.key to it.value * 2 })
            .becomes(lost.flatMap { penalties(listOf(it.key), it.value) })
    }

    private fun track(state: TableState<RaceNetData>, suit: Int): Line {
        val at = state.data.positions[suit]
        val bar = "=".repeat(at) + ">" + "·".repeat((state.data.length - at).coerceAtLeast(0))
        val backers = state.data.suits.filterValues { it == suit }.keys
        val names = backers.joinToString { "${state.name(it)} ${state.data.stakes[it] ?: ""}".trim() }
        return Line(
            text("${Suits[suit].hu} $bar", "${Suits[suit].en} $bar"),
            if (backers.isEmpty()) emptyList() else listOf(same(names)),
            strong = at >= state.data.length,
        )
    }

    override fun render(state: TableState<RaceNetData>, viewer: PlayerId?): TableView {
        val view = table(state, title = text("Lóverseny", "Horse race"))
        return when (state.step) {
            "suit" -> view.copy(info = text("Melyik lóra teszel?", "Which horse?"), task = Task.Pick(Suits))

            "stake" -> view.copy(
                info = text("Mekkora a tét?", "How much?"),
                task = Task.Pick(Stakes.map { same("$it") }),
            )

            else -> view.copy(
                info = state.data.card?.let { text("Lap: ${Suits[it].hu}", "Card: ${Suits[it].en}") },
                board = Suits.indices.map { track(state, it) },
            )
        }
    }
}
