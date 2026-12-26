package hu.partygames.ui.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.unit.dp
import hu.partygames.core.content.LocalizedText
import hu.partygames.core.model.Language
import hu.partygames.core.net.ClientState
import hu.partygames.core.net.NetError
import hu.partygames.core.net.ServerMessage
import hu.partygames.games.online.table.ProfileQuestions
import hu.partygames.ui.designsystem.BigButton
import hu.partygames.ui.designsystem.LocalBigScreen
import hu.partygames.ui.designsystem.PartyScreen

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

@Composable
private fun JoinScreen(controller: AppController, state: ClientState) {
    val online = controller.online
    val language = controller.language
    fun t(hu: String, en: String) = LocalizedText(hu, en)[language]
    val ready = online.address.isNotBlank() && !state.connecting
    val coded = ready && online.code.length >= CODE_LENGTH

    PartyScreen(
        title = t("Több telefon", "Several phones"),
        bottomBar = {
            if (!online.screenOnly) TextButton(onClick = { controller.back() }) { Text(strings(language).back) }
        },
    ) {
        state.error?.let { Text(it.text()[language], color = MaterialTheme.colorScheme.error) }
        if (state.unreachable) {
            Text(
                t(
                    "Nem érem el a szervert. Fut a laptopon, és ugyanazon a wifin vagytok?",
                    "Cannot reach the server. Is it running, and are you on the same Wi-Fi?",
                ),
                color = MaterialTheme.colorScheme.error,
            )
        }
        if (state.connecting) Note(t("Csatlakozás…", "Connecting…"))
        if (state.waking) {
            Note(t("A szerver ébred, ez akár egy percig is tarthat.", "The server is waking up; give it a minute."))
        }
        val platform = LocalPlatform.current
        if (!online.browser) {
            platform.server?.let { HostHere(it, online, language) }
            OutlinedTextField(
                value = online.address,
                onValueChange = { online.address = it.trim() },
                label = { Text(t("Szerver címe (pl. 192.168.1.5)", "Server address (e.g. 192.168.1.5)")) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (!online.browser && CLOUD_SERVER.isNotEmpty() && online.address != CLOUD_SERVER) {
            SecondaryButton(t("Internetes szerver használata", "Use the internet server")) {
                online.address = CLOUD_SERVER
            }
        }
        if (!online.browser && platform.canScan) {
            SecondaryButton(t("QR-kód beolvasása", "Scan the QR code")) {
                platform.scan { online.invited(it) }
            }
        }
        ReturnButton(online, state, language)
        if (!online.screenOnly) {
            GroupSeats(controller)
            SeatEditor(online, language)
            if (online.code.isEmpty()) {
                BigButton(t("Új szoba", "New room"), onClick = {
                    online.create()
                }, enabled = ready && online.named.isNotEmpty())
            }
        }
        OutlinedTextField(
            value = online.code,
            onValueChange = { online.code = it.trim().uppercase().take(CODE_LENGTH) },
            label = { Text(t("Szobakód (csatlakozáshoz)", "Room code (to join)")) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        if (!online.screenOnly) {
            BigButton(t("Csatlakozás", "Join"), onClick = {
                online.join()
            }, enabled = coded && online.named.isNotEmpty())
        }
        TextButton(onClick = { online.watch() }, enabled = coded) {
            Text(t("Csak kijelzőnek (TV)", "Use as the big screen"))
        }
    }
}

private const val CODE_LENGTH = 4

@Composable
private fun ReturnButton(online: Online, state: ClientState, language: Language) {
    val room = online.returnable().takeUnless { state.connecting } ?: return
    val label = LocalizedText("Vissza a szobába", "Back to room")[language]
    BigButton("$label ${room.code}", onClick = { online.comeBack() })
}

@Composable
private fun SeatEditor(online: Online, language: Language) {
    val undo = LocalUndo.current
    fun t(hu: String, en: String) = LocalizedText(hu, en)[language]
    Text(t("Ki játszik ezen a telefonon?", "Who plays on this phone?"))
    online.seats.forEachIndexed { index, draft ->
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = draft.name,
                onValueChange = { online.seats[index] = draft.copy(name = it.take(20)) },
                label = { Text(strings(language).playerName) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                modifier = Modifier.weight(1f),
            )
            FilterChip(
                selected = true,
                onClick = {
                    val other = if (draft.language == Language.HU) Language.EN else Language.HU
                    online.seats[index] = draft.copy(language = other)
                },
                label = { Text(draft.language.name) },
            )
            if (online.seats.size > 1) {
                TextButton(onClick = {
                    val seat = online.seats[index]
                    undo.remove(online.seats, seat, seat.name.ifBlank { "${index + 1}." })
                }) { Text("✕") }
            }
        }
        ProfileCard(draft, language) { online.seats[index] = it }
    }
    TextButton(onClick = { online.seats.add(PlayerDraft(language = language)) }) {
        Text("+ ${strings(language).addPlayer}")
    }
}

/** A few optional answers that some games turn into questions about the player. */
@Composable
private fun ProfileCard(draft: PlayerDraft, language: Language, onChange: (PlayerDraft) -> Unit) {
    var open by remember { mutableStateOf(false) }
    val filled = draft.facts.count { it.value.isNotBlank() }
    val label = LocalizedText("Profilkártya (nem kötelező)", "Profile card (optional)")[language]
    TextButton(onClick = { open = !open }) { Text("$label · $filled/${ProfileQuestions.size}") }
    if (!open) return
    ProfileQuestions.forEach { question ->
        OutlinedTextField(
            value = draft.facts[question.key].orEmpty(),
            onValueChange = { onChange(draft.copy(facts = draft.facts + (question.key to it.take(40)))) },
            label = { Text(question.ask[language]) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
