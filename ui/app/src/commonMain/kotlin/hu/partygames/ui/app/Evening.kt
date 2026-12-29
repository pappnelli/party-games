package hu.partygames.ui.app

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import hu.partygames.core.content.Card
import hu.partygames.core.content.LocalizedText
import hu.partygames.core.model.MixCandidate
import hu.partygames.core.model.NightRecord
import hu.partygames.core.model.PartyProfile
import hu.partygames.core.model.Player
import hu.partygames.core.model.PlayerId
import hu.partygames.core.model.Scoreboard
import hu.partygames.core.model.Together
import hu.partygames.core.model.planMix
import hu.partygames.core.model.plusGame
import kotlin.random.Random

/** Starts a short game on top of the current one (e.g. from a Kings Cup card). */
val LocalSideGame = staticCompositionLocalOf<(String) -> Unit> { {} }

/** The rule card in force over whatever is being played, with a way to draw another. */
class ChaosCard(val text: LocalizedText, val another: () -> Unit)

val LocalChaos = staticCompositionLocalOf<ChaosCard?> { null }

/** After this many chaos cards the next level comes in. */
private const val CARDS_A_LEVEL = 3

/** Global rule cards: the bundled ones plus those the group wrote. */
@Stable
class Chaos(private val bundled: () -> List<Card>) {
    var on by mutableStateOf(false)
    val own = mutableStateListOf<String>()
    var current by mutableStateOf<LocalizedText?>(null)
        private set

    private var drawn = 0

    /** The evening starts with easy rules; every few cards a harder kind joins them. */
    fun next() {
        val hardest = 1 + drawn++ / CARDS_A_LEVEL
        val all = bundled().filter { it.level <= hardest }.map { it.text } + own.map { LocalizedText(it, it) }
        current = all.filter { it != current }.randomOrNull(Random)
    }
}

/** What happens across games: the awards and the party mix. */
@Stable
class Evening {
    var night by mutableStateOf(emptyMap<String, NightRecord>())

    var together by mutableStateOf(Together())

    /** The mix being offered or played, with the estimated minutes of each game. */
    var plan by mutableStateOf(emptyList<MixCandidate>())
        private set

    /** Standings of the running mix only. */
    var mix by mutableStateOf(emptyMap<String, NightRecord>())

    /** How many games of the mix have been opened; 0 when no mix is running. */
    var step by mutableStateOf(0)
        private set

    val mixing: Boolean get() = step > 0

    /** Adds a finished game to the evening, and to the running mix. */
    fun record(
        game: String,
        players: List<Player>,
        board: Scoreboard,
        points: Map<PlayerId, Int>,
        teamScore: Int? = null,
    ) {
        together = together.plus(teamScore)
        night = night.plusGame(game, players, board, points)
        if (mixing) mix = mix.plusGame(game, players, board, points)
    }

    fun offer(games: List<MixCandidate>) {
        stopMix()
        plan = games
        mix = emptyMap()
    }

    /** Id of the next game, or null when the mix is over. */
    fun advance(): String? {
        val next = plan.getOrNull(step)?.id
        if (next == null) stopMix() else step++
        return next
    }

    fun stopMix() {
        step = 0
    }
}

/** Usual length of a short game in minutes. Twenty-one never ends by itself, so it has none. */
internal val Minutes = mapOf(
    "spinner" to 8, "never-have-i-ever" to 6, "most-likely" to 6, "truth-or-dare" to 8, "paranoia" to 6,
    "provocateur" to 8, "bomb" to 6, "five-seconds" to 5, "categories" to 8, "heads-up" to 8, "fastest-hand" to 3,
    "insider" to 12, "spy" to 20, "murderer" to 15, "alibi" to 10, "chameleon" to 12, "lifeboat" to 10,
    "frequency" to 10, "who-said-it" to 10, "two-truths" to 12, "would-you-rather" to 6, "quick-sketch" to 6,
    "air-draw" to 8,
    "activity" to 12, "fake-artist" to 12, "song-association" to 5, "hum" to 8, "emoji" to 6,
    "speed-friending" to 12, "kings-cup" to 15, "bus" to 12, "horse-race" to 5, "just-one" to 10, "shades" to 10,
    "ten-but" to 8, "know-me" to 8, "one-night" to 20,
)

/** Drinking card games are left out of an alcohol-free mix. */
private val DrinkingGames = setOf("kings-cup", "bus", "horse-race")

/** About three quarters of an hour of games that suit this group. */
fun partyMix(
    games: List<GameEntry<*, *, *>>,
    players: Int,
    profile: PartyProfile,
    random: Random,
): List<MixCandidate> {
    val candidates = games
        .filter { players in it.minPlayers..it.maxPlayers }
        .filterNot { profile.drinking == 0 && it.id in DrinkingGames }
        .filterNot { profile.intimacy == 0 && it.family == GameFamily.SOCIAL }
        .mapNotNull { game -> Minutes[game.id]?.let { MixCandidate(game.id, game.family.name, it) } }
    // People who want to get to know each other start with exactly that.
    val preferred = if (profile.intimacy >= 2) setOf(GameFamily.SOCIAL.name) else emptySet()
    return planMix(candidates, random, preferred)
}
