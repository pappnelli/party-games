package hu.partygames.ui.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import hu.partygames.core.content.LocalizedText
import hu.partygames.core.model.standings
import hu.partygames.ui.designsystem.BigButton
import hu.partygames.ui.designsystem.BodyText
import hu.partygames.ui.designsystem.Caption
import hu.partygames.ui.designsystem.Heading
import hu.partygames.ui.designsystem.IconGrad
import hu.partygames.ui.designsystem.LocalPartyType
import hu.partygames.ui.designsystem.Palette
import hu.partygames.ui.designsystem.PartyIcon
import hu.partygames.ui.designsystem.PartyScreen
import hu.partygames.ui.designsystem.RoundIconButton
import hu.partygames.ui.designsystem.SecondaryButton as PartySecondaryButton
import hu.partygames.ui.designsystem.SectionCard

/** The offered mix: which games, roughly how long, and a button to shuffle again. */
@Composable
internal fun MixScreen(controller: AppController) {
    val language = controller.language
    fun t(hu: String, en: String) = LocalizedText(hu, en)[language]
    val plan = controller.evening.plan
    val total = plan.sumOf { it.minutes }

    PartyScreen(
        title = t("Buli-mix", "Party mix"),
        heading = Heading(
            subtitle = t("~$total perc, ${plan.size} játék", "~$total min, ${plural(plan.size, "game")}"),
            onBack = { controller.back() },
            backLabel = strings(language).back,
        ),
        bottomBar = {
            BigButton(strings(language).start, onClick = { controller.playNextInMix() })
            PartySecondaryButton(t("Keverd újra", "Shuffle again"), { controller.offerMix() }, icon = "shuffle")
        },
    ) {
        MixTime(controller) { controller.offerMix() }
        MixMoods(controller) { controller.offerMix() }
        plan.forEachIndexed { index, candidate ->
            val game = controller.games.firstOrNull { it.id == candidate.id }
            val name = game?.name ?: onlineGameName(candidate.id)
            SectionCard {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    val type = LocalPartyType.current
                    Text(
                        "${index + 1}.",
                        Modifier.width(34.dp),
                        style = type.displayM.copy(fontSize = type.titleL.fontSize),
                        color = Palette.tx2,
                    )
                    PartyIcon(game?.let(::gameIcon) ?: onlineIcon(candidate.id), size = 26.dp)
                    Column(Modifier.weight(1f)) {
                        Text(name[language], style = type.titleM, color = Palette.tx)
                        BodyText("~${candidate.minutes} ${t("perc", "min")}")
                    }
                    RoundIconButton("arrows-clockwise", t("Másik játék ide", "Another game here"), {
                        controller.swapInMix(index)
                    })
                }
            }
        }
        BodyText(
            t("Könnyűvel indul, a legnagyobbal zárul.", "Starts light, and the biggest comes last."),
            Modifier.fillMaxWidth(),
            TextAlign.Center,
        )
    }
}

@Composable
internal fun MixStandings(controller: AppController) {
    val language = controller.language
    fun t(hu: String, en: String) = LocalizedText(hu, en)[language]
    val standings = controller.evening.mix.standings()
    if (standings.isEmpty()) return

    SectionCard {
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
                    color = if (index == 0) Palette.tx else Palette.tx2,
                )
            }
        }
    }
}
