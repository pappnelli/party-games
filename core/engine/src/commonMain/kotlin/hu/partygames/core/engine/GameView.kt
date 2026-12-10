package hu.partygames.core.engine

import hu.partygames.core.model.Player
import hu.partygames.core.model.PlayerId

/** What every game view tells the app, so menus and result screens work for all games. */
interface GameView {
    val players: List<Player>
    val finished: Boolean

    /** Points collected in the game (higher is better); empty if the game does not count points. */
    val scores: Map<PlayerId, Int> get() = emptyMap()

    /** Common score of cooperative games. */
    val teamScore: Int? get() = null
}
