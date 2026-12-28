package hu.partygames.ui.app

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import hu.partygames.core.content.LocalizedText
import hu.partygames.core.model.Award
import hu.partygames.core.model.AwardKind
import hu.partygames.core.model.Language
import hu.partygames.core.model.NightRecord
import hu.partygames.core.model.Together
import hu.partygames.core.model.awards
import hu.partygames.core.model.standings
import hu.partygames.games.online.table.ProfileQuestions
import hu.partygames.ui.designsystem.BigButton
import hu.partygames.ui.designsystem.Caption
import hu.partygames.ui.designsystem.EmptyState
import hu.partygames.ui.designsystem.Gradients
import hu.partygames.ui.designsystem.Heading
import hu.partygames.ui.designsystem.IconGrad
import hu.partygames.ui.designsystem.LocalPartyType
import hu.partygames.ui.designsystem.Palette
import hu.partygames.ui.designsystem.PartyDialog
import hu.partygames.ui.designsystem.PartyIcon
import hu.partygames.ui.designsystem.PartyScreen
import hu.partygames.ui.designsystem.Radii
import hu.partygames.ui.designsystem.SecondaryButton as PartySecondaryButton
import hu.partygames.ui.designsystem.SectionCard
import hu.partygames.ui.designsystem.SectionTitle
import hu.partygames.ui.designsystem.Spacing
import hu.partygames.ui.designsystem.TextLink
import kotlinx.coroutines.launch

private fun Award.title(language: Language): String = when (kind) {
    AwardKind.CHAMPION -> LocalizedText("Az este bajnoka", "Champion of the night")
    AwardKind.BLUFFER -> LocalizedText("A legnagyobb blöffölő", "The biggest bluffer")
    AwardKind.ARTIST -> LocalizedText("Az este művésze", "Artist of the night")
    AwardKind.THIRSTIEST -> LocalizedText("A legszomjasabb", "The thirstiest")
    AwardKind.CLEAR_HEAD -> LocalizedText("A tiszta fejű", "The clear head")
    AwardKind.UNLUCKY -> LocalizedText("A legpechesebb", "The unluckiest")
    AwardKind.REGULAR -> LocalizedText("A legkitartóbb", "The most dedicated")
}[language]

private val Award.icon: String
    get() = when (kind) {
        AwardKind.CHAMPION -> "trophy"
        AwardKind.BLUFFER -> "mask-happy"
        AwardKind.ARTIST -> "paint-brush"
        AwardKind.THIRSTIEST -> "beer-stein"
        AwardKind.CLEAR_HEAD -> "lightbulb"
        AwardKind.UNLUCKY -> "clover"
        AwardKind.REGULAR -> "dice-five"
    }

internal fun plural(count: Int, word: String) = if (count == 1) "$count $word" else "$count ${word}s"

private fun Award.detail(language: Language): String = when (kind) {
    AwardKind.CHAMPION, AwardKind.BLUFFER, AwardKind.ARTIST -> LocalizedText("$value pont", plural(value, "point"))
    AwardKind.THIRSTIEST, AwardKind.CLEAR_HEAD -> LocalizedText("$value korty", plural(value, "sip"))
    AwardKind.UNLUCKY -> LocalizedText("$value elveszített pont", "${plural(value, "point")} lost")
    AwardKind.REGULAR -> LocalizedText("$value játék", plural(value, "game"))
}[language]

/** Something from the winner's profile card, if they filled one in. */
private fun profileLine(name: String, profiles: Map<String, Map<String, String>>, language: Language): String? {
    val known = profiles[name].orEmpty()
    return ProfileQuestions.firstOrNull { !known[it.key].isNullOrBlank() }
        ?.let { "${it.ask[language]}: ${known[it.key]}" }
}

/** A story-shaped card: what is on the screen is exactly what gets shared. */
@Composable
private fun AwardCard(
    awards: List<Award>,
    profiles: Map<String, Map<String, String>>,
    language: Language,
    layer: GraphicsLayer,
) {
    val type = LocalPartyType.current
    Column(
        Modifier.fillMaxWidth()
            .drawWithContent {
                layer.record { this@drawWithContent.drawContent() }
                drawLayer(layer)
            }
            .background(Brush.verticalGradient(listOf(Palette.plum, Palette.bg)), Radii.large)
            .border(1.dp, Palette.gold.copy(alpha = 0.45f), Radii.large)
            .padding(Spacing.section),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Seal()
        Text("Party Games", style = type.displayM.copy(fontSize = 34.sp, brush = Gradients.title))
        awards.forEachIndexed { index, award ->
            if (index > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(Palette.line))
            AwardEntry(award, profiles, language)
        }
    }
}

@Composable
private fun Seal() {
    val type = LocalPartyType.current
    Box(
        Modifier.padding(bottom = Spacing.medium).size(92.dp).graphicsLayer { rotationZ = 10f }
            .background(Palette.gold.copy(alpha = 0.14f), CircleShape).border(2.dp, Palette.gold, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            "VIP\nNIGHT",
            style = type.displayM.copy(fontSize = 15.sp, lineHeight = 17.sp),
            color = Palette.gold,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun AwardEntry(award: Award, profiles: Map<String, Map<String, String>>, language: Language) {
    val type = LocalPartyType.current
    Column(
        Modifier.fillMaxWidth().padding(vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.tiny),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(Spacing.small),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PartyIcon(award.icon, grad = IconGrad.GOLD, size = Spacing.screen)
            Text(award.title(language), style = type.titleM.copy(fontSize = 16.sp), color = Palette.teal)
        }
        Text(
            award.names.joinToString(),
            style = type.titleL.copy(fontSize = 24.sp),
            color = Palette.tx,
            textAlign = TextAlign.Center,
        )
        Caption(award.detail(language))
        award.names.mapNotNull { profileLine(it, profiles, language) }.firstOrNull()?.let {
            Caption(it, Palette.gold)
        }
    }
}

/** The awards so far in short, for the side of a wide results page. */
@Composable
internal fun AwardSummary(controller: AppController) {
    val language = controller.language
    val awards = controller.evening.night.awards()
    if (awards.isEmpty()) return
    SectionTitle(LocalizedText("Díjátadó", "Awards")[language])
    val type = LocalPartyType.current
    awards.forEach { award ->
        SectionCard {
            Row(
                horizontalArrangement = Arrangement.spacedBy(Spacing.medium),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PartyIcon(award.icon, grad = IconGrad.GOLD, size = Spacing.screen)
                Column {
                    Caption(award.title(language))
                    Text(award.names.joinToString(), style = type.titleM, color = Palette.tx)
                }
            }
        }
    }
}

@Composable
internal fun AwardsScreen(controller: AppController) {
    val language = controller.language
    fun t(hu: String, en: String) = LocalizedText(hu, en)[language]
    val awards = controller.evening.night.awards()
    val platform = LocalPlatform.current
    val layer = rememberGraphicsLayer()
    val scope = rememberCoroutineScope()
    var closing by remember { mutableStateOf(false) }
    if (closing) {
        PartyDialog(
            onDismiss = { closing = false },
            icon = "confetti",
            title = t("Lezárjátok az estét?", "Close the night?"),
            body = t(
                "A díjak és a statisztika törlődik, az új este nulláról indul.",
                "Awards and statistics are cleared and a new night starts from zero.",
            ),
        ) {
            BigButton(t("Igen, új este", "Yes, a new night"), icon = "confetti", onClick = {
                closing = false
                controller.evening.night = emptyMap()
                controller.evening.together = Together()
            })
            PartySecondaryButton(t("Még nem", "Not yet"), { closing = false }, icon = "caret-left")
        }
    }

    PartyScreen(
        title = t("Az este zárása", "The night's wrap-up"),
        heading = Heading(
            subtitle = t("díjak és statisztika", "awards and statistics"),
            tag = "winner",
            onBack = { controller.back() },
            backLabel = strings(language).back,
        ),
        bottomBar = {
            if (awards.isNotEmpty()) {
                BigButton(t("Kép megosztása", "Share the picture"), icon = "share-network", onClick = {
                    scope.launch { platform.share(layer.toImageBitmap()) }
                })
                PartySecondaryButton(
                    t("Este lezárása, új este", "Close the night, start a new one"),
                    { closing = true },
                    icon = "confetti",
                )
            }
            TextLink(strings(language).mainMenu, { controller.goTo(Screen.HOME) }, icon = "house")
        },
    ) {
        MixStandings(controller)
        if (awards.isEmpty()) {
            EmptyState(
                "trophy",
                t("Még nincs díj", "No awards yet"),
                t("Még nem játszottatok semmit.", "You haven't played anything yet."),
                hu.partygames.ui.designsystem.Accents.gold,
            )
        } else {
            val profiles = controller.online.seats.associate { it.name.trim() to it.facts }
            AwardCard(awards, profiles, language, layer)
            NightTrivia(controller.evening.night, language)
            NightStats(controller)
        }
    }
}

/** The odd things the numbers say, one card each. */
@Composable
internal fun NightTrivia(night: Map<String, NightRecord>, language: Language) {
    val facts = nightFacts(night)
    if (facts.isEmpty()) return
    SectionTitle(LocalizedText("Érdekességek", "Odd facts")[language])
    facts.forEach { fact ->
        SectionCard(accent = Palette.violet) {
            Text(fact[language], style = LocalPartyType.current.bodyM, color = Palette.tx)
        }
    }
}

/** Who played how much, and the runs of wins. */
@Composable
private fun NightStats(controller: AppController) {
    val language = controller.language
    fun t(hu: String, en: String) = LocalizedText(hu, en)[language]
    val type = LocalPartyType.current
    SectionTitle(t("Statisztika", "Statistics"))
    controller.evening.night.standings().forEach { (name, record) ->
        SectionCard {
            Text(name, style = type.titleM, color = Palette.tx)
            val games = t("${record.games} játék", plural(record.games, "game"))
            val wins = t("${record.wins} győzelem", plural(record.wins, "win"))
            val points = t("${record.points} pont", plural(record.points, "point"))
            Text("$games · $wins · $points", style = type.bodyM, color = Palette.tx2)
            if (record.bestStreak > 1) {
                val best = t("Leghosszabb sorozat: ${record.bestStreak}", "Longest run: ${record.bestStreak}")
                Text(best, style = type.bodyM, color = Palette.yellow)
            }
        }
    }
    val together = controller.evening.together
    if (together.games > 0) {
        SectionCard(accent = Palette.teal) {
            Text(t("Együtt", "Together"), style = type.titleM, color = Palette.tx)
            val games = t("${together.games} játék", plural(together.games, "game"))
            val points = t("${together.points} pont", plural(together.points, "point"))
            Text("$games · $points", style = type.bodyM, color = Palette.tx2)
        }
    }
}
