package hu.partygames.ui.app

import androidx.compose.runtime.Composable
import hu.partygames.core.content.LocalizedText
import hu.partygames.core.model.Language
import hu.partygames.core.model.Player
import hu.partygames.core.model.PlayerId
import hu.partygames.core.net.ClientState
import hu.partygames.ui.designsystem.Accents
import hu.partygames.ui.designsystem.Caption
import hu.partygames.ui.designsystem.Chip
import hu.partygames.ui.designsystem.ChipRow
import hu.partygames.ui.designsystem.HudPart
import hu.partygames.ui.designsystem.Palette

/** The question of a writing game, in every language of those who read it. */
@Composable
internal fun Question(players: List<Player>, main: Language, corner: String, text: (Language) -> String) {
    val kicker = LocalizedText("kérdés", "question")[main]
    DeckCard(players, main, kicker, corner = corner, accent = Accents.teal, text = text)
}

/** Who has done their part, by name. */
@Composable
internal fun Progress(title: String, players: List<Player>, done: Set<PlayerId>) {
    Caption("$title · ${players.count { it.id in done }}/${players.size}")
    ChipRow {
        players.forEach { player ->
            val ready = player.id in done
            Chip(player.name, onClick = null, selected = ready, icon = if (ready) "check" else null)
        }
    }
}

/** On a TV: which room this is, for those who come late. */
internal fun roomPart(state: ClientState, language: Language) =
    HudPart("${LocalizedText("szoba", "room")[language]} ${state.welcome?.code.orEmpty()}", Palette.teal)
