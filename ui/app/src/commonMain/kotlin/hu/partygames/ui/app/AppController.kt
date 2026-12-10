package hu.partygames.ui.app

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import hu.partygames.core.content.Card
import hu.partygames.core.model.Language
import hu.partygames.core.model.PartyProfile
import hu.partygames.core.model.Player
import hu.partygames.core.model.PlayerId
import hu.partygames.core.model.SavedPlayer
import hu.partygames.core.model.SavedSetup
import kotlin.random.Random

enum class Screen { HOME, PARTY, GAME_SETUP, PLAYING, RESULTS }

data class PlayerDraft(val name: String = "", val language: Language)

/** App state and navigation. Survives configuration changes inside the platform's ViewModel. */
@Stable
class AppController(deviceLanguage: Language, deck: (String) -> List<Card>) {
    val games = gameCatalog(deck)

    var game by mutableStateOf(games.first())
        private set
    var screen by mutableStateOf(Screen.HOME)
        private set
    var language by mutableStateOf(deviceLanguage)
        private set
    var profile by mutableStateOf(PartyProfile())
    var adultsConfirmed by mutableStateOf(false)
    var noCards by mutableStateOf(false)
        private set
    val drafts = mutableStateListOf(PlayerDraft(language = deviceLanguage), PlayerDraft(language = deviceLanguage))

    val houseRules = HouseRules()
    var running by mutableStateOf<Running<*, *>?>(null)
        private set

    val players: List<Player>
        get() = drafts.filter { it.name.isNotBlank() }
            .mapIndexed { index, draft -> Player(PlayerId("p$index"), draft.name.trim(), draft.language) }

    val enoughPlayers: Boolean get() = players.size in game.minPlayers..game.maxPlayers

    fun snapshot() = SavedSetup(
        language = language,
        players = drafts.map { SavedPlayer(it.name, it.language) },
        profile = profile,
        houseRules = houseRules.allNumbers(),
        houseTexts = houseRules.allTexts(),
    )

    fun restore(saved: SavedSetup) {
        language = saved.language
        profile = saved.profile
        houseRules.load(saved.houseRules, saved.houseTexts)
        if (saved.players.size >= 2) {
            drafts.clear()
            drafts.addAll(saved.players.map { PlayerDraft(it.name, it.language) })
        }
    }

    /** Players who have not been named yet follow the app language. */
    fun chooseLanguage(chosen: Language) {
        language = chosen
        drafts.indices.filter { drafts[it].name.isBlank() }
            .forEach { drafts[it] = drafts[it].copy(language = chosen) }
    }

    fun choose(chosen: GameEntry<*, *, *>) {
        game = chosen
        goTo(Screen.PARTY)
    }

    fun goTo(target: Screen) {
        noCards = false
        screen = target
    }

    /** Returns false when there is nowhere to go back to, so the platform can close the app. */
    fun back(): Boolean {
        val target = when (screen) {
            Screen.HOME -> return false
            Screen.PARTY -> Screen.HOME
            Screen.GAME_SETUP -> Screen.PARTY
            Screen.PLAYING, Screen.RESULTS -> Screen.GAME_SETUP
        }
        goTo(target)
        return true
    }

    fun startGame() {
        val started = game.start(
            players,
            profile,
            houseRules.numbersOf(game.id),
            houseRules.textsOf(game.id),
            Random.nextLong(),
        )
        if (started.finished) {
            noCards = true
            screen = Screen.GAME_SETUP
        } else {
            running = started
            goTo(Screen.PLAYING)
        }
    }
}
