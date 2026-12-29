package hu.partygames.ui.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import hu.partygames.core.content.LocalizedText
import hu.partygames.core.model.Language
import hu.partygames.core.model.Player
import hu.partygames.ui.designsystem.BigButton
import hu.partygames.ui.designsystem.Caption
import hu.partygames.ui.designsystem.Chip
import hu.partygames.ui.designsystem.ChipRow
import hu.partygames.ui.designsystem.LocalPartyType
import hu.partygames.ui.designsystem.Palette
import hu.partygames.ui.designsystem.PartyDialog
import hu.partygames.ui.designsystem.SectionCard
import hu.partygames.ui.designsystem.Spacing
import hu.partygames.ui.designsystem.TextLink

/** The way into the room: QR code, room code and address; a tap shows the code large. */
@Composable
internal fun Invitation(link: String, room: String, players: List<Player>, language: Language) {
    fun t(hu: String, en: String) = LocalizedText(hu, en)[language]
    val scan = LocalizedText("Olvasd be a kamerával", "Scan with the camera")
    var large by remember { mutableStateOf(false) }
    val platform = LocalPlatform.current

    SectionCard(accent = Palette.teal) {
        RoomCode(link, room, shared(players, language) { scan[it] }, 140.dp) { large = true }
    }
    ChipRow {
        Chip(t("Megosztás", "Share"), onClick = { platform.shareText(link) }, icon = "share-network")
        Chip(t("QR nagyban", "Large QR"), onClick = { large = true }, icon = "qr-code")
    }
    if (large) {
        PartyDialog(onDismiss = { large = false }, title = t("Hívd meg őket", "Invite them")) {
            RoomCode(link, room, shared(players, language) { scan[it] }, 220.dp)
            BigButton(t("Link küldése", "Send the link"), { platform.shareText(link) }, icon = "share-network")
            TextLink(t("Bezárás", "Close"), { large = false }, icon = "x-circle")
        }
    }
    if ("//localhost" in link || "//127." in link) {
        ErrorCard(
            t(
                "Telefonok így nem érik el: a gépen is a hálózati (192.168…) címmel nyisd meg az oldalt.",
                "Phones cannot reach this: open the page with the network (192.168…) address instead.",
            ),
        )
    }
}

@Composable
internal fun RoomCode(link: String, room: String, scan: String, size: Dp, onClick: (() -> Unit)? = null) {
    Column(
        Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.small),
    ) {
        Caption(scan)
        QrCode(link, size, onClick)
        Text(room, style = LocalPartyType.current.numberL, color = Palette.teal)
        // To be typed by hand: the code is written above it.
        Note(link.substringAfter("//").substringBefore("/"))
    }
}
