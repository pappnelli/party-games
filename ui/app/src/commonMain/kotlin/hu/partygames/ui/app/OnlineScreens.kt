package hu.partygames.ui.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import hu.partygames.core.net.ClientMessage
import hu.partygames.core.net.ClientState
import hu.partygames.core.net.NetError
import hu.partygames.core.net.ServerMessage
import hu.partygames.games.online.OnlineGameIds
import hu.partygames.games.online.PromptRules
import hu.partygames.ui.designsystem.BigButton
import hu.partygames.ui.designsystem.PartyScreen
import hu.partygames.ui.designsystem.SectionCard

internal fun onlineGameName(id: String) = when (id) {
    "punchline" -> LocalizedText("Poénpárbaj", "Punchline Duel")
    "bluff" -> LocalizedText("Blöffölő", "Bluffer")
    else -> LocalizedText("Csordaszellem", "Herd Mind")
}

private fun NetError.text() = when (this) {
    NetError.NO_SUCH_ROOM -> LocalizedText("Nincs ilyen szoba.", "There is no such room.")
    NetError.ROOM_FULL -> LocalizedText("Megtelt.", "It is full.")
    NetError.NOT_ALLOWED -> LocalizedText("Ezt most nem lehet.", "That is not possible now.")
    NetError.WRONG_PLAYER_COUNT -> LocalizedText("Legalább 3 játékos kell.", "At least 3 players are needed.")
    NetError.NO_CARDS -> LocalizedText("Nincs a profilhoz illő lap.", "No cards fit this profile.")
    NetError.BAD_MESSAGE -> LocalizedText("A szerver nem értette a kérést.", "The server did not understand.")
}

@Composable
internal fun OnlineScreen(controller: AppController) {
    val state by controller.online.client.state.collectAsState()
    val room = state.room
    when {
        state.welcome == null || room == null -> JoinScreen(controller, state)
        room.game == null -> LobbyScreen(controller, state, room)
        else -> OnlineGameScreen(controller, state, room)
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
        bottomBar = { TextButton(onClick = { controller.back() }) { Text(strings(language).back) } },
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
        OutlinedTextField(
            value = online.address,
            onValueChange = { online.address = it.trim() },
            label = { Text(t("Szerver címe (pl. 192.168.1.5)", "Server address (e.g. 192.168.1.5)")) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        SeatEditor(online, language)
        BigButton(t("Új szoba", "New room"), onClick = {
            online.create()
        }, enabled = ready && online.named.isNotEmpty())
        OutlinedTextField(
            value = online.code,
            onValueChange = { online.code = it.trim().uppercase().take(CODE_LENGTH) },
            label = { Text(t("Szobakód", "Room code")) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        BigButton(t("Csatlakozás", "Join"), onClick = { online.join() }, enabled = coded && online.named.isNotEmpty())
        TextButton(onClick = { online.watch() }, enabled = coded) {
            Text(t("📺 Csak kijelzőnek (TV)", "📺 Use as the big screen"))
        }
    }
}

private const val CODE_LENGTH = 4

@Composable
private fun SeatEditor(online: Online, language: Language) {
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
            if (online.seats.size > 1) TextButton(onClick = { online.seats.removeAt(index) }) { Text("✕") }
        }
    }
    TextButton(onClick = { online.seats.add(PlayerDraft(language = language)) }) {
        Text("+ ${strings(language).addPlayer}")
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LobbyScreen(controller: AppController, state: ClientState, room: ServerMessage.Room) {
    val online = controller.online
    val language = controller.language
    fun t(hu: String, en: String) = LocalizedText(hu, en)[language]
    var rounds by remember { mutableStateOf(5) }

    PartyScreen(
        title = "${t("Szoba", "Room")}: ${state.welcome?.code}",
        bottomBar = { TextButton(onClick = { online.leave() }) { Text(t("Kilépés a szobából", "Leave the room")) } },
    ) {
        state.error?.let { Text(it.text()[language], color = MaterialTheme.colorScheme.error) }
        if (!state.online) Note(t("Megszakadt a kapcsolat, újracsatlakozás…", "Connection lost, reconnecting…"))
        SectionCard {
            room.members.forEach { member ->
                val mine = if (member.player.id in state.welcome?.seats.orEmpty()) " 📱" else ""
                val away = if (member.connected) "" else " (${t("nincs itt", "away")})"
                Text("${member.player.name} · ${member.player.language.name}$mine$away")
            }
        }
        if (!room.host) {
            Headline(t("A házigazda választ játékot…", "The host is choosing a game…"))
            return@PartyScreen
        }
        Text(t("Körök száma", "Number of rounds"))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(3, 5, 8).forEach {
                FilterChip(selected = rounds == it, onClick = { rounds = it }, label = { Text("$it") })
            }
        }
        OnlineGameIds.forEach { id ->
            BigButton(onlineGameName(id)[language], onClick = {
                online.client.send(ClientMessage.Start(id, controller.profile, mapOf(PromptRules.ROUNDS to rounds)))
            })
        }
    }
}
