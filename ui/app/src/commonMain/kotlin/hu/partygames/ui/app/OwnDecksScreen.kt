package hu.partygames.ui.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Text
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
import hu.partygames.ui.designsystem.Accents
import hu.partygames.ui.designsystem.BigButton
import hu.partygames.ui.designsystem.BodyText
import hu.partygames.ui.designsystem.Caption
import hu.partygames.ui.designsystem.Chip
import hu.partygames.ui.designsystem.ChipRow
import hu.partygames.ui.designsystem.EmptyState
import hu.partygames.ui.designsystem.Field
import hu.partygames.ui.designsystem.Heading
import hu.partygames.ui.designsystem.LocalPartyType
import hu.partygames.ui.designsystem.Notice
import hu.partygames.ui.designsystem.Palette
import hu.partygames.ui.designsystem.PartyScreen
import hu.partygames.ui.designsystem.PartySwitch
import hu.partygames.ui.designsystem.SecondaryButton as PartySecondaryButton
import hu.partygames.ui.designsystem.SectionCard
import hu.partygames.ui.designsystem.SectionTitle
import hu.partygames.ui.designsystem.Spacing
import hu.partygames.ui.designsystem.TextLink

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
    var importing by remember { mutableStateOf(false) }
    var sharing by remember { mutableStateOf<OwnPack?>(null) }
    val empty = library.packs.isEmpty() && library.offered == null

    PartyScreen(
        title = t("Saját paklik", "Own decks"),
        heading = Heading(
            subtitle = t("a ti kártyáitok", "your own cards"),
            tag = "decks",
            code = "0".takeIf { empty },
            onBack = { controller.back() },
            backLabel = strings(language).back,
        ),
        bottomBar = {
            if (empty) {
                BigButton(t("Új pakli", "New deck"), icon = "plus", onClick = { choosing = !choosing })
                PartySecondaryButton(
                    t("Megosztott pakli megnyitása", "Open a shared deck"),
                    { importing = !importing },
                    icon = "link",
                )
            }
            TextLink(strings(language).back, { controller.back() }, icon = "caret-left")
        },
    ) {
        if (empty) {
            EmptyState(
                "cards-three",
                t("Még nincs saját paklid", "No decks of your own yet"),
                t(
                    "Írj kérdéseket a saját társaságodra, vagy nyiss meg egy paklit, amit valaki megosztott veled.",
                    "Write questions about your own crowd, or open a deck someone shared with you.",
                ),
            )
        } else {
            BodyText(
                t(
                    "Saját kérdések és belső poénok a meglévő játékokhoz. QR-kóddal átadhatók egy másik társaságnak.",
                    "Your own questions and inside jokes for the games. Hand them to another group with a QR code.",
                ),
            )
        }
        library.offered?.let { Offer(controller, it) }
        library.packs.forEach { pack -> PackCard(controller, pack) { sharing = pack } }
        if (!empty) BigButton(t("Új pakli", "New deck"), icon = "plus", onClick = { choosing = !choosing })
        if (choosing) DeckChoice(controller)
        if (!empty || importing) Import(controller)
    }
    sharing?.let { pack -> ShareDialog(Shared(pack = pack), language) { sharing = null } }
}

@Composable
private fun PackCard(controller: AppController, pack: OwnPack, onShare: () -> Unit) {
    val language = controller.language
    fun t(hu: String, en: String) = LocalizedText(hu, en)[language]
    val library = controller.library
    val type = LocalPartyType.current
    SectionCard(accent = Palette.pink) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(Spacing.medium),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                val name = pack.name.ifBlank { t("Névtelen pakli", "Unnamed deck") }
                Text(name, style = type.titleM, color = Palette.tx)
                val deck = editableDeck(pack.deck)?.title?.get(language) ?: pack.deck
                BodyText("$deck · ${pack.cards.size} " + t("lap", "cards"))
            }
            PartySwitch(pack.on, { library.update(pack.copy(on = it)) })
        }
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.screen)) {
            TextLink(t("Szerkesztés", "Edit"), { library.editing = pack.id }, icon = "pencil-simple")
            TextLink(t("Megosztás", "Share"), onShare, icon = "share-network", enabled = pack.cards.isNotEmpty())
        }
    }
}

/** What a link brought, waiting for a yes. */
@Composable
private fun Offer(controller: AppController, shared: Shared) {
    val language = controller.language
    fun t(hu: String, en: String) = LocalizedText(hu, en)[language]
    val platform = LocalPlatform.current
    val type = LocalPartyType.current
    SectionCard(accent = Palette.teal) {
        Caption(t("Linken kaptad:", "Sent to you in a link:"), Palette.teal)
        shared.pack?.let { pack ->
            val deck = editableDeck(pack.deck)?.title?.get(language) ?: pack.deck
            val name = pack.name.ifBlank { t("Névtelen pakli", "Unnamed deck") }.take(OwnPack.MAX_NAME)
            Text(name, style = type.titleM, color = Palette.tx)
            BodyText("$deck · ${pack.cards.size} " + t("lap", "cards"))
        }
        shared.rules?.let { Text(it.name.take(OwnPack.MAX_NAME), style = type.titleM, color = Palette.tx) }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(Modifier.weight(1f)) {
                BigButton(t("Hozzáadás", "Add"), accent = Accents.teal, icon = "check", onClick = {
                    controller.library.answer(true, ::t)
                })
            }
            Box(Modifier.weight(1f)) {
                PartySecondaryButton(t("Elvetés", "Discard"), { controller.library.answer(false, ::t) })
            }
        }
        if (platform.canOpenApp) {
            TextLink(
                t("Megnyitás az Android-appban", "Open in the Android app"),
                { platform.openApp(ShareCode.appLink(ShareCode.text(shared))) },
                icon = "arrow-right",
            )
        }
    }
}

/** Which game the new cards are for. */
@Composable
private fun DeckChoice(controller: AppController) {
    val language = controller.language
    ChipRow {
        EditableDecks.forEach { deck ->
            Chip(deck.title[language], { controller.library.newPack(deck.id) })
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
    val rejected = controller.library.rejected && said.isNotEmpty()

    SectionTitle(t("Kaptál paklit vagy szabálykészletet?", "Got a deck or a rule set?"))
    if (platform.canScan) {
        PartySecondaryButton(t("QR-kód beolvasása", "Scan a QR code"), { platform.scan(::take) }, icon = "qr-code")
    }
    Field(
        value = code,
        onChange = { code = it },
        label = t("Szöveges kód", "Text code"),
        placeholder = t("…illeszd be ide", "…paste it here"),
        error = rejected,
        singleLine = false,
    )
    if (code.isNotBlank()) {
        TextLink(
            t("Hozzáadás", "Add"),
            {
                take(code)
                code = ""
            },
            color = Palette.pink,
            icon = "plus",
        )
    }
    if (said.isNotEmpty()) Notice(said, error = rejected)
}
