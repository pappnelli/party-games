package hu.partygames.ui.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import hu.partygames.core.content.LocalizedText
import hu.partygames.core.model.Language
import hu.partygames.ui.designsystem.BigButton
import hu.partygames.ui.designsystem.Caption
import hu.partygames.ui.designsystem.LocalPartyType
import hu.partygames.ui.designsystem.Palette
import hu.partygames.ui.designsystem.PartyDialog
import hu.partygames.ui.designsystem.Spacing
import hu.partygames.ui.designsystem.TextLink

/** The code of the room as large as it gets, for somebody at the other end of the table. */
@Composable
internal fun LargeCode(link: String, room: String, language: Language, onClose: () -> Unit) {
    fun t(hu: String, en: String) = LocalizedText(hu, en)[language]
    val platform = LocalPlatform.current
    PartyDialog(onDismiss = onClose, title = t("Olvasd be a kamerával", "Scan with the camera")) {
        RoomCode(
            link,
            room,
            t("App nem kell hozzá, a böngészőben nyílik.", "No app needed: it opens in the browser."),
            220.dp,
        )
        BigButton(t("Link küldése", "Send the link"), { platform.shareText(link) }, icon = "share-network")
        TextLink(t("Bezárás", "Close"), onClose, icon = "x-circle")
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
