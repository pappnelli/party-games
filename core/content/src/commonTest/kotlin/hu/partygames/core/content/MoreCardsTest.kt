package hu.partygames.core.content

import hu.partygames.core.model.Language
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class MoreCardsTest {
    private fun deck(id: String) = checkNotNull(editableDeck(id))

    @Test
    fun aChatAnswerBecomesCards() {
        val answer = """
            Íme a kártyák:

            1. Én még soha nem aludtam el a buszon.
            - „Én még soha nem énekeltem a liftben.”
            **Én még soha nem késtem el.**
            Én még soha nem késtem el.
        """.trimIndent()

        val cards = deck("never-have-i-ever").pasted(answer, "")

        assertEquals(
            listOf(
                "Én még soha nem aludtam el a buszon.",
                "Én még soha nem énekeltem a liftben.",
                "Én még soha nem késtem el.",
            ),
            cards.map { it.text },
        )
    }

    @Test
    fun cardsOfPartsNeedEveryPart() {
        val cards = deck("would-you-rather").pasted("| Repülni | Láthatatlannak lenni |\nCsak egy fele", "")
        assertEquals(listOf("Repülni|Láthatatlannak lenni"), cards.map { it.text })

        val themes = deck("chameleon").pasted("Gyümölcs: alma, körte, szilva, meggy, barack, dinnye\nSzín: kék", "")
        assertEquals(1, themes.size)
    }

    @Test
    fun theRequestSaysTheShapeOfALine() {
        val request = deck("would-you-rather").request(Language.HU, "")
        assertTrue(request.endsWith("Egy sor formája: Az egyik | A másik"), request)
    }

    @Test
    fun cardsAreMadeWithoutRepeats() {
        listOf("never-have-i-ever", "most-likely").forEach { id ->
            val first = CardMaker.make(id, 10, emptySet(), Random(1))
            val all = CardMaker.make(id, 500, first.map { it.text }.toSet(), Random(2))

            assertEquals(10, first.size)
            assertTrue(all.size > 50, "${all.size}")
            assertEquals(all.size, all.map { it.text }.toSet().size)
            assertTrue(all.none { it in first })
            assertTrue((first + all).all { deck(id).accepts(it) })
        }
    }
}
