package hu.partygames.ui.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AssistChip
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.OutlinedTextField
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
import hu.partygames.core.content.LocalizedText
import hu.partygames.core.model.Language
import hu.partygames.games.online.table.BoardCode
import hu.partygames.games.online.table.Field
import hu.partygames.games.online.table.FieldKind
import hu.partygames.games.online.table.presetBoard
import hu.partygames.ui.designsystem.SectionCard
import kotlin.random.Random

private const val SAMPLE = 20

/** Builds an own board square by square. An empty board means: use a ready-made one. */
@Composable
internal fun BoardEditor(code: String, language: Language, onChange: (String) -> Unit) {
    fun t(hu: String, en: String) = LocalizedText(hu, en)[language]
    val fields = BoardCode.decode(code)
    var open by remember { mutableStateOf(false) }
    fun save(next: List<Field>) = onChange(BoardCode.encode(next))
    val undo = LocalUndo.current

    SectionCard(onClick = if (open) null else ({ open = true })) {
        val size = if (fields.isEmpty()) t("kész tábla", "ready-made") else "${fields.size} " + t("mező", "squares")
        Text("✎ " + t("Saját tábla", "Your own board") + ": " + size)
        if (!open) return@SectionCard
        fields.forEachIndexed { index, field ->
            FieldRow(index, field, language) { changed ->
                if (changed == null) undo.offer("${index + 1}. ${field.kind.title[language]}") { onChange(code) }
                save(fields.mapIndexedNotNull { at, old -> if (at == index) changed else old })
            }
        }
        if (fields.size < BoardCode.MAX_FIELDS) {
            TextButton(onClick = { save(fields + Field(FieldKind.TASK)) }) { Text(t("+ Új mező", "+ Add a square")) }
        }
        if (fields.isEmpty()) {
            TextButton(onClick = { save(presetBoard(SAMPLE, Random)) }) {
                Text(t("Induljunk egy kész táblából", "Start from a ready-made board"))
            }
        } else {
            TextButton(onClick = {
                undo.offer(t("saját tábla", "your own board")) { onChange(code) }
                save(emptyList())
            }) { Text(t("Saját tábla törlése", "Clear the board")) }
        }
    }
}

/** One square: its kind, its number or dare, and a button that removes it ([onChange] with null). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FieldRow(index: Int, field: Field, language: Language, onChange: (Field?) -> Unit) {
    var menu by remember { mutableStateOf(false) }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FlowRow(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AssistChip(
                onClick = { menu = true },
                label = { Text("${index + 1}. ${field.kind.icon} ${field.kind.title[language]}") },
            )
            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                FieldKind.entries.forEach { kind ->
                    DropdownMenuItem(
                        text = { Text("${kind.icon} ${kind.title[language]}") },
                        onClick = {
                            menu = false
                            onChange(field.copy(kind = kind))
                        },
                    )
                }
            }
            if (field.kind.amount) {
                AssistChip(
                    onClick = { onChange(field.copy(amount = field.amount % BoardCode.MAX_AMOUNT + 1)) },
                    label = { Text("× ${field.amount}") },
                )
            }
        }
        TextButton(onClick = { onChange(null) }) { Text("✕") }
    }
    if (field.kind == FieldKind.TASK) {
        OutlinedTextField(
            value = field.words,
            onValueChange = { onChange(field.copy(words = it.replace(";", ",").take(BoardCode.MAX_WORDS))) },
            label = { Text(LocalizedText("A feladat", "The dare")[language]) },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
