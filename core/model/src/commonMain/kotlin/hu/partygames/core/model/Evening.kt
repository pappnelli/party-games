package hu.partygames.core.model

import kotlinx.serialization.Serializable

/** What one person did over the whole evening, across games. */
@Serializable
data class NightRecord(
    val sips: Int = 0,
    val lostPoints: Int = 0,
    val points: Int = 0,
    val games: Int = 0,
    /** Points from games of bluffing and from drawing games, which have their own awards. */
    val bluff: Int = 0,
    val art: Int = 0,
    /** Games finished with the most points, how many of those in a row right now, and the longest such run. */
    val wins: Int = 0,
    val streak: Int = 0,
    val bestStreak: Int = 0,
)

/** What the whole company scored in the games that are won or lost together. */
@Serializable
data class Together(val games: Int = 0, val points: Int = 0) {
    fun plus(score: Int?) = if (score == null) this else Together(games + 1, points + score)
}

enum class AwardKind { CHAMPION, BLUFFER, ARTIST, THIRSTIEST, CLEAR_HEAD, UNLUCKY, REGULAR }

data class Award(val kind: AwardKind, val names: List<String>, val value: Int)

private val BluffGames =
    setOf("chameleon", "spy", "insider", "fake-artist", "two-truths", "alibi", "who-said-it", "bluff")
private val ArtGames = setOf("quick-sketch", "activity", "fake-artist")

/** Records are kept by name, so they survive adding or removing players between games. */
fun Map<String, NightRecord>.plusGame(
    game: String,
    players: List<Player>,
    board: Scoreboard,
    points: Map<PlayerId, Int>,
): Map<String, NightRecord> = this + players.associate { player ->
    val top = players.maxOfOrNull { points[it.id] ?: 0 } ?: 0
    val old = this[player.name] ?: NightRecord()
    val earned = points[player.id] ?: 0
    val won = top > 0 && earned == top
    // A game that gives nobody a point neither extends a run nor breaks it.
    val streak = if (top <= 0) {
        old.streak
    } else if (won) {
        old.streak + 1
    } else {
        0
    }
    player.name to NightRecord(
        wins = old.wins + if (won) 1 else 0,
        streak = streak,
        bestStreak = maxOf(old.bestStreak, streak),
        sips = old.sips + (board.sips[player.id] ?: 0),
        lostPoints = old.lostPoints + (board.lostPoints[player.id] ?: 0),
        points = old.points + earned,
        games = old.games + 1,
        bluff = old.bluff + if (game in BluffGames) earned else 0,
        art = old.art + if (game in ArtGames) earned else 0,
    )
}

/** Best first: most points, then the fewest penalties. */
fun Map<String, NightRecord>.standings(): List<Pair<String, NightRecord>> = toList().sortedWith(
    compareByDescending<Pair<String, NightRecord>> { it.second.points }
        .thenBy { it.second.sips + it.second.lostPoints },
)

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
        best(AwardKind.BLUFFER) { it.bluff },
        best(AwardKind.ARTIST) { it.art },
        best(AwardKind.THIRSTIEST) { it.sips },
        Award(AwardKind.CLEAR_HEAD, filterValues { it.sips == leastSips }.keys.toList(), leastSips)
            .takeIf { anyDrank },
        best(AwardKind.UNLUCKY) { it.lostPoints },
        best(AwardKind.REGULAR) { it.games },
    )
}
