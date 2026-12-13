package hu.partygames.ui.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AssistChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import hu.partygames.core.content.EditableDecks
import hu.partygames.core.content.LocalizedText
import hu.partygames.core.content.editableDeck
import hu.partygames.core.model.OwnPack
import hu.partygames.core.model.ShareCode
import hu.partygames.core.model.Shared
import hu.partygames.ui.designsystem.BigButton
import hu.partygames.ui.designsystem.PartyScreen
import hu.partygames.ui.designsystem.SectionCard

/** The group's own packs: what there is, a new one, and taking over somebody else's. */
@Composable
internal fun OwnDecksScreen(controller: AppController) {
    val language = controller.language
    fun t(hu: String, en: String) = LocalizedText(hu, en)[language]
    val library = controller.library
    library.pack(library.editing)?.let {
        PackEditor(controller, it)
        return
    }
    var choosing by remember { mutableStateOf(false) }
    var sharing by remember { mutableStateOf<OwnPack?>(null) }

    PartyScreen(
        title = t("Saját paklik", "Own decks"),
        bottomBar = { TextButton(onClick = { controller.back() }) { Text(strings(language).back) } },
    ) {
        Note(
            t(
                "Saját kérdések és belső poénok a meglévő játékokhoz. QR-kóddal átadhatók egy másik társaságnak.",
                "Your own questions and inside jokes for the games. Hand them to another group with a QR code.",
            ),
        )
        library.offered?.let { Offer(controller, it) }
        library.packs.forEach { pack -> PackCard(controller, pack) { sharing = pack } }
        BigButton(t("Új pakli", "New deck"), onClick = { choosing = !choosing })
        if (choosing) DeckChoice(controller)
        Import(controller)
    }
    sharing?.let { pack -> ShareDialog(Shared(pack = pack), language) { sharing = null } }
}

@Composable
private fun PackCard(controller: AppController, pack: OwnPack, onShare: () -> Unit) {
    val language = controller.language
    fun t(hu: String, en: String) = LocalizedText(hu, en)[language]
    val library = controller.library
    SectionCard {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            val name = pack.name.ifBlank { t("Névtelen pakli", "Unnamed deck") }
            Text(name, Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
            Switch(checked = pack.on, onCheckedChange = { library.update(pack.copy(on = it)) })
        }
        Note("${editableDeck(pack.deck)?.title?.get(language) ?: pack.deck} · ${pack.cards.size} " + t("lap", "cards"))
        Row {
            TextButton(onClick = { library.editing = pack.id }) { Text(t("Szerkesztés", "Edit")) }
            TextButton(onClick = onShare, enabled = pack.cards.isNotEmpty()) { Text(t("Megosztás", "Share")) }
        }
    }
}

/** What a link brought, waiting for a yes. */
@Composable
private fun Offer(controller: AppController, shared: Shared) {
    val language = controller.language
    fun t(hu: String, en: String) = LocalizedText(hu, en)[language]
    val platform = LocalPlatform.current
    SectionCard {
        Text(t("Linken kaptad:", "Sent to you in a link:"))
        shared.pack?.let { pack ->
            val deck = editableDeck(pack.deck)?.title?.get(language) ?: pack.deck
            val name = pack.name.ifBlank { t("Névtelen pakli", "Unnamed deck") }.take(OwnPack.MAX_NAME)
            Text(name, style = MaterialTheme.typography.titleLarge)
            Note("$deck · ${pack.cards.size} " + t("lap", "cards"))
        }
        shared.rules?.let { Text(it.name.take(OwnPack.MAX_NAME), style = MaterialTheme.typography.titleLarge) }
        Row {
            TextButton(onClick = { controller.library.answer(true, ::t) }) { Text(t("Hozzáadás", "Add")) }
            TextButton(onClick = { controller.library.answer(false, ::t) }) { Text(t("Elvetés", "Discard")) }
        }
        if (platform.canOpenApp) {
            TextButton(onClick = { platform.openApp(ShareCode.appLink(ShareCode.text(shared))) }) {
                Text(t("Megnyitás az Android-appban", "Open in the Android app"))
            }
        }
    }
}

/** Which game the new cards are for. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DeckChoice(controller: AppController) {
    val language = controller.language
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        EditableDecks.forEach { deck ->
            AssistChip(onClick = { controller.library.newPack(deck.id) }, label = { Text(deck.title[language]) })
        }
    }
}

@Composable
private fun Import(controller: AppController) {
    val language = controller.language
    fun t(hu: String, en: String) = LocalizedText(hu, en)[language]
    val platform = LocalPlatform.current
    var code by remember { mutableStateOf("") }
    var said by remember { mutableStateOf("") }
    fun take(text: String) {
        said = controller.library.take(text, ::t)
    }

    Text(t("Kaptál paklit vagy szabálykészletet?", "Got a deck or a rule set?"))
    if (platform.canScan) SecondaryButton(t("QR-kód beolvasása", "Scan a QR code")) { platform.scan(::take) }
    OutlinedTextField(
        value = code,
        onValueChange = { code = it },
        label = { Text(t("…vagy illeszd be a szöveges kódot", "…or paste the text code")) },
        maxLines = 3,
        modifier = Modifier.fillMaxWidth(),
    )
    if (code.isNotBlank()) {
        SecondaryButton(t("Hozzáadás", "Add")) {
            take(code)
            code = ""
        }
    }
    if (said.isNotEmpty()) Text(said, color = MaterialTheme.colorScheme.tertiary)
}
