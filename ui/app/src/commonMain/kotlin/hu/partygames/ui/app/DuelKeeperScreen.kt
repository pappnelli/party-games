package hu.partygames.ui.app

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import hu.partygames.core.model.Player
import hu.partygames.games.online.table.DuelKeeperAction
import hu.partygames.games.online.table.DuelKeeperView
import hu.partygames.ui.designsystem.BigButton
import hu.partygames.ui.designsystem.SectionCard

@Composable
internal fun DuelKeeperScreen(play: Play<DuelKeeperAction, DuelKeeperView>) {
    val view = play.view
    GameFrame(play = play, title = play.t("Párbaj kísérő", "Showdown companion"), end = DuelKeeperAction.End) {
        val peeker = view.peeker
        if (peeker == null) Fight(play) else Deal(play, peeker)
    }
}

/** The phone goes round and everybody looks at their own side. */
@Composable
private fun Deal(play: Play<DuelKeeperAction, DuelKeeperView>, peeker: Player) {
    val role = play.view.secret
    if (role == null) {
        HandOver(peeker) { play.send(DuelKeeperAction.Peek) }
        return
    }
    val language = peeker.language
    Headline(role.label[language])
    Note(role.goal[language])
    BigButton(text("Láttam, elrejtem", "Got it, hide")[language], onClick = { play.send(DuelKeeperAction.Hide) })
}

@Composable
private fun Fight(play: Play<DuelKeeperAction, DuelKeeperView>) {
    val view = play.view
    if (view.winners.isEmpty()) {
        Note(play.t("Sebnél −, gyógyulásnál +. A kapitány kezd.", "− when hit, + when healed. The captain starts."))
    } else {
        Headline("🏆 " + view.winners.joinToString { it.label[play.language] })
        Note(play.t("A „Játék vége” lezárja és kiosztja a pontot.", "“End game” closes it and gives the points."))
    }
    view.players.forEachIndexed { seat, player ->
        val life = view.lives[seat]
        val role = view.roles[seat]?.label?.get(play.language)
        SectionCard {
            Text(
                listOfNotNull(player.name, role).joinToString(" · "),
                style = MaterialTheme.typography.titleMedium,
            )
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    if (life > 0) "❤️ $life" else "💀",
                    Modifier.weight(1f),
                    style = MaterialTheme.typography.titleLarge,
                )
                OutlinedButton(onClick = { play.send(DuelKeeperAction.Hurt(player.id)) }) { Text("−") }
                OutlinedButton(onClick = { play.send(DuelKeeperAction.Heal(player.id)) }) { Text("+") }
            }
        }
    }
}
