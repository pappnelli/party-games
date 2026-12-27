package hu.partygames.ui.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import hu.partygames.core.content.LocalizedText
import hu.partygames.core.engine.RuleSetting
import hu.partygames.core.model.Language
import hu.partygames.games.online.table.BoardRules
import hu.partygames.ui.designsystem.Accents
import hu.partygames.ui.designsystem.BigButton
import hu.partygames.ui.designsystem.BodyText
import hu.partygames.ui.designsystem.Chip
import hu.partygames.ui.designsystem.ChipRow
import hu.partygames.ui.designsystem.Field
import hu.partygames.ui.designsystem.Heading
import hu.partygames.ui.designsystem.HudPart
import hu.partygames.ui.designsystem.IconGrad
import hu.partygames.ui.designsystem.LocalPartyType
import hu.partygames.ui.designsystem.Notice
import hu.partygames.ui.designsystem.Palette
import hu.partygames.ui.designsystem.PartyDialog
import hu.partygames.ui.designsystem.PartyIcon
import hu.partygames.ui.designsystem.PartyScreen
import hu.partygames.ui.designsystem.SecondaryButton as PartySecondaryButton
import hu.partygames.ui.designsystem.SectionCard
import hu.partygames.ui.designsystem.SectionTitle
import hu.partygames.ui.designsystem.Spacing
import hu.partygames.ui.designsystem.TextLink
import hu.partygames.ui.designsystem.ToggleCard

@Composable
internal fun GameSetupScreen(controller: AppController) {
    val s = strings(controller.language)
    val language = controller.language
    fun t(hu: String, en: String) = LocalizedText(hu, en)[language]
    val game = controller.game
    var askAge by remember { mutableStateOf(false) }
    val hasRules = game.definition.rules.settings.isNotEmpty()
    val hud = listOfNotNull(
        HudPart(game.family.title[language], Palette.pink),
        HudPart("${game.minPlayers}–${game.maxPlayers} ${t("fő", "people")}"),
        Minutes[game.id]?.let { HudPart("~$it ${t("perc", "min")}", Palette.teal) },
    )

    PartyScreen(
        title = game.name[language],
        heading = Heading(
            subtitle = t("házi szabályok", "house rules").takeIf { hasRules },
            tag = "rules",
            onBack = { controller.back() },
            backLabel = s.back,
            hud = hud,
        ),
        bottomBar = {
            if (controller.noCards) Notice(s.noCards)
            BigButton(s.start, icon = "martini", onClick = {
                if (controller.profile.drinking > 0 && !controller.adultsConfirmed) {
                    askAge = true
                } else {
                    controller.startGame()
                }
            })
            TextLink(s.back, onClick = { controller.back() }, icon = "caret-left")
        },
    ) {
        val about = @Composable {
            BodyText(game.summary[language])
            TwistPicker(controller, game.id)
        }
        if (!hasRules) {
            about()
            return@PartyScreen
        }
        TwoColumns(
            first = { about() },
            second = {
                SectionTitle(s.houseRules)
                RuleSets(controller, game.id, game.id)
                // Generated from the game's rule schema: new rules show up without new screens.
                game.definition.rules.settings.forEach { setting -> RuleEditor(controller, setting) }
                TextLink(s.defaults, { controller.houseRules.reset(game.id) }, icon = "arrow-counter-clockwise")
            },
        )
    }

    if (askAge) {
        PartyDialog(
            onDismiss = { askAge = false },
            accent = Palette.gold,
            icon = "champagne",
            title = s.adultTitle,
            body = s.adultBody,
            sticker = "18+ only",
        ) {
            BigButton(s.adultYes, accent = Accents.gold, icon = "cheers", onClick = {
                askAge = false
                controller.adultsConfirmed = true
                controller.startGame()
            })
            PartySecondaryButton(s.adultNo, icon = "drop", onClick = {
                askAge = false
                controller.profile = controller.profile.copy(drinking = 0)
                controller.startGame()
            })
        }
    }
}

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
    val choice = setting as? RuleSetting.Choice
    if (choice == null) {
        ToggleCard(label, value == 1, { rules.set(id, setting.key, if (it) 1 else 0) })
    } else if (choice.allowsText && !open) {
        val own = rules.text(id, setting.key)
        val chosen = info?.options?.get(value)?.get(language).orEmpty()
        FoldedRule(label, if (own.isEmpty()) chosen else "$chosen · $own") { open = true }
    } else {
        ChoiceRule(controller, choice, label)
    }
}

@Composable
private fun ChoiceRule(controller: AppController, choice: RuleSetting.Choice, label: String) {
    val language = controller.language
    val rules = controller.houseRules
    val id = controller.game.id
    val value = rules.value(id, choice)
    val info = controller.game.ruleTexts[choice.key]
    SectionCard {
        RuleName(label)
        ChipRow {
            choice.options.forEach { option ->
                val name = info?.options?.get(option)?.get(language) ?: option.toString()
                Chip(name, { rules.set(id, choice.key, option) }, selected = value == option)
            }
        }
        if (choice.allowsText) {
            Field(
                value = rules.text(id, choice.key),
                onChange = { rules.setText(id, choice.key, it.take(120)) },
                label = strings(language).ownWording,
            )
        }
    }
}

@Composable
private fun RuleName(text: String) {
    val style = LocalPartyType.current.titleM.copy(fontSize = LocalPartyType.current.bodyM.fontSize * 1.06f)
    Text(text, style = style, color = Palette.tx)
}

/** A long rule shown as one line until it is wanted. */
@Composable
private fun FoldedRule(label: String, chosen: String, onOpen: () -> Unit) {
    SectionCard(onClick = onOpen) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(Spacing.medium),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PartyIcon("pencil-simple", grad = IconGrad.TEAL, size = 20.dp)
            Column(Modifier.weight(1f)) {
                RuleName(label)
                BodyText(chosen)
            }
            PartyIcon("caret-right", grad = IconGrad.TEAL, size = 16.dp)
        }
    }
}

@Composable
private fun WrittenRule(value: String, label: String, key: String, language: Language, onChange: (String) -> Unit) {
    if (key == BoardRules.BOARD) {
        BoardEditor(value, language, onChange)
    } else {
        Field(value, { onChange(it.take(120)) }, label = label)
    }
}
