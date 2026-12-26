package hu.partygames.games.online.table

import hu.partygames.core.content.LocalizedText
import hu.partygames.core.engine.ReduceContext
import hu.partygames.core.engine.RuleSetting
import hu.partygames.core.engine.SetupContext
import hu.partygames.core.engine.Transition
import hu.partygames.core.engine.penalties
import hu.partygames.core.model.PlayerId
import hu.partygames.games.cards.PlayingCard

private const val DECK_SIZE = 52
private const val ACE_HIGH = 14
private const val TWO_HIGH = 15

/** From this many on there is a vice president too, and a vice scum. */
private const val WITH_VICES = 4

private const val PRESIDENT_POINTS = 2

/** Three is the lowest, two beats everything. */
internal fun presidentRank(card: PlayingCard): Int = when (card.rank) {
    ACE -> ACE_HIGH
    2 -> TWO_HIGH
    else -> card.rank
}

private fun rankName(strength: Int): String = PlayingCard.RANKS[(if (strength > 13) strength - 13 else strength) - 1]

object PresidentRules {
    const val REVOLUTION = "revolution"
    const val EIGHT_STOP = "eightStop"
    const val EQUAL_SKIPS = "equalSkips"
    const val DOUBLE_DECK = "doubleDeck"
}

private const val STOPPER = 8
private const val QUARTET = 4

data class PresidentData(
    /** Four of a kind turns the order of the cards upside down. */
    val revolutions: Boolean = false,
    /** An eight ends the trick. */
    val eightStops: Boolean = false,
    /** The same rank may be put on the trick, and then the next player is left out. */
    val equalSkips: Boolean = false,
    /** Two decks, so that a big company has enough cards. */
    val doubleDeck: Boolean = false,
    /** The order is upside down now. */
    val revolted: Boolean = false,
    val hands: Map<PlayerId, List<PlayingCard>> = emptyMap(),
    val current: PlayerId? = null,
    /** The cards to beat; empty when the current player leads. */
    val trick: List<PlayingCard> = emptyList(),
    val owner: PlayerId? = null,
    val passed: Set<PlayerId> = emptySet(),
    /** Who got rid of the cards, in order. */
    val out: List<PlayerId> = emptyList(),
    val note: LocalizedText? = null,
    val moves: Int = 0,
)

/** Without the cards taken, one for one: two decks hold the same card twice. */
private fun List<PlayingCard>.without(taken: List<PlayingCard>): List<PlayingCard> =
    toMutableList().also { rest -> taken.forEach { rest.remove(it) } }

/** How strong a rank is now. */
private fun PresidentData.value(strength: Int) = if (revolted) -strength else strength

/** A play: some cards of one rank. */
private data class Combo(val strength: Int, val count: Int)

/**
 * President: play one or more cards of a rank, the others beat them with as many of a higher one or pass.
 * The first out becomes president, the last the scum, and before the next round they swap cards.
 * Steps "swap", "turn:N", "over:N"; a round is one deal.
 */
@Suppress("TooManyFunctions") // One function per hook of the template and per move.
class President : TableGame<PresidentData>() {
    override val meta = meta("president", 3, 8)
    override val rules = schema(
        rounds(1, 3, 5, default = 3),
        RuleSetting.Toggle(PresidentRules.REVOLUTION, false),
        RuleSetting.Toggle(PresidentRules.EIGHT_STOP, false),
        RuleSetting.Toggle(PresidentRules.EQUAL_SKIPS, false),
        RuleSetting.Toggle(PresidentRules.DOUBLE_DECK, false),
    )

    override fun deal(context: SetupContext): Pair<PresidentData, Int> {
        val data = PresidentData(
            revolutions = context.rules.flag(PresidentRules.REVOLUTION),
            eightStops = context.rules.flag(PresidentRules.EIGHT_STOP),
            equalSkips = context.rules.flag(PresidentRules.EQUAL_SKIPS),
            doubleDeck = context.rules.flag(PresidentRules.DOUBLE_DECK),
        )
        return data to context.rules.number(TableRules.ROUNDS)
    }

    override fun open(state: TableState<PresidentData>, context: ReduceContext): Opening<PresidentData> {
        val decks = if (state.data.doubleDeck) 2 else 1
        val cards = List(decks) { deckOf(ACE..13) }.flatten().shuffled(context.random)
        check(cards.size == decks * DECK_SIZE)
        val hands = state.ids.withIndex().associate { (index, player) ->
            val own = cards.filterIndexed { place, _ -> place % state.players.size == index }
            player to sorted(own)
        }
        // The scum of the last round leads; the first round anybody may.
        val last = state.data.out.lastOrNull()
        val leader = last ?: state.ids.random(context.random)
        val data = PresidentData(
            revolutions = state.data.revolutions,
            eightStops = state.data.eightStops,
            equalSkips = state.data.equalSkips,
            doubleDeck = state.data.doubleDeck,
            hands = hands,
            current = leader,
            out = state.data.out,
            moves = state.data.moves,
        )
        return Opening(data, if (last == null) "turn:${state.data.moves}" else "swap")
    }

    private fun sorted(cards: List<PlayingCard>) = cards.sortedWith(compareBy(::presidentRank, { it.suit }))

    private fun TableState<PresidentData>.kind() = step.substringBefore(':')

    private fun TableState<PresidentData>.to(kind: String, next: PresidentData) =
        copy(data = next.copy(moves = data.moves + 1), step = "$kind:${data.moves + 1}")

    /** Who gives away how many cards, chosen by themselves; their partners give their best ones. */
    private fun givers(data: PresidentData): Map<PlayerId, Pair<PlayerId, Int>> {
        val order = data.out
        val top = order.first() to (order.last() to 2)
        return if (order.size < WITH_VICES) {
            mapOf(top)
        } else {
            mapOf(top, order[1] to (order[order.size - 2] to 1))
        }
    }

    override fun expected(state: TableState<PresidentData>): Set<PlayerId> = when (state.kind()) {
        "swap" -> givers(state.data).keys
        "turn" -> setOfNotNull(state.data.current)
        else -> emptySet()
    }

    /** What the current player may put down now. */
    private fun combos(data: PresidentData): List<Combo> {
        val ranks = data.hands.getValue(data.current!!).groupingBy(::presidentRank).eachCount()
        val trick = data.trick
        return ranks.flatMap { (strength, held) ->
            val counts = if (trick.isEmpty()) 1..held else trick.size..minOf(held, trick.size)
            counts.filter { data.beats(strength) }.map { Combo(strength, it) }
        }
    }

    private fun PresidentData.beats(strength: Int): Boolean {
        val top = trick.firstOrNull() ?: return true
        val lead = value(strength) - value(presidentRank(top))
        return lead > 0 || (equalSkips && lead == 0)
    }

    /** The buttons under the hand: passing, or leading several cards at once. */
    private fun extras(data: PresidentData): List<Combo?> =
        if (data.trick.isEmpty()) combos(data).filter { it.count > 1 } else listOf(null)

    /** A tapped card plays as few cards of its rank as allowed. */
    private fun tapped(data: PresidentData, strength: Int): Combo? =
        combos(data).filter { it.strength == strength }.minByOrNull { it.count }

    private fun chosen(data: PresidentData, reply: String): Pair<Boolean, Combo?> {
        val rank = reply.move('r')
        val action = reply.move('a')?.let { extras(data).getOrElse(it) { _ -> Combo(0, 0) } }
        return when {
            rank != null -> tapped(data, rank).let { (it != null) to it }
            reply.move('a') != null -> (action == null || action.count > 0) to action
            else -> false to null
        }
    }

    override fun accepts(state: TableState<PresidentData>, player: PlayerId, values: List<String>): Boolean =
        if (state.kind() == "swap") {
            val count = givers(state.data).getValue(player).second
            val held = state.data.hands.getValue(player).indices
            values.size == count && values.distinct().size == count && values.all { it.toIntOrNull() in held }
        } else {
            chosen(state.data, values.first()).first
        }

    override fun resolve(
        state: TableState<PresidentData>,
        context: ReduceContext,
    ): Transition<TableState<PresidentData>> = if (state.kind() == "swap") swap(state) else move(state)

    private fun swap(state: TableState<PresidentData>): Transition<TableState<PresidentData>> {
        val hands = state.data.hands.toMutableMap()
        givers(state.data).forEach { (giver, deal) ->
            val (receiver, count) = deal
            val own = hands.getValue(giver)
            // Without a choice the lowest cards go.
            val given = state.inputs[giver]?.map { own[it.toInt()] } ?: own.take(count)
            val best = hands.getValue(receiver).takeLast(count)
            hands[giver] = sorted(own.without(given) + best)
            hands[receiver] = sorted(hands.getValue(receiver).without(best) + given)
        }
        return state.to("turn", state.data.copy(hands = hands, out = emptyList())).becomes()
    }

    private fun move(state: TableState<PresidentData>): Transition<TableState<PresidentData>> {
        val data = state.data
        val reply = state.inputs.values.firstOrNull()?.first()
        // Whoever was not waited for passes, or leads the lowest card.
        val combo = if (reply != null) {
            chosen(data, reply).second
        } else {
            combos(data).filter {
                it.count == 1
            }.minByOrNull { data.value(it.strength) }.takeIf { data.trick.isEmpty() }
        }
        val after = if (combo == null) passed(state, data) else played(state, data, combo)
        val holding = state.ids.filter { after.hands.getValue(it).isNotEmpty() }
        val stop = data.eightStops && combo?.strength == STOPPER
        // Only the equal rank rule lets the same rank be laid on the trick.
        val skip = combo != null && data.trick.firstOrNull()?.let(::presidentRank) == combo.strength
        return if (holding.size <= 1) {
            over(state, after.copy(out = after.out + holding))
        } else {
            next(state, after, stop, skip)
        }
    }

    private fun passed(state: TableState<PresidentData>, data: PresidentData): PresidentData {
        val name = state.name(data.current!!)
        return data.copy(passed = data.passed + data.current, note = text("$name passzol", "$name passes"))
    }

    private fun played(state: TableState<PresidentData>, data: PresidentData, combo: Combo): PresidentData {
        val player = data.current!!
        val own = data.hands.getValue(player)
        val cards = own.filter { presidentRank(it) == combo.strength }.take(combo.count)
        val left = own.without(cards)
        val name = state.name(player)
        val revolution = data.revolutions && cards.size >= QUARTET
        return data.copy(
            revolted = data.revolted != revolution,
            hands = data.hands + (player to left),
            trick = cards,
            owner = player,
            out = if (left.isEmpty()) data.out + player else data.out,
            note = when {
                left.isEmpty() -> text("$name kiment!", "$name is out!")
                revolution -> text("$name: forradalom!", "$name starts a revolution!")
                else -> null
            },
        )
    }

    private fun next(
        state: TableState<PresidentData>,
        data: PresidentData,
        stop: Boolean,
        skip: Boolean,
    ): Transition<TableState<PresidentData>> {
        fun holds(player: PlayerId) = data.hands.getValue(player).isNotEmpty()
        fun following(player: PlayerId) = state.ids.after(player) { holds(it) && it !in data.passed }
        var next = following(data.current!!)
        var note = data.note
        // Nobody is left out when the trick ends anyway.
        next?.takeIf { skip && !stop && it != data.owner }?.let { skipped ->
            val name = state.name(skipped)
            note = note ?: text("$name kimarad", "$name is skipped")
            next = following(skipped)
        }
        val cleared = stop || (data.trick.isNotEmpty() && (next == null || next == data.owner))
        val after = if (cleared) {
            // The trick is over: its owner leads, or the one after if the owner is out.
            val owner = data.owner!!
            val leader = if (holds(owner)) owner else state.ids.after(owner, plays = ::holds)!!
            data.copy(current = leader, trick = emptyList(), owner = null, passed = emptySet())
        } else {
            data.copy(current = next!!)
        }
        return state.to("turn", after.copy(note = note)).becomes()
    }

    private fun over(state: TableState<PresidentData>, data: PresidentData): Transition<TableState<PresidentData>> {
        val points = buildMap {
            put(data.out.first(), PRESIDENT_POINTS)
            if (data.out.size >= WITH_VICES) put(data.out[1], 1)
        }
        return state.to("over", data.copy(trick = emptyList()))
            .plus(points)
            .becomes(penalties(listOf(data.out.last()), 1))
    }

    private fun title(place: Int, size: Int): LocalizedText = when {
        place == 0 -> text("Elnök", "President")
        place == size - 1 -> text("Balek", "Scum")
        size >= WITH_VICES && place == 1 -> text("Alelnök", "Vice president")
        size >= WITH_VICES && place == size - 2 -> text("Albalek", "Vice scum")
        else -> text("Polgár", "Citizen")
    }

    override fun render(state: TableState<PresidentData>, viewer: PlayerId?): TableView {
        val data = state.data
        val status = text(
            state.ids.joinToString("   ") { "${state.name(it)}: ${data.hands.getValue(it).size} lap" },
            state.ids.joinToString("   ") { "${state.name(it)}: ${data.hands.getValue(it).size} cards" },
        )
        val view = when (state.kind()) {
            "over" -> table(state, title = text("Vége a körnek", "The round is over")).copy(
                board = data.out.mapIndexed { place, player ->
                    val rank = title(place, data.out.size)
                    val name = state.name(player)
                    Line(text("$name: ${rank.hu}", "$name: ${rank.en}"), strong = place == 0)
                },
            )

            "swap" -> table(
                state,
                title = text("Lapcsere", "Card swap"),
                info = text(
                    "Az Elnök visszaad annyi lapot, amennyit a Baleknek elvett.",
                    "The president gives back as many cards as were taken.",
                ),
            )

            else -> {
                val name = state.name(data.current!!)
                table(state, title = text("$name jön", "$name's turn"), info = info(data)).copy(
                    cards = data.trick.map { CardStyle.FRENCH.face(it) },
                )
            }
        }
        return view.copy(status = status, hand = hand(state, viewer), task = task(state, viewer))
    }

    private fun info(data: PresidentData): LocalizedText? {
        val lines = listOfNotNull(
            data.note,
            text("Forradalom: most a 3-as a legerősebb.", "Revolution: the 3 is the strongest now.")
                .takeIf { data.revolted },
        )
        return lines.takeIf { it.isNotEmpty() }?.let { all ->
            text(all.joinToString("\n") { it.hu }, all.joinToString("\n") { it.en })
        }
    }

    private fun hand(state: TableState<PresidentData>, viewer: PlayerId?): List<Face> {
        val data = state.data
        val playing = state.kind() == "turn" && viewer == data.current
        return data.hands[viewer].orEmpty().map { card ->
            val strength = presidentRank(card)
            val move = "r$strength".takeIf { playing && tapped(data, strength) != null }
            CardStyle.FRENCH.face(card, move)
        }
    }

    private fun task(state: TableState<PresidentData>, viewer: PlayerId?): Task? {
        val data = state.data
        return when {
            state.kind() == "turn" && viewer == data.current -> Task.Play(
                extras(data).map { combo ->
                    combo?.let { same("${it.count}× ${rankName(it.strength)}") } ?: text("Passz", "Pass")
                },
            )

            state.kind() == "swap" && viewer in givers(data) -> Task.Pick(
                data.hands.getValue(viewer!!).map { CardStyle.FRENCH.face(it).label },
                count = givers(data).getValue(viewer).second,
            )

            else -> null
        }
    }
}
