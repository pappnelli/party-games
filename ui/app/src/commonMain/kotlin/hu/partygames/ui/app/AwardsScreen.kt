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
import hu.partygames.core.model.Together
import hu.partygames.core.model.awards
import hu.partygames.games.online.table.ProfileQuestions
import hu.partygames.ui.designsystem.Accents
import hu.partygames.ui.designsystem.BigButton
import hu.partygames.ui.designsystem.Caption
import hu.partygames.ui.designsystem.EmptyState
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
    AwardKind.CHAMPION -> LocalizedText("A buli bajnoka", "Champion of the party")
    AwardKind.BLUFFER -> LocalizedText("A legnagyobb blöffölő", "The biggest bluffer")
    AwardKind.ARTIST -> LocalizedText("A buli művésze", "Artist of the party")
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
    val answered = ProfileQuestions.filter { !known[it.key].isNullOrBlank() }.ifEmpty { return null }
    // Always the same one for the same evening, but not the same question for everybody.
    return answered[(name + known.size).hashCode().mod(answered.size)].let { "${it.ask[language]} ${known[it.key]}" }
}

/** A story-shaped card: what is on the screen is exactly what gets shared. */
@Composable
internal fun AwardCard(
    awards: List<Award>,
    nicknames: Map<String, Nickname>,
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
            .padding(Spacing.large),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(Spacing.medium),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Seal()
            Text("Party Games", style = type.displayM.copy(fontSize = 34.sp, color = Palette.tx))
        }
        awards.forEachIndexed { index, award ->
            if (index > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(Palette.line))
            AwardEntry(award, profiles, language)
        }
        // With nothing won yet the picture shows who was who.
        if (awards.isEmpty()) {
            nicknames.entries.take(ON_CARD).forEach { (name, nick) ->
                Text(
                    "$name, ${nick.title[language].replaceFirstChar { it.lowercase() }}",
                    style = type.titleM,
                    color = Palette.tx,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

private const val ON_CARD = 8

@Composable
private fun Seal() {
    val type = LocalPartyType.current
    Box(
        Modifier.size(58.dp).graphicsLayer { rotationZ = 10f }
            .background(Palette.gold.copy(alpha = 0.14f), CircleShape).border(1.5.dp, Palette.gold, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            "VIP\nNIGHT",
            style = type.displayM.copy(fontSize = 11.sp, lineHeight = 12.sp),
            color = Palette.gold,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun AwardEntry(award: Award, profiles: Map<String, Map<String, String>>, language: Language) {
    val type = LocalPartyType.current
    Row(
        Modifier.fillMaxWidth().padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(Spacing.medium),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PartyIcon(award.icon, grad = IconGrad.GOLD, size = 26.dp)
        Column(Modifier.weight(1f)) {
            Text(award.title(language), style = type.bodyM, color = Palette.tx2)
            Text(award.names.joinToString(), style = type.titleL.copy(fontSize = 22.sp), color = Palette.tx)
            award.names.firstNotNullOfOrNull { profileLine(it, profiles, language) }?.let {
                Caption(it, Palette.gold)
            }
        }
        Text(award.detail(language), style = type.bodyM, color = Palette.tx)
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
