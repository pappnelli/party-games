package hu.partygames.server

import hu.partygames.core.engine.GameView
import hu.partygames.core.engine.LocalGameSession
import hu.partygames.core.model.PartyProfile
import hu.partygames.core.model.Player
import hu.partygames.core.model.PlayerId
import hu.partygames.core.net.GameSnapshot
import hu.partygames.core.net.NetGame
import hu.partygames.core.net.NetJson
import kotlin.random.Random
import kotlinx.serialization.json.JsonElement

/** A running game, with its types kept together so the rest of the server needs none of them. */
class Match<S : Any, A : Any, V : GameView>(
    private val game: NetGame<S, A, V>,
    players: List<Player>,
    profile: PartyProfile,
    rules: Map<String, Int>,
    facts: Map<PlayerId, Map<String, String>> = emptyMap(),
    clock: () -> Long = System::currentTimeMillis,
    seed: Long = Random.nextLong(),
    texts: Map<String, String> = emptyMap(),
) {
    private val session =
        LocalGameSession(game.definition, players, profile, rules, texts, seed, clock, facts)
    private val seated = players.map { it.id }.toSet()

    /** Without a single fitting card a game is over before it starts. */
    val playable: Boolean get() = !session.view.value.finished

    /** Applies an action if the device may speak for its actor. */
    fun act(action: JsonElement, seats: Set<PlayerId>, host: Boolean): Boolean {
        val decoded = NetJson.decodeFromJsonElement(game.actions, action)
        val actor = game.actor(decoded)
        val allowed = if (actor == null) host else actor in seats
        if (allowed) session.send(decoded)
        return allowed
    }

    fun snapshot(seats: Set<PlayerId>) = GameSnapshot(
        game = game.id,
        shared = NetJson.encodeToJsonElement(game.views, session.view.value),
        seats = seats.intersect(seated).associateWith {
            NetJson.encodeToJsonElement(game.views, session.viewFor(it))
        },
        board = session.scoreboard.value,
    )
}
