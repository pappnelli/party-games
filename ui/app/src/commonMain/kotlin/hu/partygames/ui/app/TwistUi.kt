package hu.partygames.ui.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import hu.partygames.core.content.LocalizedText
import hu.partygames.core.net.ClientMessage
import hu.partygames.core.net.ServerMessage
import hu.partygames.ui.app.twists.Twist
import hu.partygames.ui.app.twists.TwistKind
import hu.partygames.ui.app.twists.TwistTable
import hu.partygames.ui.app.twists.Twists
import hu.partygames.ui.designsystem.Accent
import hu.partygames.ui.designsystem.Accents
import hu.partygames.ui.designsystem.Chip
import hu.partygames.ui.designsystem.IconGrad
import hu.partygames.ui.designsystem.LocalPartyType
import hu.partygames.ui.designsystem.Palette
import hu.partygames.ui.designsystem.PartyIcon
import hu.partygames.ui.designsystem.SectionCard
import hu.partygames.ui.designsystem.Spacing
import hu.partygames.ui.designsystem.TextLink
import hu.partygames.ui.designsystem.gradOf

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

/** Choosing the twists before a game; folded until tapped. The basic rules are the default. */
@Composable
internal fun TwistPicker(controller: AppController, game: String) {
    val all = Twists.of(game)
    if (all.isEmpty()) return
    val language = controller.language
    fun t(hu: String, en: String) = LocalizedText(hu, en)[language]
    val rules = controller.houseRules
    val chosen = rules.twists(game)
    var open by remember(game) { mutableStateOf(false) }

    SectionCard(onClick = { open = !open }) {
        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Named("mask-happy", IconGrad.VIOLET, t("Csavarok", "Twists"), LocalPartyType.current.titleM)
            if (chosen.isEmpty()) Text(t("Kérsz extrát?", "Add extras?"), color = Palette.tx2)
        }
        chosen.forEach { Named(it.kind.icon, gradOf(it.kind.accent), it.name[language]) }
    }
    if (!open) return

    Chip(t("Alapszabály", "Basic rules"), selected = chosen.isEmpty(), onClick = { rules.choose(game, emptyList()) })
    Chip(t("Meglepetés körönként", "Surprise each round"), icon = "shuffle", onClick = {
        rules.choose(game, all)
        rules.set(store(game), SHUFFLE, 1)
    })
    all.forEach { twist ->
        val on = twist in chosen
        SectionCard(
            accent = if (on) twist.kind.accent.glow else null,
            onClick = { rules.choose(game, if (on) chosen - twist else chosen + twist) },
        ) {
            val title = "${twist.name[language]} · ${twist.kind.label[language]}"
            Named(if (on) "check-circle" else twist.kind.icon, gradOf(twist.kind.accent), title)
            Text(twist.text[language])
        }
    }
    if (chosen.size > 1) {
        val shuffle = rules.shuffled(game)
        Chip(t("Mind egyszerre", "All at once"), selected = !shuffle, onClick = {
            rules.set(store(game), SHUFFLE, 0)
        })
        Chip(t("Körönként egy", "One per round"), selected = shuffle, onClick = {
            rules.set(store(game), SHUFFLE, 1)
        })
    }
}

private val TwistKind.accent: Accent
    get() = when (this) {
        TwistKind.PARTY -> Accents.pink
        TwistKind.TALK -> Accents.teal
        TwistKind.FUNNY -> Accents.yellow
        TwistKind.FLIP -> Accents.violet
        TwistKind.THRILL -> Accents.orange
    }

/** An icon and the words it stands for. */
@Composable
private fun Named(icon: String, grad: IconGrad, words: String, style: TextStyle = LocalPartyType.current.label) {
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.small), verticalAlignment = Alignment.CenterVertically) {
        PartyIcon(icon, grad = grad, size = 20.dp)
        Text(words, style = style)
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
    SectionCard(accent = Accents.violet.glow) {
        twists.forEach { twist ->
            Named(twist.kind.icon, gradOf(twist.kind.accent), say(twist.name))
            Text(say(twist.text))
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
