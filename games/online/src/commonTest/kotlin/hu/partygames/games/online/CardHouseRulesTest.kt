package hu.partygames.games.online

import hu.partygames.core.engine.ReduceContext
import hu.partygames.core.engine.RuleSet
import hu.partygames.core.engine.SetupContext
import hu.partygames.core.model.Language
import hu.partygames.core.model.PartyProfile
import hu.partygames.core.model.Player
import hu.partygames.core.model.PlayerId
import hu.partygames.games.cards.PlayingCard
import hu.partygames.games.online.table.CardStyle
import hu.partygames.games.online.table.Deal
import hu.partygames.games.online.table.Makao
import hu.partygames.games.online.table.MakaoData
import hu.partygames.games.online.table.MakaoHouse
import hu.partygames.games.online.table.President
import hu.partygames.games.online.table.PresidentData
import hu.partygames.games.online.table.TableAction
import hu.partygames.games.online.table.TableState
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

private const val ACE = 1
private const val JACK = 11
private const val KING = 13

class CardHouseRulesTest {
    private val players = listOf("a", "b", "c").map { Player(PlayerId(it), it, Language.EN) }
    private val a = PlayerId("a")
    private val b = PlayerId("b")
    private val c = PlayerId("c")
    private val context = ReduceContext(Random(1), 1000L)

    private fun card(rank: Int, suit: Int = 0) = PlayingCard(rank, suit)

    private val filler = listOf(card(9, 3), card(10, 3), card(12, 3))

    /** A table where [a] is in turn over [top] with [hand]. */
    private fun makao(house: MakaoHouse, hand: List<PlayingCard>, top: PlayingCard, pending: Int = 0) = TableState(
        players,
        MakaoData(
            CardStyle.FRENCH,
            house,
            Deal(mapOf(a to hand, b to filler, c to filler), List(10) { card(3, 1) }, listOf(top)),
            current = a,
            pending = pending,
        ),
        step = "turn:0",
        totalRounds = 1,
    )

    private fun TableState<MakaoData>.send(player: PlayerId, value: String) =
        Makao().reduce(this, TableAction.Send(player, listOf(value)), context).state

    private fun TableState<MakaoData>.kind() = step.substringBefore(':')

    @Test
    fun equalCardsAreLaidTogetherAndEverySevenCounts() {
        val house = MakaoHouse(multi = true)
        val start = makao(house, listOf(card(7), card(7, 1), card(2, 2), card(4, 2)), card(5))
        val first = start.send(a, "c0")
        assertEquals("more", first.kind())
        assertEquals(a, first.data.current)
        val second = first.send(a, "c0")
        assertEquals(b, second.data.current)
        assertEquals(4, second.data.pending)
    }

    @Test
    fun theRunMayBeStoppedEarly() {
        val house = MakaoHouse(multi = true)
        val first = makao(house, listOf(card(8), card(8, 1), card(2, 2), card(4, 2)), card(5)).send(a, "c0")
        val done = first.send(a, "a0")
        // One eight skips one player.
        assertEquals(c, done.data.current)
        assertEquals(3, done.data.table.hand(a).size)
    }

    @Test
    fun withoutTheRuleOneCardIsATurn() {
        val after = makao(MakaoHouse(), listOf(card(7), card(7, 1), card(2, 2)), card(5)).send(a, "c0")
        assertEquals(b, after.data.current)
    }

    @Test
    fun anEightOrAKingPassesTheSevensOnOnlyByTheRule() {
        val hand = listOf(card(8), card(KING), card(8, 1), card(2, 2))
        val strict = makao(MakaoHouse(), hand, card(7), pending = 2)
        assertEquals(strict, strict.send(a, "c0"))
        val eased = makao(MakaoHouse(escape = true), hand, card(7), pending = 2)
        assertEquals(eased, eased.send(a, "c2"), "another suit does not help")
        val passed = eased.send(a, "c0")
        assertEquals(b, passed.data.current)
        assertEquals(2, passed.data.pending)
        assertEquals(2, eased.send(a, "c1").data.pending)
    }

    @Test
    fun aForgottenCallCostsCardsAtOnceWithoutCatching() {
        val after = makao(MakaoHouse(), listOf(card(2), card(4, 2)), card(5)).send(a, "c0")
        assertEquals(3, after.data.table.hand(a).size)
        assertNull(after.data.uncalled)
    }

    @Test
    fun aForgottenCallIsCaughtByAnotherUntilTheNextMove() {
        val start = makao(MakaoHouse(catching = true), listOf(card(2), card(4, 2)), card(5))
        val after = start.send(a, "c0")
        assertEquals(1, after.data.table.hand(a).size)
        // The one not in turn has a single button: catching.
        assertNotNull(Makao().playerView(after, c).task)
        assertNull(Makao().playerView(after, a).task)
        val caught = after.send(c, "a0")
        assertEquals(3, caught.data.table.hand(a).size)
        assertEquals(b, caught.data.current)
        assertNull(Makao().playerView(caught, c).task)
        // Once the next player has drawn it is too late.
        val late = after.send(b, "a0")
        assertNull(late.data.uncalled)
        // Now c is in turn: the only button left is drawing.
        assertEquals(late, late.send(c, "a1"))
    }

    @Test
    fun aCallBeforeARunOfEqualCardsIsEnough() {
        val start = makao(MakaoHouse(multi = true), listOf(card(2), card(2, 1), card(4, 2)), card(5))
        val called = start.send(a, "a1")
        assertTrue(a in called.data.called)
        val after = called.send(a, "c0").send(a, "c0")
        assertEquals(1, after.data.table.hand(a).size)
    }

    @Test
    fun aceAndJackInARun() {
        val house = MakaoHouse(multi = true)
        val aces = makao(house, listOf(card(ACE), card(ACE, 1), card(2, 2), card(4, 2)), card(5))
        // Turning round twice keeps the direction.
        assertEquals(1, aces.send(a, "c0").send(a, "c0").data.direction)
        val jacks = makao(house, listOf(card(JACK), card(JACK, 1), card(2, 2), card(4, 2)), card(5))
        assertEquals("suit", jacks.send(a, "c0").send(a, "c0").kind())
    }

    private fun president(data: PresidentData) = TableState(players, data, step = "turn:0", totalRounds = 1)

    private fun TableState<PresidentData>.play(player: PlayerId, value: String) =
        President().reduce(this, TableAction.Send(player, listOf(value)), context).state

    private fun hands(own: List<PlayingCard>, others: List<PlayingCard>) = mapOf(a to own, b to others, c to others)

    @Test
    fun fourOfAKindTurnsTheOrderRoundOnlyByTheRule() {
        val own = List(4) { card(5, it) } + card(9)
        val data = PresidentData(revolutions = true, hands = hands(own, listOf(card(4), card(6))), current = a)
        // Leading: the first button under the hand is two cards, the last one all four.
        val revolted = president(data).play(a, "a2")
        assertTrue(revolted.data.revolted)
        val plain = president(data.copy(revolutions = false)).play(a, "a2")
        assertFalse(plain.data.revolted)
    }

    @Test
    fun inARevolutionTheLowerCardBeats() {
        val data = PresidentData(
            revolted = true,
            hands = hands(listOf(card(4), card(13), card(9)), listOf(card(6))),
            current = a,
            trick = listOf(card(5)),
            owner = c,
        )
        assertEquals(data.trick, president(data).play(a, "r13").data.trick)
        assertEquals(listOf(card(4)), president(data).play(a, "r4").data.trick)
    }

    @Test
    fun anEightClearsTheTrickByTheRule() {
        val data = PresidentData(
            eightStops = true,
            hands = hands(listOf(card(8), card(9)), listOf(card(10), card(11))),
            current = a,
            trick = listOf(card(5)),
            owner = c,
        )
        val after = president(data).play(a, "r8")
        assertTrue(after.data.trick.isEmpty())
        assertEquals(a, after.data.current)
        val plain = president(data.copy(eightStops = false)).play(a, "r8")
        assertEquals(b, plain.data.current)
    }

    @Test
    fun anEqualRankSkipsTheNextPlayerOnlyByTheRule() {
        val data = PresidentData(
            equalSkips = true,
            hands = hands(listOf(card(5, 1), card(9)), listOf(card(10), card(11))),
            current = a,
            trick = listOf(card(5)),
            owner = c,
        )
        val after = president(data).play(a, "r5")
        assertEquals(c, after.data.current)
        assertEquals(listOf(card(5, 1)), after.data.trick)
        val plain = president(data.copy(equalSkips = false))
        assertEquals(plain, plain.play(a, "r5"))
    }

    @Test
    fun skippingTheLastOneLeftInTheTrickClearsIt() {
        val data = PresidentData(
            equalSkips = true,
            hands = hands(listOf(card(5, 1), card(9)), listOf(card(10), card(11))),
            current = a,
            trick = listOf(card(5)),
            owner = c,
            passed = setOf(b),
        )
        val after = president(data).play(a, "r5")
        assertTrue(after.data.trick.isEmpty())
        assertEquals(a, after.data.current)
    }

    @Test
    fun twoDecksAreDealtAndTwinCardsLeaveOneByOne() {
        val rules = RuleSet(
            mapOf(
                "rounds" to 1,
                "revolution" to 0,
                "eightStop" to 0,
                "equalSkips" to 0,
                "doubleDeck" to 1,
            ),
        )
        val dealt = President().setup(SetupContext(players, PartyProfile(), rules, Random(1))).data.hands
        assertEquals(104, dealt.values.sumOf { it.size })
        val twins = hands(listOf(card(9), card(9), card(10)), listOf(card(11), card(12)))
        val after = president(PresidentData(doubleDeck = true, hands = twins, current = a)).play(a, "r9")
        assertEquals(listOf(card(9), card(10)), after.data.hands.getValue(a))
    }
}
