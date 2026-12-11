package hu.partygames.ui.app

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import hu.partygames.core.content.LocalizedText
import hu.partygames.core.model.standings
import hu.partygames.ui.designsystem.BigButton
import hu.partygames.ui.designsystem.PartyScreen
import hu.partygames.ui.designsystem.SectionCard

/** The offered mix: which games, roughly how long, and a button to shuffle again. */
@Composable
internal fun MixScreen(controller: AppController) {
    val language = controller.language
    fun t(hu: String, en: String) = LocalizedText(hu, en)[language]
    val plan = controller.evening.plan
    val total = plan.sumOf { it.minutes }

    PartyScreen(
        title = "🎲 ${t("Buli-mix", "Party mix")} · ~$total ${t("perc", "min")}",
        bottomBar = {
            BigButton(strings(language).start, onClick = { controller.playNextInMix() })
            TextButton(onClick = { controller.offerMix() }) { Text(t("Keverd újra", "Shuffle again")) }
            TextButton(onClick = { controller.back() }) { Text(strings(language).back) }
        },
    ) {
        plan.forEachIndexed { index, candidate ->
            val game = controller.games.first { it.id == candidate.id }
            SectionCard(accent = game.family.color) {
                Text("${index + 1}. ${game.name[language]}", style = MaterialTheme.typography.titleLarge)
                Text("~${candidate.minutes} ${t("perc", "min")}")
            }
        }
    }
}

@Composable
internal fun MixStandings(controller: AppController) {
    val language = controller.language
    fun t(hu: String, en: String) = LocalizedText(hu, en)[language]
    val standings = controller.evening.mix.standings()
    if (standings.isEmpty()) return

    SectionCard {
        Text("🎲 ${t("A mix állása", "Mix standings")}", style = MaterialTheme.typography.titleMedium)
        standings.forEachIndexed { index, (name, record) ->
            val penalties = if (record.lostPoints > 0) {
                "−${record.lostPoints}"
            } else {
                "${record.sips} ${strings(language).sips}"
            }
            Text("${index + 1}. $name · ★ ${record.points} · $penalties")
        }
    }
}
