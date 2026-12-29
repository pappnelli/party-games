package hu.partygames.ui.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import hu.partygames.core.content.LocalizedText
import hu.partygames.core.model.Language
import hu.partygames.core.model.Player
import hu.partygames.ui.designsystem.BigButton
import hu.partygames.ui.designsystem.BigTitle
import hu.partygames.ui.designsystem.BodyText
import hu.partygames.ui.designsystem.Heading
import hu.partygames.ui.designsystem.Palette
import hu.partygames.ui.designsystem.PartyScreen
import hu.partygames.ui.designsystem.ScoreRow
import hu.partygames.ui.designsystem.SettingGroup
import hu.partygames.ui.designsystem.Spacing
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

    val platform = LocalPlatform.current
    LaunchedEffect(champion?.id) { if (champion != null) platform.cue(Cue.WIN) }

    PartyScreen(
        title = controller.game.name[controller.language],
        heading = Heading(code = t("Vége", "Over"), small = true, low = true),
        bottomBar = {
            val evening = controller.evening
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                if (!evening.mixing) {
                    TextLink(t("Állás", "Standings"), { controller.goTo(Screen.AWARDS) }, icon = "trophy")
                    TextLink(t("Mi jöjjön?", "What next?"), { controller.goTo(Screen.NEXT) }, icon = "magic-wand")
                }
                TextLink(t("Főoldal", "Main menu"), { controller.goTo(Screen.HOME) }, icon = "house")
            }
            if (evening.mixing) {
                BigButton("${s.next} (${evening.step}/${evening.plan.size})", onClick = { controller.playNextInMix() })
            } else {
                BigButton(t("Még egyszer", "Once more"), icon = "arrows-clockwise", onClick = {
                    controller.tastes.again(controller.game.id)
                    controller.startGame()
                })
            }
        },
    ) {
        view.teamScore?.let { TeamScore(it, controller.language) }
        if (controller.evening.mixing) MixStandings(controller)
        val standings = @Composable {
            champion?.let {
                Column {
                    BodyText(t("A győztes", "The winner"))
                    BigTitle(it.name, 90, it.light)
                }
            }
            SettingGroup {
                ranking.forEachIndexed { index, player ->
                    val lost = board.lostPoints[player.id] ?: 0
                    ScoreRow(
                        place = index + 1,
                        name = player.name,
                        points = view.scores[player.id]?.toString().orEmpty(),
                        light = player.light,
                        leader = index == 0 && champion != null,
                        note = if (lost > 0) "$lost ${s.pointsLost}" else "${board.sips[player.id] ?: 0} ${s.sips}",
                    )
                }
            }
        }
        val trivia = @Composable { NightTrivia(controller) }
        // A wide browser has room for the awards of the evening beside the ranking.
        if (LocalShelf.current.columns > 1) {
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.large)) {
                Column(Modifier.weight(3f), verticalArrangement = Arrangement.spacedBy(Spacing.medium)) { standings() }
                Column(Modifier.weight(2f), verticalArrangement = Arrangement.spacedBy(Spacing.medium)) {
                    AwardSummary(controller)
                    trivia()
                }
            }
        } else {
            standings()
            trivia()
        }
    }
}

/** What the whole table gathered together. */
@Composable
private fun TeamScore(score: Int, language: Language) {
    fun t(hu: String, en: String) = LocalizedText(hu, en)[language]
    Column {
        BodyText(t("Együtt gyűjtöttetek", "Together you gathered"))
        BigTitle(t("$score pont", plural(score, "point")), 84, Palette.pink)
    }
}
