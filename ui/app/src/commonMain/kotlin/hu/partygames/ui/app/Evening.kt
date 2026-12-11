package hu.partygames.ui.app

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import hu.partygames.core.content.Card
import hu.partygames.core.content.LocalizedText
import hu.partygames.core.model.NightRecord
import kotlin.random.Random

/** Starts a short game on top of the current one (e.g. from a Kings Cup card). */
val LocalSideGame = staticCompositionLocalOf<(String) -> Unit> { {} }

/** The rule card in force over whatever is being played, with a way to draw another. */
class ChaosCard(val text: LocalizedText, val another: () -> Unit)

val LocalChaos = staticCompositionLocalOf<ChaosCard?> { null }

/** Global rule cards: the bundled ones plus those the group wrote. */
@Stable
class Chaos(private val bundled: () -> List<Card>) {
    var on by mutableStateOf(false)
    val own = mutableStateListOf<String>()
    var current by mutableStateOf<LocalizedText?>(null)
        private set

    fun next() {
        val all = bundled().map { it.text } + own.map { LocalizedText(it, it) }
        current = all.filter { it != current }.randomOrNull(Random)
    }
}

/** What happens across games: the awards and the running party mix. */
@Stable
class Evening {
    var night by mutableStateOf(emptyMap<String, NightRecord>())

    /** Ids of the games still to come in the party mix. */
    var queue by mutableStateOf(emptyList<String>())
    var mixSize by mutableStateOf(0)
        private set

    fun startMix(games: List<GameEntry<*, *, *>>) {
        queue = games.map { it.id }
        mixSize = games.size
    }

    fun stopMix() {
        queue = emptyList()
        mixSize = 0
    }
}

/** Drinking card games are left out of an alcohol-free mix. */
private val DrinkingGames = setOf("kings-cup", "bus", "horse-race", "twenty-one")

/** A varied evening: at most one game of each family that suits the group. */
fun partyMix(
    games: List<GameEntry<*, *, *>>,
    players: Int,
    drinking: Int,
    random: Random,
    size: Int = 5,
): List<GameEntry<*, *, *>> = games
    .filter { players in it.minPlayers..it.maxPlayers && (drinking > 0 || it.id !in DrinkingGames) }
    .groupBy { it.family }
    .values
    .map { it.random(random) }
    .shuffled(random)
    .take(size)
