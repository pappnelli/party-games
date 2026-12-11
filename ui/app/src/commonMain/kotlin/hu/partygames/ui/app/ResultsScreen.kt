package hu.partygames.ui.app

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import hu.partygames.core.model.Player
import hu.partygames.ui.designsystem.BigButton
import hu.partygames.ui.designsystem.PartyScreen
import hu.partygames.ui.designsystem.SectionCard

@Composable
internal fun ResultsScreen(controller: AppController) {
    val session = controller.running?.session ?: return
    val view by session.view.collectAsState()
    val board by session.scoreboard.collectAsState()
    val s = strings(controller.language)

    PartyScreen(
        title = s.results,
        bottomBar = {
            val evening = controller.evening
            if (evening.mixing) {
                BigButton("🎲 ${s.next} (${evening.step}/${evening.plan.size})", onClick = {
                    controller.playNextInMix()
                })
            } else {
                BigButton(s.playAgain, onClick = { controller.startGame() })
            }
            TextButton(onClick = { controller.goTo(Screen.HOME) }) { Text(s.mainMenu) }
        },
    ) {
        view.teamScore?.let { Text("${s.together}: $it ★", style = MaterialTheme.typography.headlineMedium) }
        if (controller.evening.mixing) MixStandings(controller)
        view.players
            .sortedWith(
                compareByDescending<Player> { view.scores[it.id] ?: 0 }
                    .thenBy { (board.sips[it.id] ?: 0) + (board.lostPoints[it.id] ?: 0) },
            )
            .forEach { player ->
                SectionCard {
                    Text(player.name, style = MaterialTheme.typography.titleLarge)
                    view.scores[player.id]?.let { Text("★ $it") }
                    val lost = board.lostPoints[player.id] ?: 0
                    Text(if (lost > 0) "$lost ${s.pointsLost}" else "${board.sips[player.id] ?: 0} ${s.sips}")
                }
            }
    }
}
