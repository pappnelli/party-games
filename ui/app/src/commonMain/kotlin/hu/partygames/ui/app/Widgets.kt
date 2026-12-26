package hu.partygames.ui.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import hu.partygames.core.content.LocalizedText
import hu.partygames.core.engine.GameView
import hu.partygames.core.model.Language
import hu.partygames.core.model.Player
import hu.partygames.core.model.PlayerId
import hu.partygames.ui.designsystem.BigButton
import hu.partygames.ui.designsystem.PartyScreen
import hu.partygames.ui.designsystem.SectionCard
import hu.partygames.ui.designsystem.WholeWords
import kotlinx.coroutines.delay

/**
 * Common frame of every game screen: content, main actions and "end game".
 * Water reminders appear under the content.
 */
@Composable
internal fun <A : Any, V : GameView> GameFrame(
    play: Play<A, V>,
    title: String,
    end: A,
    actions: @Composable ColumnScope.() -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    PartyScreen(
        title = title,
        bottomBar = {
            actions()
            TextButton(onClick = { play.send(end) }) { Text(play.t("Játék vége", "End game")) }
        },
    ) {
        LocalChaos.current?.let { chaos ->
            SectionCard(onClick = chaos.another) {
                Text(
                    "🌀 ${shared(play.view.players, play.language) {
                        chaos.text[it]
                    }}",
                    color = MaterialTheme.colorScheme.tertiary,
                )
                BadCardButton(chaos.text, play.language)
            }
        }
        content()
        play.view.players.filter { it.id in play.thirsty }.forEach {
            val water = LocalizedText("Jöhet egy pohár víz", "Time for a glass of water")[it.language]
            Text("💧 ${it.name}: $water", color = MaterialTheme.colorScheme.secondary)
        }
    }
}

/** Whether a mixed group sees shared cards in both languages. */
val LocalBilingual = staticCompositionLocalOf { true }

@Composable
internal fun otherLanguages(players: List<Player>, main: Language): List<Language> =
    if (LocalBilingual.current) players.map { it.language }.distinct() - main else emptyList()

/** A short shared text on one line: the main language first, then the others. */
@Composable
internal fun shared(players: List<Player>, main: Language, text: (Language) -> String): String =
    (listOf(main) + otherLanguages(players, main)).map(text).distinct().let { texts ->
        // Several lines in one language must not run into the next language.
        texts.joinToString(if (texts.any { '\n' in it }) "\n\n" else " / ")
    }

/** Big text in the main language, with the group's other languages below. */
@Composable
internal fun BilingualCard(
    players: List<Player>,
    main: Language,
    card: LocalizedText? = null,
    text: (Language) -> String,
) {
    val others = otherLanguages(players, main)
    SectionCard {
        WholeWords(text(main), MaterialTheme.typography.headlineMedium, Modifier.fillMaxWidth())
        // What a player typed is the same in every language and is shown once.
        others.map(text).distinct().filterNot { it == text(main) }.forEach { other ->
            Text(
                other,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        BadCardButton(card ?: LocalizedText(text(Language.HU), text(Language.EN)), main)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PlayerChips(players: List<Player>, selected: Set<PlayerId>, onClick: (PlayerId) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        players.forEach { player ->
            FilterChip(
                selected = player.id in selected,
                onClick = { onClick(player.id) },
                label = { Text(player.name, style = MaterialTheme.typography.titleMedium) },
            )
        }
    }
}

@Composable
internal fun SecondaryButton(text: String, onClick: () -> Unit) {
    // Less round than the usual pill, whose ends would cut into a text of many lines.
    OutlinedButton(onClick = onClick, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
        WholeWords(text, LocalTextStyle.current)
    }
}

@Composable
internal fun Headline(text: String) {
    WholeWords(text, MaterialTheme.typography.headlineLarge, Modifier.fillMaxWidth())
}

/** Everybody's points in one wrapping line, for a screen with no room for a list. */
@Composable
internal fun Scoreline(players: List<Player>, scores: Map<PlayerId, Int>) {
    val ranking = players.sortedByDescending { scores[it.id] ?: 0 }
    Text(
        ranking.joinToString("   ") { "${it.name}: ${scores[it.id] ?: 0}" },
        style = MaterialTheme.typography.titleLarge,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
internal fun Note(text: String) {
    Text(text, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

/** "Pass the phone to X" before showing something only they may see. */
@Composable
internal fun HandOver(player: Player, onShow: () -> Unit) {
    val language = player.language
    Headline(LocalizedText("Add a telefont neki:", "Pass the phone to:")[language])
    Headline(player.name)
    Note(LocalizedText("A többiek ne nézzenek ide!", "Everyone else, look away!")[language])
    BigButton(LocalizedText("Én vagyok, mutasd", "It's me, show it")[language], onClick = onShow)
}

/** Counts down from [seconds]; restarts whenever [key] changes. */
@Composable
internal fun Countdown(seconds: Int, key: Any, onDone: () -> Unit) {
    var left by remember(key) { mutableStateOf(seconds) }
    val done by rememberUpdatedState(onDone)
    val platform = LocalPlatform.current
    LaunchedEffect(key) {
        while (left > 0) {
            delay(1_000)
            left--
        }
        platform.alarm()
        done()
    }
    Text(
        if (left < 60) "⏱ $left" else "⏱ ${left / 60}:${(left % 60).toString().padStart(2, '0')}",
        style = MaterialTheme.typography.headlineLarge,
        color = MaterialTheme.colorScheme.tertiary,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth(),
    )
}
