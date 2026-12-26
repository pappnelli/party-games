package hu.partygames.core.content

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class CardIndexTest {
    private fun card(text: String) = Card(text, LocalizedText(text, text))

    private val index = CardIndex(
        listOf("Ki főz a legjobban?", "Fővárosa Párizs?|Franciaország", "Mit enne {name} a legszívesebben?", "{name}?")
            .map(::card),
    )

    @Test
    fun findsAWholeCardAndAPuzzleWithoutItsAnswer() {
        assertEquals("Ki főz a legjobban?", index.find("Ki főz a legjobban?"))
        assertEquals("Fővárosa Párizs?|Franciaország", index.find("Fővárosa Párizs?"))
    }

    @Test
    fun findsATemplateWithANameInIt() {
        assertEquals("Mit enne {name} a legszívesebben?", index.find("Mit enne Anna a legszívesebben?"))
    }

    @Test
    fun aHeadingOfTheScreenIsNotACard() {
        assertNull(index.find("Beszélgessetek?"))
    }
}
