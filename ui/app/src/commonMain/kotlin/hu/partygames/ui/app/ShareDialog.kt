package hu.partygames.ui.app

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import hu.partygames.core.content.LocalizedText
import hu.partygames.core.model.Language
import hu.partygames.core.model.ShareCode
import hu.partygames.core.model.Shared
import hu.partygames.ui.designsystem.BigButton
import hu.partygames.ui.designsystem.BodyText
import hu.partygames.ui.designsystem.Palette
import hu.partygames.ui.designsystem.PartyDialog
import hu.partygames.ui.designsystem.Radii
import hu.partygames.ui.designsystem.RoundIconButton
import hu.partygames.ui.designsystem.SecondaryButton as PartySecondaryButton
import hu.partygames.ui.designsystem.Spacing
import hu.partygames.ui.designsystem.TextLink
import io.github.alexzhirkevich.qrose.options.QrBrush
import io.github.alexzhirkevich.qrose.options.solid
import io.github.alexzhirkevich.qrose.rememberQrCodePainter

/** The QR codes of a pack or a rule set, and the same as text for sending in a message. */
@Composable
internal fun ShareDialog(shared: Shared, language: Language, onClose: () -> Unit) {
    fun t(hu: String, en: String) = LocalizedText(hu, en)[language]
    val codes = remember(shared) { ShareCode.codes(shared) }
    var page by remember(shared) { mutableStateOf(0) }
    val platform = LocalPlatform.current

    PartyDialog(onDismiss = onClose, title = t("Megosztás", "Share")) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Image(
                painter = rememberQrCodePainter(codes[page]) { colors { dark = QrBrush.solid(Palette.ink) } },
                contentDescription = "QR",
                modifier = Modifier.background(Palette.tx, Radii.field).padding(Spacing.medium).size(240.dp),
            )
        }
        BodyText(
            t(
                "A másik telefonon: Buli fül, Saját lapok, Pakli beolvasása.",
                "On the other phone: Party tab, Own cards, then scan it.",
            ),
        )
        val link = ShareCode.link(shared, CLOUD_SERVER)
        if (link.length <= ShareCode.LONGEST_LINK) {
            TextLink(t("Küldés linkként", "Send as a link"), { platform.shareText(link) }, icon = "link")
        }
        if (codes.size > 1) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.large),
            ) {
                RoundIconButton("caret-left", t("Előző kód", "Previous code"), onClick = {
                    page = (page + codes.size - 1) % codes.size
                })
                BodyText("${page + 1} / ${codes.size}")
                RoundIconButton("caret-right", t("Következő kód", "Next code"), onClick = {
                    page = (page + 1) % codes.size
                })
            }
        }
        PartySecondaryButton(
            t("Küldés szövegként", "Send as text"),
            { platform.shareText(ShareCode.text(shared)) },
            icon = "copy",
        )
        BigButton(t("Kész", "Done"), icon = "check-circle", onClick = onClose)
    }
}
