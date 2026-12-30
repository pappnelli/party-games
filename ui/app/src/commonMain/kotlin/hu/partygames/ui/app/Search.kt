package hu.partygames.ui.app

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import hu.partygames.core.content.LocalizedText
import hu.partygames.core.model.Language
import hu.partygames.games.online.OnlineGame
import hu.partygames.ui.designsystem.Field
import hu.partygames.ui.designsystem.LocalPartyType
import hu.partygames.ui.designsystem.Palette
import hu.partygames.ui.designsystem.PartyDialog
import hu.partygames.ui.designsystem.TextLink

private const val ACCENTED = "áéíóöőúüű"
private const val PLAIN = "aeiooouuu"

private fun String.folded() = lowercase().map { PLAIN.getOrNull(ACCENTED.indexOf(it)) ?: it }.joinToString("")

/** Whether the words typed are in the game's name, description or family, with or without accents. */
internal fun matches(game: GameEntry<*, *, *>, typed: String, language: Language): Boolean {
    val text = listOf(game.name[language], game.summary[language], game.family.title[language])
        .joinToString(" ").folded()
    return typed.trim().folded().split(' ').all { it in text }
}

internal fun matches(game: OnlineGame, typed: String, language: Language): Boolean {
    val text = "${game.name[language]} ${hookOf(game.id)[language]}".folded()
    return typed.trim().folded().split(' ').all { it in text }
}

@Composable
internal fun SearchField(value: String, onChange: (String) -> Unit, controller: AppController) {
    val focus = remember { FocusRequester() }
    val asked = controller.keys.searchAsked
    LaunchedEffect(asked) { if (asked > 0) focus.requestFocus() }
    val hint = LocalizedText("Keress játékot vagy hangulatot", "Search for a game or a mood")[controller.language]
    val box = Modifier.focusRequester(focus).onFocusChanged { controller.keys.typing = it.hasFocus }
    // Leaving the page takes the box away without telling it that it lost the cursor.
    DisposableEffect(Unit) { onDispose { controller.keys.typing = false } }
    Field(value, onChange, box, placeholder = hint)
}

@Composable
internal fun KeyHelp(controller: AppController) {
    if (!controller.keys.help) return
    val language = controller.language
    fun t(hu: String, en: String) = LocalizedText(hu, en)[language]
    val close = { controller.keys.help = false }
    PartyDialog(onDismiss = close, title = t("Billentyűk", "Keys")) {
        listOf(
            "/" to t("keresés", "search"),
            "?" to t("ez a súgó", "this help"),
            "Tab" to t("lépés a következőre", "move to the next one"),
            "Enter" to t("kiválasztás", "choose"),
        ).forEach { (key, what) ->
            Text("$key  ·  $what", style = LocalPartyType.current.bodyL, color = Palette.tx)
        }
        TextLink(t("Bezárás", "Close"), close, icon = "x-circle")
    }
}
