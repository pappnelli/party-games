package hu.partygames.core.model

import kotlinx.serialization.Serializable

/** What one person did over the whole evening, across games. */
@Serializable
data class NightRecord(val sips: Int = 0, val lostPoints: Int = 0, val points: Int = 0, val games: Int = 0)

enum class AwardKind { CHAMPION, THIRSTIEST, CLEAR_HEAD, UNLUCKY, REGULAR }

data class Award(val kind: AwardKind, val names: List<String>, val value: Int)

/** Records are kept by name, so they survive adding or removing players between games. */
fun Map<String, NightRecord>.plusGame(
    players: List<Player>,
    board: Scoreboard,
    points: Map<PlayerId, Int>,
): Map<String, NightRecord> = this + players.associate { player ->
    val old = this[player.name] ?: NightRecord()
    player.name to NightRecord(
        sips = old.sips + (board.sips[player.id] ?: 0),
        lostPoints = old.lostPoints + (board.lostPoints[player.id] ?: 0),
        points = old.points + (points[player.id] ?: 0),
        games = old.games + 1,
    )
}

/** The end-of-night ceremony. An award nobody earned is left out. */
fun Map<String, NightRecord>.awards(): List<Award> {
    fun best(kind: AwardKind, value: (NightRecord) -> Int): Award? {
        val top = values.maxOfOrNull(value) ?: 0
        return if (top > 0) Award(kind, filterValues { value(it) == top }.keys.toList(), top) else null
    }
    val leastSips = values.minOfOrNull { it.sips } ?: 0
    val anyDrank = values.any { it.sips > leastSips }
    return listOfNotNull(
        best(AwardKind.CHAMPION) { it.points },
        best(AwardKind.THIRSTIEST) { it.sips },
        Award(AwardKind.CLEAR_HEAD, filterValues { it.sips == leastSips }.keys.toList(), leastSips)
            .takeIf { anyDrank },
        best(AwardKind.UNLUCKY) { it.lostPoints },
        best(AwardKind.REGULAR) { it.games },
    )
}
