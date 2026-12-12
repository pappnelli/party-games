package hu.partygames.games.online.table

/** What the captain gets to do after a reef. */
enum class Power { PEEK, INVESTIGATE, SPECIAL, MAROON }

/** The power that comes with the [reefs]th reef at a table of [players]. */
internal fun power(players: Int, reefs: Int): Power? {
    val track = when {
        players <= 6 -> listOf(null, null, Power.PEEK, Power.MAROON, Power.MAROON)
        players <= 8 -> listOf(null, Power.INVESTIGATE, Power.SPECIAL, Power.MAROON, Power.MAROON)
        else -> listOf(Power.INVESTIGATE, Power.INVESTIGATE, Power.SPECIAL, Power.MAROON, Power.MAROON)
    }
    return track.getOrNull(reefs - 1)
}
