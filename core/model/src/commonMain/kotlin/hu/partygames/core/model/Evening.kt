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
    /** Games finished behind everybody, games without a point, and the most points from a single game. */
    val lasts: Int = 0,
    val blanks: Int = 0,
    val best: Int = 0,
    /** Points of each game in the order played, and the games won. */
    val history: List<Int> = emptyList(),
    val won: List<String> = emptyList(),
    /** Every game played, and the sips each of them cost, in the order played. */
    val played: List<String> = emptyList(),
    val drinks: List<Int> = emptyList(),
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
    val scores = players.map { points[it.id] ?: 0 }
    player.name to (this[player.name] ?: NightRecord())
        .drank(game, board.sips[player.id] ?: 0, board.lostPoints[player.id] ?: 0)
        .scored(game, points[player.id] ?: 0, top = scores.maxOrNull() ?: 0, bottom = scores.minOrNull() ?: 0)
}

private fun NightRecord.drank(game: String, more: Int, lost: Int) = copy(
    sips = sips + more,
    lostPoints = lostPoints + lost,
    played = played + game,
    drinks = drinks + more,
)

private fun NightRecord.scored(game: String, earned: Int, top: Int, bottom: Int): NightRecord {
    val first = top > 0 && earned == top
    // A game that gives nobody a point neither extends a run nor breaks it.
    val run = when {
        top <= 0 -> streak
        first -> streak + 1
        else -> 0
    }
    return copy(
        wins = wins + if (first) 1 else 0,
        streak = run,
        bestStreak = maxOf(bestStreak, run),
        points = points + earned,
        games = games + 1,
        bluff = bluff + if (game in BluffGames) earned else 0,
        art = art + if (game in ArtGames) earned else 0,
        lasts = lasts + if (top > 0 && !first && earned == bottom) 1 else 0,
        blanks = blanks + if (top > 0 && earned == 0) 1 else 0,
        best = maxOf(best, earned),
        history = history + earned,
        won = if (first) won + game else won,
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
