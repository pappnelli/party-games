package hu.partygames.ui.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import hu.partygames.core.content.LocalizedText
import hu.partygames.core.model.Language
import hu.partygames.games.online.table.BoardCode
import hu.partygames.games.online.table.Field
import hu.partygames.games.online.table.FieldKind
import hu.partygames.games.online.table.presetBoard
import hu.partygames.ui.designsystem.Accents
import hu.partygames.ui.designsystem.BodyText
import hu.partygames.ui.designsystem.Caption
import hu.partygames.ui.designsystem.Chip
import hu.partygames.ui.designsystem.ChipRow
import hu.partygames.ui.designsystem.Field as TextInput
import hu.partygames.ui.designsystem.RoundIconButton
import hu.partygames.ui.designsystem.SectionCard
import hu.partygames.ui.designsystem.Spacing
import hu.partygames.ui.designsystem.TextLink
import kotlin.random.Random

private const val SAMPLE = 20

/** Builds an own board square by square. An empty board means: use a ready-made one. */
@Composable
internal fun BoardEditor(code: String, language: Language, onChange: (String) -> Unit) {
    fun t(hu: String, en: String) = LocalizedText(hu, en)[language]
    val fields = BoardCode.decode(code)
    var open by remember { mutableStateOf(false) }
    // The board as it was before the last thing taken away, to put it back.
    var before by remember { mutableStateOf<String?>(null) }
    fun save(next: List<Field>) = onChange(BoardCode.encode(next))
    fun remove(next: List<Field>) {
        before = code
        save(next)
    }

    SectionCard(onClick = if (open) null else ({ open = true })) {
        val size = if (fields.isEmpty()) t("kész tábla", "ready-made") else "${fields.size} " + t("mező", "squares")
        BodyText(t("Saját tábla", "Your own board") + ": " + size)
        if (!open) {
            Caption(t("Koppints a szerkesztéshez", "Tap to edit"))
            return@SectionCard
        }
        fields.forEachIndexed { index, field ->
            FieldRow(index, field, language) { changed ->
                val next = fields.mapIndexedNotNull { at, old -> if (at == index) changed else old }
                if (changed == null) remove(next) else save(next)
            }
        }
        before?.let { board ->
            TextLink(t("Törlés visszavonása", "Undo delete"), {
                onChange(board)
                before = null
            }, icon = "arrow-counter-clockwise")
        }
        if (fields.size < BoardCode.MAX_FIELDS) {
            TextLink(t("Új mező", "Add a square"), { save(fields + Field(FieldKind.TASK)) }, icon = "plus")
        }
        if (fields.isEmpty()) {
            TextLink(t("Induljunk egy kész táblából", "Start from a ready-made board"), {
                save(presetBoard(SAMPLE, Random))
            }, icon = "path")
        } else {
            TextLink(t("Saját tábla törlése", "Clear the board"), { remove(emptyList()) }, icon = "trash")
        }
    }
}

/** One square: its kind, its number or dare, and a button that removes it ([onChange] with null). */
@Composable
private fun FieldRow(index: Int, field: Field, language: Language, onChange: (Field?) -> Unit) {
    var menu by remember { mutableStateOf(false) }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.small)) {
        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(Spacing.small)) {
            Chip(
                "${index + 1}. ${field.kind.title[language]}",
                onClick = { menu = !menu },
                selected = menu,
                accent = Accents.orange,
                icon = field.kind.icon,
            )
            if (field.kind.amount) {
                Chip("× ${field.amount}", onClick = {
                    onChange(field.copy(amount = field.amount % BoardCode.MAX_AMOUNT + 1))
                })
            }
        }
        RoundIconButton("x", LocalizedText("Mező törlése", "Delete the square")[language], { onChange(null) })
    }
    if (menu) {
        ChipRow {
            FieldKind.entries.forEach { kind ->
                Chip(kind.title[language], onClick = {
                    menu = false
                    onChange(field.copy(kind = kind))
                }, selected = kind == field.kind, accent = Accents.orange, icon = kind.icon)
            }
        }
    }
    if (field.kind == FieldKind.TASK) {
        TextInput(
            field.words,
            { onChange(field.copy(words = it.replace(";", ",").take(BoardCode.MAX_WORDS))) },
            label = LocalizedText("A feladat", "The dare")[language],
        )
    }
}
