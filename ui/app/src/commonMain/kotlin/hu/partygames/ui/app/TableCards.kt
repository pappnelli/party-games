package hu.partygames.ui.app

import androidx.compose.runtime.Composable
import hu.partygames.core.content.LocalizedText
import hu.partygames.core.model.Language
import hu.partygames.core.model.Player
import hu.partygames.ui.designsystem.Accent
import hu.partygames.ui.designsystem.Accents
import hu.partygames.ui.designsystem.BodyText
import hu.partygames.ui.designsystem.Caption
import hu.partygames.ui.designsystem.SectionCard

/** The colour of the running game's family, for the screens many families share. */
@Composable
internal fun familyAccent(): Accent = when (LocalGame.current?.family) {
    GameFamily.QUICK, GameFamily.MUSIC, GameFamily.BOARD -> Accents.orange
    GameFamily.ROLES, GameFamily.SOCIAL -> Accents.violet
    GameFamily.SCALE, GameFamily.WRITING -> Accents.teal
    GameFamily.DRAWING -> Accents.yellow
    GameFamily.CARDS, GameFamily.COMPANION -> Accents.green
    else -> Accents.pink
}

/** The big card everyone looks at, in the colour of the running game. */
@Composable
internal fun TitleCard(players: List<Player>, main: Language, text: (Language) -> String) {
    val kicker = gameName(main, LocalizedText("most", "now")[main])
    DeckCard(players, main, kicker, accent = familyAccent(), text = text)
}

@Composable
internal fun Secret(lines: List<LocalizedText>, language: Language) {
    if (lines.isEmpty()) return
    val accent = familyAccent()
    SectionCard(accent = accent.glow) {
        Caption(LocalizedText("Csak te látod", "Only you see this")[language], accent.glow)
        lines.forEach {
            BodyText(it[language])
            BadCardButton(it, language)
        }
    }
}
