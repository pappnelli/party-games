package hu.partygames.ui.app

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import hu.partygames.core.content.LocalizedText
import hu.partygames.core.model.Player
import hu.partygames.ui.designsystem.BigButton
import hu.partygames.ui.designsystem.Heading
import hu.partygames.ui.designsystem.HudPart
import hu.partygames.ui.designsystem.LocalPartyType
import hu.partygames.ui.designsystem.NeonWord
import hu.partygames.ui.designsystem.Palette
import hu.partygames.ui.designsystem.PartyScreen
import hu.partygames.ui.designsystem.ScoreRow
import hu.partygames.ui.designsystem.TextLink

@Composable
internal fun ResultsScreen(controller: AppController) {
    val session = controller.running?.session ?: return
    val view by session.view.collectAsState()
    val board by session.scoreboard.collectAsState()
    val s = strings(controller.language)
    fun t(hu: String, en: String) = LocalizedText(hu, en)[controller.language]
    val ranking = view.players.sortedWith(
        compareByDescending<Player> { view.scores[it.id] ?: 0 }
            .thenBy { (board.sips[it.id] ?: 0) + (board.lostPoints[it.id] ?: 0) },
    )
    val champion = ranking.firstOrNull()?.takeIf { (view.scores[it.id] ?: 0) > 0 }

    PartyScreen(
        title = s.results,
        heading = Heading(
            subtitle = controller.game.name[controller.language],
            tag = "winner",
            hud = listOfNotNull(
                HudPart(t("vége", "over"), Palette.pink),
                HudPart("${view.players.size} ${t("játékos", "players")}"),
                champion?.let { HudPart("${t("bajnok", "champion")}: ${it.name}", Palette.gold) },
            ),
        ),
        bottomBar = {
            val evening = controller.evening
            if (evening.mixing) {
                BigButton("${s.next} (${evening.step}/${evening.plan.size})", icon = "dice-five", onClick = {
                    controller.playNextInMix()
                })
            } else {
                BigButton(s.playAgain, icon = "arrows-clockwise", onClick = { controller.startGame() })
            }
            TextLink(s.mainMenu, { controller.goTo(Screen.HOME) }, icon = "house")
        },
    ) {
        view.teamScore?.let { ScoreRow(1, s.together, "$it") }
        if (controller.evening.mixing) MixStandings(controller)
        champion?.let { Champion(it.name, t("az este bajnoka", "champion of the night")) }
        ranking.forEachIndexed { index, player ->
            val lost = board.lostPoints[player.id] ?: 0
            val note = if (lost > 0) "$lost ${s.pointsLost}" else "${board.sips[player.id] ?: 0} ${s.sips}"
            val score = view.scores[player.id]
            ScoreRow(
                place = index + 1,
                name = player.name,
                points = score?.toString().orEmpty(),
                leader = index == 0 && champion != null,
                note = note,
            )
        }
    }
}

@Composable
private fun Champion(name: String, label: String) {
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = LocalPartyType.current.subtitle, color = Palette.blush)
        NeonWord(name)
    }
}
