package hu.partygames.games.online

import hu.partygames.core.content.Card
import hu.partygames.core.content.LocalizedText
import hu.partygames.core.engine.LocalGameSession
import hu.partygames.core.model.Language
import hu.partygames.core.model.PartyProfile
import hu.partygames.core.model.Player
import hu.partygames.core.model.PlayerId
import hu.partygames.core.text.WordKey
import hu.partygames.games.online.table.CountryCity
import hu.partygames.games.online.table.JustOne
import hu.partygames.games.online.table.Quiz
import hu.partygames.games.online.table.ReflexNet
import hu.partygames.games.online.table.TableAction
import hu.partygames.games.online.table.TableGame
import hu.partygames.games.online.table.Task
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class TableGameTest {
    private val players = listOf("a", "b", "c").map { Player(PlayerId(it), it, Language.EN) }
    private val a = players[0].id
    private val b = players[1].id
    private val c = players[2].id
    private var time = 10_000L

    private fun <D : Any> start(game: TableGame<D>) =
        LocalGameSession(game, players, PartyProfile(), seed = 3, clock = { time })

    private fun card(id: String, text: String) = Card(id, LocalizedText(text, text))

    @Test
    fun endingsAndAccentsDoNotMakeWordsDifferent() {
        assertEquals(WordKey.of("alma"), WordKey.of("Almák"))
        assertEquals(WordKey.of("apple"), WordKey.of("apples"))
    }

    @Test
    fun identicalCluesCancelOut() {
        val game = start(JustOne(listOf(card("w", "cake"))))
        game.send(TableAction.Send(b, listOf("sweet")))
        game.send(TableAction.Send(c, listOf("Sweet!")))
        assertTrue(game.view.value.board.isEmpty(), "both clues should be gone")
        game.send(TableAction.Send(a, listOf("cake")))
        assertEquals(1, game.view.value.teamScore)
    }

    @Test
    fun theQuickerRightAnswerIsWorthMore() {
        val game = start(Quiz(listOf(card("q", "Q?|right|x|y|z"))))
        fun right(player: PlayerId) = (game.viewFor(player).task as Task.Pick).options.indexOfFirst { it.en == "right" }
        val first = right(a)
        time += 1000
        game.send(TableAction.Send(a, listOf("$first"), at = time))
        time += 8000
        game.send(TableAction.Send(b, listOf("$first"), at = time))
        game.send(TableAction.Close)
        val scores = game.view.value.scores
        assertTrue(scores.getValue(a) > scores.getValue(b))
        assertTrue(c !in scores)
    }

    @Test
    fun thePressTimeDecidesNotTheArrivalAndEarlyPressesLose() {
        val game = start(ReflexNet())
        val go = (game.viewFor(a).task as Task.Buzz).goAt
        time = go + 900
        // b's message arrives first, but a pressed sooner.
        game.send(TableAction.Send(b, listOf("buzz"), at = go + 400))
        game.send(TableAction.Send(a, listOf("buzz"), at = go + 200))
        game.send(TableAction.Send(c, listOf("buzz"), at = go - 50))
        assertEquals(mapOf(a to 1), game.view.value.scores)
        assertTrue((game.scoreboard.value.sips[c] ?: 0) > 0)
    }

    @Test
    fun uniqueWordsAreWorthMoreAndWrongLettersNothing() {
        val categories = (1..4).map { card("k$it", "Category$it") }
        val game = start(CountryCity(categories))
        val letter = game.view.value.title!!.en
        val other = if (letter == "Z") "Q" else "Z"
        game.send(TableAction.Send(a, listOf("${letter}one", "${letter}same", "", "")))
        game.send(TableAction.Send(b, listOf("${other}wrong", "${letter}same", "", "")))
        game.send(TableAction.Send(c, listOf("", "", "", "")))
        // Nobody rejects anything.
        listOf(a, b, c).forEach { game.send(TableAction.Send(it, emptyList())) }
        assertEquals(15, game.view.value.scores[a])
        assertEquals(5, game.view.value.scores[b])
        assertEquals(0, game.view.value.scores[c])
    }
}
