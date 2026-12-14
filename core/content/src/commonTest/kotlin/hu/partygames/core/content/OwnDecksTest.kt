package hu.partygames.core.content

import hu.partygames.core.model.OwnCard
import hu.partygames.core.model.OwnPack
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class OwnDecksTest {
    private fun card(id: String, tag: String = "") =
        Card(id, LocalizedText(id, id), listOfNotNull(tag.ifEmpty { null }))

    private fun pack(cards: Int, only: Boolean, tag: String = "", on: Boolean = true) = OwnPack(
        id = "p",
        name = "n",
        deck = "truth-or-dare",
        cards = List(cards) { OwnCard("own $it", tag) },
        only = only,
        on = on,
    )

    private val builtIn = listOf(card("t", "truth"), card("d", "dare"))

    @Test
    fun ownCardsAreMixedIn() {
        val deck = builtIn.withOwn("truth-or-dare", listOf(pack(2, only = false, tag = "dare")))
        assertEquals(4, deck.size)
        assertEquals(listOf("dare"), deck.last().tags)
        assertEquals("own 1", deck.last().text.en)
    }

    @Test
    fun otherDecksAndSwitchedOffPacksStayOut() {
        assertEquals(builtIn, builtIn.withOwn("quiz", listOf(pack(20, only = true))))
        assertEquals(builtIn, builtIn.withOwn("truth-or-dare", listOf(pack(20, only = true, on = false))))
    }

    @Test
    fun aFewCardsNeverReplaceTheDeck() {
        assertEquals(5, builtIn.withOwn("truth-or-dare", listOf(pack(3, only = true, tag = "truth"))).size)
    }

    @Test
    fun brokenCardsNeverReachAGame() {
        val cards = listOf(OwnCard("only a question"), OwnCard("a|b|c|d|e", "dare"), OwnCard("a||c|d|e"))
        val quiz = OwnPack("p", "n", "quiz", cards + OwnCard("a|b|c|d|e"))
        assertEquals(listOf("a|b|c|d|e"), emptyList<Card>().withOwn("quiz", listOf(quiz)).map { it.text.en })
        assertEquals(builtIn, builtIn.withOwn("truth-or-dare", listOf(pack(3, only = false))))
    }

    @Test
    fun aCardMaySayItDifferentlyInEnglish() {
        val cards = listOf(OwnCard("Ki késik mindig?", en = "Who is always late?"), OwnCard("Peti"))
        val deck = emptyList<Card>().withOwn("most-likely", listOf(OwnPack("p", "n", "most-likely", cards)))
        assertEquals(listOf("Who is always late?", "Peti"), deck.map { it.text.en })
        assertEquals("Ki késik mindig?", deck.first().text.hu)
        val broken = OwnPack("p", "n", "would-you-rather", listOf(OwnCard("a|b", en = "only one")))
        assertEquals(emptyList(), emptyList<Card>().withOwn("would-you-rather", listOf(broken)))
    }

    @Test
    fun enoughCardsReplaceTheirOwnKind() {
        val deck = builtIn.withOwn("truth-or-dare", listOf(pack(10, only = true, tag = "dare")))
        assertEquals(11, deck.size)
        assertTrue(deck.any { it.id == "t" })
        assertTrue(deck.none { it.id == "d" })
    }

    @Test
    fun aListCardNeedsTheSameListInBothLanguages() {
        val spy = editableDeck("spy")!!
        val text = spy.joined(listOf("Hely: itt", " a, b ,c,d, e, f, "))
        assertEquals("Hely - itt: a, b, c, d, e, f", text)
        assertTrue(spy.accepts(OwnCard(text)))
        assertTrue(spy.accepts(OwnCard(text, en = "Place: 1, 2, 3, 4, 5, 6")))
        assertFalse(spy.accepts(OwnCard(text, en = "Place: 1, 2, 3, 4, 5, 6, 7")))
        assertFalse(spy.accepts(OwnCard("Hely: a, b")))
        assertFalse(spy.accepts(OwnCard("a, b, c, d, e, f")))
    }

    @Test
    fun aKindWithTooFewCardsKeepsTheBuiltInOnes() {
        val builtIn = listOf(card("case", "case"), card("asked", "question"))
        val cards = List(6) { OwnCard("own $it", "case") } + OwnCard("why?", "question")
        val deck = builtIn.withOwn("alibi", listOf(OwnPack("p", "n", "alibi", cards, only = true)))
        assertEquals(8, deck.size)
        assertTrue(deck.none { it.id == "case" })
        assertTrue(deck.any { it.id == "asked" })
    }
}
