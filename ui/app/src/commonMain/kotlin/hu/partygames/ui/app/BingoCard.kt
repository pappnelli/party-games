package hu.partygames.ui.app

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import hu.partygames.core.content.LocalizedText
import hu.partygames.core.model.Language
import hu.partygames.games.online.table.Task
import hu.partygames.ui.designsystem.BigButton
import hu.partygames.ui.designsystem.BodyText
import hu.partygames.ui.designsystem.FixedLetters
import hu.partygames.ui.designsystem.IconGrad
import hu.partygames.ui.designsystem.LocalPartyType
import hu.partygames.ui.designsystem.Palette
import hu.partygames.ui.designsystem.PartyIcon
import hu.partygames.ui.designsystem.Radii
import hu.partygames.ui.designsystem.SectionCard
import hu.partygames.ui.designsystem.SectionTitle
import hu.partygames.ui.designsystem.Spacing
import hu.partygames.ui.designsystem.VoteButton

private const val SIDE = 4

/** The own 4×4 card: tap a square, then name the person; requests from others come on top. */
@Composable
internal fun BingoCard(task: Task.Bingo, key: Any, language: Language, send: (List<String>) -> Unit) {
    fun t(hu: String, en: String) = LocalizedText(hu, en)[language]
    var open by remember(key) { mutableStateOf<Int?>(null) }
    task.requests.forEachIndexed { index, request ->
        SectionCard(accent = Palette.violet) {
            BodyText(request[language])
            BigButton(t("Igen, igaz", "Yes, that's me"), onClick = { send(listOf("answer", "$index", "yes")) })
            SecondaryButton(t("Nem", "No")) { send(listOf("answer", "$index", "no")) }
        }
    }
    open?.let { cell ->
        SectionCard(accent = Palette.teal) {
            SectionTitle(task.cells[cell].text[language])
            Note(t("Ki az?", "Who is it?"))
            task.people.forEachIndexed { person, name ->
                VoteButton(name, onClick = {
                    send(listOf("cell", "$cell", "$person"))
                    open = null
                })
            }
        }
    }
    task.cells.chunked(SIDE).forEachIndexed { row, cells ->
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.small)) {
            cells.forEachIndexed { column, cell ->
                val index = row * SIDE + column
                val free = cell.signedBy == null && cell.asked == null
                val who = cell.signedBy ?: cell.asked?.let { "$it?" }
                BingoSquare(
                    who ?: cell.text[language],
                    signed = cell.signedBy != null,
                    asked = cell.asked != null,
                    chosen = open == index,
                    onClick = if (free) ({ open = index }) else null,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

/** A signed square is teal with a tick, one waiting for its answer violet. */
@Composable
private fun BingoSquare(
    text: String,
    signed: Boolean,
    asked: Boolean,
    chosen: Boolean,
    onClick: (() -> Unit)?,
    modifier: Modifier,
) {
    val edge = when {
        signed || chosen -> Palette.teal
        asked -> Palette.violet
        else -> Palette.line2
    }
    val fill = when {
        signed -> Palette.teal.copy(alpha = 0.18f)
        asked -> Palette.violet.copy(alpha = 0.18f)
        else -> Palette.surf
    }
    val tap = if (onClick == null) Modifier else Modifier.clickable(role = Role.Button, onClick = onClick)
    Box(
        modifier.height(104.dp).background(fill, Radii.field).border(1.5.dp, edge, Radii.field)
            .then(tap).padding(4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            if (signed) PartyIcon("check-circle", grad = IconGrad.TEAL, size = 18.dp)
            // The whole text is shown large once the square is tapped.
            FixedLetters {
                Text(
                    text,
                    style = LocalPartyType.current.bodyM.copy(fontSize = 11.sp, lineHeight = 13.sp),
                    color = Palette.tx,
                    textAlign = TextAlign.Center,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
