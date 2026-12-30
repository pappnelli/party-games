package hu.partygames.ui.app

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import hu.partygames.core.content.LocalizedText
import hu.partygames.core.engine.RuleSetting
import hu.partygames.core.net.ClientMessage
import hu.partygames.games.online.OnlineCatalog
import hu.partygames.games.online.OnlineGame
import hu.partygames.ui.designsystem.BigButton
import hu.partygames.ui.designsystem.BigTitle
import hu.partygames.ui.designsystem.BodyText
import hu.partygames.ui.designsystem.Heading
import hu.partygames.ui.designsystem.LinkRow
import hu.partygames.ui.designsystem.Notice
import hu.partygames.ui.designsystem.PartyScreen
import hu.partygames.ui.designsystem.TextLink

private fun roomGame(id: String): OnlineGame = OnlineCatalog.first { it.id == id }

/** The game whose page is open, or was last. */
internal val AppController.setUp: String get() = if (screen == Screen.ROOM_GAME) roomGame.id else game.id

/** The page of a game that needs everybody's own phone. */
@Composable
internal fun RoomGameScreen(controller: AppController) {
    val language = controller.language
    val game = controller.roomGame
    PartyScreen(
        title = "",
        heading = Heading(
            onBack = { controller.back() },
            backLabel = strings(language).back,
            code = LocalizedText("saját telefonon", "own phones")[language],
            small = true,
            low = true,
        ),
        bottomBar = { RoomStart(controller, game.id) },
    ) {
        Column {
            BigTitle(game.name[language], if (game.name[language].length > LONG_NAME) 46 else 64)
            BodyText(hookOf(game.id)[language])
        }
        RoomSetup(controller, game.id)
    }
}

/** The start button of a game in the room, and what is still missing for it. */
@Composable
internal fun RoomStart(controller: AppController, id: String) {
    val online = controller.online
    val s = strings(controller.language)
    val game = roomGame(id)
    val meta = remember(id) { game.definition.meta }
    var askAge by remember { mutableStateOf(false) }
    val fits = online.members.size in meta.minPlayers..meta.maxPlayers
    if (online.leads && !fits) Notice("${s.needPlayers}: ${meta.minPlayers}–${meta.maxPlayers}")
    BigButton(s.start, enabled = online.leads && fits, onClick = {
        if (controller.profile.drinking > 0 && !controller.adultsConfirmed) {
            askAge = true
        } else {
            controller.startInRoom(game)
        }
    })
    if (askAge) AdultsOnly(controller, { askAge = false }) { controller.startInRoom(game) }
}

/** What there is to set before a game in the room: first the room itself, then the rules. */
@Composable
internal fun RoomSetup(controller: AppController, id: String) {
    val online = controller.online
    val language = controller.language
    fun t(hu: String, en: String) = LocalizedText(hu, en)[language]
    val game = roomGame(id)
    if (online.visiting && !online.leads) {
        Notice(t("A játékot az indítja, aki a szobát nyitotta.", "The one who opened the room starts the game."))
        return
    }
    if (online.leads) {
        val state by online.client.state.collectAsState()
        Trouble(state, language)
        LinkRow(t("Kik játszanak?", "Who plays?"), { controller.goTo(Screen.PARTY) }, controller.crowd())
    } else {
        BodyText(
            t(
                "Ezt mindenki a saját telefonján játssza, egy közös szobában.",
                "Everybody plays this on their own phone, in one room.",
            ),
        )
        RoomCard(controller)
    }
    if (id in LanguageSensitive && online.members.map { it.player.language }.distinct().size > 1) {
        Note(t("Egy nyelven érdemes játszani.", "Best played in one language."))
    }
    RoomRules(controller, game)
    Column {
        TwistPicker(controller, id)
        if (game.definition.rules.settings.isNotEmpty()) SavedRules(controller, id, netKey(id))
    }
    if (controller.evening.mixing) {
        TextLink(t("Kihagyjuk ezt", "Skip this one"), { controller.playNextInMix() }, icon = "fast-forward")
    }
}

/** Starts a game on every phone of the room; a party mix also picks the shortest game length. */
private fun AppController.startInRoom(game: OnlineGame) {
    val shortest = game.definition.rules.settings.filterIsInstance<RuleSetting.Choice>()
        .filter { evening.mixing && it.key == "rounds" }.associate { it.key to it.options.min() }
    val rules = houseRules.numbersOf(netKey(game.id)) + shortest
    // A name typed a moment ago plays too.
    online.tell(roomSeats)
    online.client.send(
        ClientMessage.Start(
            game.id,
            profile,
            rules,
            houseRules.textsOf(netKey(game.id)),
            library.playing,
            seen = seenForRoom(),
        ),
    )
}
