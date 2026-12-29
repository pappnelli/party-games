package hu.partygames.ui.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import hu.partygames.core.content.LocalizedText
import hu.partygames.core.model.Language
import hu.partygames.core.model.Player
import hu.partygames.ui.designsystem.BigCard
import hu.partygames.ui.designsystem.BodyText
import hu.partygames.ui.designsystem.Heading
import hu.partygames.ui.designsystem.IconGrad
import hu.partygames.ui.designsystem.LocalPartyType
import hu.partygames.ui.designsystem.Palette
import hu.partygames.ui.designsystem.PartyIcon
import hu.partygames.ui.designsystem.Spacing
import hu.partygames.ui.designsystem.TextLink

/** The name of the running game, for its header; [fallback] where no game is known. */
@Composable
internal fun gameName(language: Language, fallback: String): String = LocalGame.current?.name?.get(language) ?: fallback

/** The header of a game: what happens now and how far it got. */
internal fun deckHeading(subtitle: String?, count: String) = Heading(subtitle = subtitle, code = count.ifEmpty { null })

/** The big card of a question game, with the table's other languages under the main text. */
@Composable
internal fun DeckCard(
    players: List<Player>,
    main: Language,
    kicker: String,
    corner: String? = null,
    /** Where [text] is only a part of the card. */
    card: LocalizedText? = null,
    text: (Language) -> String,
) {
    val others = otherLanguages(players, main)
    // What a player typed is the same in every language and is shown once.
    val more = others.map(text).distinct().filterNot { it == text(main) }
    val languages = (listOf(main) + others).joinToString(" / ") { it.name }
    val shown = card ?: LocalizedText(text(Language.HU), text(Language.EN))
    val markable = LocalBadCards.current.find(shown.hu) != null
    val tools = @Composable { CardTools(shown, main) { label, icon, onClick -> TextLink(label, onClick, icon = icon) } }
    BigCard(
        text(main),
        other = more.joinToString("\n").ifEmpty { null },
        kicker = kicker,
        corner = corner ?: languages.takeIf { more.isNotEmpty() },
        tools = tools.takeIf { markable },
    )
}

/** Who has a part in this round, on a centred line with its sign. */
@Composable
internal fun RoleLine(icon: String, text: String, grad: IconGrad = IconGrad.PINK) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Spacing.small, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PartyIcon(icon, grad = grad, size = 20.dp)
        val style = LocalPartyType.current.bodyL.copy(fontWeight = FontWeight.Bold)
        Text(text, style = style, color = Palette.tx)
    }
}

/** The explanations of the role games stand in the middle, under their signs. */
@Composable
internal fun Centered(text: String) {
    BodyText(text, Modifier.fillMaxWidth(), TextAlign.Center)
}

/** Stands something narrow, a playing card for one, in the middle. */
@Composable
internal fun CardSpot(content: @Composable () -> Unit) {
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { content() }
}
