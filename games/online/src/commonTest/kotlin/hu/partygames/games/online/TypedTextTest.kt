package hu.partygames.games.online

import hu.partygames.core.content.Card
import hu.partygames.core.content.LocalizedText
import hu.partygames.core.engine.LocalGameSession
import hu.partygames.core.model.Language
import hu.partygames.core.model.PartyProfile
import hu.partygames.core.model.Player
import hu.partygames.core.model.PlayerId
import hu.partygames.games.online.table.JustOne
import hu.partygames.games.online.table.TableAction
import hu.partygames.games.online.table.TypedText
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class TypedTextTest {
    private val players = listOf(
        Player(PlayerId("a"), "Anna", Language.HU),
        Player(PlayerId("b"), "Bob", Language.EN),
        Player(PlayerId("c"), "Cili", Language.HU),
    )
    private val a = players[0].id
    private val b = players[1].id
    private val c = players[2].id

    @Test
    fun aTableGameListsTheCluesWithTheWritersLanguage() {
        val cards = listOf(Card("w", LocalizedText("torta", "cake")))
        val game = LocalGameSession(JustOne(cards), players, PartyProfile(), seed = 3)
        game.send(TableAction.Send(b, listOf("sweet")))
        assertTrue(game.view.value.typed.isEmpty(), "a clue must not leak before it is shown")
        game.send(TableAction.Send(c, listOf("gyertya")))

        assertEquals(
            setOf(TypedText("sweet", Language.EN), TypedText("gyertya", Language.HU)),
            game.viewFor(a).typed.toSet(),
        )
    }

    @Test
    fun aPromptGameListsTheAnswersButNotTheCard() {
        val cards = listOf(Card("x", LocalizedText("Kérdés?|titok", "Question?|secret")))
        val game = LocalGameSession(PromptGame("p", PromptMode.BLUFF, cards), players, PartyProfile(), seed = 1)
        game.send(PromptAction.Answer(a, "hazugság"))
        game.send(PromptAction.Answer(b, "a lie"))
        game.send(PromptAction.Answer(c, "füllentés"))

        assertEquals(
            setOf(
                TypedText("hazugság", Language.HU),
                TypedText("a lie", Language.EN),
                TypedText("füllentés", Language.HU),
            ),
            game.view.value.typed.toSet(),
        )
    }
}
