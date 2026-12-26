package hu.partygames.games.online.table

import hu.partygames.core.content.LocalizedText
import hu.partygames.core.engine.ReduceContext
import hu.partygames.core.engine.SetupContext
import hu.partygames.core.engine.Transition
import hu.partygames.core.engine.penalties
import hu.partygames.core.model.PlayerId
import hu.partygames.games.cards.PlayingCard

private const val HAND = 3
private const val BEST = 31
private const val ACE_VALUE = 11
private const val FIGURE_VALUE = 10
private const val WIN_POINTS = 3

private const val DRAW = 0
private const val TAKE = 1
private const val KNOCK = 2

object ThirtyOneRules {
    const val LIVES = "lives"
}

data class ThirtyOneData(
    val lives: Map<PlayerId, Int>,
    val table: Deal = Deal(emptyMap(), emptyList(), emptyList()),
    val current: PlayerId? = null,
    val starter: PlayerId? = null,
    val knocker: PlayerId? = null,
    val losers: Set<PlayerId> = emptySet(),
    val moves: Int = 0,
)

/** The best total in one suit: aces count 11, figures 10. */
internal fun thirtyOneScore(hand: List<PlayingCard>): Int = hand.groupBy { it.suit }.values.maxOfOrNull { suited ->
    suited.sumOf { if (it.rank == ACE) ACE_VALUE else minOf(it.rank, FIGURE_VALUE) }
} ?: 0

/**
 * Thirty-one: three cards each, draw and discard, knock when you dare; the lowest hand loses a life.
 * Steps "turn:N", "drop:N", "shown:N"; a game is one round of the template with many deals.
 */
@Suppress("TooManyFunctions") // One function per hook of the template and per move.
class ThirtyOne : TableGame<ThirtyOneData>() {
    override val meta = meta("thirty-one", 2, 8)
    override val rules = schema(
        hu.partygames.core.engine.RuleSetting.Choice(ThirtyOneRules.LIVES, listOf(1, 3, 5), 3),
    )

    override fun deal(context: SetupContext): Pair<ThirtyOneData, Int> {
        val lives = context.players.associate { it.id to context.rules.number(ThirtyOneRules.LIVES) }
        return ThirtyOneData(lives) to 1
    }

    override fun open(state: TableState<ThirtyOneData>, context: ReduceContext): Opening<ThirtyOneData> {
        val data = newDeal(state, state.ids.random(context.random), context)
        return Opening(data, "turn:0")
    }

    private fun alive(state: TableState<ThirtyOneData>) = state.ids.filter { state.data.lives.getValue(it) > 0 }

    private fun newDeal(state: TableState<ThirtyOneData>, starter: PlayerId, context: ReduceContext) = state.data.copy(
        table = deal(deckOf(ACE..13), alive(state), HAND, upcard = true, context.random),
        current = starter,
        starter = starter,
        knocker = null,
        losers = emptySet(),
    )

    private fun TableState<ThirtyOneData>.kind() = step.substringBefore(':')

    private fun TableState<ThirtyOneData>.to(kind: String, next: ThirtyOneData) =
        copy(data = next.copy(moves = data.moves + 1), step = "$kind:${data.moves + 1}")

    override fun expected(state: TableState<ThirtyOneData>): Set<PlayerId> =
        if (state.kind() == "shown") emptySet() else setOfNotNull(state.data.current)

    /** The actions on offer at the start of a turn. */
    private fun actions(data: ThirtyOneData): List<Int> =
        if (data.knocker == null) listOf(DRAW, TAKE, KNOCK) else listOf(DRAW, TAKE)

    override fun accepts(state: TableState<ThirtyOneData>, player: PlayerId, values: List<String>): Boolean {
        val reply = values.first()
        return if (state.kind() == "turn") {
            reply.move('a') in actions(state.data).indices
        } else {
            reply.move('c') in state.data.table.hand(player).indices
        }
    }

    override fun resolve(
        state: TableState<ThirtyOneData>,
        context: ReduceContext,
    ): Transition<TableState<ThirtyOneData>> {
        val reply = state.inputs.values.firstOrNull()?.first()
        // Whoever was not waited for draws, and throws back what was drawn.
        return if (state.kind() == "turn") {
            turn(state, reply?.move('a') ?: DRAW, context)
        } else {
            drop(state, reply?.move('c') ?: HAND, context)
        }
    }

    private fun turn(state: TableState<ThirtyOneData>, action: Int, context: ReduceContext) = with(state.data) {
        val player = current!!
        when (action) {
            KNOCK -> pass(state, copy(knocker = player), context)

            TAKE -> {
                val taken = table.pile.last()
                val hands = table.hands + (player to table.hand(player) + taken)
                state.to("drop", copy(table = table.copy(hands = hands, pile = table.pile.dropLast(1)))).becomes()
            }

            else -> state.to("drop", copy(table = table.draw(player, 1, context.random))).becomes()
        }
    }

    private fun drop(state: TableState<ThirtyOneData>, index: Int, context: ReduceContext) = with(state.data) {
        val player = current!!
        val after = copy(table = table.discard(player, table.hand(player)[index]))
        if (thirtyOneScore(after.table.hand(player)) == BEST) {
            showdown(state, after, after.table.hands.keys - player)
        } else {
            pass(state, after, context)
        }
    }

    /** The next one's turn, or the end of the deal once it is back at the knocker. */
    private fun pass(
        state: TableState<ThirtyOneData>,
        data: ThirtyOneData,
        context: ReduceContext,
    ): Transition<TableState<ThirtyOneData>> {
        val next = state.ids.after(data.current!!) { data.lives.getValue(it) > 0 }!!
        if (next != data.knocker) return state.to("turn", data.copy(current = next)).becomes()
        val scores = data.table.hands.mapValues { thirtyOneScore(it.value) }
        val lowest = scores.values.min()
        return showdown(state, data, scores.filterValues { it == lowest }.keys)
    }

    private fun showdown(
        state: TableState<ThirtyOneData>,
        data: ThirtyOneData,
        losers: Set<PlayerId>,
    ): Transition<TableState<ThirtyOneData>> {
        val lives = data.lives.mapValues { (player, left) -> if (player in losers) left - 1 else left }
        return state.to("shown", data.copy(lives = lives, losers = losers)).becomes(penalties(losers, 1))
    }

    override fun proceed(
        state: TableState<ThirtyOneData>,
        context: ReduceContext,
    ): Transition<TableState<ThirtyOneData>>? = if (state.kind() == "shown") afterShowdown(state, context) else null

    /** A new deal, or the end once only one has lives left. */
    private fun afterShowdown(
        state: TableState<ThirtyOneData>,
        context: ReduceContext,
    ): Transition<TableState<ThirtyOneData>> {
        val alive = alive(state)
        return if (alive.size <= 1) {
            state.plus(alive.associateWith { WIN_POINTS }).copy(finished = true).becomes()
        } else {
            val starter = state.ids.after(state.data.starter!!) { it in alive }!!
            state.to("turn", newDeal(state, starter, context)).becomes()
        }
    }

    private fun actionLabel(action: Int, top: LocalizedText): LocalizedText = when (action) {
        DRAW -> text("Húzok a pakliból", "Draw from the stock")
        TAKE -> text("Elveszem: ${top.hu}", "Take ${top.en}")
        else -> text("Kopogok", "Knock")
    }

    override fun render(state: TableState<ThirtyOneData>, viewer: PlayerId?): TableView {
        val data = state.data
        val shown = state.kind() == "shown"
        val knocked = data.knocker?.let { state.name(it) }
        val top = data.table.pile.lastOrNull()?.let { CardStyle.FRENCH.face(it) }
        val view = table(
            state,
            title = title(state),
            info = knocked?.takeIf { !shown }?.let { text("$it kopogott: utolsó kör!", "$it knocked: last turn!") },
        ).copy(
            status = lives(state),
            cards = listOfNotNull(top),
            board = if (shown) revealed(state) else emptyList(),
        )
        return ownCards(state, view, viewer, top?.label ?: same("–"))
    }

    private fun title(state: TableState<ThirtyOneData>): LocalizedText {
        val name = state.name(state.data.current!!)
        return when (state.kind()) {
            "shown" -> text("Terítés!", "Showdown!")
            "drop" -> text("$name eldob egy lapot", "$name throws a card away")
            else -> text("$name jön", "$name's turn")
        }
    }

    /** The viewer's hand, what it is worth and what can be done with it. */
    private fun ownCards(
        state: TableState<ThirtyOneData>,
        view: TableView,
        viewer: PlayerId?,
        top: LocalizedText,
    ): TableView {
        val data = state.data
        val dropping = state.kind() == "drop" && viewer == data.current
        val hand = viewer?.let { data.table.hand(it) }.orEmpty()
        val score = thirtyOneScore(hand)
        return view.copy(
            hand = hand.mapIndexed { index, card -> CardStyle.FRENCH.face(card, "c$index".takeIf { dropping }) },
            secret = listOfNotNull(text("Pontod: $score", "Your score: $score").takeIf { hand.isNotEmpty() }),
            task = when {
                state.kind() == "shown" -> null
                dropping -> Task.Play(emptyList())
                else -> Task.Play(actions(data).map { actionLabel(it, top) })
            },
        )
    }

    private fun lives(state: TableState<ThirtyOneData>): LocalizedText {
        fun line(word: String) = state.ids.joinToString("   ") {
            "${state.name(it)}: ${maxOf(0, state.data.lives.getValue(it))} $word"
        }
        return text(line("élet"), line("lives"))
    }

    private fun revealed(state: TableState<ThirtyOneData>): List<Line> = state.data.table.hands.map { (player, hand) ->
        val cards = hand.joinToString(" ") { CardStyle.FRENCH.face(it).label.hu }
        Line(same("${state.name(player)}: $cards = ${thirtyOneScore(hand)}"), strong = player in state.data.losers)
    }
}
