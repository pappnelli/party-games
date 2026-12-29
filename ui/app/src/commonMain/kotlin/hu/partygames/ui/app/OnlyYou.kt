package hu.partygames.ui.app

import androidx.compose.runtime.Composable
import hu.partygames.core.content.LocalizedText
import hu.partygames.core.model.Language
import hu.partygames.core.model.Player
import hu.partygames.ui.designsystem.SecretSign

/** Above a secret on a phone that goes round: it names the only one who may look. */
@Composable
internal fun OnlyFor(reader: Player) {
    SecretSign(reader.t("Csak ${reader.name} nézze!", "Only ${reader.name} may look!"))
}

/** Above a secret on one's own phone. */
@Composable
internal fun OnlyYou(language: Language) {
    SecretSign(LocalizedText("Csak te nézd!", "For your eyes only!")[language])
}
