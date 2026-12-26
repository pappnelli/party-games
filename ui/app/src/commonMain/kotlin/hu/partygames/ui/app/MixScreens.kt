package hu.partygames.ui.app

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import hu.partygames.core.content.LocalizedText
import hu.partygames.core.model.standings
import hu.partygames.ui.designsystem.Accents
import hu.partygames.ui.designsystem.BigButton
import hu.partygames.ui.designsystem.BodyText
import hu.partygames.ui.designsystem.Caption
import hu.partygames.ui.designsystem.Heading
import hu.partygames.ui.designsystem.HudPart
import hu.partygames.ui.designsystem.IconBox
import hu.partygames.ui.designsystem.IconGrad
import hu.partygames.ui.designsystem.LocalPartyType
import hu.partygames.ui.designsystem.NeonWord
import hu.partygames.ui.designsystem.Palette
import hu.partygames.ui.designsystem.PartyIcon
import hu.partygames.ui.designsystem.PartyScreen
import hu.partygames.ui.designsystem.Radii
import hu.partygames.ui.designsystem.SecondaryButton as PartySecondaryButton
import hu.partygames.ui.designsystem.SectionCard
import hu.partygames.ui.designsystem.Spacing
import hu.partygames.ui.designsystem.TextLink
import hu.partygames.ui.designsystem.accentOf
import hu.partygames.ui.designsystem.gradOf

/** The offered mix: which games, roughly how long, and a button to shuffle again. */
@Composable
internal fun MixScreen(controller: AppController) {
    val language = controller.language
    fun t(hu: String, en: String) = LocalizedText(hu, en)[language]
    val plan = controller.evening.plan
    val total = plan.sumOf { it.minutes }
    val preset = hu.partygames.core.model.ProfilePreset.entries.firstOrNull { it.profile == controller.profile }

    PartyScreen(
        title = t("Buli-mix", "Party mix"),
        heading = Heading(
            subtitle = t("~$total perc, ${plan.size} játék", "~$total min, ${plural(plan.size, "game")}"),
            tag = "mix!",
            onBack = { controller.back() },
            backLabel = strings(language).back,
            hud = listOfNotNull(
                HudPart("mix", Palette.pink),
                HudPart("${controller.players.size} ${t("játékos", "players")}"),
                preset?.let { HudPart(strings(language).presets.getValue(it), Palette.teal) },
            ),
        ),
        bottomBar = {
            BigButton(strings(language).start, icon = "martini", onClick = { controller.playNextInMix() })
            PartySecondaryButton(t("Keverd újra", "Shuffle again"), { controller.offerMix() }, icon = "shuffle")
            TextLink(strings(language).back, { controller.back() }, icon = "caret-left")
        },
    ) {
        Marquee(t("Sorsolt sorrend", "Drawn by lot"))
        plan.forEachIndexed { index, candidate ->
            val game = controller.games.first { it.id == candidate.id }
            SectionCard(accent = game.family.color) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    val type = LocalPartyType.current
                    Text(
                        "${index + 1}.",
                        Modifier.width(34.dp),
                        style = type.displayM.copy(fontSize = type.titleL.fontSize),
                        color = game.family.color,
                    )
                    IconBox(gameIcon(game), gradOf(accentOf(game.family.color)))
                    Column(Modifier.weight(1f)) {
                        Text(game.name[language], style = type.titleM, color = Palette.tx)
                        BodyText("~${candidate.minutes} ${t("perc", "min")}")
                    }
                }
            }
        }
        BodyText(
            t("A pontok összeadódnak, a végén díjátadó.", "Points add up, with awards at the end."),
            Modifier.fillMaxWidth(),
            TextAlign.Center,
        )
    }
}

@Composable
private fun Marquee(note: String) {
    Box(Modifier.fillMaxWidth().padding(vertical = Spacing.medium), contentAlignment = Alignment.Center) {
        Column(
            Modifier.background(Palette.surf, Radii.medium).border(2.dp, Accents.gold.glow, Radii.medium)
                .padding(horizontal = Spacing.section, vertical = Spacing.medium),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            NeonWord("Mix time", Palette.pink, size = 44)
            Caption(note, Palette.gold)
        }
    }
}

@Composable
internal fun MixStandings(controller: AppController) {
    val language = controller.language
    fun t(hu: String, en: String) = LocalizedText(hu, en)[language]
    val standings = controller.evening.mix.standings()
    if (standings.isEmpty()) return

    SectionCard(accent = Palette.pink) {
        val type = LocalPartyType.current
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            PartyIcon("dice-five", grad = IconGrad.PINK)
            Text(t("A mix állása", "Mix standings"), Modifier.weight(1f), style = type.titleM, color = Palette.tx)
            if (controller.evening.mixing) Caption("${controller.evening.step}/${controller.evening.plan.size}")
        }
        standings.forEachIndexed { index, (name, record) ->
            val penalties = if (record.lostPoints > 0) {
                "−${record.lostPoints}"
            } else {
                "${record.sips} ${strings(language).sips}"
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("${index + 1}. $name", style = type.bodyM, color = Palette.tx)
                Text(
                    "${record.points} · $penalties",
                    style = type.bodyM,
                    color = if (index == 0) Palette.yellow else Palette.tx2,
                )
            }
        }
    }
}
