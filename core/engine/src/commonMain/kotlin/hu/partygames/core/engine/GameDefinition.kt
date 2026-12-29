package hu.partygames.core.engine

import hu.partygames.core.model.Consequence
import hu.partygames.core.model.PartyProfile
import hu.partygames.core.model.Player
import hu.partygames.core.model.PlayerId
import kotlin.random.Random

data class GameMeta(val id: String, val minPlayers: Int, val maxPlayers: Int)

/** @param now milliseconds on the clock of whoever runs the game; only timing games read it. */
data class SetupContext(
    val players: List<Player>,
    val profile: PartyProfile,
    val rules: RuleSet,
    val random: Random,
    val now: Long = 0,
    /** What players wrote on their profile cards: question key to answer. */
    val facts: Map<PlayerId, Map<String, String>> = emptyMap(),
    /** The teams the company has agreed on; empty when a team game has to draw its own. */
    val teams: List<List<PlayerId>> = emptyList(),
)

data class ReduceContext(val random: Random, val now: Long = 0)

sealed interface Effect {
    data class Penalize(val consequence: Consequence) : Effect
}

data class Transition<S>(val state: S, val effects: List<Effect> = emptyList())

/**
 * A game is a pure state machine: no I/O, all randomness comes from the context.
 * The same code runs on the phone, on the server and in the browser.
 *
 * @param S full state, including secrets
 * @param A actions players can send
 * @param V the filtered view that is safe to show
 */
interface GameDefinition<S : Any, A : Any, V : Any> {
    val meta: GameMeta
    val rules: RuleSchema

    fun setup(context: SetupContext): S
    fun reduce(state: S, action: A, context: ReduceContext): Transition<S>
    fun publicView(state: S): V
    fun playerView(state: S, player: PlayerId): V
}
