package hu.partygames.games.online.table

import hu.partygames.core.content.LocalizedText
import hu.partygames.core.model.PlayerId
import hu.partygames.games.cards.PlayingCard
import kotlin.random.Random

internal const val SUIT_COUNT = 4
internal const val ACE = 1
internal const val JACK = 11

/** The hands, the face-down stock and the discard pile (its top card is the last one). */
data class Deal(
    val hands: Map<PlayerId, List<PlayingCard>>,
    val stock: List<PlayingCard>,
    val pile: List<PlayingCard>,
) {
    fun hand(player: PlayerId) = hands[player].orEmpty()

    /** [count] cards from the stock into a hand; a used up stock is refilled from under the pile's top. */
    fun draw(player: PlayerId, count: Int, random: Random): Deal {
        var stock = stock
        var pile = pile
        val taken = mutableListOf<PlayingCard>()
        repeat(count) {
            if (stock.isEmpty() && pile.size > 1) {
                stock = pile.dropLast(1).shuffled(random)
                pile = pile.takeLast(1)
            }
            stock.firstOrNull()?.let {
                taken += it
                stock = stock.drop(1)
            }
        }
        return copy(hands = hands + (player to hand(player) + taken), stock = stock, pile = pile)
    }

    fun discard(player: PlayerId, card: PlayingCard) =
        copy(hands = hands + (player to hand(player) - card), pile = pile + card)
}

/** [each] cards to every player from a shuffled [deck]; with [upcard] one more starts the pile. */
internal fun deal(deck: List<PlayingCard>, players: List<PlayerId>, each: Int, upcard: Boolean, random: Random): Deal {
    val cards = deck.shuffled(random)
    val hands = players.withIndex().associate { (index, player) -> player to cards.drop(index * each).take(each) }
    val rest = cards.drop(players.size * each)
    return if (upcard) Deal(hands, rest.drop(1), rest.take(1)) else Deal(hands, rest, emptyList())
}

internal fun deckOf(ranks: Iterable<Int>, copies: Int = 1): List<PlayingCard> = List(copies) {
    ranks.flatMap { rank -> (0 until SUIT_COUNT).map { PlayingCard(rank, it) } }
}.flatten()

/** How the four suits and the ranks of a deck look. */
enum class CardStyle { FRENCH, HUNGARIAN, COLOURS }

private val HungarianSuits = listOf("♥", "🌰", "🔔", "🍃")
private val HungarianRanks = mapOf(
    ACE to text("Ász", "Ace"),
    JACK to text("Alsó", "Under"),
    12 to text("Felső", "Over"),
    13 to text("Király", "King"),
)
private val ColourSuits = listOf("🔴", "🟡", "🟢", "🔵")

/** In the colour deck these ranks are action cards, the others count from one to nine. */
private val ColourActions = mapOf(ACE to "⇄", 7 to "+2", 8 to "⊘", JACK to "★")
private val ColourNumbers = listOf(2, 3, 4, 5, 6, 9, 10, 12, 13)

private val Roman = mapOf(7 to "VII", 8 to "VIII", 9 to "IX", 10 to "X")

internal fun CardStyle.suit(suit: Int): String = when (this) {
    CardStyle.FRENCH -> PlayingCard.SUITS[suit]
    CardStyle.HUNGARIAN -> HungarianSuits[suit]
    CardStyle.COLOURS -> ColourSuits[suit]
}

/** 0: the usual colour; 1 red, 2 yellow, 3 green, 4 blue. */
internal fun CardStyle.tint(suit: Int): Int = when (this) {
    CardStyle.FRENCH -> if (suit == 1 || suit == 2) 1 else 0
    CardStyle.HUNGARIAN -> 0
    CardStyle.COLOURS -> suit + 1
}

private fun CardStyle.rank(rank: Int): LocalizedText = when (this) {
    CardStyle.FRENCH -> same(PlayingCard.RANKS[rank - 1])
    CardStyle.HUNGARIAN -> HungarianRanks[rank] ?: same(Roman.getValue(rank))
    CardStyle.COLOURS -> same(ColourActions[rank] ?: "${ColourNumbers.indexOf(rank) + 1}")
}

/** @param move what to send to play this card; null if it cannot be played now. */
private const val TEN = 10

/** The suit and the action cards in words, for the sentences about a card. */
private val SuitNames = mapOf(
    CardStyle.FRENCH to listOf("Pikk" to "Spades", "Kőr" to "Hearts", "Káró" to "Diamonds", "Treff" to "Clubs"),
    CardStyle.HUNGARIAN to listOf("Piros" to "Hearts", "Makk" to "Acorns", "Tök" to "Bells", "Zöld" to "Leaves"),
    CardStyle.COLOURS to listOf("Piros" to "Red", "Sárga" to "Yellow", "Zöld" to "Green", "Kék" to "Blue"),
)
private val ActionNames = mapOf(
    "⇄" to ("fordító" to "reverse"),
    "⊘" to ("kimaradás" to "skip"),
    "★" to ("joker" to "wild"),
)

internal fun CardStyle.name(card: PlayingCard): LocalizedText {
    val (hu, en) = SuitNames.getValue(this)[card.suit]
    val rank = rank(card.rank)
    val action = ActionNames[rank.hu]
    return text("$hu ${action?.first ?: rank.hu}", "$en ${action?.second ?: rank.en}")
}

internal fun CardStyle.face(card: PlayingCard, move: String? = null): Face {
    val rank = rank(card.rank)
    val suit = suit(card.suit)
    val label = name(card)
    // The colour deck has no pictured cards.
    val court = (card.rank - TEN).takeIf { it > 0 && this != CardStyle.COLOURS }
    return Face(label, tint(card.suit), move, rank, suit, court)
}

/** The index in a card move like "c3" or an action like "a1". */
internal fun String.move(kind: Char): Int? = takeIf { firstOrNull() == kind }?.drop(1)?.toIntOrNull()

/** The player after [from] among those for whom [plays] holds, going [step] by step round the table. */
internal fun List<PlayerId>.after(from: PlayerId, step: Int = 1, plays: (PlayerId) -> Boolean = { true }): PlayerId? {
    val start = indexOf(from)
    return (1..size).map { this[(start + it * step).mod(size)] }.firstOrNull(plays)
}
