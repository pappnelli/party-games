package hu.partygames.ui.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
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
import hu.partygames.ui.designsystem.IconGrad
import hu.partygames.ui.designsystem.LocalBigScreen
import hu.partygames.ui.designsystem.Palette
import hu.partygames.ui.designsystem.PartyIcon
import hu.partygames.ui.designsystem.PartyScreen
import hu.partygames.ui.designsystem.RoundIconButton
import hu.partygames.ui.designsystem.SecondaryButton as OutlineButton
import hu.partygames.ui.designsystem.SectionCard
import hu.partygames.ui.designsystem.SectionTitle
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

    NetError.TOO_MANY -> LocalizedText("Túl sok próbálkozás, várj pár percet.", "Too many tries, wait a few minutes.")
}

@Composable
internal fun OnlineScreen(controller: AppController) {
    val state by controller.online.client.state.collectAsState()
    val room = state.room
    LaunchedEffect(state.welcome?.token, state.error) { controller.online.follow(state) }
    CompositionLocalProvider(LocalBigScreen provides controller.online.screenOnly) {
        RoomScreen(controller, state, room)
    }
}

@Composable
private fun RoomScreen(controller: AppController, state: ClientState, room: ServerMessage.Room?) {
    when {
        state.welcome == null || room == null -> JoinScreen(controller, state)
        room.game == null -> LobbyScreen(controller, state, room)
        room.game?.game in PromptGameIds -> OnlineGameScreen(controller, state, room)
        else -> OnlineTableScreen(controller, state, room)
    }
}

/** First whether this phone opens a room or goes into one, then what that way needs. */
@Composable
private fun JoinScreen(controller: AppController, state: ClientState) {
    val online = controller.online
    val language = controller.language
    fun t(hu: String, en: String) = LocalizedText(hu, en)[language]
    // Somebody who comes for a certain game opens the room for it.
    var picked by remember { mutableStateOf(if (online.wanted != null) true else null) }
    // An invitation or a big screen can only be going into a room.
    val joining = online.screenOnly || online.code.isNotEmpty() || picked == false
    val hosting = !joining && picked == true
    val ready = online.address.isNotBlank() && !state.connecting
    val coded = ready && online.code.length >= CODE_LENGTH
    fun back() {
        if (!joining && !hosting) {
            controller.back()
        } else {
            picked = null
            online.wanted = null
            online.code = ""
        }
    }
    // The phone's own back button does what the link on the page does; a big screen has no page behind it.
    val inside = (joining || hosting) && !online.screenOnly
    DisposableEffect(inside) {
        controller.pageBack = if (inside) ::back else null
        onDispose { controller.pageBack = null }
    }
    val subtitle = when {
        joining -> t("csatlakozás", "join")
        hosting -> t("új szoba", "new room")
        else -> t("több telefon", "several phones")
    }

    val tabs = if (online.screenOnly) null else homeTabs(controller, HomeTab.EVENING)
    PartyScreen(
        tabs = tabs,
        title = t("Szoba", "Room"),
        heading = Heading(
            subtitle = subtitle,
            onBack = if (online.screenOnly) null else ::back,
            backLabel = strings(language).back,
        ),
        bottomBar = {
            when {
                joining && !online.screenOnly -> BigButton(
                    t("Csatlakozás", "Join"),
                    onClick = { online.join() },
                    enabled = coded && online.named.isNotEmpty(),
                )

                hosting -> BigButton(
                    t("Új szoba", "New room"),
                    onClick = { online.create() },
                    enabled = ready && online.named.isNotEmpty(),
                )

                !joining -> {
                    BigButton(t("Szobát nyitok", "Open a room"), onClick = { picked = true }, icon = "broadcast")
                    OutlineButton(t("Csatlakozom", "Join a room"), { picked = false }, icon = "link")
                }
            }
            if (joining) {
                TextLink(t("Csak kijelzőnek (TV)", "Use as the big screen"), {
                    online.watch()
                }, icon = "television", enabled = coded)
            }
        },
    ) {
        Trouble(state, language)
        when {
            joining -> {
                if (!online.screenOnly) {
                    WhosePhone(controller)
                    SeatEditor(online, language)
                }
                CodeBoxes(online.code, CODE_LENGTH, t("Szobakód", "Room code")) { online.code = it }
                ServerFields(controller, state)
                ReturnButton(online, state, language)
            }

            hosting -> {
                WhosePhone(controller)
                GroupSeats(controller)
                SeatEditor(online, language)
                ServerFields(controller, state)
            }

            else -> {
                Intro(language) { picked = false }
                ReturnButton(online, state, language)
            }
        }
    }
}

@Composable
private fun Trouble(state: ClientState, language: Language) {
    fun t(hu: String, en: String) = LocalizedText(hu, en)[language]
    state.error?.let { ErrorCard(it.text()[language]) }
    if (state.unreachable) {
        ErrorCard(
            t(
                "Nem érem el a szervert. Fut a laptopon, és ugyanazon a wifin vagytok?",
                "Cannot reach the server. Is it running, and are you on the same Wi-Fi?",
            ),
        )
    }
    if (state.connecting || state.waking) {
        Waiting(
            if (state.waking) {
                t(
                    "A szerver ébred, ez akár egy percig is tarthat.",
                    "The server is waking up; give it a minute.",
                )
            } else {
                t("Csatlakozás…", "Connecting…")
            },
        )
    }
}

@Composable
private fun Intro(language: Language, onTv: () -> Unit) {
    fun t(hu: String, en: String) = LocalizedText(hu, en)[language]
    BodyText(
        t(
            "Egy telefon nyitja a szobát, a többiek kóddal vagy QR-kóddal csatlakoznak.",
            "One phone opens the room, the others join with its code or QR code.",
        ),
    )
    SectionCard(onClick = onTv) {
        PartyIcon("television", grad = IconGrad.TEAL)
        SectionTitle(t("Van TV a buliban?", "Is there a TV?"))
        BodyText(
            t(
                "Nyisd meg rajta a játékot, írd be a kódot, és az lesz a közös képernyő.",
                "Open the game on it, type the code, and it becomes the shared screen.",
            ),
        )
    }
}

/** Where the server is; a browser already knows. */
@Composable
private fun ServerFields(controller: AppController, state: ClientState) {
    val online = controller.online
    if (online.browser) return
    val language = controller.language
    fun t(hu: String, en: String) = LocalizedText(hu, en)[language]
    val platform = LocalPlatform.current
    platform.server?.let { HostHere(it, online, language) }
    Field(
        online.address,
        { online.address = it.trim() },
        label = t("Szerver címe", "Server address"),
        placeholder = "192.168.1.5",
        enabled = !state.connecting,
    )
    if (CLOUD_SERVER.isNotEmpty() && online.address != CLOUD_SERVER) {
        TextLink(t("Internetes szerver használata", "Use the internet server"), {
            online.address = CLOUD_SERVER
        }, icon = "globe-simple")
    }
    if (platform.canScan) {
        OutlineButton(t("QR-kód beolvasása", "Scan the QR code"), {
            platform.scan { online.invited(it) }
        }, icon = "qr-code")
    }
}

private const val CODE_LENGTH = 4

@Composable
private fun ReturnButton(online: Online, state: ClientState, language: Language) {
    val room = online.returnable().takeUnless { state.connecting } ?: return
    val label = LocalizedText("Vissza a szobába", "Back to room")[language]
    OutlineButton("$label ${room.code}", { online.comeBack() }, icon = "arrows-clockwise")
}

@Composable
private fun SeatEditor(online: Online, language: Language) {
    fun t(hu: String, en: String) = LocalizedText(hu, en)[language]
    val undo = LocalUndo.current
    Caption(t("Ki játszik ezen a telefonon?", "Who plays on this phone?"))
    online.seats.forEachIndexed { index, draft ->
        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(Spacing.small)) {
            Field(
                draft.name,
                { online.seats[index] = draft.copy(name = it.take(20)) },
                Modifier.weight(1f),
                label = strings(language).playerName,
                keyboard = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
            )
            Chip(draft.language.name, onClick = {
                val other = if (draft.language == Language.HU) Language.EN else Language.HU
                online.seats[index] = draft.copy(language = other)
            })
            if (online.seats.size > 1) {
                RoundIconButton("x-circle", t("Játékos törlése", "Remove the player"), {
                    undo.remove(online.seats, draft, draft.name.ifBlank { "${index + 1}." })
                })
            }
        }
        ProfileCard(draft, language) { online.seats[index] = it }
    }
    TextLink(strings(language).addPlayer, { online.seats.add(PlayerDraft(language = language)) }, icon = "user-plus")
}

/** A few optional answers that some games turn into questions about the player. */
@Composable
private fun ProfileCard(draft: PlayerDraft, language: Language, onChange: (PlayerDraft) -> Unit) {
    var open by remember { mutableStateOf(false) }
    val questions = LocalAbout.current
    val filled = questions.count { !draft.facts[it.key].isNullOrBlank() }
    val label = LocalizedText("Rólunk (nem kötelező)", "About us (optional)")[language]
    TextLink("$label · $filled/${questions.size}", { open = !open }, color = Palette.tx2, icon = "user")
    if (!open) return
    AboutFields(questions, draft, language, onChange)
}
