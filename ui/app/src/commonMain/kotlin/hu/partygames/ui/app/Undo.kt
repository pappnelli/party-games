package hu.partygames.ui.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import hu.partygames.core.content.LocalizedText
import hu.partygames.core.model.Language
import kotlinx.coroutines.delay

private const val UNDO_MS = 5_000L

/** What was just deleted or cleared, and how to put it back. Only the last one is kept. */
@Stable
class UndoState {
    class Offer(val what: String, val restore: () -> Unit)

    var offer by mutableStateOf<Offer?>(null)
        private set

    fun offer(what: String, restore: () -> Unit) {
        offer = Offer(what, restore)
    }

    fun take() {
        offer?.restore?.invoke()
        offer = null
    }

    fun drop() {
        offer = null
    }
}

val LocalUndo = staticCompositionLocalOf { UndoState() }

/** Removes [item] and offers to put it back where it was. */
internal fun <T> UndoState.remove(list: MutableList<T>, item: T, what: String) {
    val at = list.indexOf(item)
    if (at < 0) return
    list.removeAt(at)
    offer(what) { list.add(at.coerceAtMost(list.size), item) }
}

/** At the top, so that it never covers the buttons at the bottom of a screen. */
@Composable
internal fun UndoBar(state: UndoState, language: Language, modifier: Modifier = Modifier) {
    val offer = state.offer ?: return
    fun t(hu: String, en: String) = LocalizedText(hu, en)[language]
    LaunchedEffect(offer) {
        delay(UNDO_MS)
        state.drop()
    }
    Surface(
        modifier = modifier.statusBarsPadding().padding(12.dp).fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.inverseSurface,
        contentColor = MaterialTheme.colorScheme.inverseOnSurface,
    ) {
        Row(
            Modifier.padding(start = 16.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text("${t("Törölve", "Deleted")}: ${offer.what}", Modifier.weight(1f), maxLines = 1)
            TextButton(onClick = state::take) {
                Text(t("Visszavonom", "Undo"), color = MaterialTheme.colorScheme.inversePrimary)
            }
        }
    }
}
