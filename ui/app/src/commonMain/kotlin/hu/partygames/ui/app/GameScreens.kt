package hu.partygames.ui.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import hu.partygames.games.neverhaveiever.NhieAction
import hu.partygames.ui.designsystem.BigButton
import hu.partygames.ui.designsystem.PartyScreen
import hu.partygames.ui.designsystem.SectionCard

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun NhieScreen(controller: AppController) {
    val session = controller.session ?: return
    val view by session.view.collectAsState()
    val thirsty by session.thirsty.collectAsState()
    val statement = view.statement ?: return
    val s = strings(controller.language)

    PartyScreen(
        title = "${s.round} ${view.round}/${view.totalRounds}",
        bottomBar = {
            BigButton(s.nextCard, onClick = { controller.send(NhieAction.FinishRound) })
            TextButton(onClick = { controller.send(NhieAction.SkipCard) }) { Text(s.skip) }
            TextButton(onClick = { controller.send(NhieAction.EndGame) }) { Text(s.finish) }
        },
    ) {
        Text("${s.reads}: ${view.reader.name}", color = MaterialTheme.colorScheme.secondary)
        // The shared screen shows the reader's language large and, for mixed groups, the other one below.
        val main = view.reader.language
        val others = view.players.map { it.language }.distinct() - main
        SectionCard {
            Text(
                statement[main],
                style = MaterialTheme.typography.headlineMedium,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            others.forEach { language ->
                Text(
                    statement[language],
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        Text(s.whoHasDone, style = MaterialTheme.typography.titleLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            view.players.forEach { player ->
                FilterChip(
                    selected = player.id in view.confessed,
                    onClick = { controller.send(NhieAction.ToggleConfessed(player.id)) },
                    label = { Text(player.name, style = MaterialTheme.typography.titleMedium) },
                )
            }
        }
        if (view.storyMode && view.confessed.isNotEmpty()) {
            Text(s.tellStory, color = MaterialTheme.colorScheme.tertiary)
        }
        view.players.filter { it.id in thirsty }.forEach {
            Text("💧 ${it.name}: ${strings(it.language).water}", color = MaterialTheme.colorScheme.secondary)
        }
    }
}

@Composable
internal fun ResultsScreen(controller: AppController) {
    val session = controller.session ?: return
    val view by session.view.collectAsState()
    val board by session.scoreboard.collectAsState()
    val s = strings(controller.language)

    PartyScreen(
        title = s.results,
        bottomBar = {
            BigButton(s.playAgain, onClick = { controller.startGame() })
            TextButton(onClick = { controller.goTo(Screen.HOME) }) { Text(s.mainMenu) }
        },
    ) {
        view.players
            .sortedByDescending { (board.sips[it.id] ?: 0) + (board.lostPoints[it.id] ?: 0) }
            .forEach { player ->
                SectionCard {
                    val lost = board.lostPoints[player.id] ?: 0
                    Text(player.name, style = MaterialTheme.typography.titleLarge)
                    Text(if (lost > 0) "$lost ${s.points}" else "${board.sips[player.id] ?: 0} ${s.sips}")
                }
            }
    }
}
