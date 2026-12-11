package hu.partygames.games.online

import hu.partygames.core.content.Card
import hu.partygames.core.net.NetGame

private val Modes = mapOf("punchline" to PromptMode.PUNCHLINE, "bluff" to PromptMode.BLUFF, "herd" to PromptMode.HERD)

val OnlineGameIds: List<String> = Modes.keys.toList()

/** Every game the server can run. [deck] loads a bundled deck by its file name. */
fun onlineGames(deck: (String) -> List<Card>): List<NetGame<*, *, *>> = Modes.map { (id, mode) ->
    NetGame(PromptGame(id, mode, deck(id)), PromptAction.serializer(), PromptView.serializer()) { it.actor }
}
