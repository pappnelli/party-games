package hu.partygames.ui.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import hu.partygames.core.content.LocalizedText
import hu.partygames.core.model.Award
import hu.partygames.core.model.AwardKind
import hu.partygames.core.model.Language
import hu.partygames.core.model.awards
import hu.partygames.games.online.table.ProfileQuestions
import hu.partygames.ui.designsystem.BigButton
import hu.partygames.ui.designsystem.PartyScreen
import kotlinx.coroutines.launch

private fun Award.title(language: Language): String = when (kind) {
    AwardKind.CHAMPION -> LocalizedText("🏆 Az este bajnoka", "🏆 Champion of the night")
    AwardKind.BLUFFER -> LocalizedText("🦎 A legnagyobb blöffölő", "🦎 The biggest bluffer")
    AwardKind.ARTIST -> LocalizedText("🎨 Az este művésze", "🎨 Artist of the night")
    AwardKind.THIRSTIEST -> LocalizedText("🍻 A legszomjasabb", "🍻 The thirstiest")
    AwardKind.CLEAR_HEAD -> LocalizedText("🧠 A tiszta fejű", "🧠 The clear head")
    AwardKind.UNLUCKY -> LocalizedText("🍀 A legpechesebb", "🍀 The unluckiest")
    AwardKind.REGULAR -> LocalizedText("🎲 A legkitartóbb", "🎲 The most dedicated")
}[language]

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
    Column(
        Modifier.fillMaxWidth()
            .drawWithContent {
                layer.record { this@drawWithContent.drawContent() }
                drawLayer(layer)
            }
            .background(Brush.verticalGradient(listOf(Color(0xFF2B1046), Color(0xFF120E1C))))
            .heightIn(min = 600.dp)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text("Party Games", style = MaterialTheme.typography.headlineLarge, color = MaterialTheme.colorScheme.primary)
        awards.forEach { award ->
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(award.title(language), color = MaterialTheme.colorScheme.secondary)
                Text(
                    award.names.joinToString(),
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White,
                    textAlign = TextAlign.Center,
                )
                Text(award.detail(language), color = MaterialTheme.colorScheme.onSurfaceVariant)
                award.names.mapNotNull { profileLine(it, profiles, language) }.firstOrNull()?.let {
                    Text(it, color = MaterialTheme.colorScheme.tertiary, textAlign = TextAlign.Center)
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

    PartyScreen(
        title = t("Díjátadó", "Awards"),
        bottomBar = {
            if (awards.isNotEmpty()) {
                BigButton(t("Kép megosztása", "Share the picture"), onClick = {
                    scope.launch { platform.share(layer.toImageBitmap()) }
                })
                TextButton(onClick = { controller.evening.night = emptyMap() }) { Text(t("Új este", "New night")) }
            }
            TextButton(onClick = { controller.goTo(Screen.HOME) }) { Text(strings(language).mainMenu) }
        },
    ) {
        MixStandings(controller)
        if (awards.isEmpty()) {
            Text(t("Még nem játszottatok semmit.", "You haven't played anything yet."))
        } else {
            val profiles = controller.online.seats.associate { it.name.trim() to it.facts }
            AwardCard(awards, profiles, language, layer)
        }
    }
}
