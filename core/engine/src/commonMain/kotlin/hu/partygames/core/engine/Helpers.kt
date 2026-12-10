package hu.partygames.core.engine

import hu.partygames.core.model.Consequence
import hu.partygames.core.model.PlayerId

/** The same consequence for several players. */
fun penalties(players: Iterable<PlayerId>, weight: Int): List<Effect> =
    players.map { Effect.Penalize(Consequence(it, weight)) }

fun Map<PlayerId, Int>.plusPoints(player: PlayerId, points: Int): Map<PlayerId, Int> =
    this + (player to (this[player] ?: 0) + points)

fun <T> Set<T>.toggle(item: T): Set<T> = if (item in this) this - item else this + item
