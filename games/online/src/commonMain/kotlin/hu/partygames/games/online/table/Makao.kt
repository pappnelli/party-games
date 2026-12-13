package hu.partygames.games.online.table

import hu.partygames.core.content.LocalizedText
import hu.partygames.core.engine.Effect
import hu.partygames.core.engine.ReduceContext
import hu.partygames.core.engine.RuleSetting
import hu.partygames.core.engine.SetupContext
import hu.partygames.core.engine.Transition
import hu.partygames.core.engine.penalties
import hu.partygames.core.model.PlayerId
import hu.partygames.games.cards.PlayingCard

private const val HAND = 5
private const val DRAW_CARD = 7
private const val SKIP_CARD = 8
private const val PENALTY = 2

private const val DRAW = "a0"
private const val CALL = "a1"

object MakaoRules {
    /** 0: Hungarian cards, 1: French, 2: the colour deck. */
    const val DECK = "cards"
    const val CALL = "call"
}

data class MakaoData(
    val style: CardStyle,
    val mustCall: Boolean,
    val table: Deal = Deal(emptyMap(), emptyList(), emptyList()),
    val current: PlayerId? = null,
    val direction: Int = 1,
    /** Cards waiting for whoever cannot pass the sevens on. */
    val pending: Int = 0,
    /** The suit asked for with a wild card. */
    val wanted: Int? = null,
    val called: Set<PlayerId> = emptySet(),
    val winner: PlayerId? = null,
    val note: LocalizedText? = null,
    val moves: Int = 0,
)

/**
 * Makaó: match the suit or the rank; seven makes the next one draw, eight skips, the ace turns the order
 * round, the under (jack) is wild. Steps "turn:N", "suit:N", "over:N"; a round is one hand.
 */
@Suppress("TooManyFunctions") // One function per hook of the template and per move.
class Makao : TableGame<MakaoData>() {
    override val meta = meta("makao", 2, 8)
    override val rules = schema(
        rounds(1, 3, 5, default = 3),
        RuleSetting.Choice(MakaoRules.DECK, listOf(0, 1, 2), 0),
        RuleSetting.Toggle(MakaoRules.CALL, true),
    )

    override fun deal(context: SetupContext): Pair<MakaoData, Int> {
        val style = when (context.rules.number(MakaoRules.DECK)) {
            0 -> CardStyle.HUNGARIAN
            1 -> CardStyle.FRENCH
            else -> CardStyle.COLOURS
        }
        return MakaoData(style, context.rules.flag(MakaoRules.CALL)) to context.rules.number(TableRules.ROUNDS)
    }

    override fun open(state: TableState<MakaoData>, context: ReduceContext): Opening<MakaoData> {
        val data = state.data
        val deck = when (data.style) {
            // The Hungarian deck has 32 cards; a big table plays with two.
            CardStyle.HUNGARIAN -> deckOf(listOf(ACE) + (DRAW_CARD..13), copies = if (state.players.size > 4) 2 else 1)

            else -> deckOf(ACE..13)
        }
        val table = deal(deck, state.ids, HAND, upcard = true, context.random)
        val fresh = MakaoData(data.style, data.mustCall, table, state.turn.id, moves = data.moves)
        return Opening(fresh, "turn:${data.moves}")
    }

    private fun TableState<MakaoData>.kind() = step.substringBefore(':')

    private fun TableState<MakaoData>.to(kind: String, next: MakaoData) =
        copy(data = next.copy(moves = data.moves + 1), step = "$kind:${data.moves + 1}")

    override fun expected(state: TableState<MakaoData>): Set<PlayerId> =
        if (state.kind() == "over") emptySet() else setOfNotNull(state.data.current)

    private fun legal(data: MakaoData, card: PlayingCard): Boolean {
        val top = data.table.pile.last()
        return when {
            data.pending > 0 -> card.rank == DRAW_CARD
            card.rank == JACK -> true
            data.wanted != null -> card.suit == data.wanted
            else -> card.suit == top.suit || card.rank == top.rank
        }
    }

    private fun canCall(data: MakaoData, player: PlayerId) =
        data.mustCall && data.table.hand(player).size == 2 && player !in data.called

    /** Calling "Makaó!" is not a move: the turn goes on. */
    override fun receive(
        state: TableState<MakaoData>,
        send: TableAction.Send,
        context: ReduceContext,
    ): Transition<TableState<MakaoData>> {
        val calls = send.values.firstOrNull() == CALL && state.kind() == "turn" &&
            send.player == state.data.current && canCall(state.data, send.player)
        return if (calls) {
            val name = state.name(send.player)
            val note = text("$name: Makaó!", "$name: Makaó!")
            val data = state.data.copy(called = state.data.called + send.player, note = note)
            Transition(state.copy(data = data))
        } else {
            super.receive(state, send, context)
        }
    }

    override fun accepts(state: TableState<MakaoData>, player: PlayerId, values: List<String>): Boolean {
        val reply = values.first()
        return if (state.kind() == "suit") {
            values.choice(SUIT_COUNT) != null
        } else {
            reply == DRAW || reply.move('c')?.let { state.data.table.hand(player).getOrNull(it) }
                ?.let { legal(state.data, it) } == true
        }
    }

    override fun resolve(state: TableState<MakaoData>, context: ReduceContext): Transition<TableState<MakaoData>> {
        val reply = state.inputs.values.firstOrNull()?.first()
        return if (state.kind() == "suit") {
            val suit = reply?.toInt() ?: context.random.nextInt(SUIT_COUNT)
            next(state, state.data.copy(wanted = suit), skip = false)
        } else {
            val card = reply?.move('c')?.let { state.data.table.hand(state.data.current!!)[it] }
            if (card == null) draw(state, context) else play(state, card, context)
        }
    }

    private fun draw(state: TableState<MakaoData>, context: ReduceContext): Transition<TableState<MakaoData>> {
        val data = state.data
        val player = data.current!!
        val count = maxOf(1, data.pending)
        val drawn = data.table.draw(player, count, context.random)
        val note = text("${state.name(player)} húzott: $count", "${state.name(player)} drew $count")
        val after = data.copy(table = drawn, pending = 0, called = data.called - player, note = note)
        // Only a run of sevens costs a sip.
        return next(state, after, skip = false, effects = if (data.pending > 0) penalties(listOf(player), 1) else null)
    }

    private fun play(
        state: TableState<MakaoData>,
        card: PlayingCard,
        context: ReduceContext,
    ): Transition<TableState<MakaoData>> {
        val data = state.data
        val player = data.current!!
        var table = data.table.discard(player, card)
        if (table.hand(player).isEmpty()) return win(state, data.copy(table = table, wanted = null), player)
        val forgot = data.mustCall && table.hand(player).size == 1 && player !in data.called
        if (forgot) table = table.draw(player, PENALTY, context.random)
        val name = state.name(player)
        val note = if (forgot) {
            text("$name nem mondta, hogy Makaó: +$PENALTY lap", "$name forgot to call Makaó: +$PENALTY cards")
        } else {
            null
        }
        val after = data.copy(
            table = table,
            wanted = null,
            pending = data.pending + if (card.rank == DRAW_CARD) PENALTY else 0,
            direction = if (card.rank == ACE) -data.direction else data.direction,
            called = if (table.hand(player).size > 1) data.called - player else data.called,
            note = note,
        )
        // With two at the table turning round means playing again.
        val again = card.rank == ACE && state.players.size == 2
        return if (card.rank == JACK) {
            state.to("suit", after).becomes()
        } else {
            next(state, after, skip = card.rank == SKIP_CARD || again)
        }
    }

    private fun next(
        state: TableState<MakaoData>,
        data: MakaoData,
        skip: Boolean,
        effects: List<Effect>? = null,
    ): Transition<TableState<MakaoData>> {
        var player = state.ids.after(data.current!!, data.direction)!!
        if (skip) player = state.ids.after(player, data.direction)!!
        return state.to("turn", data.copy(current = player)).becomes(effects.orEmpty())
    }

    private fun win(
        state: TableState<MakaoData>,
        data: MakaoData,
        winner: PlayerId,
    ): Transition<TableState<MakaoData>> = state.to("over", data.copy(winner = winner, pending = 0))
        .plus(mapOf(winner to 1))
        .becomes(penalties(state.ids - winner, 1))

    override fun render(state: TableState<MakaoData>, viewer: PlayerId?): TableView {
        val data = state.data
        val style = data.style
        val over = state.kind() == "over"
        val name = state.name(data.current!!)
        val view = table(
            state,
            title = data.winner?.let { text("${state.name(it)} nyert!", "${state.name(it)} wins!") }
                ?: text("$name jön", "$name's turn"),
            info = info(data),
        ).copy(
            status = same(state.ids.joinToString("   ") { "${state.name(it)}: ${data.table.hand(it).size} 🃏" }),
            cards = listOf(style.face(data.table.pile.last())),
        )
        val playing = !over && state.kind() == "turn" && viewer == data.current
        val hand = viewer?.let { data.table.hand(it) }.orEmpty()
        return view.copy(
            hand = hand.mapIndexed { index, card ->
                style.face(card, "c$index".takeIf { playing && legal(data, card) })
            },
            task = when {
                over -> null
                state.kind() == "suit" -> Task.Pick((0 until SUIT_COUNT).map { same(style.suit(it)) })
                else -> Task.Play(actions(data))
            },
        )
    }

    private fun actions(data: MakaoData): List<LocalizedText> {
        val count = data.pending
        val draw = if (count > 0) text("Felveszem: +$count lap", "I take $count cards") else text("Húzok", "Draw")
        val call = text("Makaó!", "Makaó!").takeIf { canCall(data, data.current!!) }
        return listOfNotNull(draw, call)
    }

    private fun info(data: MakaoData): LocalizedText? {
        val asked = data.wanted?.let { data.style.suit(it) }
        val lines = listOfNotNull(
            data.note,
            asked?.let { text("Kért szín: $it", "Suit asked for: $it") },
            data.pending.takeIf { it > 0 }?.let { text("Felveendő lapok: $it", "Cards to take: $it") },
        )
        return lines.takeIf { it.isNotEmpty() }?.let { all ->
            text(all.joinToString("\n") { it.hu }, all.joinToString("\n") { it.en })
        }
    }
}
