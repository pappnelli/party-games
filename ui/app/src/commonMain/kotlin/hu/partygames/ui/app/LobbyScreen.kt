package hu.partygames.ui.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import hu.partygames.core.content.LocalizedText
import hu.partygames.core.model.Player
import hu.partygames.core.net.ClientState
import hu.partygames.core.net.ServerMessage
import hu.partygames.core.net.joinLink
import hu.partygames.ui.designsystem.Accents
import hu.partygames.ui.designsystem.BigButton
import hu.partygames.ui.designsystem.Heading
import hu.partygames.ui.designsystem.LinkRow
import hu.partygames.ui.designsystem.PartyScreen
import hu.partygames.ui.designsystem.RoleReveal
import hu.partygames.ui.designsystem.SectionTitle
import hu.partygames.ui.designsystem.Spacing
import hu.partygames.ui.designsystem.TextLink

/** Somebody else's room between two games: who is here, and nothing to do but wait. Also the big screen. */
@Composable
internal fun LobbyScreen(controller: AppController, state: ClientState, room: ServerMessage.Room) {
    val online = controller.online
    val language = controller.language
    fun t(hu: String, en: String) = LocalizedText(hu, en)[language]
    val players = room.members.map { it.player }
    val code = state.welcome?.code.orEmpty()
    val link = joinLink(online.address, code)
    var inviting by remember { mutableStateOf(false) }
    PartyScreen(
        tabs = if (online.screenOnly) null else homeTabs(controller, HomeTab.EVENING),
        title = "${t("Szoba", "Room")}: $code",
        heading = Heading(
            subtitle = if (online.screenOnly) t("közös képernyő", "shared screen") else null,
            code = t("${players.size} fő", "${players.size} people"),
        ),
        bottomBar = {
            if (room.host && !online.screenOnly) {
                BigButton(t("Játékot választok", "Choose a game"), { controller.goTo(Screen.HOME) }, icon = "house")
            }
            // A screen that opened the room takes it along when it goes.
            val out = if (online.opened) {
                t(
                    "Szoba bezárása",
                    "Close the room",
                )
            } else {
                t("Kilépés a szobából", "Leave the room")
            }
            TextLink(out, { online.leave() }, icon = "sign-out")
        },
    ) {
        Trouble(state, language)
        if (!state.online) Offline(language)
        val waiting = LocalizedText("Mindjárt indul a következő játék…", "The next game is about to start…")
        if (online.screenOnly) {
            val scan = LocalizedText("Olvasd be a telefonod kamerájával", "Scan it with your phone's camera")
            val hint = if (players.isEmpty()) scan else waiting
            BigScreenLobby(link, code, players, shared(players, language) { hint[it] })
            return@PartyScreen
        }
        if (!room.host) {
            RoleReveal("check-circle", t("Bent vagy", "You are in"), code, Accents.teal)
            Headline(shared(players, language) { waiting[it] })
        }
        SectionTitle(t("Kik vannak itt?", "Who is here?"))
        room.members.forEachIndexed { seat, member ->
            val here = member.player.id in state.welcome?.seats.orEmpty()
            val mine = if (here) " · ${t("ez a telefon", "this phone")}" else ""
            RoomMember(seat, member, mine, here, language)
        }
        LinkRow(t("Hívj még valakit", "Invite somebody"), { inviting = true }, "QR", icon = "qr-code")
        LinkRow(
            t("Rólunk", "About us"),
            { controller.goTo(Screen.ABOUT) },
            controller.aboutCount().ifEmpty { t("négy gyors kérdés", "four quick questions") },
        )
        if (controller.evening.night.isNotEmpty()) {
            LinkRow(t("Állás", "Standings"), { controller.goTo(Screen.AWARDS) })
        }
    }
    if (inviting) LargeCode(link, code, language) { inviting = false }
}

/** Nobody can scroll a TV, so the code and the names stand side by side. */
@Composable
private fun BigScreenLobby(link: String, code: String, players: List<Player>, waiting: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.section)) {
        Column(Modifier.width(290.dp)) { RoomCode(link, code, waiting, 220.dp) }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.small)) {
            players.chunked(2).forEachIndexed { row, pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.small)) {
                    pair.forEachIndexed { index, player ->
                        Box(Modifier.weight(1f)) {
                            MemberRow(row * 2 + index, player.name, player.language.name, false, null)
                        }
                    }
                    if (pair.size < 2) Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}
