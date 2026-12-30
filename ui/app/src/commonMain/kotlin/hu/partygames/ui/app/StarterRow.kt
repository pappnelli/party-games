package hu.partygames.ui.app

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import hu.partygames.core.content.LocalizedText
import hu.partygames.core.model.Player
import hu.partygames.ui.designsystem.Caption
import hu.partygames.ui.designsystem.LinkRow
import hu.partygames.ui.designsystem.PersonLight
import hu.partygames.ui.designsystem.TextLink

/** Everybody's light in one line that scrolls sideways; tapping the lit one leaves the choice to the app. */
@Composable
internal fun StarterRow(label: String, players: List<Player>, chosen: String?, onChoose: (String?) -> Unit) {
    if (players.isEmpty()) return
    PeopleRow(label, players, { it.name == chosen }) { onChoose(it.name.takeUnless { name -> name == chosen }) }
}

/** People side by side under a label, each with their own light; the row slides when they are many. */
@Composable
internal fun PeopleRow(
    label: String,
    people: List<Player>,
    lit: (Player) -> Boolean,
    light: (Player) -> Color = { it.light },
    onTap: (Player) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Caption(label)
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val wide = maxOf(maxWidth / people.size, NARROWEST)
            Row(Modifier.horizontalScroll(rememberScrollState())) {
                people.forEach { PersonLight(it.name, light(it), lit(it), Modifier.width(wide), 46.dp) { onTap(it) } }
            }
        }
    }
}

/** Who is in this game. Closed it takes one line; open, a tap leaves somebody out until the next game. */
@Composable
internal fun WhoPlays(controller: AppController) {
    fun t(hu: String, en: String) = LocalizedText(hu, en)[controller.language]
    val company = controller.company
    val players = controller.players
    // When the number is wrong the row opens by itself: this is where it can be put right.
    var open by remember { mutableStateOf(!controller.enoughPlayers) }
    val left = company.filterNot { it in players }
    val value = when {
        left.isEmpty() -> t("mindenki", "everybody")
        left.size > 2 -> t("${players.size} fő", "${players.size} of you")
        else -> left.joinToString { it.name } + t(" kimarad", " sitting out")
    }
    LinkRow(t("Kik játszanak?", "Who plays?"), { open = !open }, value)
    if (!open) return
    PeopleRow(t("Koppints arra, aki most kimarad.", "Tap whoever sits this one out."), company, { it in players }) {
        controller.toggleResting(it.name)
    }
    TextLink(t("Valaki még jött", "Somebody joined"), { controller.goTo(Screen.PARTY) }, icon = "user-plus")
}

private fun AppController.toggleResting(name: String) {
    listOf(own, online.guests).forEach { people ->
        val at = people.indexOfFirst { it.name.trim() == name }
        if (at >= 0) people[at] = people[at].copy(resting = !people[at].resting)
    }
}

private val NARROWEST = 76.dp
