package hu.partygames.ui.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import hu.partygames.core.content.LocalizedText
import hu.partygames.core.model.Language
import hu.partygames.core.net.ClientState
import hu.partygames.core.net.NetError
import hu.partygames.core.net.ServerMessage
import hu.partygames.ui.designsystem.BigButton
import hu.partygames.ui.designsystem.BodyText
import hu.partygames.ui.designsystem.Caption
import hu.partygames.ui.designsystem.Chip
import hu.partygames.ui.designsystem.Field
import hu.partygames.ui.designsystem.Heading
import hu.partygames.ui.designsystem.LocalBigScreen
import hu.partygames.ui.designsystem.PartyScreen
import hu.partygames.ui.designsystem.RoundIconButton
import hu.partygames.ui.designsystem.SecondaryButton as OutlineButton
import hu.partygames.ui.designsystem.Spacing
import hu.partygames.ui.designsystem.TextLink
import hu.partygames.ui.designsystem.Waiting

internal fun NetError.text() = when (this) {
    NetError.NO_SUCH_ROOM -> LocalizedText("Nincs ilyen szoba.", "There is no such room.")

    NetError.ROOM_FULL -> LocalizedText("Megtelt.", "It is full.")

    NetError.NOT_ALLOWED -> LocalizedText("Ezt most nem lehet.", "That is not possible now.")

    NetError.WRONG_PLAYER_COUNT -> LocalizedText(
        "Ennyi játékossal ez nem megy.",
        "Not possible with this many players.",
    )

    NetError.NO_CARDS -> LocalizedText("Nincs a profilhoz illő lap.", "No cards fit this profile.")

    NetError.BAD_MESSAGE -> LocalizedText("A szerver nem értette a kérést.", "The server did not understand.")

    NetError.OUTDATED -> LocalizedText(
        "Más verziójú az app és a szerver. Frissítsd az appot.",
        "The app and the server differ in version. Update the app.",
    )

    NetError.ROOM_CLOSED -> LocalizedText("A szobát bezárták.", "The room was closed.")

    NetError.TOO_MANY -> LocalizedText("Túl sok próbálkozás, várj pár percet.", "Too many tries, wait a few minutes.")
}

@Composable
internal fun OnlineScreen(controller: AppController) {
    val state by controller.online.client.state.collectAsState()
    CompositionLocalProvider(LocalBigScreen provides controller.online.screenOnly) {
        RoomScreen(controller, state, state.room)
    }
}

/** The games of the room, and for those who came into it also what lies between two games. */
@Composable
private fun RoomScreen(controller: AppController, state: ClientState, room: ServerMessage.Room?) {
    val online = controller.online
    var played by remember { mutableStateOf(false) }
    val idle = state.welcome == null || room == null || room.game == null
    if (!idle) LaunchedEffect(Unit) { played = true }
    // Whoever chooses the games goes back to the list of them; the own room itself is on the page of the party.
    val home = idle && !online.screenOnly && (online.opened || (played && room?.host == true))
    if (home) {
        LaunchedEffect(Unit) {
            when {
                !played || room == null -> controller.goTo(Screen.PARTY)
                controller.evening.mixing -> controller.playNextInMix()
                else -> controller.goTo(Screen.HOME)
            }
        }
        return
    }
    when {
        state.welcome == null || room == null -> if (online.screenOnly) {
            TvStart(
                controller,
                state,
            )
        } else {
            JoinScreen(controller, state)
        }

        room.game == null -> LobbyScreen(controller, state, room)

        room.game?.game in PromptGameIds -> OnlineGameScreen(controller, state, room)

        else -> OnlineTableScreen(controller, state, room)
    }
}

/** Into somebody else's room: a name and the code, nothing else. */
@Composable
private fun JoinScreen(controller: AppController, state: ClientState) {
    val online = controller.online
    val language = controller.language
    fun t(hu: String, en: String) = LocalizedText(hu, en)[language]
    val platform = LocalPlatform.current
    val coded = !state.connecting && online.code.length >= CODE_LENGTH
    PartyScreen(
        tabs = homeTabs(controller, HomeTab.EVENING),
        title = t("Belépés szobába", "Join a room"),
        heading = Heading(onBack = { controller.back() }, backLabel = strings(language).back),
        bottomBar = {
            BigButton(t("Belépek", "Join"), { online.join() }, enabled = coded && online.named.isNotEmpty())
            if (online.browser) {
                TextLink(t("Ez a gép csak kijelző legyen", "Use this only as a screen"), {
                    online.watch()
                }, icon = "television", enabled = coded)
            }
        },
    ) {
        Trouble(state, language)
        SeatEditor(online, language)
        CodeBoxes(online.code, CODE_LENGTH, t("Szobakód", "Room code")) { online.type(it) }
        if (platform.canScan) {
            OutlineButton(t("Kód beolvasása a másik telefonról", "Scan the code from the other phone"), {
                platform.scan {
                    online.invited(it)
                    if (online.code.isNotEmpty() && online.named.isNotEmpty()) online.join()
                }
            }, icon = "qr-code")
        }
    }
}

/** A TV or a computer as the shared screen: it shows a room, or opens one for the phones to come into. */
@Composable
private fun TvStart(controller: AppController, state: ClientState) {
    val online = controller.online
    val language = controller.language
    fun t(hu: String, en: String) = LocalizedText(hu, en)[language]
    PartyScreen(
        title = t("Közös képernyő", "Shared screen"),
        bottomBar = {
            val coded = !state.connecting && online.code.length >= CODE_LENGTH
            BigButton(t("Mutasd a szobát", "Show the room"), { online.watch() }, enabled = coded)
            OutlineButton(t("Még nincs szoba, nyiss egyet", "No room yet, open one"), {
                online.create(emptyList())
            }, icon = "broadcast")
        },
    ) {
        Trouble(state, language)
        BodyText(
            t(
                "Ha valaki már nyitott szobát a telefonján, írd be a kódját.",
                "If somebody has opened a room on their phone, type its code.",
            ),
        )
        CodeBoxes(online.code, CODE_LENGTH, t("Szobakód", "Room code")) { online.code = it }
    }
}

@Composable
internal fun Trouble(state: ClientState, language: Language) {
    fun t(hu: String, en: String) = LocalizedText(hu, en)[language]
    state.error?.let { ErrorCard(it.text()[language]) }
    if (state.unreachable) {
        ErrorCard(t("Nem érem el a szobát. Van internet?", "Cannot reach the room. Is there internet?"))
    }
    if (state.welcome == null && (state.connecting || state.waking)) {
        Waiting(
            if (state.waking) {
                t("Ébred a szerver, ez akár egy perc is lehet.", "The server is waking up; give it a minute.")
            } else {
                t("Csatlakozás…", "Connecting…")
            },
        )
    }
}

private const val CODE_LENGTH = 4

@Composable
private fun SeatEditor(online: Online, language: Language) {
    fun t(hu: String, en: String) = LocalizedText(hu, en)[language]
    val undo = LocalUndo.current
    Caption(t("A neved", "Your name"))
    online.seats.forEachIndexed { index, draft ->
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.small),
        ) {
            Field(
                draft.name,
                { online.seats[index] = draft.copy(name = it.take(20)) },
                Modifier.weight(1f),
                placeholder = strings(language).playerName,
                keyboard = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
            )
            Chip(draft.language.name, onClick = {
                val other = if (draft.language == Language.HU) Language.EN else Language.HU
                online.seats[index] = draft.copy(language = other)
            })
            if (online.seats.size > 1) {
                RoundIconButton("x", t("Játékos törlése", "Remove the player"), {
                    undo.remove(online.seats, draft, draft.name.ifBlank { "${index + 1}." })
                })
            }
        }
    }
    TextLink(t("Más is ezen a telefonon játszik", "Somebody else plays on this phone too"), {
        online.seats.add(PlayerDraft(language = language))
    }, icon = "user-plus")
}
