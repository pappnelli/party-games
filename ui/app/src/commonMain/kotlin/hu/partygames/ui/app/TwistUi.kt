package hu.partygames.ui.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import hu.partygames.core.content.LocalizedText
import hu.partygames.core.model.Language
import hu.partygames.core.net.ClientMessage
import hu.partygames.core.net.ServerMessage
import hu.partygames.ui.app.twists.Twist
import hu.partygames.ui.app.twists.TwistTable
import hu.partygames.ui.app.twists.Twists
import hu.partygames.ui.designsystem.BigButton
import hu.partygames.ui.designsystem.LinkRow
import hu.partygames.ui.designsystem.LocalPartyType
import hu.partygames.ui.designsystem.Palette
import hu.partygames.ui.designsystem.PartyDialog
import hu.partygames.ui.designsystem.PartyIcon
import hu.partygames.ui.designsystem.SectionCard
import hu.partygames.ui.designsystem.Segmented
import hu.partygames.ui.designsystem.Spacing
import hu.partygames.ui.designsystem.TextLink
import hu.partygames.ui.designsystem.ToggleCard

/** The twists of the game on screen; null outside a game. */
val LocalTwists = staticCompositionLocalOf<TwistTable?> { null }

private const val ON = HouseRules.ON
private const val SHUFFLE = "shuffle"

/** Kept among the house rules under a key of its own, so it is saved with them but never reaches a game. */
private fun store(game: String) = HouseRules.twistKey(game)

internal fun HouseRules.twists(game: String): List<Twist> {
    val keys = text(store(game), ON).split(',').toSet()
    return Twists.of(game).filter { it.key in keys }
}

private fun HouseRules.choose(game: String, twists: List<Twist>) =
    setText(store(game), ON, twists.joinToString(",") { it.key })

private fun HouseRules.shuffled(game: String) = numbersOf(store(game))[SHUFFLE] == 1

@Composable
internal fun rememberTwists(controller: AppController, game: String): TwistTable = remember(game) {
    TwistTable(controller.houseRules.twists(game), controller.houseRules.shuffled(game))
}

/** Choosing the twists before a game, on a sheet of their own. The basic rules are the default. */
@Composable
internal fun TwistPicker(controller: AppController, game: String) {
    if (Twists.of(game).isEmpty()) return
    val language = controller.language
    fun t(hu: String, en: String) = LocalizedText(hu, en)[language]
    val chosen = controller.houseRules.twists(game)
    var open by remember(game) { mutableStateOf(false) }
    val value = when (chosen.size) {
        0 -> t("Kérsz extrát?", "Add extras?")
        1 -> chosen.first().name[language]
        else -> t("${chosen.size} bekapcsolva", "${chosen.size} switched on")
    }
    LinkRow(t("Csavarok", "Twists"), { open = true }, value)
    if (open) TwistSheet(controller.houseRules, game, language) { open = false }
}

@Composable
private fun TwistSheet(rules: HouseRules, game: String, language: Language, onClose: () -> Unit) {
    fun t(hu: String, en: String) = LocalizedText(hu, en)[language]
    val chosen = rules.twists(game)
    PartyDialog(onDismiss = onClose, title = t("Csavarok", "Twists")) {
        Column {
            Twists.of(game).forEach { twist ->
                val on = twist in chosen
                val flip = { _: Boolean -> rules.choose(game, if (on) chosen - twist else chosen + twist) }
                ToggleCard(twist.name[language], on, flip, twist.text[language])
            }
        }
        if (chosen.size > 1) {
            val ways = listOf(t("Mind egyszerre", "All at once"), t("Körönként egy", "One per round"))
            Segmented(ways, if (rules.shuffled(game)) 1 else 0) { rules.set(store(game), SHUFFLE, it) }
        } else {
            TextLink(t("Meglepetés körönként", "Surprise each round"), icon = "shuffle", onClick = {
                rules.choose(game, Twists.of(game))
                rules.set(store(game), SHUFFLE, 1)
            })
        }
        BigButton(t("Kész", "Done"), onClick = onClose)
    }
}

/** An icon and the words it stands for. */
@Composable
private fun Named(icon: String, words: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.small), verticalAlignment = Alignment.CenterVertically) {
        PartyIcon(icon, size = 20.dp)
        Text(words, style = LocalPartyType.current.titleM.copy(fontSize = 17.sp))
    }
}

/**
 * The twists in force, above the game.
 *
 * @param moment changes with every round or turn; a shuffled table then draws the next twist.
 */
@Composable
internal fun TwistBar(table: TwistTable?, moment: String, say: (LocalizedText) -> String) {
    if (table == null || table.chosen.isEmpty()) return
    LaunchedEffect(table, moment) { table.at(moment) }
    val another = table::redraw.takeIf { table.shuffle && table.chosen.size > 1 }
    InForce(table.inForce, say, another)
}

@Composable
private fun InForce(twists: List<Twist>, say: (LocalizedText) -> String, another: (() -> Unit)? = null) {
    if (twists.isEmpty()) return
    SectionCard {
        twists.forEach { twist ->
            Named(twist.kind.icon, say(twist.name))
            Text(say(twist.text), style = LocalPartyType.current.bodyM, color = Palette.tx2)
        }
        if (another != null) {
            TextLink(say(LocalizedText("Másikat!", "Another!")), onClick = another, icon = "shuffle")
        }
    }
}

/**
 * The twists of a room. The host's device draws them and tells the server; the others, and the TV, show what it
 * told.
 */
@Composable
internal fun RoomTwists(
    controller: AppController,
    room: ServerMessage.Room,
    moment: String,
    say: (LocalizedText) -> String,
) {
    val game = room.game?.game ?: return
    val table = rememberTwists(controller, game)
    if (!room.host) {
        InForce(Twists.of(game).filter { it.key in room.twists }, say)
        return
    }
    TwistBar(table, moment, say)
    val keys = table.inForce.map { it.key }
    val client = controller.online.client
    LaunchedEffect(keys, room.twists) {
        if (keys != room.twists && client.state.value.welcome?.relaysTwists == true) {
            client.send(ClientMessage.Twists(game, keys))
        }
    }
}
