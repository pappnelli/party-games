package hu.partygames.ui.app

import androidx.compose.foundation.ScrollState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import hu.partygames.core.content.Card
import hu.partygames.core.content.CardIndex
import hu.partygames.core.content.LocalizedText
import hu.partygames.core.content.fresh
import hu.partygames.core.content.heated
import hu.partygames.core.content.withOwn
import hu.partygames.core.engine.RuleSetting
import hu.partygames.core.model.EveningStage
import hu.partygames.core.model.Language
import hu.partygames.core.model.OwnPack
import hu.partygames.core.model.PartyProfile
import hu.partygames.core.model.Player
import hu.partygames.core.model.PlayerId
import hu.partygames.core.model.SavedGroup
import hu.partygames.core.model.SavedPlayer
import hu.partygames.core.model.SavedSetup
import hu.partygames.core.net.deviceNow
import hu.partygames.games.online.OnlineCatalog
import hu.partygames.games.online.OnlineGame
import hu.partygames.games.online.onlineGames
import kotlin.random.Random

enum class Screen {
    HOME,
    PARTY,
    GAME_SETUP,
    ROOM_GAME,
    PLAYING,
    RESULTS,
    AWARDS,
    NEXT,
    ABOUT,
    PAST,
    CHAOS,
    MIX,
    ONLINE,
    DECKS,
    SETTINGS,
    HELP,
    LANGUAGE,
    WELCOME,
}

data class PlayerDraft(
    val name: String = "",
    val language: Language,
    /** The profile card, filled in only for playing over several phones. */
    val facts: Map<String, String> = emptyMap(),
    /** Not in the next game, but still in the evening. */
    val resting: Boolean = false,
)

/** Pages that several others lead to; back returns to the one they were opened from. */
private val Doors = setOf(Screen.ONLINE, Screen.MIX, Screen.CHAOS, Screen.DECKS, Screen.PAST, Screen.ABOUT)

/** Setting up a game: a look at the names from here leads back here. */
private val Setups = setOf(Screen.GAME_SETUP, Screen.ROOM_GAME)

/** App state and navigation. Survives configuration changes inside the platform's ViewModel. */
@Stable
// The one place where navigation happens; its pieces live in HouseRules, Chaos and Evening.
@Suppress("TooManyFunctions")
class AppController(deviceLanguage: Language, private val deck: (String) -> List<Card>) {
    val library = Library()
    val badCards = BadCards(::cardIndex) { online.screenOnly }
    val undo = UndoState()

    // The built-in decks are read once; the games are rebuilt when the group's own cards change.
    private val builtIn = mutableMapOf<String, List<Card>>()
    private val catalog = derivedStateOf {
        val packs = library.packs.toList()
        gameCatalog { name -> cards(name, packs) }
    }
    val games: List<GameEntry<*, *, *>> get() = catalog.value

    /** Those that need every player to hold a phone of their own, so they are played in the room only. */
    val roomGames: List<OnlineGame> by lazy { OnlineCatalog.filter { room -> games.none { it.roomId == room.id } } }

    private fun cards(name: String, packs: List<OwnPack>) = builtIn.getOrPut(name) { deck(name) }.withOwn(name, packs)

    /** The entry to start: its decks leave out what this phone has shown lately. */
    private fun unseen(id: String, party: PartyProfile): GameEntry<*, *, *> {
        // The spy guesses from the list of every place, so that deck stays whole.
        if (id == "spy") return games.first { it.id == id }
        val packs = library.packs.toList()
        val seen = badCards.seen.toList()
        return gameCatalog { name ->
            withAbout(name, cards(name, packs).fresh(seen, party), party)
        }.first { it.id == id }
    }

    /** The one picked to open the next game, by name; used once. */
    var starter by mutableStateOf<String?>(null)

    /** Who opens: the one picked, else the winner of the last game, or else the next one round the table. */
    private var opener = -1
    private var winner: PlayerId? = null

    private fun seated(): List<Player> {
        val all = players
        val picked = all.indexOfFirst { it.name == starter }
        val won = if (picked >= 0) picked else all.indexOfFirst { it.id == winner }
        opener = if (won >= 0) won else (opener + 1) % all.size
        starter = null
        winner = null
        return all.drop(opener) + all.take(opener)
    }

    var game by mutableStateOf(games.first())
        private set

    /** The one of [roomGames] being set up. */
    var roomGame by mutableStateOf(roomGames.first())
        private set
    var screen by mutableStateOf(Screen.HOME)
        private set

    /** Where the list of games stands, so that leaving a game comes back to it. */
    val homeScroll = ScrollState(0)
    val leave = LeaveRequest()
    var language by mutableStateOf(deviceLanguage)
        private set
    var profile by mutableStateOf(PartyProfile())
    var adultsConfirmed by mutableStateOf(false)
    var noCards by mutableStateOf(false)
        private set
    val drafts = mutableStateListOf(PlayerDraft(language = deviceLanguage), PlayerDraft(language = deviceLanguage))

    /** Companies saved for another evening. */
    val groups = mutableStateListOf<SavedGroup>()

    val houseRules = HouseRules()
    val chaos = Chaos { deck("chaos").withOwn("chaos", library.packs) }
    val evening = Evening()
    val tastes = Tastes()

    var bilingual by mutableStateOf(true)

    // What the settings screen keeps: how the app looks and sounds, never how a game goes.
    var reducedMotion by mutableStateOf(false)
    var lowPower by mutableStateOf(false)
    var bigText by mutableStateOf(false)
    var sound by mutableStateOf(true)
    var waterReminder by mutableStateOf(true)

    /** False while the first-launch steps are shown. */
    var onboarded by mutableStateOf(true)
        private set

    val online = Online(deviceLanguage)

    var sideId = ""
        private set

    /** A short game played on top of the current one. */
    var side by mutableStateOf<Running<*, *>?>(null)
        private set
    var running by mutableStateOf<Running<*, *>?>(null)
        private set

    private val builtInCards by lazy {
        // Room games may use decks that no game on one phone does.
        onlineGames { name -> builtIn.getOrPut(name) { deck(name) } }
        games
        CardIndex(builtIn.values.flatten() + deck("chaos"))
    }

    /** The built-in cards and the group's own ones. */
    private fun cardIndex(): CardIndex {
        val own = library.packs.flatMap { pack -> pack.cards }
        if (own.isEmpty()) return builtInCards
        return CardIndex(builtIn.values.flatten() + deck("chaos") + own.map { ownCard(it.text) })
    }

    private fun ownCard(text: String) = Card(text, LocalizedText(text, text))

    /** Everybody of the evening. */
    val company: List<Player> get() = seats().map { it.second }

    /** Those in the next game. */
    val players: List<Player> get() = seats().filterNot { it.first.resting }.map { it.second }

    /** Who plays on this phone. */
    val own: SnapshotStateList<PlayerDraft> get() = if (online.visiting) online.seats else drafts

    /** Those on this phone, then those who came into the room on their own. */
    private fun seats() = (own + online.guests).filter { it.name.isNotBlank() }
        .mapIndexed { index, draft -> draft to Player(PlayerId("p$index"), draft.name.trim(), draft.language) }

    val enoughPlayers: Boolean get() = players.size in game.minPlayers..game.maxPlayers

    fun snapshot() = SavedSetup(
        language = language,
        players = drafts.map { SavedPlayer(it.name, it.language, it.facts) },
        profile = profile,
        houseRules = houseRules.allNumbers(),
        houseTexts = houseRules.allTexts(),
        night = evening.night,
        together = evening.together,
        stage = evening.stage,
        lastPlayed = evening.lastPlayed,
        pastNights = evening.past,
        habits = tastes.habits,
        teams = evening.teams,
        chaosOn = chaos.on,
        bilingual = bilingual,
        onlineSeats = online.seats.map { SavedPlayer(it.name, it.language, it.facts) },
        ownChaos = chaos.own.toList(),
        packs = library.packs.toList(),
        ruleSets = library.ruleSets.toList(),
        room = online.lastRoom,
        groups = groups.toList(),
        badCards = badCards.texts.toList(),
        seenCards = badCards.seen.toList(),
        reducedMotion = reducedMotion,
        lowPower = lowPower,
        bigText = bigText,
        sound = sound,
        waterReminder = waterReminder,
        onboarded = onboarded,
    )

    fun restore(saved: SavedSetup) {
        language = saved.language
        profile = saved.profile
        houseRules.load(saved.houseRules, saved.houseTexts)
        evening.load(saved, deviceNow())
        tastes.habits = saved.habits
        chaos.on = saved.chaosOn
        bilingual = saved.bilingual
        reducedMotion = saved.reducedMotion
        lowPower = saved.lowPower
        bigText = saved.bigText
        sound = saved.sound
        waterReminder = saved.waterReminder
        onboarded = saved.onboarded
        if (!onboarded) screen = Screen.LANGUAGE
        if (saved.onlineSeats.isNotEmpty()) {
            online.seats.clear()
            online.seats.addAll(saved.onlineSeats.map { PlayerDraft(it.name, it.language, it.facts) })
        }
        online.lastRoom = saved.room
        groups.clear()
        groups.addAll(saved.groups)
        chaos.own.clear()
        chaos.own.addAll(saved.ownChaos)
        library.load(saved.packs, saved.ruleSets)
        badCards.load(saved.badCards)
        badCards.seen.clear()
        badCards.seen.addAll(saved.seenCards)
        if (saved.players.isNotEmpty()) {
            drafts.clear()
            drafts.addAll(saved.players.map { PlayerDraft(it.name, it.language, it.facts) })
        }
    }

    /**
     * Sets up the browser client. A link to a room, or a TV, opens straight on the join screen of the server
     * that served the page; so does a browser that has no decks and therefore cannot play on its own.
     */
    fun openBrowser(address: String, room: String, screenOnly: Boolean, onlineOnly: Boolean) {
        online.browser = true
        online.screenOnly = screenOnly
        online.address = address
        online.code = room.uppercase()
        if (room.isNotEmpty() || screenOnly || onlineOnly) goTo(Screen.ONLINE)
        if (screenOnly && room.isNotEmpty()) online.watch()
    }

    /** A share that arrived as a link: shown with the own decks, unless a game is being played. */
    fun offer(link: String) {
        if (library.offer(link) && screen != Screen.PLAYING) {
            library.closeEditor()
            goTo(Screen.DECKS)
        }
    }

    /** Players who have not been named yet follow the app language. */
    fun chooseLanguage(chosen: Language) {
        language = chosen
        drafts.indices.filter { drafts[it].name.isBlank() }
            .forEach { drafts[it] = drafts[it].copy(language = chosen) }
        online.seats.indices.filter { online.seats[it].name.isBlank() }
            .forEach { online.seats[it] = online.seats[it].copy(language = chosen) }
    }

    fun choose(chosen: GameEntry<*, *, *>) {
        evening.stopMix()
        game = chosen
        evening.teamsOnce = null
        everybodyIn()
        // Who is here is asked once an evening, not before every game.
        naming = players.size < 2
        goTo(if (naming) Screen.PARTY else Screen.GAME_SETUP)
    }

    fun choose(chosen: OnlineGame) {
        evening.stopMix()
        roomGame = chosen
        goTo(Screen.ROOM_GAME)
    }

    /** The names were opened from the page of a game, which waits for them. */
    val gameWaits: Boolean get() = !naming && openedFrom[Screen.PARTY] in Setups

    /** The names are asked for because a game is waiting for them. */
    var naming by mutableStateOf(false)
        private set

    private fun everybodyIn() = listOf(own, online.guests).forEach { people ->
        people.indices.forEach { people[it] = people[it].copy(resting = false) }
    }

    /** The first launch of a fresh install, or the introduction asked for again. */
    fun firstRun() {
        onboarded = false
        goTo(Screen.LANGUAGE)
    }

    fun finishWelcome() {
        onboarded = true
        goTo(Screen.HOME)
    }

    fun goTo(page: Screen) {
        // In somebody else's room its own page has the list of names.
        val target = if (page == Screen.PARTY && online.visiting) Screen.ONLINE else page
        noCards = false
        if (target == Screen.PARTY && screen != Screen.PARTY) openedFrom[target] = screen
        if (target == Screen.AWARDS) beforeAwards = screen
        if (target in Doors && screen != target) openedFrom[target] = screen
        if (target == Screen.HOME) naming = false
        screen = target
    }

    val keys = BrowserKeys()

    var tour = Tour()

    /** Where the awards were opened from, so back returns there. */
    private var beforeAwards = Screen.HOME

    private val openedFrom = mutableMapOf<Screen, Screen>()

    /** The page a page of the app was opened from. */
    private val elsewhere: Screen
        get() = when (screen) {
            Screen.GAME_SETUP -> if (naming) Screen.PARTY else Screen.HOME
            Screen.AWARDS -> if (awardsAfterGame) Screen.RESULTS else Screen.HOME
            Screen.ROOM_GAME -> Screen.HOME
            Screen.PARTY -> if (gameWaits) openedFrom.getValue(Screen.PARTY) else partyDoor
            else -> openedFrom[screen] ?: Screen.HOME
        }

    private val partyDoor get() = if (evening.stage == EveningStage.ON) Screen.AWARDS else Screen.HOME

    val awardsAfterGame: Boolean get() = beforeAwards == Screen.RESULTS

    /** A page within the screen, such as joining a room: back steps out of it first. */
    var pageBack: (() -> Unit)? = null

    /** Returns false when there is nowhere to go back to, so the platform can close the app. */
    fun back(): Boolean = (side == null && leave.toggle()) || pageBack?.also { it() } != null || previous()

    private fun previous(): Boolean {
        val target = when {
            // Leaving a side game returns to the game underneath.
            side != null -> Screen.PLAYING

            screen == Screen.HOME || (screen == Screen.LANGUAGE && !onboarded) -> return false

            screen == Screen.WELCOME -> Screen.LANGUAGE

            screen == Screen.HELP || screen == Screen.LANGUAGE -> Screen.SETTINGS

            // The pack editor is a page on top of the own decks.
            screen == Screen.DECKS && library.closeEditor() -> Screen.DECKS

            screen == Screen.PLAYING || screen == Screen.RESULTS -> Screen.GAME_SETUP

            else -> elsewhere
        }
        side = null
        goTo(target)
        return true
    }

    /** Plays with the saved house rules; a party mix also picks the shortest game length. */
    fun startGame() {
        val rules = houseRules.numbersOf(game.id) + if (evening.mixing) shortest(game) else emptyMap()
        // The entry chosen earlier may hold the decks of before the last edit.
        game = games.first { it.id == game.id }
        val party = profile.heated(rules)
        val started = unseen(game.id, party)
            .start(seated(), party, rules, houseRules.textsOf(game.id), Random.nextLong(), answers(), teamsOf(game.id))
        if (started.finished) {
            noCards = true
            screen = Screen.GAME_SETUP
        } else {
            running = started
            tastes.started(game.id)
            if (chaos.on && chaos.current == null) chaos.next()
            goTo(Screen.PLAYING)
        }
    }

    private fun shortest(entry: GameEntry<*, *, *>): Map<String, Int> = entry.definition.rules.settings
        .filterIsInstance<RuleSetting.Choice>()
        .filter { it.key == "rounds" }
        .associate { it.key to it.options.min() }

    /** Adds the game to the evening's tally. */
    fun finishGame() {
        running?.let {
            record(it, game.id)
            tastes.finished(game.id, leave.confirmed)
        }
        leave.confirmed = false
        // Another game behind them, another city.
        tour.next()
        goTo(Screen.RESULTS)
    }

    private fun record(finished: Running<*, *>, gameId: String) {
        val view = finished.session.view.value
        val board = finished.session.scoreboard.value
        winner = view.scores.filterValues { it > 0 }.maxByOrNull { it.value }?.key
        evening.record(gameId, view.players, board, view.scores, view.teamScore)
    }

    fun startSide(id: String) {
        val entry = games.firstOrNull { it.id == id } ?: return
        if (players.size !in entry.minPlayers..entry.maxPlayers) return
        val rules = houseRules.numbersOf(id) + shortest(entry)
        sideId = id
        val party = profile.heated(rules)
        side = unseen(id, party).start(players, party, rules, houseRules.textsOf(id), Random.nextLong())
            .takeUnless { it.finished }
    }

    fun finishSide() {
        side?.let { record(it, sideId) }
        side = null
    }

    /** Plans a mix for the named players and shows it; false when there is nobody to plan for. */
    fun offerMix(): Boolean {
        val mix = partyMix(mixable(), profile, evening.wish(tastes.habits), Random)
        if (mix.isEmpty()) return false
        evening.offer(mix)
        goTo(Screen.MIX)
        return true
    }

    /** Opens the setup of the next game of the mix, or the final standings when it is over. */
    fun playNextInMix() {
        val id = evening.advance()
        val next = games.firstOrNull { it.id == id }
        val inRoom = roomGames.firstOrNull { it.id == id }
        everybodyIn()
        when {
            next != null -> {
                game = next
                goTo(Screen.GAME_SETUP)
            }

            inRoom != null -> {
                roomGame = inRoom
                goTo(Screen.ROOM_GAME)
            }

            else -> goTo(Screen.AWARDS)
        }
    }
}
