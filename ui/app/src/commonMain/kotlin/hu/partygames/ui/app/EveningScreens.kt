package hu.partygames.ui.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import hu.partygames.core.content.LocalizedText
import hu.partygames.ui.designsystem.Accents
import hu.partygames.ui.designsystem.BodyText
import hu.partygames.ui.designsystem.Caption
import hu.partygames.ui.designsystem.Field
import hu.partygames.ui.designsystem.Heading
import hu.partygames.ui.designsystem.HudPart
import hu.partygames.ui.designsystem.IconGrad
import hu.partygames.ui.designsystem.LocalPartyType
import hu.partygames.ui.designsystem.Palette
import hu.partygames.ui.designsystem.PartyIcon
import hu.partygames.ui.designsystem.PartyScreen
import hu.partygames.ui.designsystem.RoundIconButton
import hu.partygames.ui.designsystem.SectionCard
import hu.partygames.ui.designsystem.SectionTitle
import hu.partygames.ui.designsystem.Spacing
import hu.partygames.ui.designsystem.TextLink
import hu.partygames.ui.designsystem.ToggleCard

@Composable
internal fun ChaosScreen(controller: AppController) {
    val language = controller.language
    fun t(hu: String, en: String) = LocalizedText(hu, en)[language]
    val chaos = controller.chaos
    val undo = controller.undo
    var typed by remember { mutableStateOf("") }

    PartyScreen(
        title = t("Szabálykártyák", "Rule cards"),
        heading = Heading(
            subtitle = t("káosz minden játék fölött", "chaos over every game"),
            tag = "chaos",
            onBack = { controller.back() },
            backLabel = strings(language).back,
            hud = listOf(
                HudPart(t("10 percenként", "every 10 min"), Palette.pink),
                HudPart(t("új szabály", "a new rule")),
                HudPart(if (chaos.on) t("be", "on") else t("ki", "off"), Palette.teal),
            ),
        ),
        bottomBar = { TextLink(strings(language).back, { controller.back() }, icon = "caret-left") },
    ) {
        BodyText(
            t(
                "Minden játék tetején megjelenik egy extra szabály, és 10 percenként újat húzunk. " +
                    "Koppints rá a kártyára, ha másikat kértek.",
                "An extra rule shows on top of every game, a new one every 10 minutes. Tap the card for another.",
            ),
        )
        val sample = t("Aki nevet, a jobbján ülőnek tölt.", "Whoever laughs pours for the right-hand neighbour.")
        SectionCard(accent = Palette.yellow) {
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.small)) {
                PartyIcon("spiral", grad = IconGrad.YELLOW)
                Caption(t("Így látszik játék közben", "This is how it looks in a game"), Palette.yellow)
            }
            val type = LocalPartyType.current
            Text(chaos.current?.get(language) ?: sample, style = type.titleM, color = Palette.tx)
        }
        ToggleCard(t("Bekapcsolva", "Switched on"), chaos.on, { chaos.on = it })
        Field(
            value = typed,
            onChange = { typed = it.take(120) },
            label = t("Saját szabálykártya", "Your own rule card"),
            hint = "${typed.length}/120",
        )
        TextLink(
            t("Hozzáadom", "Add"),
            onClick = {
                chaos.own.add(typed.trim())
                typed = ""
            },
            color = Accents.pink.glow,
            icon = "plus",
            enabled = typed.isNotBlank(),
        )
        if (chaos.own.isNotEmpty()) SectionTitle(t("Saját szabályok", "Your rules"))
        chaos.own.toList().forEach { rule ->
            SectionCard {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Spacing.medium),
                ) {
                    PartyIcon("push-pin", grad = IconGrad.YELLOW, size = hu.partygames.ui.designsystem.Spacing.screen)
                    Text(rule, Modifier.weight(1f), style = LocalPartyType.current.bodyM, color = Palette.tx)
                    RoundIconButton(
                        "x",
                        t("Törlés", "Delete"),
                        onClick = { undo.remove(chaos.own, rule, rule) },
                        grad = IconGrad.VIOLET,
                    )
                }
            }
        }
    }
}
