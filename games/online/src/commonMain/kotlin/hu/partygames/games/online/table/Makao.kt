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

private const val KING = 13

/** The first button: drawing, or closing a run of equal cards. */
private const val FIRST = "a0"

private enum class Button { DRAW, DONE, CALL, CATCH }

object MakaoRules {
    /** 0: Hungarian cards, 1: French, 2: the colour deck. */
    const val DECK = "cards"
    const val CALL = "call"
    const val MULTI = "multi"
    const val ESCAPE = "escape"
    const val CATCH = "catch"
}

/** What this table plays by. */
data class MakaoHouse(
    val mustCall: Boolean = true,
    /** Cards of one rank may be laid together. */
    val multi: Boolean = false,
    /** An eight or a king of the same suit passes the sevens on. */
    val escape: Boolean = false,
    /** A forgotten "Makaó!" costs cards only if somebody else notices. */
    val catching: Boolean = false,
)

data class MakaoData(
    val style: CardStyle,
    val house: MakaoHouse,
    val table: Deal = Deal(emptyMap(), emptyList(), emptyList()),
    val current: PlayerId? = null,
    val direction: Int = 1,
    /** Cards waiting for whoever cannot pass the sevens on. */
    val pending: Int = 0,
    /** The suit asked for with a wild card. */
    val wanted: Int? = null,
    val called: Set<PlayerId> = emptySet(),
    val winner: PlayerId? = null,
    /** How many cards the player in turn has laid down so far. */
    val laid: Int = 0,
    /** Who forgot to call and can still be caught. */
    val uncalled: PlayerId? = null,
    val note: LocalizedText? = null,
    val moves: Int = 0,
)

/**
 * Makaó: match the suit or the rank; seven makes the next one draw, eight skips, the ace turns the order
 * round, the under (jack) is wild. Steps "turn:N", "more:N", "suit:N", "over:N"; a round is one hand.
 */
@Suppress("TooManyFunctions") // One function per hook of the template and per move.
class Makao : TableGame<MakaoData>() {
    override val meta = meta("makao", 2, 8)
    override val rules = schema(
        rounds(1, 3, 5, default = 3),
        RuleSetting.Choice(MakaoRules.DECK, listOf(0, 1, 2), 0),
        RuleSetting.Toggle(MakaoRules.CALL, true),
        RuleSetting.Toggle(MakaoRules.MULTI, false),
        RuleSetting.Toggle(MakaoRules.ESCAPE, false),
        RuleSetting.Toggle(MakaoRules.CATCH, false),
    )

    override fun deal(context: SetupContext): Pair<MakaoData, Int> {
        val style = when (context.rules.number(MakaoRules.DECK)) {
            0 -> CardStyle.HUNGARIAN
            1 -> CardStyle.FRENCH
            else -> CardStyle.COLOURS
        }
        val house = MakaoHouse(
            mustCall = context.rules.flag(MakaoRules.CALL),
            multi = context.rules.flag(MakaoRules.MULTI),
            escape = context.rules.flag(MakaoRules.ESCAPE),
            catching = context.rules.flag(MakaoRules.CATCH),
        )
        return MakaoData(style, house) to context.rules.number(TableRules.ROUNDS)
    }

    override fun open(state: TableState<MakaoData>, context: ReduceContext): Opening<MakaoData> {
        val data = state.data
        val deck = when (data.style) {
            // The Hungarian deck has 32 cards; a big table plays with two.
            CardStyle.HUNGARIAN -> deckOf(listOf(ACE) + (DRAW_CARD..13), copies = if (state.players.size > 4) 2 else 1)

            else -> deckOf(ACE..13)
        }
        val table = deal(deck, state.ids, HAND, upcard = true, context.random)
        val fresh = MakaoData(data.style, data.house, table, state.turn.id, moves = data.moves)
        return Opening(fresh, "turn:${data.moves}")
    }

    private fun TableState<MakaoData>.kind() = step.substringBefore(':')

    private fun TableState<MakaoData>.to(kind: String, next: MakaoData) =
        copy(data = next.copy(moves = data.moves + 1), step = "$kind:${data.moves + 1}")

    override fun expected(state: TableState<MakaoData>): Set<PlayerId> =
        if (state.kind() == "over") emptySet() else setOfNotNull(state.data.current)

    private fun legal(state: TableState<MakaoData>, card: PlayingCard): Boolean {
        val data = state.data
        val top = data.table.pile.last()
        return when {
            state.kind() == "more" -> card.rank == top.rank
            data.pending > 0 -> card.rank == DRAW_CARD || escapes(data, card, top)
            card.rank == JACK -> true
            data.wanted != null -> card.suit == data.wanted
            else -> card.suit == top.suit || card.rank == top.rank
        }
    }

    private fun escapes(data: MakaoData, card: PlayingCard, top: PlayingCard) =
        data.house.escape && (card.rank == SKIP_CARD || card.rank == KING) && card.suit == top.suit

    private fun canCall(state: TableState<MakaoData>, player: PlayerId): Boolean {
        val data = state.data
        val hand = data.table.hand(player)
        val atOnce = if (data.house.multi) hand.groupingBy { it.rank }.eachCount().values.maxOrNull() ?: 0 else 1
        // Within a run of equal cards even the last card may still be announced.
        val least = if (state.kind() == "more") 1 else 2
        return data.house.mustCall && player !in data.called && hand.size >= least && hand.size - atOnce <= 1
    }

    /** The buttons [player] has now, in the order they are shown. */
    private fun buttons(state: TableState<MakaoData>, player: PlayerId): List<Button> {
        val kind = state.kind()
        val own = player == state.data.current && (kind == "turn" || kind == "more")
        val catching = state.data.uncalled.let { it != null && it != player } && kind != "over"
        return listOfNotNull(
            (if (kind == "more") Button.DONE else Button.DRAW).takeIf { own },
            Button.CALL.takeIf { own && canCall(state, player) },
            Button.CATCH.takeIf { catching },
        )
    }

    override fun interjects(state: TableState<MakaoData>, player: PlayerId) = Button.CATCH in buttons(state, player)

    /** Calling "Makaó!" and catching who did not are not moves: the turn goes on. */
    override fun receive(
        state: TableState<MakaoData>,
        send: TableAction.Send,
        context: ReduceContext,
    ): Transition<TableState<MakaoData>> {
        val index = send.values.firstOrNull()?.move('a')
        return when (index?.let { buttons(state, send.player).getOrNull(it) }) {
            Button.CALL -> Transition(state.copy(data = called(state, send.player)))
            Button.CATCH -> caught(state, send.player, context)
            else -> super.receive(state, send, context)
        }
    }

    private fun called(state: TableState<MakaoData>, player: PlayerId): MakaoData {
        val name = state.name(player)
        val note = text("$name: Makaó!", "$name: Makaó!")
        return state.data.copy(called = state.data.called + player, note = note)
    }

    private fun caught(
        state: TableState<MakaoData>,
        catcher: PlayerId,
        context: ReduceContext,
    ): Transition<TableState<MakaoData>> {
        val data = state.data
        val caught = data.uncalled!!
        val table = data.table.draw(caught, PENALTY, context.random)
        val who = state.name(catcher)
        val name = state.name(caught)
        val note = text(
            "$who elkapta: $name nem mondta, hogy Makaó, +$PENALTY lap",
            "$who caught it: $name forgot to call Makaó, +$PENALTY cards",
        )
        return Transition(state.copy(data = data.copy(table = table, uncalled = null, note = note)))
    }

    override fun accepts(state: TableState<MakaoData>, player: PlayerId, values: List<String>): Boolean {
        val reply = values.first()
        return if (state.kind() == "suit") {
            values.choice(SUIT_COUNT) != null
        } else {
            reply == FIRST || reply.move('c')?.let { state.data.table.hand(player).getOrNull(it) }
                ?.let { legal(state, it) } == true
        }
    }

    override fun resolve(state: TableState<MakaoData>, context: ReduceContext): Transition<TableState<MakaoData>> {
        val reply = state.inputs.values.firstOrNull()?.first()
        val card = reply?.move('c')?.let { state.data.table.hand(state.data.current!!)[it] }
        return when {
            state.kind() == "suit" -> {
                val suit = reply?.toInt() ?: context.random.nextInt(SUIT_COUNT)
                next(state, state.data.copy(wanted = suit), skips = 0)
            }

            card != null -> play(state, card, context)

            state.kind() == "more" -> finish(state, state.data, context)

            else -> draw(state, context)
        }
    }

    private fun draw(state: TableState<MakaoData>, context: ReduceContext): Transition<TableState<MakaoData>> {
        val data = state.data
        val player = data.current!!
        val count = maxOf(1, data.pending)
        val drawn = data.table.draw(player, count, context.random)
        val note = text("${state.name(player)} húzott: $count", "${state.name(player)} drew $count")
        val after = data.copy(table = drawn, pending = 0, called = data.called - player, uncalled = null, note = note)
        // Only a run of sevens costs a sip.
        return next(state, after, skips = 0, effects = if (data.pending > 0) penalties(listOf(player), 1) else null)
    }

    private fun play(
        state: TableState<MakaoData>,
        card: PlayingCard,
        context: ReduceContext,
    ): Transition<TableState<MakaoData>> {
        val data = state.data
        val player = data.current!!
        val table = data.table.discard(player, card)
        if (table.hand(player).isEmpty()) return win(state, data.copy(table = table, wanted = null), player)
        val after = data.copy(
            table = table,
            wanted = null,
            pending = data.pending + if (card.rank == DRAW_CARD) PENALTY else 0,
            laid = data.laid + 1,
            uncalled = null,
            note = null,
        )
        val more = data.house.multi && table.hand(player).any { it.rank == card.rank }
        return if (more) state.to("more", after).becomes() else finish(state, after, context)
    }

    /** The player in turn has laid down everything: what the cards do, and who comes next. */
    private fun finish(
        state: TableState<MakaoData>,
        data: MakaoData,
        context: ReduceContext,
    ): Transition<TableState<MakaoData>> {
        val player = data.current!!
        val rank = data.table.pile.last().rank
        val held = data.table.hand(player).size
        val forgot = data.house.mustCall && held == 1 && player !in data.called
        val punished = forgot && !data.house.catching
        val name = state.name(player)
        val note = if (punished) {
            text("$name nem mondta, hogy Makaó: +$PENALTY lap", "$name forgot to call Makaó: +$PENALTY cards")
        } else {
            data.note
        }
        val after = data.copy(
            table = if (punished) data.table.draw(player, PENALTY, context.random) else data.table,
            direction = if (rank == ACE && data.laid % 2 == 1) -data.direction else data.direction,
            called = if (held > 1) data.called - player else data.called,
            uncalled = player.takeIf { forgot && data.house.catching },
            laid = 0,
            note = note,
        )
        return if (rank ==
            JACK
        ) {
            state.to("suit", after).becomes()
        } else {
            next(state, after, skips(data, state.players.size))
        }
    }

    /** How many players lose their turn to the cards just laid. */
    private fun skips(data: MakaoData, players: Int): Int {
        val rank = data.table.pile.last().rank
        return when {
            // With two at the table turning round means playing again.
            rank == ACE && players == 2 -> 1

            // An eight that passes sevens on skips nobody.
            rank == SKIP_CARD && data.pending == 0 -> data.laid

            else -> 0
        }
    }

    private fun next(
        state: TableState<MakaoData>,
        data: MakaoData,
        skips: Int,
        effects: List<Effect>? = null,
    ): Transition<TableState<MakaoData>> {
        var player = data.current!!
        repeat(skips + 1) { player = state.ids.after(player, data.direction)!! }
        return state.to("turn", data.copy(current = player)).becomes(effects.orEmpty())
    }

    private fun win(
        state: TableState<MakaoData>,
        data: MakaoData,
        winner: PlayerId,
    ): Transition<TableState<MakaoData>> = state.to("over", data.copy(winner = winner, pending = 0, uncalled = null))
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
            status = text(
                state.ids.joinToString("   ") { "${state.name(it)}: ${data.table.hand(it).size} lap" },
                state.ids.joinToString("   ") { "${state.name(it)}: ${data.table.hand(it).size} cards" },
            ),
            cards = listOf(style.face(data.table.pile.last())),
        )
        val playing = !over && state.kind() != "suit" && viewer == data.current
        val hand = viewer?.let { data.table.hand(it) }.orEmpty()
        val buttons = viewer?.let { buttons(state, it) }.orEmpty()
        return view.copy(
            hand = hand.mapIndexed { index, card ->
                style.face(card, "c$index".takeIf { playing && legal(state, card) })
            },
            task = when {
                over -> null

                state.kind() == "suit" && viewer == data.current ->
                    Task.Pick((0 until SUIT_COUNT).map { same(style.suit(it)) })

                else -> Task.Play(buttons.map { label(it, data.pending) }).takeIf { buttons.isNotEmpty() }
            },
        )
    }

    private fun label(button: Button, pending: Int): LocalizedText = when (button) {
        Button.DRAW -> if (pending > 0) {
            text("Felveszem: +$pending lap", "I take $pending cards")
        } else {
            text("Húzok", "Draw")
        }

        Button.DONE -> text("Kész", "Done")

        Button.CALL -> text("Makaó!", "Makaó!")

        Button.CATCH -> text("Elkaptam: nem mondta!", "Caught: no Makaó!")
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
