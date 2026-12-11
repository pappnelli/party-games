package hu.partygames.games.drawing

import hu.partygames.core.content.Card
import hu.partygames.core.content.LocalizedText
import hu.partygames.core.engine.GameDefinition
import hu.partygames.core.engine.GameView
import hu.partygames.core.engine.LocalGameSession
import hu.partygames.core.model.Language
import hu.partygames.core.model.PartyProfile
import hu.partygames.core.model.Player
import hu.partygames.core.model.PlayerId
import kotlin.random.Random
import kotlin.test.assertTrue

val players = listOf("Anna", "Bob", "Csaba", "Dora").mapIndexed { index, name ->
    Player(PlayerId("$index"), name, if (index % 2 == 0) Language.HU else Language.EN)
}

fun cards(count: Int, vararg tags: String, text: (Int) -> String = { "card $it" }) = (1..count).map {
    Card("${tags.joinToString()}$it", LocalizedText(text(it), text(it)), tags.toList())
}

fun <S : Any, A : Any, V : GameView> session(
    game: GameDefinition<S, A, V>,
    rules: Map<String, Int> = emptyMap(),
    texts: Map<String, String> = emptyMap(),
) = LocalGameSession(game, players, PartyProfile(drinking = 2), rules, texts, seed = 7)

/** A bot that presses random buttons: no order of actions may crash a game or keep it from ending. */
fun <S : Any, A : Any, V : GameView> playRandomly(game: GameDefinition<S, A, V>, actions: List<A>) {
    val bot = Random(11)
    repeat(20) {
        val session = session(game)
        var steps = 0
        while (!session.view.value.finished && steps < 20_000) {
            session.send(actions.random(bot))
            steps++
        }
        assertTrue(session.view.value.finished, "${game.meta.id} did not finish")
    }
}
