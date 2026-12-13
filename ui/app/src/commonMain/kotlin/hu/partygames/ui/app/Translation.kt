package hu.partygames.ui.app

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import hu.partygames.core.content.LocalizedText
import hu.partygames.core.model.Language
import hu.partygames.games.online.table.TypedText
import hu.partygames.ui.designsystem.SectionCard

/**
 * A button under a screen that shows what somebody typed in another language, and the translations once
 * it is pressed. Nothing where the device cannot translate, or everything is in [reader]'s language.
 */
@Composable
internal fun Translations(typed: List<TypedText>, reader: Language) {
    val translator = LocalPlatform.current.translator
    val foreign = typed.filter { it.language != reader }
    if (translator == null || foreign.isEmpty()) return
    var open by remember(reader) { mutableStateOf(false) }
    if (open) {
        SectionCard {
            foreign.forEach { Translated(translator, it, reader) }
            Note("Google ML Kit")
        }
    } else {
        SecondaryButton(LocalizedText("🌐 Fordítás", "🌐 Translate")[reader]) { open = true }
    }
}

@Composable
private fun Translated(translator: Translator, typed: TypedText, reader: Language) {
    // Empty until the answer is in: the first one of a language waits for its download.
    val translation by produceState("", typed, reader) {
        value = translator.translate(typed.text, typed.language, reader)
            ?: LocalizedText(
                "Nem sikerült. Az első alkalomhoz internet kell.",
                "That did not work. The first time needs the internet.",
            )[reader]
    }
    Note(typed.text)
    Text(
        translation.ifEmpty {
            LocalizedText(
                "Fordítás… (először letölti a nyelvet, kb. 30 MB)",
                "Translating… (the language is downloaded first, about 30 MB)",
            )[reader]
        },
        style = MaterialTheme.typography.titleMedium,
    )
}
