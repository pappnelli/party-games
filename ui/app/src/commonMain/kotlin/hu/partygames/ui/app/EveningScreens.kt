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
import hu.partygames.ui.designsystem.PartyScreen
import hu.partygames.ui.designsystem.SectionCard

@Composable
internal fun ChaosScreen(controller: AppController) {
    val language = controller.language
    fun t(hu: String, en: String) = LocalizedText(hu, en)[language]
    val chaos = controller.chaos
    val undo = controller.undo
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
                    TextButton(onClick = { undo.remove(chaos.own, rule, rule) }) { Text("✕") }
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
        controller.online.returnable()?.let { room ->
            AssistChip(
                onClick = {
                    controller.goTo(Screen.ONLINE)
                    controller.online.comeBack()
                },
                label = { Text("${t("Vissza a szobába", "Back to room")} ${room.code}") },
            )
        }
        AssistChip(
            onClick = { controller.goTo(Screen.ONLINE) },
            label = { Text("📡 ${t("Több telefon", "Several phones")}") },
        )
        AssistChip(
            onClick = { needNames = !controller.offerMix() },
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
