package hu.partygames.server

import hu.partygames.core.content.Card
import hu.partygames.core.content.LocalizedText
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

class ShownCardsTest {
    private fun card(text: String) = Card(text, LocalizedText(text, text))

    @Test
    fun findsBothEndsOfAScaleAndTemplatesInWhatWasSent() {
        val deck = listOf(
            card("Plakátbetű|Orvosi kézírás"),
            card("{1} mondjon bókot {2:dat} most!"),
            card("Lakattal zárt napló|Nyitott könyv"),
        )
        val view = JsonObject(
            mapOf(
                "title" to JsonPrimitive("0 = Plakátbetű · 100 = Orvosi kézírás"),
                "info" to JsonPrimitive("Anna mondjon bókot Bélának most!"),
            ),
        )

        val found = shownCards(deck, listOf(view))

        assertEquals(deck.take(2).map { it.text.hu.hashCode() }, found)
    }
}
