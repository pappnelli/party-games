package hu.partygames.ui.app

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import hu.partygames.core.content.LocalizedText
import hu.partygames.core.model.Language
import hu.partygames.games.online.table.ColourGrid
import hu.partygames.games.online.table.Task
import hu.partygames.ui.designsystem.Accents
import hu.partygames.ui.designsystem.FixedLetters
import hu.partygames.ui.designsystem.Glow
import hu.partygames.ui.designsystem.LocalPartyType
import hu.partygames.ui.designsystem.Palette
import hu.partygames.ui.designsystem.Radii
import hu.partygames.ui.designsystem.SectionCard
import hu.partygames.ui.designsystem.glow
import kotlinx.coroutines.delay

private const val FRAME_MILLIS = 16L
private const val HUE_CIRCLE = 360f

/** Saturation and brightness of the rows, from pale to dark. */
private val Shading = listOf(
    0.25f to 1f,
    0.45f to 1f,
    0.7f to 1f,
    1f to 1f,
    1f to 0.8f,
    1f to 0.6f,
    0.9f to 0.4f,
)

/** A cell has room for one name; several are told apart by their first letters. */
private fun short(names: String): String =
    if (", " in names) names.split(", ").joinToString(" ") { it.take(1) } else names

/** The colour grid; the target gets a white frame and chosen cells show who chose them. */
@Composable
internal fun ColourBoard(grid: ColourGrid, onPick: ((Int) -> Unit)? = null) = FixedLetters {
    repeat(grid.rows) { row ->
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            repeat(grid.columns) { column ->
                val index = row * grid.columns + column
                val (saturation, value) = Shading[row % Shading.size]
                val color = Color.hsv(column * HUE_CIRCLE / grid.columns, saturation, value)
                val framed = if (index == grid.target) Modifier.border(4.dp, Palette.tx) else Modifier
                val tappable = if (onPick != null) Modifier.clickable { onPick(index) } else Modifier
                Box(
                    Modifier.weight(1f).aspectRatio(1f).background(color).then(framed).then(tappable),
                    contentAlignment = Alignment.Center,
                ) {
                    val name = "${'A' + column}${row + 1}"
                    val text = grid.marks[index]?.let(::short) ?: name.takeIf { grid.labels || index == grid.target }
                    if (text != null) {
                        Text(
                            text,
                            fontSize = 11.sp,
                            lineHeight = 12.sp,
                            color = Palette.ink,
                            textAlign = TextAlign.Center,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.background(Palette.tx.copy(alpha = 0.75f)),
                        )
                    }
                }
            }
        }
    }
}

/** Turns green when the game's clock reaches [goAt]; pressing earlier counts as a false start. */
@Composable
internal fun Buzzer(goAt: Long, key: Any, language: Language, now: () -> Long, onPress: () -> Unit) {
    var go by remember(key) { mutableStateOf(false) }
    LaunchedEffect(key) {
        while (now() < goAt) delay(FRAME_MILLIS)
        go = true
    }
    val label = if (go) LocalizedText("MOST!", "NOW!") else LocalizedText("Várj…", "Wait…")
    val shape = Radii.large
    val look = if (go) {
        Modifier.glow(Palette.green, shape, Glow.SPOTLIGHT).background(Accents.green.brush, shape)
    } else {
        Modifier.background(Palette.surf, shape).border(2.dp, Palette.violet, shape)
    }
    Box(
        Modifier.fillMaxWidth().height(260.dp).then(look).clickable(role = Role.Button, onClick = onPress),
        contentAlignment = Alignment.Center,
    ) {
        Text(label[language], style = LocalPartyType.current.displayL, color = if (go) Palette.ink else Palette.tx)
    }
}

/** The own 4×4 card: tap a square, then name the person; requests from others come on top. */
@Composable
internal fun BingoCard(task: Task.Bingo, key: Any, language: Language, send: (List<String>) -> Unit) {
    fun t(hu: String, en: String) = LocalizedText(hu, en)[language]
    var open by remember(key) { mutableStateOf<Int?>(null) }
    task.requests.forEachIndexed { index, request ->
        SectionCard(accent = MaterialTheme.colorScheme.tertiary) {
            Text(request[language])
            SecondaryButton(t("Igen, igaz", "Yes, that's me")) { send(listOf("answer", "$index", "yes")) }
            SecondaryButton(t("Nem", "No")) { send(listOf("answer", "$index", "no")) }
        }
    }
    open?.let { cell ->
        SectionCard(accent = MaterialTheme.colorScheme.primary) {
            Text(task.cells[cell].text[language], style = MaterialTheme.typography.titleMedium)
            Note(t("Ki az?", "Who is it?"))
            task.people.forEachIndexed { person, name ->
                SecondaryButton(name) {
                    send(listOf("cell", "$cell", "$person"))
                    open = null
                }
            }
        }
    }
    task.cells.chunked(4).forEachIndexed { row, cells ->
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            cells.forEachIndexed { column, cell ->
                val index = row * 4 + column
                val color = when {
                    cell.signedBy != null -> MaterialTheme.colorScheme.primaryContainer
                    cell.asked != null -> MaterialTheme.colorScheme.tertiaryContainer
                    else -> MaterialTheme.colorScheme.surfaceVariant
                }
                val free = cell.signedBy == null && cell.asked == null
                Box(
                    Modifier.weight(1f).height(104.dp).background(color, MaterialTheme.shapes.small)
                        .clickable(enabled = free) { open = index }.padding(4.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    val who = cell.signedBy ?: cell.asked?.let { "$it?" }
                    // The whole text is shown large once the cell is tapped.
                    FixedLetters {
                        Text(
                            who ?: cell.text[language],
                            fontSize = 11.sp,
                            lineHeight = 13.sp,
                            textAlign = TextAlign.Center,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}
