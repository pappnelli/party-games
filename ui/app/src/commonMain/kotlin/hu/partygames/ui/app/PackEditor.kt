package hu.partygames.ui.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.FilterChip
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
import hu.partygames.core.content.EditableDeck
import hu.partygames.core.content.LocalizedText
import hu.partygames.core.content.editableDeck
import hu.partygames.core.model.Language
import hu.partygames.core.model.OwnCard
import hu.partygames.core.model.OwnPack
import hu.partygames.ui.designsystem.BigButton
import hu.partygames.ui.designsystem.PartyScreen
import hu.partygames.ui.designsystem.SectionCard

/** Name, cards and the "only these" switch of one pack. */
@Composable
internal fun PackEditor(controller: AppController, pack: OwnPack) {
    val language = controller.language
    fun t(hu: String, en: String) = LocalizedText(hu, en)[language]
    val library = controller.library
    val undo = LocalUndo.current
    val deck = editableDeck(pack.deck) ?: EditableDeck(pack.deck, LocalizedText(pack.deck, pack.deck))

    PartyScreen(
        title = deck.title[language],
        bottomBar = {
            BigButton(t("Kész", "Done"), onClick = { library.editing = null })
            TextButton(onClick = {
                library.editing = null
                undo.remove(library.packs, pack, pack.name.ifBlank { deck.title[language] })
            }) { Text(t("Pakli törlése", "Delete this deck")) }
        },
    ) {
        OutlinedTextField(
            value = pack.name,
            onValueChange = { library.update(pack.copy(name = it.take(OwnPack.MAX_NAME))) },
            label = { Text(t("A pakli neve", "Name of the deck")) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            val label = t(
                "Csak ezekkel játsszunk (legalább ${deck.enough} lap kell)",
                "Play with these only (needs at least ${deck.enough} cards)",
            )
            Text(label, Modifier.weight(1f))
            Switch(checked = pack.only, onCheckedChange = { library.update(pack.copy(only = it)) })
        }
        var tag by remember(pack.id) { mutableStateOf(deck.tags.firstOrNull()?.tag.orEmpty()) }
        NewCard(controller, pack, deck, tag) { tag = it }
        ManyCards(controller, pack, deck, tag)
        pack.cards.asReversed().forEachIndexed { index, card ->
            val at = pack.cards.lastIndex - index
            SectionCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val tag = deck.tags.firstOrNull { it.tag == card.tag }?.label?.get(language)
                    val both = listOf(card.text, card.en).filter { it.isNotBlank() }
                    val words = both.joinToString("\nEN: ") { it.replace("|", " · ") }
                    Text(if (tag == null) words else "$tag: $words", Modifier.weight(1f))
                    TextButton(onClick = {
                        library.update(pack.copy(cards = pack.cards.filterIndexed { i, _ -> i != at }))
                        undo.offer(card.text.substringBefore('|')) {
                            // Into the pack as it is now: it may have been renamed since.
                            library.pack(pack.id)?.let { now ->
                                val cards = now.cards.toMutableList()
                                cards.add(at.coerceAtMost(cards.size), card)
                                library.update(now.copy(cards = cards))
                            }
                        }
                    }) { Text("✕") }
                }
            }
        }
    }
}

/** The fields of one more card. The kind stays chosen, to write several of a kind in a row. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NewCard(
    controller: AppController,
    pack: OwnPack,
    deck: EditableDeck,
    tag: String,
    onTag: (String) -> Unit,
) {
    val language = controller.language
    var typed by remember(pack.id, pack.cards.size) { mutableStateOf(List(deck.fields.size) { "" }) }
    var english by remember(pack.id, pack.cards.size) { mutableStateOf(List(deck.fields.size) { "" }) }
    var bilingual by remember(pack.id) { mutableStateOf(pack.cards.any { it.en.isNotBlank() }) }

    if (deck.tags.isNotEmpty()) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            deck.tags.forEach { kind ->
                FilterChip(tag == kind.tag, { onTag(kind.tag) }, { Text(kind.label[language]) })
            }
        }
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(LocalizedText("Külön angol szöveg is", "A separate English text too")[language], Modifier.weight(1f))
        Switch(checked = bilingual, onCheckedChange = { bilingual = it })
    }
    val hungarian = if (bilingual) LocalizedText(" (magyarul)", " (in Hungarian)")[language] else ""
    Fields(deck, typed, hungarian, language) { typed = it }
    if (bilingual) {
        Fields(deck, english, LocalizedText(" (angolul)", " (in English)")[language], language) {
            english =
                it
        }
    }
    val words = if (bilingual) typed + english else typed
    val card = OwnCard(deck.joined(typed), tag, if (bilingual) deck.joined(english) else "")
    val good = words.all { it.isNotBlank() } && deck.accepts(card)
    if (deck.listed > 0 && words.all { it.isNotBlank() } && !good) {
        val problem = LocalizedText(
            "A listába legalább ${deck.listed} elem kell, mindkét nyelven ugyanannyi.",
            "The list needs ${deck.listed} or more items, the same number in both languages.",
        )
        Text(problem[language])
    }
    SecondaryButton(LocalizedText("+ Lap hozzáadása", "+ Add the card")[language]) {
        if (good && pack.cards.size < OwnPack.MAX_CARDS) {
            controller.library.update(pack.copy(cards = pack.cards + card))
        }
    }
}

/** One text field for each part of a card. */
@Composable
private fun Fields(
    deck: EditableDeck,
    typed: List<String>,
    note: String,
    language: Language,
    onChange: (List<String>) -> Unit,
) {
    deck.fields.forEachIndexed { field, label ->
        OutlinedTextField(
            value = typed[field],
            // The bar separates the parts of a card, so it cannot be typed.
            onValueChange = { value ->
                val clean = value.replace('|', '/').take(deck.limit(field))
                onChange(typed.mapIndexed { i, old -> if (i == field) clean else old })
            },
            label = { Text(label[language] + note) },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
