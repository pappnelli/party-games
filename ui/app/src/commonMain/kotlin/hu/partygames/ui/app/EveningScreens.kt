package hu.partygames.ui.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AssistChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import hu.partygames.core.content.LocalizedText
import hu.partygames.core.model.Award
import hu.partygames.core.model.AwardKind
import hu.partygames.core.model.Language
import hu.partygames.core.model.awards
import hu.partygames.ui.designsystem.BigButton
import hu.partygames.ui.designsystem.PartyScreen
import hu.partygames.ui.designsystem.SectionCard

private fun Award.title(language: Language): String = when (kind) {
    AwardKind.CHAMPION -> LocalizedText("🏆 Az este bajnoka", "🏆 Champion of the night")
    AwardKind.THIRSTIEST -> LocalizedText("🍻 A legszomjasabb", "🍻 The thirstiest")
    AwardKind.CLEAR_HEAD -> LocalizedText("🧠 A tiszta fejű", "🧠 The clear head")
    AwardKind.UNLUCKY -> LocalizedText("🍀 A legpechesebb", "🍀 The unluckiest")
    AwardKind.REGULAR -> LocalizedText("🎲 A legkitartóbb", "🎲 The most dedicated")
}[language]

private fun Award.detail(language: Language): String = when (kind) {
    AwardKind.CHAMPION -> LocalizedText("$value pont", "$value points")
    AwardKind.THIRSTIEST, AwardKind.CLEAR_HEAD -> LocalizedText("$value korty", "$value sips")
    AwardKind.UNLUCKY -> LocalizedText("$value elveszített pont", "$value points lost")
    AwardKind.REGULAR -> LocalizedText("$value játék", "$value games")
}[language]

@Composable
internal fun AwardsScreen(controller: AppController) {
    val language = controller.language
    val s = strings(language)
    fun t(hu: String, en: String) = LocalizedText(hu, en)[language]
    val awards = controller.evening.night.awards()
    val platform = LocalPlatform.current

    PartyScreen(
        title = t("Díjátadó", "Awards"),
        bottomBar = {
            if (awards.isNotEmpty()) {
                BigButton(t("Megosztás", "Share"), onClick = {
                    val lines = awards.joinToString("\n") {
                        "${it.title(language)}: ${it.names.joinToString()} (${it.detail(language)})"
                    }
                    platform.share("Party Games\n$lines")
                })
                TextButton(onClick = { controller.evening.night = emptyMap() }) { Text(t("Új este", "New night")) }
            }
            TextButton(onClick = { controller.goTo(Screen.HOME) }) { Text(s.mainMenu) }
        },
    ) {
        if (awards.isEmpty()) Text(t("Még nem játszottatok semmit.", "You haven't played anything yet."))
        awards.forEach { award ->
            SectionCard {
                Text(award.title(language), style = MaterialTheme.typography.titleMedium)
                Text(award.names.joinToString(), style = MaterialTheme.typography.headlineMedium)
                Text(award.detail(language))
            }
        }
    }
}

@Composable
internal fun ChaosScreen(controller: AppController) {
    val language = controller.language
    fun t(hu: String, en: String) = LocalizedText(hu, en)[language]
    val chaos = controller.chaos
    var typed by remember { mutableStateOf("") }

    PartyScreen(
        title = t("Szabálykártyák", "Rule cards"),
        bottomBar = { TextButton(onClick = { controller.back() }) { Text(strings(language).back) } },
    ) {
        Text(
            t(
                "Bekapcsolva minden játék fölött érvényes egy extra szabály, 10 percenként új.",
                "When on, an extra rule applies over every game, a new one every 10 minutes.",
            ),
        )
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(t("Bekapcsolva", "Switched on"), Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
            Switch(checked = chaos.on, onCheckedChange = { chaos.on = it })
        }
        OutlinedTextField(
            value = typed,
            onValueChange = { typed = it.take(120) },
            label = { Text(t("Saját szabálykártya", "Your own rule card")) },
            modifier = Modifier.fillMaxWidth(),
        )
        TextButton(
            onClick = {
                chaos.own.add(typed.trim())
                typed = ""
            },
            enabled = typed.isNotBlank(),
        ) { Text("+ ${t("Hozzáadom", "Add")}") }
        chaos.own.toList().forEach { rule ->
            SectionCard {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(rule, Modifier.weight(1f))
                    TextButton(onClick = { chaos.own.remove(rule) }) { Text("✕") }
                }
            }
        }
    }
}

/** The evening-wide features on the home screen. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun EveningButtons(controller: AppController) {
    val language = controller.language
    fun t(hu: String, en: String) = LocalizedText(hu, en)[language]
    var needNames by remember { mutableStateOf(false) }

    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        AssistChip(
            onClick = { needNames = !controller.startMix() },
            label = { Text("🎲 ${t("Buli-mix", "Party mix")}") },
        )
        AssistChip(onClick = { controller.goTo(Screen.AWARDS) }, label = { Text("🏆 ${t("Díjak", "Awards")}") })
        AssistChip(
            onClick = { controller.goTo(Screen.CHAOS) },
            label = { Text("🌀 ${t("Szabálykártyák", "Rule cards")}") },
        )
    }
    if (needNames) {
        Text(
            t(
                "A mixhez előbb írd be a neveket: válassz egy játékot, majd lépj vissza.",
                "Enter the names first: pick any game, then come back.",
            ),
            color = MaterialTheme.colorScheme.tertiary,
        )
    }
}
