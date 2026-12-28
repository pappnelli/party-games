package hu.partygames.ui.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import hu.partygames.core.content.EditableDeck
import hu.partygames.core.content.LocalizedText
import hu.partygames.core.content.editableDeck
import hu.partygames.core.model.Language
import hu.partygames.core.model.OwnCard
import hu.partygames.core.model.OwnPack
import hu.partygames.ui.designsystem.BigButton
import hu.partygames.ui.designsystem.Chip
import hu.partygames.ui.designsystem.ChipRow
import hu.partygames.ui.designsystem.Field
import hu.partygames.ui.designsystem.Heading
import hu.partygames.ui.designsystem.HudPart
import hu.partygames.ui.designsystem.IconGrad
import hu.partygames.ui.designsystem.LocalPartyType
import hu.partygames.ui.designsystem.Notice
import hu.partygames.ui.designsystem.Palette
import hu.partygames.ui.designsystem.PartyScreen
import hu.partygames.ui.designsystem.RoundIconButton
import hu.partygames.ui.designsystem.SectionCard
import hu.partygames.ui.designsystem.SectionTitle
import hu.partygames.ui.designsystem.Spacing
import hu.partygames.ui.designsystem.TextLink
import hu.partygames.ui.designsystem.ToggleCard

/** Name, cards and the "only these" switch of one pack. */
@Composable
internal fun PackEditor(controller: AppController, pack: OwnPack) {
    val language = controller.language
    fun t(hu: String, en: String) = LocalizedText(hu, en)[language]
    val library = controller.library
    val undo = controller.undo
    val deck = editableDeck(pack.deck) ?: EditableDeck(pack.deck, LocalizedText(pack.deck, pack.deck))

    PartyScreen(
        title = deck.title[language],
        heading = Heading(
            subtitle = t("pakli-szerkesztő", "deck editor"),
            tag = "edit",
            onBack = { library.editing = null },
            backLabel = strings(language).back,
            hud = listOfNotNull(
                HudPart("${pack.cards.size} ${t("lap", "cards")}", Palette.pink),
                HudPart("min. ${deck.enough}"),
                HudPart(t("kétnyelvű", "bilingual"), Palette.teal).takeIf { pack.cards.any { it.en.isNotBlank() } },
            ),
        ),
        bottomBar = {
            BigButton(t("Kész", "Done"), icon = "check-circle", onClick = { library.editing = null })
            TextLink(
                t("Pakli törlése", "Delete this deck"),
                {
                    library.editing = null
                    undo.remove(library.packs, pack, pack.name.ifBlank { deck.title[language] })
                },
                color = Palette.err,
                icon = "trash",
            )
        },
    ) {
        Field(
            value = pack.name,
            onChange = { library.update(pack.copy(name = it.take(OwnPack.MAX_NAME))) },
            label = t("A pakli neve", "Name of the deck"),
        )
        ToggleCard(
            t(
                "Csak ezekkel játsszunk (legalább ${deck.enough} lap kell)",
                "Play with these only (needs at least ${deck.enough} cards)",
            ),
            pack.only,
            { library.update(pack.copy(only = it)) },
        )
        var tag by remember(pack.id) { mutableStateOf(deck.tags.firstOrNull()?.tag.orEmpty()) }
        SectionTitle(t("Új lap", "A new card"))
        NewCard(controller, pack, deck, tag) { tag = it }
        ManyCards(controller, pack, deck, tag)
        CardList(controller, pack, deck)
    }
}

@Composable
private fun CardList(controller: AppController, pack: OwnPack, deck: EditableDeck) {
    val language = controller.language
    fun t(hu: String, en: String) = LocalizedText(hu, en)[language]
    if (pack.cards.isEmpty()) return
    SectionTitle(t("Lapok · legújabb elöl", "Cards · newest first"))
    pack.cards.asReversed().forEachIndexed { index, card ->
        val at = pack.cards.lastIndex - index
        SectionCard {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.medium),
            ) {
                val kind = deck.tags.firstOrNull { it.tag == card.tag }?.label?.get(language)
                val both = listOf(card.text, card.en).filter { it.isNotBlank() }
                val words = both.joinToString("\nEN: ") { it.replace("|", " · ") }
                Text(
                    if (kind == null) words else "$kind: $words",
                    Modifier.weight(1f),
                    style = LocalPartyType.current.bodyM,
                    color = Palette.tx,
                )
                RoundIconButton(
                    "x-circle",
                    t("Törlés", "Delete"),
                    onClick = { removeCard(controller, pack, at) },
                    grad = IconGrad.VIOLET,
                )
            }
        }
    }
}

/** Takes one card out, and offers to put it back into the pack as it is by then. */
private fun removeCard(controller: AppController, pack: OwnPack, at: Int) {
    val library = controller.library
    val card = pack.cards[at]
    library.update(pack.copy(cards = pack.cards.filterIndexed { i, _ -> i != at }))
    controller.undo.offer(card.text.substringBefore('|')) {
        library.pack(pack.id)?.let { now ->
            val cards = now.cards.toMutableList()
            cards.add(at.coerceAtMost(cards.size), card)
            library.update(now.copy(cards = cards))
        }
    }
}

/** The fields of one more card. The kind stays chosen, to write several of a kind in a row. */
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
        ChipRow {
            deck.tags.forEach { kind -> Chip(kind.label[language], { onTag(kind.tag) }, selected = tag == kind.tag) }
        }
    }
    ToggleCard(
        LocalizedText("Külön angol szöveg is", "A separate English text too")[language],
        bilingual,
        { bilingual = it },
    )
    val hungarian = if (bilingual) LocalizedText(" (magyarul)", " (in Hungarian)")[language] else ""
    Fields(deck, typed, hungarian, language) { typed = it }
    if (bilingual) {
        Fields(deck, english, LocalizedText(" (angolul)", " (in English)")[language], language) { english = it }
    }
    val words = if (bilingual) typed + english else typed
    val card = OwnCard(deck.joined(typed), tag, if (bilingual) deck.joined(english) else "")
    val good = words.all { it.isNotBlank() } && deck.accepts(card)
    if (deck.listed > 0 && words.all { it.isNotBlank() } && !good) {
        val problem = LocalizedText(
            "A listába legalább ${deck.listed} elem kell, mindkét nyelven ugyanannyi.",
            "The list needs ${deck.listed} or more items, the same number in both languages.",
        )
        Notice(problem[language], error = true)
    }
    TextLink(
        LocalizedText("Lap hozzáadása", "Add the card")[language],
        {
            if (good && pack.cards.size < OwnPack.MAX_CARDS) {
                controller.library.update(pack.copy(cards = pack.cards + card))
            }
        },
        color = Palette.pink,
        icon = "plus",
        enabled = good,
    )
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
        Field(
            value = typed[field],
            // The bar separates the parts of a card, so it cannot be typed.
            onChange = { value ->
                val clean = value.replace('|', '/').take(deck.limit(field))
                onChange(typed.mapIndexed { i, old -> if (i == field) clean else old })
            },
            label = label[language] + note,
            singleLine = false,
        )
    }
}
