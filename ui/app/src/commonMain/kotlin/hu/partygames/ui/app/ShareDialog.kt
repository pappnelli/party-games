package hu.partygames.ui.app

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import hu.partygames.core.content.LocalizedText
import hu.partygames.core.model.Language
import hu.partygames.core.model.ShareCode
import hu.partygames.core.model.Shared
import io.github.alexzhirkevich.qrose.rememberQrCodePainter

/** The QR codes of a pack or a rule set, and the same as text for sending in a message. */
@Composable
internal fun ShareDialog(shared: Shared, language: Language, onClose: () -> Unit) {
    fun t(hu: String, en: String) = LocalizedText(hu, en)[language]
    val codes = remember(shared) { ShareCode.codes(shared) }
    var page by remember(shared) { mutableStateOf(0) }
    val platform = LocalPlatform.current

    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(t("Megosztás", "Share")) },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Image(
                    painter = rememberQrCodePainter(codes[page]),
                    contentDescription = "QR",
                    modifier = Modifier.background(Color.White).padding(12.dp).size(240.dp),
                )
                Note(
                    t(
                        "A másik telefonon: Saját paklik → Beolvasás.",
                        "On the other phone: Own decks → Scan.",
                    ),
                )
                val link = ShareCode.link(shared, CLOUD_SERVER)
                if (link.length <= ShareCode.LONGEST_LINK) {
                    TextButton(onClick = { platform.shareText(link) }) { Text(t("Küldés linkként", "Send as a link")) }
                }
                if (codes.size > 1) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = { page = (page + codes.size - 1) % codes.size }) { Text("◀") }
                        Text("${page + 1} / ${codes.size}")
                        TextButton(onClick = { page = (page + 1) % codes.size }) { Text("▶") }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onClose) { Text(t("Kész", "Done")) } },
        dismissButton = {
            TextButton(onClick = { platform.shareText(ShareCode.text(shared)) }) {
                Text(t("Küldés szövegként", "Send as text"))
            }
        },
    )
}
