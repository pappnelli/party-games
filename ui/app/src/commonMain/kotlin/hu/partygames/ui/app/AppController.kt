package hu.partygames.ui.app

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import hu.partygames.core.content.Card
import hu.partygames.core.engine.GameSession
import hu.partygames.core.engine.LocalGameSession
import hu.partygames.core.model.Language
import hu.partygames.core.model.PartyProfile
import hu.partygames.core.model.Player
import hu.partygames.core.model.PlayerId
import hu.partygames.core.model.SavedPlayer
import hu.partygames.core.model.SavedSetup
import hu.partygames.games.neverhaveiever.NeverHaveIEver
import hu.partygames.games.neverhaveiever.NhieAction
import hu.partygames.games.neverhaveiever.NhieView
import kotlin.random.Random

enum class Screen { HOME, PARTY, GAME_SETUP, PLAYING, RESULTS }

data class PlayerDraft(val name: String = "", val language: Language)

/** App state and navigation. Survives configuration changes inside the platform's ViewModel. */
@Stable
class AppController(deviceLanguage: Language, neverHaveIEverDeck: List<Card>) {
    val game = NeverHaveIEver(neverHaveIEverDeck)

    var screen by mutableStateOf(Screen.HOME)
        private set
    var language by mutableStateOf(deviceLanguage)
        private set
    var profile by mutableStateOf(PartyProfile())
    var adultsConfirmed by mutableStateOf(false)
    var noCards by mutableStateOf(false)
        private set
    val drafts = mutableStateListOf(PlayerDraft(language = deviceLanguage), PlayerDraft(language = deviceLanguage))
    val ruleOverrides = mutableStateMapOf<String, Int>()
    var session by mutableStateOf<GameSession<NhieAction, NhieView>?>(null)
        private set

    val players: List<Player>
        get() = drafts.filter { it.name.isNotBlank() }
            .mapIndexed { index, draft -> Player(PlayerId("p$index"), draft.name.trim(), draft.language) }

    fun snapshot() = SavedSetup(
        language = language,
        players = drafts.map { SavedPlayer(it.name, it.language) },
        profile = profile,
        houseRules = ruleOverrides.toMap(),
    )

    fun restore(saved: SavedSetup) {
        language = saved.language
        profile = saved.profile
        ruleOverrides.clear()
        ruleOverrides.putAll(saved.houseRules)
        if (saved.players.size >= game.meta.minPlayers) {
            drafts.clear()
            drafts.addAll(saved.players.take(game.meta.maxPlayers).map { PlayerDraft(it.name, it.language) })
        }
    }

    /** Players who have not been named yet follow the app language. */
    fun chooseLanguage(chosen: Language) {
        language = chosen
        drafts.indices.filter { drafts[it].name.isBlank() }
            .forEach { drafts[it] = drafts[it].copy(language = chosen) }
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
        val started = LocalGameSession(game, players, profile, ruleOverrides.toMap(), seed = Random.nextLong())
        if (started.view.value.finished) {
            noCards = true
            screen = Screen.GAME_SETUP
        } else {
            session = started
            goTo(Screen.PLAYING)
        }
    }

    fun send(action: NhieAction) {
        val current = session ?: return
        current.send(action)
        if (current.view.value.finished) goTo(Screen.RESULTS)
    }
}
