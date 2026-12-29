package hu.partygames.ui.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import hu.partygames.core.content.CardIndex
import hu.partygames.core.content.LocalizedText
import hu.partygames.core.model.Language
import hu.partygames.ui.designsystem.BigButton
import hu.partygames.ui.designsystem.BodyText
import hu.partygames.ui.designsystem.Palette
import hu.partygames.ui.designsystem.PartyDialog
import hu.partygames.ui.designsystem.TextLink

private const val REMEMBERED = 4000

/**
 * What the phone knows about cards: those to be looked at again, and those already shown. A card is known by
 * its Hungarian text, which survives deck updates. Marking a card does not take it out of the game.
 */
@Stable
class BadCards(
    private val index: () -> CardIndex = { CardIndex(emptyList()) },
    /** A screen nobody taps, such as a TV, shows no buttons. */
    private val hidden: () -> Boolean = { false },
) {
    val texts = mutableStateListOf<String>()

    /** The hashes of the cards already shown, the oldest first. */
    val seen = mutableStateListOf<Int>()

    fun see(text: String) {
        val key = text.hashCode()
        if (seen.lastOrNull() == key) return
        seen.remove(key)
        seen.add(key)
        if (seen.size > REMEMBERED) seen.removeAt(0)
    }

    /** The card [shown] came from, or null where there is nothing to mark. */
    fun find(shown: String): String? = if (hidden()) null else index().find(shown)

    fun toggle(text: String) {
        if (!texts.remove(text)) texts.add(text)
    }

    fun load(saved: List<String>) {
        texts.clear()
        texts.addAll(saved)
    }
}

val LocalBadCards = staticCompositionLocalOf { BadCards() }

/** Trades the card on screen for another; null where the game cannot do that just now. */
val LocalRedraw = staticCompositionLocalOf<(() -> Unit)?> { null }

/**
 * The small links under a card: another card, and a note that this one needs another look. Nothing for a text
 * that is no card.
 */
@Composable
internal fun BadCardButton(shown: LocalizedText, language: Language, trade: Boolean = true) {
    if (LocalBadCards.current.find(shown.hu) == null) return
    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        CardTools(shown, language, trade) { text, icon, onClick -> TextLink(text, onClick, icon = icon) }
    }
}

/** The two links of a card, drawn by [link], on a line of their own or in the corner of the card. */
@Composable
internal fun CardTools(
    shown: LocalizedText,
    language: Language,
    trade: Boolean = true,
    link: @Composable (String, String, () -> Unit) -> Unit,
) {
    val bad = LocalBadCards.current
    val card = remember(bad, shown.hu) { bad.find(shown.hu) } ?: return
    LaunchedEffect(card) { bad.see(card) }
    val redraw = LocalRedraw.current.takeIf { trade }
    val label = if (card in bad.texts) {
        LocalizedText("Felírva átnézésre · Mégsem", "Noted for review · Undo")
    } else {
        LocalizedText("Rossz lap?", "Bad card?")
    }
    if (redraw != null) link(LocalizedText("Másik lap", "Another card")[language], "arrows-clockwise", redraw)
    link(label[language], "flag") { bad.toggle(card) }
}

/**
 * For cards that are themselves the choices, such as a hand: one button under them all, which lists them
 * so that any can be marked. A button on every one would crowd the screen.
 */
@Composable
internal fun BadCardChooser(options: List<LocalizedText>, language: Language) {
    val bad = LocalBadCards.current
    val cards = options.distinct().filter { bad.find(it.hu) != null }
    if (cards.isEmpty()) return
    var open by remember(cards) { mutableStateOf(false) }
    val label = LocalizedText("Rossz lap van köztük?", "A bad card among them?")
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
        TextLink(label[language], { open = !open }, color = Palette.tx3)
    }
    if (open) {
        cards.forEach { card ->
            BodyText(card[language])
            BadCardButton(card, language)
        }
    }
}

/** The marked cards, to take one back or to send the list to whoever looks after the decks. */
@Composable
internal fun BadCardList(language: Language, onClose: () -> Unit) {
    fun t(hu: String, en: String) = LocalizedText(hu, en)[language]
    val bad = LocalBadCards.current
    val platform = LocalPlatform.current
    PartyDialog(onDismiss = onClose, title = t("Átnézendő lapok", "Cards to review")) {
        if (bad.texts.isEmpty()) BodyText(t("Nincs átnézendő lap.", "Nothing to review."))
        bad.texts.toList().forEach { text ->
            BodyText(text)
            TextLink(t("Leveszem a listáról", "Remove from list"), {
                bad.toggle(text)
            }, icon = "arrow-counter-clockwise")
        }
        BigButton(t("Kész", "Done"), icon = "check-circle", onClick = onClose)
        if (bad.texts.isNotEmpty()) {
            SecondaryButton(t("Lista küldése", "Send the list")) { platform.shareText(badCardReport(bad.texts)) }
        }
    }
}

/** Plain text that can be pasted to whoever reviews the decks. */
internal fun badCardReport(texts: List<String>): String =
    "Party Games: átnézendő lapok (javítsd vagy cseréld)\n" + texts.joinToString("\n") { "- $it" }
