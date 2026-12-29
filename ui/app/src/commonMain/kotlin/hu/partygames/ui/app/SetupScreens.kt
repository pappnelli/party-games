package hu.partygames.ui.app

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import hu.partygames.core.content.LocalizedText
import hu.partygames.core.engine.RuleSetting
import hu.partygames.core.model.Language
import hu.partygames.games.online.table.BoardRules
import hu.partygames.games.online.table.CupRules
import hu.partygames.ui.designsystem.BigButton
import hu.partygames.ui.designsystem.BigTitle
import hu.partygames.ui.designsystem.BodyText
import hu.partygames.ui.designsystem.Caption
import hu.partygames.ui.designsystem.Field
import hu.partygames.ui.designsystem.Heading
import hu.partygames.ui.designsystem.LinkRow
import hu.partygames.ui.designsystem.Notice
import hu.partygames.ui.designsystem.PartyDialog
import hu.partygames.ui.designsystem.PartyScreen
import hu.partygames.ui.designsystem.SecondaryButton as PartySecondaryButton
import hu.partygames.ui.designsystem.Segmented
import hu.partygames.ui.designsystem.TextLink
import hu.partygames.ui.designsystem.ToggleCard

@Composable
internal fun GameSetupScreen(controller: AppController) {
    val s = strings(controller.language)
    val language = controller.language
    fun t(hu: String, en: String) = LocalizedText(hu, en)[language]
    val game = controller.game
    var askAge by remember { mutableStateOf(false) }
    // Those who already sit in a room are asked to play on their own phones.
    var apart by remember(game.id) { mutableStateOf(game.forRooms && controller.online.inRoom) }
    PartyScreen(
        title = "",
        heading = Heading(
            onBack = { controller.back() },
            backLabel = s.back,
            code = Minutes[game.id]?.let { "~$it ${t("perc", "min")}" },
            small = true,
            low = true,
        ),
        bottomBar = {
            if (apart) {
                BigButton(t("Tovább a szobába", "On to the room"), { controller.playInRoom(game) }, icon = "broadcast")
                return@PartyScreen
            }
            if (controller.noCards) Notice(s.noCards)
            if (!controller.enoughPlayers) {
                Notice("${s.needPlayers}: ${game.minPlayers}–${game.maxPlayers}")
            }
            BigButton(s.start, enabled = controller.enoughPlayers, onClick = {
                if (controller.profile.drinking > 0 && !controller.adultsConfirmed) {
                    askAge = true
                } else {
                    controller.startGame()
                }
            })
        },
    ) {
        Column {
            BigTitle(game.name[language], if (game.name[language].length > LONG_NAME) 46 else 64)
            BodyText(game.summary[language])
        }
        if (game.forRooms) {
            val ways = listOf(t("Egy telefonon", "On one phone"), t("Mindenki a sajátján", "On your own phones"))
            Segmented(ways, if (apart) 1 else 0) { apart = it == 1 }
        }
        if (apart) {
            BodyText(
                t(
                    "Egy szobában játsszátok, mindenki csak a saját lapjait látja. A szabályokat ott állíthatjátok.",
                    "Played in a room, where all see only their own cards. The rules are set there.",
                ),
            )
            return@PartyScreen
        }
        // Generated from the game's rule schema: new rules show up without new screens.
        // How large the teams are is no question once they are put together.
        val agreed = controller.teamsOf(game.id).isNotEmpty()
        val settings = game.definition.rules.settings.filterNot { agreed && it.key == CupRules.TEAM }
        TwoColumns(
            first = { settings.forEach { setting -> RuleEditor(controller, setting) } },
            second = {
                WhoPlays(controller)
                if (game.id in TeamGames) TeamsForGame(controller)
                StarterRow(t("Ki kezd?", "Who starts?"), controller.players, controller.starter) {
                    controller.starter = it
                }
                Column {
                    TwistPicker(controller, game.id)
                    if (settings.isNotEmpty()) SavedRules(controller, game.id, game.id)
                }
                if (controller.evening.mixing) {
                    TextLink(t("Kihagyjuk ezt", "Skip this one"), { controller.playNextInMix() }, icon = "fast-forward")
                }
            },
        )
    }

    if (askAge) {
        PartyDialog(
            onDismiss = { askAge = false },
            title = s.adultTitle,
            body = s.adultBody,
        ) {
            BigButton(s.adultYes, onClick = {
                askAge = false
                controller.adultsConfirmed = true
                controller.startGame()
            })
            PartySecondaryButton(s.adultNo, onClick = {
                askAge = false
                controller.profile = controller.profile.copy(drinking = 0)
                controller.startGame()
            })
        }
    }
}

private const val LONG_NAME = 12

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
        LinkRow(label, { open = true }, if (own.isEmpty()) chosen else "$chosen · $own")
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
    Column {
        Caption(label)
        val names = choice.options.map { info?.options?.get(it)?.get(language) ?: it.toString() }
        Segmented(names, choice.options.indexOf(value)) { rules.set(id, choice.key, choice.options[it]) }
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
private fun WrittenRule(value: String, label: String, key: String, language: Language, onChange: (String) -> Unit) {
    if (key == BoardRules.BOARD) {
        BoardEditor(value, language, onChange)
    } else {
        Field(value, { onChange(it.take(120)) }, label = label)
    }
}
