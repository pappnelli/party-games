package hu.partygames.games.roles

import hu.partygames.core.model.Player

/** Passing the phone round so that everyone can peek at their own secret, one by one. */
data class Dealing(val index: Int = 0, val showing: Boolean = false) {
    fun peeker(players: List<Player>): Player = players[index]

    fun show() = copy(showing = true)

    /** The next player's turn, or null when everyone has seen their secret. */
    fun hide(players: List<Player>): Dealing? = if (index + 1 < players.size) Dealing(index + 1) else null
}
