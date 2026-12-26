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
import hu.partygames.core.content.LocalizedText
import hu.partygames.core.engine.RuleSetting
import hu.partygames.core.model.Language
import hu.partygames.core.model.ProfilePreset
import hu.partygames.games.online.table.BoardRules
import hu.partygames.ui.designsystem.BigButton
import hu.partygames.ui.designsystem.PartyScreen
import hu.partygames.ui.designsystem.SectionCard

@Composable
internal fun HomeScreen(controller: AppController) {
    val language = controller.language
    val s = strings(language)
    PartyScreen(s.appName) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Language.entries.forEach { option ->
                FilterChip(
                    selected = language == option,
                    onClick = { controller.chooseLanguage(option) },
                    label = { Text(option.name) },
                )
            }
        }
        EveningButtons(controller)
        SecondaryButton(LocalizedText("✍️ Saját paklik és megosztás", "✍️ Own decks and sharing")[language]) {
            controller.library.editing = null
            controller.goTo(Screen.DECKS)
        }
        val bad = controller.badCards.texts.size
        if (bad > 0) {
            var listed by remember { mutableStateOf(false) }
            SecondaryButton("${LocalizedText("Jelzett lapok", "Marked cards")[language]} ($bad)") { listed = true }
            if (listed) BadCardList(language) { listed = false }
        }
        Text(s.whatShallWePlay, style = MaterialTheme.typography.titleLarge)
        GameFamily.entries.forEach { family ->
            Text(family.title[language], style = MaterialTheme.typography.titleMedium, color = family.color)
            controller.games.filter { it.family == family }.forEach { game ->
                SectionCard(accent = family.color, onClick = { controller.choose(game) }) {
                    Text(game.name[language], style = MaterialTheme.typography.titleLarge)
                    Text(game.summary[language])
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PartySetupScreen(controller: AppController) {
    val s = strings(controller.language)
    val game = controller.game
    PartyScreen(
        title = s.players,
        bottomBar = {
            if (!controller.enoughPlayers) {
                Text(
                    "${game.name[controller.language]}. ${s.needPlayers}: ${game.minPlayers}–${game.maxPlayers}",
                    color = MaterialTheme.colorScheme.tertiary,
                )
            }
            BigButton(s.next, onClick = { controller.goTo(Screen.GAME_SETUP) }, enabled = controller.enoughPlayers)
            TextButton(onClick = { controller.back() }) { Text(s.back) }
        },
    ) {
        var fingers by remember { mutableStateOf(false) }
        val draw = LocalizedText("Ujjas sorsoló: ki kezd, ki kivel?", "Finger draw: who starts, who teams up?")
        SecondaryButton(draw[controller.language]) { fingers = true }
        if (fingers) FingerPicker(controller.language) { fingers = false }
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
                    TextButton(onClick = {
                        controller.undo.remove(controller.drafts, draft, draft.name.ifBlank { "${index + 1}." })
                    }) { Text("✕") }
                }
            }
        }
        if (controller.drafts.size < MAX_PLAYERS) {
            TextButton(onClick = { controller.drafts.add(PlayerDraft(language = controller.language)) }) {
                Text("+ ${s.addPlayer}")
            }
        }

        Groups(controller)

        if (controller.drafts.map { it.language }.distinct().size > 1) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                val label = LocalizedText("Kétnyelvű közös képernyő", "Bilingual shared screen")
                Text(label[controller.language], Modifier.weight(1f))
                Switch(checked = controller.bilingual, onCheckedChange = { controller.bilingual = it })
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
    val game = controller.game
    var askAge by remember { mutableStateOf(false) }

    PartyScreen(
        title = game.name[controller.language],
        bottomBar = {
            if (controller.noCards) Text(s.noCards, color = MaterialTheme.colorScheme.tertiary)
            BigButton(s.start, onClick = {
                if (controller.profile.drinking > 0 && !controller.adultsConfirmed) {
                    askAge = true
                } else {
                    controller.startGame()
                }
            })
            TextButton(onClick = { controller.back() }) { Text(s.back) }
        },
    ) {
        Text(game.summary[controller.language])
        if (game.definition.rules.settings.isEmpty()) return@PartyScreen
        Text(s.houseRules, style = MaterialTheme.typography.titleLarge)
        RuleSets(controller, game.id, game.id)
        // Generated from the game's rule schema: new rules show up without new screens.
        game.definition.rules.settings.forEach { setting -> RuleEditor(controller, setting) }
        TextButton(onClick = { controller.houseRules.reset(game.id) }) { Text(s.defaults) }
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
private fun RuleEditor(controller: AppController, setting: RuleSetting) {
    val language = controller.language
    val rules = controller.houseRules
    val id = controller.game.id
    val value = rules.value(id, setting)
    val info = controller.game.ruleTexts[setting.key]
    val label = info?.label?.get(language) ?: setting.key
    // Rules with their own wording are long (13 playing cards), so they open on tap.
    var open by remember(id, setting.key) { mutableStateOf(false) }
    // A rule that is nothing but words, such as the group's own rule, is just a text field.
    if (setting is RuleSetting.Choice && setting.allowsText && setting.options.size == 1) {
        WrittenRule(rules.text(id, setting.key), label, setting.key, language) { rules.setText(id, setting.key, it) }
        return
    }
    val foldable = setting is RuleSetting.Choice && setting.allowsText
    SectionCard(onClick = if (foldable && !open) ({ open = true }) else null) {
        if (foldable && !open) {
            Text(label)
            val own = rules.text(id, setting.key)
            val chosen = info?.options?.get(value)?.get(language).orEmpty()
            Text(if (own.isEmpty()) "✎ $chosen" else "✎ $chosen · $own", color = MaterialTheme.colorScheme.secondary)
            return@SectionCard
        }
        when (setting) {
            is RuleSetting.Toggle -> Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(label, Modifier.weight(1f))
                Switch(checked = value == 1, onCheckedChange = {
                    rules.set(id, setting.key, if (it) 1 else 0)
                })
            }

            is RuleSetting.Choice -> {
                Text(label)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    setting.options.forEach { option ->
                        FilterChip(
                            selected = value == option,
                            onClick = { rules.set(id, setting.key, option) },
                            label = { Text(info?.options?.get(option)?.get(language) ?: option.toString()) },
                        )
                    }
                }
                if (setting.allowsText) {
                    OutlinedTextField(
                        value = rules.text(id, setting.key),
                        onValueChange = {
                            rules.setText(id, setting.key, it.take(120))
                        },
                        label = { Text(strings(language).ownWording) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

@Composable
private fun WrittenRule(value: String, label: String, key: String, language: Language, onChange: (String) -> Unit) {
    if (key == BoardRules.BOARD) {
        BoardEditor(value, language, onChange)
    } else {
        OutlinedTextField(
            value = value,
            onValueChange = { onChange(it.take(120)) },
            label = { Text(label) },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

private const val MAX_PLAYERS = 20
