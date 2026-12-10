package hu.partygames.ui.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import hu.partygames.core.engine.RuleSetting
import hu.partygames.core.model.Language
import hu.partygames.core.model.ProfilePreset
import hu.partygames.games.neverhaveiever.NhieRules
import hu.partygames.ui.designsystem.BigButton
import hu.partygames.ui.designsystem.FamilyColors
import hu.partygames.ui.designsystem.PartyScreen
import hu.partygames.ui.designsystem.SectionCard

@Composable
internal fun HomeScreen(controller: AppController) {
    val s = strings(controller.language)
    PartyScreen(s.appName) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Language.entries.forEach { language ->
                FilterChip(
                    selected = controller.language == language,
                    onClick = { controller.chooseLanguage(language) },
                    label = { Text(language.name) },
                )
            }
        }
        Text(s.whatShallWePlay, style = MaterialTheme.typography.titleLarge)
        SectionCard(accent = FamilyColors.questionDeck) {
            Text(s.nhieName, style = MaterialTheme.typography.titleLarge)
            Text(s.nhieSummary)
            BigButton(s.start, onClick = { controller.goTo(Screen.PARTY) })
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PartySetupScreen(controller: AppController) {
    val s = strings(controller.language)
    val enough = controller.players.size >= controller.game.meta.minPlayers
    PartyScreen(
        title = s.players,
        bottomBar = {
            if (!enough) Text(s.needMorePlayers, color = MaterialTheme.colorScheme.tertiary)
            BigButton(s.next, onClick = { controller.goTo(Screen.GAME_SETUP) }, enabled = enough)
        },
    ) {
        controller.drafts.forEachIndexed { index, draft ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = draft.name,
                    onValueChange = { controller.drafts[index] = draft.copy(name = it.take(20)) },
                    label = { Text("${s.playerName} ${index + 1}") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    modifier = Modifier.weight(1f),
                )
                FilterChip(
                    selected = true,
                    onClick = {
                        val other = if (draft.language == Language.HU) Language.EN else Language.HU
                        controller.drafts[index] = draft.copy(language = other)
                    },
                    label = { Text(draft.language.name) },
                )
                if (controller.drafts.size > 2) {
                    TextButton(onClick = { controller.drafts.removeAt(index) }) { Text("✕") }
                }
            }
        }
        if (controller.drafts.size < controller.game.meta.maxPlayers) {
            TextButton(onClick = { controller.drafts.add(PlayerDraft(language = controller.language)) }) {
                Text("+ ${s.addPlayer}")
            }
        }

        Text(s.tonight, style = MaterialTheme.typography.titleLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ProfilePreset.entries.forEach { preset ->
                FilterChip(
                    selected = controller.profile == preset.profile,
                    onClick = { controller.profile = preset.profile },
                    label = { Text(s.presets.getValue(preset)) },
                )
            }
        }
        SectionCard {
            val profile = controller.profile
            LevelPicker("🍺 ${s.drinking}", s.drinkingLevels, profile.drinking) {
                controller.profile = profile.copy(drinking = it)
            }
            LevelPicker("🤝 ${s.intimacy}", s.intimacyLevels, profile.intimacy) {
                controller.profile = profile.copy(intimacy = it)
            }
            LevelPicker("🌶️ ${s.spice}", s.spiceLevels, profile.spice) {
                controller.profile = profile.copy(spice = it)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LevelPicker(title: String, levels: List<String>, value: Int, onChange: (Int) -> Unit) {
    Text(title, style = MaterialTheme.typography.titleMedium)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        levels.forEachIndexed { level, name ->
            FilterChip(selected = value == level, onClick = { onChange(level) }, label = { Text(name) })
        }
    }
}

@Composable
internal fun GameSetupScreen(controller: AppController) {
    val s = strings(controller.language)
    var askAge by remember { mutableStateOf(false) }

    PartyScreen(
        title = s.nhieName,
        bottomBar = {
            if (controller.noCards) Text(s.noCards, color = MaterialTheme.colorScheme.tertiary)
            BigButton(s.start, onClick = {
                if (controller.profile.drinking > 0 &&
                    !controller.adultsConfirmed
                ) {
                    askAge = true
                } else {
                    controller.startGame()
                }
            })
            TextButton(onClick = { controller.back() }) { Text(s.back) }
        },
    ) {
        Text(s.nhieSummary)
        Text(s.houseRules, style = MaterialTheme.typography.titleLarge)
        // Generated from the game's rule schema: new rules show up without new screens.
        controller.game.rules.settings.forEach { setting -> RuleEditor(controller, setting, s) }
    }

    if (askAge) {
        AlertDialog(
            onDismissRequest = { askAge = false },
            title = { Text(s.adultTitle) },
            text = { Text(s.adultBody) },
            confirmButton = {
                TextButton(onClick = {
                    askAge = false
                    controller.adultsConfirmed = true
                    controller.startGame()
                }) { Text(s.adultYes) }
            },
            dismissButton = {
                TextButton(onClick = {
                    askAge = false
                    controller.profile = controller.profile.copy(drinking = 0)
                    controller.startGame()
                }) { Text(s.adultNo) }
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RuleEditor(controller: AppController, setting: RuleSetting, s: Strings) {
    val value = controller.ruleOverrides[setting.key] ?: setting.default
    val label = when (setting.key) {
        NhieRules.ROUNDS -> s.rounds
        NhieRules.WEIGHT -> s.weight
        NhieRules.STORY -> s.storyMode
        else -> setting.key
    }
    SectionCard {
        when (setting) {
            is RuleSetting.Toggle -> Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(label, Modifier.weight(1f))
                Switch(checked = value == 1, onCheckedChange = {
                    controller.ruleOverrides[setting.key] =
                        if (it) 1 else 0
                })
            }

            is RuleSetting.Choice -> {
                Text(label)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    setting.options.forEach { option ->
                        FilterChip(
                            selected = value == option,
                            onClick = { controller.ruleOverrides[setting.key] = option },
                            label = { Text(option.toString()) },
                        )
                    }
                }
            }
        }
    }
}
