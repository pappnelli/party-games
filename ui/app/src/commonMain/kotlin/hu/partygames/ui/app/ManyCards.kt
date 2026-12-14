package hu.partygames.ui.app

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import hu.partygames.core.content.CardMaker
import hu.partygames.core.content.EditableDeck
import hu.partygames.core.content.LocalizedText
import hu.partygames.core.content.pasted
import hu.partygames.core.content.request
import hu.partygames.core.model.OwnCard
import hu.partygames.core.model.OwnPack
import hu.partygames.ui.designsystem.SectionCard

private const val BATCH = 10

/** Many cards at once: made on the phone, or asked from a chat program and pasted back. */
@Composable
internal fun ManyCards(controller: AppController, pack: OwnPack, deck: EditableDeck, tag: String) {
    val language = controller.language
    fun t(hu: String, en: String) = LocalizedText(hu, en)[language]

    var answer by remember(pack.id) { mutableStateOf("") }
    var said by remember(pack.id) { mutableStateOf("") }
    val clipboard = LocalClipboardManager.current

    fun add(cards: List<OwnCard>) {
        val fresh = cards.filterNot { card -> pack.cards.any { it.text == card.text } }
            .take(OwnPack.MAX_CARDS - pack.cards.size)
        controller.library.update(pack.copy(cards = pack.cards + fresh))
        said = t("Felvett lapok: ${fresh.size}", "Cards added: ${fresh.size}")
    }

    SectionCard {
        Text(t("Sok lap egyszerre", "Many cards at once"))
        if (CardMaker.knows(deck.id)) {
            SecondaryButton(t("+ $BATCH lap a beépített ötletgyártóból", "+ $BATCH cards made on the phone")) {
                add(CardMaker.make(deck.id, BATCH, pack.cards.map { it.text }.toSet()))
            }
        }
        SecondaryButton(t("Kérés másolása egy AI-nak", "Copy a request for an AI")) {
            clipboard.setText(AnnotatedString(deck.request(language, tag)))
            said = t(
                "A kérés a vágólapon van. Illeszd be a saját AI-appodba, a válaszát pedig ide.",
                "The request is copied. Paste it into your own AI app, and its answer here.",
            )
        }
        OutlinedTextField(
            value = answer,
            onValueChange = { answer = it },
            label = { Text(t("Lapok, soronként egy", "Cards, one on each line")) },
            minLines = 3,
            maxLines = 8,
            modifier = Modifier.fillMaxWidth(),
        )
        SecondaryButton(t("Beillesztett lapok felvétele", "Add the pasted cards")) {
            add(deck.pasted(answer, tag))
            answer = ""
        }
        if (said.isNotEmpty()) Text(said)
    }
}
