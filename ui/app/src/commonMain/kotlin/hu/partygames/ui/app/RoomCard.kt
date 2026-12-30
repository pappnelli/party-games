package hu.partygames.ui.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import hu.partygames.core.content.LocalizedText
import hu.partygames.core.model.Language
import hu.partygames.core.net.ClientState
import hu.partygames.core.net.Member
import hu.partygames.core.net.joinLink
import hu.partygames.ui.designsystem.BigButton
import hu.partygames.ui.designsystem.BodyText
import hu.partygames.ui.designsystem.Caption
import hu.partygames.ui.designsystem.LinkRow
import hu.partygames.ui.designsystem.LocalPartyType
import hu.partygames.ui.designsystem.Palette
import hu.partygames.ui.designsystem.PartyDialog
import hu.partygames.ui.designsystem.SecondaryButton as OutlineButton
import hu.partygames.ui.designsystem.SectionCard
import hu.partygames.ui.designsystem.SectionTitle
import hu.partygames.ui.designsystem.Spacing
import hu.partygames.ui.designsystem.TextLink

/** Those who came in on their own phones: they wrote their names there, so here they only show. */
@Composable
internal fun Guests(controller: AppController) {
    val online = controller.online
    if (online.guests.isEmpty()) return
    val language = controller.language
    Caption(LocalizedText("Saját telefonnal vannak itt", "Here with their own phone")[language])
    val mine = online.client.state.value.welcome?.seats.orEmpty()
    val first = controller.own.count { it.name.isNotBlank() }
    online.members.filterNot { it.player.id in mine }.forEachIndexed { index, member ->
        RoomMember(first + index, member, "", here = false, language)
    }
}

@Composable
internal fun RoomMember(seat: Int, member: Member, more: String, here: Boolean, language: Language) {
    val away = if (member.connected) "" else " · ${LocalizedText("nincs itt", "away")[language]}"
    val icon = if (member.connected) "check-circle" else null
    MemberRow(seat, member.player.name, member.player.language.name + more + away, here, icon)
}

/** The room of the party: one tap opens it, and whoever comes in is on the list of names. */
@Composable
internal fun RoomCard(controller: AppController) {
    val online = controller.online
    val language = controller.language
    val state = if (online.used) online.client.state.collectAsState().value else ClientState()
    if (online.opened || state.error != null) Trouble(state, language)
    when {
        state.welcome != null -> OpenRoom(controller, state)

        state.connecting && online.opened ->
            TextLink(LocalizedText("Mégsem", "Cancel")[language], { online.leave() }, icon = "x-circle")

        else -> NoRoom(controller)
    }
}

@Composable
private fun NoRoom(controller: AppController) {
    val language = controller.language
    fun t(hu: String, en: String) = LocalizedText(hu, en)[language]
    val server = LocalPlatform.current.server
    var offline by remember { mutableStateOf(false) }
    val named = controller.roomSeats.isNotEmpty()
    SectionCard {
        SectionTitle(t("Van, aki a saját telefonján játszana?", "Would somebody play on their own phone?"))
        BodyText(
            if (named) {
                t(
                    "Őt ne írd be! Nyiss szobát, és ha belép, magától felkerül a listára.",
                    "Leave them off! Open a room: once they join, they appear on the list by themselves.",
                )
            } else {
                t("Előbb írd be a saját neved, aztán nyiss szobát.", "First write your own name, then open a room.")
            },
        )
        OutlineButton(t("Szobát nyitok", "Open a room"), { controller.openRoom() }, named, icon = "broadcast")
        controller.online.returnable()?.let { room ->
            LinkRow(t("Vissza a szobába", "Back to room"), { controller.returnToRoom() }, room.code)
        }
        LinkRow(t("Belépek valaki más szobájába", "Join somebody else's room"), { controller.joinRoom() })
        if (server != null && named) {
            LinkRow(t("Nincs internet?", "No internet?"), { offline = true })
        }
    }
    if (offline && server != null) WithoutInternet(controller, server) { offline = false }
}

/** The phone itself connects the others; the only time a room has a number for an address. */
@Composable
private fun WithoutInternet(controller: AppController, server: LocalServer, onClose: () -> Unit) {
    fun t(hu: String, en: String) = LocalizedText(hu, en)[controller.language]
    var failed by remember { mutableStateOf(false) }
    var asked by remember { mutableStateOf(false) }
    val address by server.address.collectAsState()
    LaunchedEffect(address, asked) {
        if (!asked || address == null) return@LaunchedEffect
        controller.online.hosted = address
        controller.openRoom()
        onClose()
    }
    PartyDialog(
        onDismiss = onClose,
        title = t("Szoba internet nélkül", "A room without internet"),
        body = t(
            "Ilyenkor ez a telefon köti össze a többieket. Legyetek mind ugyanazon a wifin, vagy kapcsold be a " +
                "hotspotodat, és arra csatlakozzanak. A QR-kód csak ott működik.",
            "This phone then connects the others. Be on the same Wi-Fi, or switch on your hotspot and let them " +
                "join that. The QR code works only there.",
        ),
    ) {
        if (failed) {
            ErrorCard(
                t(
                    "Előbb kapcsolódj wifire, vagy kapcsold be a hotspotot.",
                    "First join a Wi-Fi or switch on the hotspot.",
                ),
            )
        }
        BigButton(
            if (asked) t("Indul…", "Starting…") else t("Szobát nyitok így", "Open it this way"),
            {
                asked = server.start()
                failed = !asked
            },
            enabled = !asked,
        )
        TextLink(t("Mégsem", "Cancel"), onClose, icon = "x-circle")
    }
}

@Composable
private fun OpenRoom(controller: AppController, state: ClientState) {
    val online = controller.online
    val language = controller.language
    fun t(hu: String, en: String) = LocalizedText(hu, en)[language]
    val platform = LocalPlatform.current
    var large by remember { mutableStateOf(false) }
    var tv by remember { mutableStateOf(false) }
    val code = state.welcome?.code.orEmpty()
    val link = joinLink(online.address, code)
    val site = link.substringAfter("//").substringBefore("/")

    if (!state.online) Offline(language)
    SectionCard(accent = Palette.teal) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(Spacing.large),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            QrCode(link, 104.dp) { large = true }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.tiny)) {
                Caption(t("A szobátok", "Your room"))
                Text(code, style = LocalPartyType.current.numberL, color = Palette.teal)
                TextLink(t("Link küldése", "Send the link"), { platform.shareText(link) }, icon = "share-network")
            }
        }
        BodyText(
            t(
                "Olvassák be a telefonjuk kamerájával. Aki beírja a nevét, felkerül a listára.",
                "Let them scan it with their camera. Whoever types their name appears on the list.",
            ),
        )
        if (online.address == online.hosted) {
            BodyText(t("Internet nélküli szoba: csak ezen a wifin megy.", "A room without internet: this Wi-Fi only."))
        }
        LinkRow(t("Legyen a TV-n vagy gépen is", "Show it on a TV or computer"), { tv = true }, icon = "television")
        TextLink(t("Szoba bezárása", "Close the room"), { online.leave() }, icon = "x-circle")
    }
    if ("//localhost" in link || "//127." in link) {
        ErrorCard(
            t(
                "Telefonok így nem érik el: a gépen is a hálózati (192.168…) címmel nyisd meg az oldalt.",
                "Phones cannot reach this: open the page with the network (192.168…) address instead.",
            ),
        )
    }
    if (large) LargeCode(link, code, language) { large = false }
    if (tv) {
        PartyDialog(
            onDismiss = { tv = false },
            title = t("TV vagy gép közös kijelzőnek", "A TV or computer as the screen"),
            body = t(
                "Ott látja mindenki a közös képet, ti a telefonotokon játszotok.",
                "It shows the shared picture; you play on your phones.",
            ),
        ) {
            BodyText(t("1. Nyisd meg rajta a böngészőt.", "1. Open its browser."))
            BodyText(t("2. Írd be: $site/tv", "2. Type: $site/tv"))
            BodyText(t("3. Add meg a kódot: $code", "3. Enter the code: $code"))
            BigButton(t("Értem", "Got it"), { tv = false })
        }
    }
}
