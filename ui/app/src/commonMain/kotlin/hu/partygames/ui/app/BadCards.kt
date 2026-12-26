package hu.partygames.ui.app

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import hu.partygames.core.content.CardIndex
import hu.partygames.core.content.LocalizedText
import hu.partygames.core.model.Language

/** Cards the group did not like. A card is known by its Hungarian text, which survives deck updates. */
@Stable
class BadCards(
    private val index: () -> CardIndex = { CardIndex(emptyList()) },
    /** A screen nobody taps, such as a TV, shows no buttons. */
    private val hidden: () -> Boolean = { false },
) {
    val texts = mutableStateListOf<String>()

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

/** The small button under a card: marks it, or takes the mark back. Nothing for a text that is no card. */
@Composable
internal fun BadCardButton(shown: LocalizedText, language: Language) {
    val bad = LocalBadCards.current
    val card = remember(bad, shown.hu) { bad.find(shown.hu) } ?: return
    val label = if (card in bad.texts) {
        LocalizedText("Megjelölve, nem jön többet · Mégsem", "Marked, will not come again · Undo")
    } else {
        LocalizedText("Rossz lap?", "Bad card?")
    }
    TextButton(onClick = { bad.toggle(card) }, Modifier.fillMaxWidth().wrapContentWidth(Alignment.End)) {
        Text(label[language])
    }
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
    TextButton(onClick = { open = !open }, Modifier.fillMaxWidth().wrapContentWidth(Alignment.End)) {
        Text(label[language])
    }
    if (open) {
        cards.forEach { card ->
            Text(card[language])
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
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(t("Jelzett lapok", "Marked cards")) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                if (bad.texts.isEmpty()) Note(t("Nincs jelzett lap.", "No marked cards."))
                bad.texts.toList().forEach { text ->
                    Text(text)
                    TextButton(onClick = { bad.toggle(text) }) { Text(t("Visszaveszem", "Bring it back")) }
                }
            }
        },
        confirmButton = { TextButton(onClick = onClose) { Text(t("Kész", "Done")) } },
        dismissButton = {
            if (bad.texts.isNotEmpty()) {
                TextButton(onClick = { platform.shareText(badCardReport(bad.texts)) }) {
                    Text(t("Lista küldése", "Send the list"))
                }
            }
        },
    )
}

/** Plain text that can be pasted to whoever reviews the decks. */
internal fun badCardReport(texts: List<String>): String =
    "Party Games: rossz lapok (nézd át, javítsd vagy cseréld)\n" + texts.joinToString("\n") { "- $it" }
