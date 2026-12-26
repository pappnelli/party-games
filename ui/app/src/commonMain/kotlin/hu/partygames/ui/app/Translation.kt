package hu.partygames.ui.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import hu.partygames.core.content.LocalizedText
import hu.partygames.core.model.Language
import hu.partygames.games.online.table.TypedText
import hu.partygames.ui.designsystem.BodyText
import hu.partygames.ui.designsystem.Caption
import hu.partygames.ui.designsystem.SectionCard
import hu.partygames.ui.designsystem.TextLink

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
        TextLink(LocalizedText("Fordítás", "Translate")[reader], { open = true }, icon = "translate")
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
    Caption(typed.text)
    BodyText(
        translation.ifEmpty {
            LocalizedText(
                "Fordítás… (először letölti a nyelvet, kb. 30 MB)",
                "Translating… (the language is downloaded first, about 30 MB)",
            )[reader]
        },
    )
}
