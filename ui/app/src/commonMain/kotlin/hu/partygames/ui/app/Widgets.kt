package hu.partygames.ui.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.FlowRowScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import hu.partygames.core.content.LocalizedText
import hu.partygames.core.engine.GameView
import hu.partygames.core.model.Language
import hu.partygames.core.model.Player
import hu.partygames.core.model.PlayerId
import hu.partygames.ui.designsystem.Accent
import hu.partygames.ui.designsystem.Accents
import hu.partygames.ui.designsystem.BigButton
import hu.partygames.ui.designsystem.BodyText
import hu.partygames.ui.designsystem.ChaosBar
import hu.partygames.ui.designsystem.Chip
import hu.partygames.ui.designsystem.ChipRow
import hu.partygames.ui.designsystem.CountdownRing
import hu.partygames.ui.designsystem.Heading
import hu.partygames.ui.designsystem.IconBox
import hu.partygames.ui.designsystem.IconGrad
import hu.partygames.ui.designsystem.LocalPartyType
import hu.partygames.ui.designsystem.NoteRow
import hu.partygames.ui.designsystem.Palette
import hu.partygames.ui.designsystem.PartyDialog
import hu.partygames.ui.designsystem.PartyIcon
import hu.partygames.ui.designsystem.PartyScreen
import hu.partygames.ui.designsystem.SecondaryButton as PartySecondaryButton
import hu.partygames.ui.designsystem.Spacing
import hu.partygames.ui.designsystem.TextLink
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
    /** A second small link beside "end game", such as passing a card. */
    aside: @Composable FlowRowScope.() -> Unit = {},
    heading: Heading = Heading(),
    /** Changes with every round or turn; the table's twists are redrawn by it. */
    moment: String = title,
    content: @Composable ColumnScope.() -> Unit,
) {
    val leave = LocalLeave.current
    DisposableEffect(leave) {
        leave.listening = true
        onDispose {
            leave.listening = false
            leave.asked = false
        }
    }
    PartyScreen(
        title = title,
        heading = heading.copy(onBack = { leave.asked = true }, backLabel = play.t("Játék vége", "End game")),
        bottomBar = {
            actions()
            // The second link moves under the first when both do not fit on a line.
            FlowRow(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Spacing.block, Alignment.CenterHorizontally),
            ) {
                aside()
                TextLink(play.t("Játék vége", "End game"), { leave.asked = true }, icon = "x-circle")
            }
        },
    ) {
        val wide = LocalShelf.current.columns > 1
        val chaos = LocalChaos.current
        val twists = LocalTwists.current
        val extras = @Composable {
            chaos?.let {
                ChaosBar(
                    play.t("Szabálykártya · koppints a másikért", "Rule card · tap for another"),
                    shared(play.view.players, play.language) { language -> it.text[language] },
                    it.another,
                )
                BadCardButton(it.text, play.language)
            }
            TwistBar(twists, moment) { play.t(it.hu, it.en) }
        }
        // A second column only when there is something to put in it.
        if (wide && (chaos != null || twists?.chosen?.isNotEmpty() == true)) {
            TwoColumns(first = content, second = { extras() }, firstWeight = 2f)
        } else {
            extras()
            content()
        }
        val water = LocalWaterReminder.current
        play.view.players.filter { water && it.id in play.thirsty }.forEach {
            val drink = LocalizedText("Jöhet egy pohár víz", "Time for a glass of water")[it.language]
            NoteRow("${it.name}: $drink", "drop", IconGrad.TEAL)
        }
    }
    if (leave.asked) {
        PartyDialog(
            onDismiss = { leave.asked = false },
            icon = "sign-out",
            title = play.t("Vége a játéknak?", "End the game?"),
            body = play.t(
                "A gyűjtött pontok megmaradnak, és az eredményhez ugrunk.",
                "The points so far are kept, and we jump to the results.",
            ),
        ) {
            BigButton(play.t("Igen, nézzük az eredményt", "Yes, show the results"), icon = "ranking", onClick = {
                leave.asked = false
                play.send(end)
            })
            PartySecondaryButton(play.t("Maradunk", "Keep playing"), { leave.asked = false }, icon = "caret-left")
        }
    }
}

/** The game on the screen, for its name in the header. */
internal val LocalGame = staticCompositionLocalOf<GameEntry<*, *, *>?> { null }

/** Whether the app may remind a heavy drinker to have some water. */
val LocalWaterReminder = staticCompositionLocalOf { true }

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

@Composable
internal fun PlayerChips(players: List<Player>, selected: Set<PlayerId>, onClick: (PlayerId) -> Unit) {
    ChipRow {
        players.forEach { player ->
            Chip(player.name, onClick = { onClick(player.id) }, selected = player.id in selected)
        }
    }
}

@Composable
internal fun SecondaryButton(text: String, onClick: () -> Unit) {
    PartySecondaryButton(text, onClick)
}

@Composable
internal fun Headline(text: String) {
    val style = LocalPartyType.current.displayM.copy(color = Palette.tx)
    WholeWords(text, style, Modifier.fillMaxWidth())
}

/** Everybody's points in one wrapping line, for a screen with no room for a list. */
@Composable
internal fun Scoreline(players: List<Player>, scores: Map<PlayerId, Int>) {
    val ranking = players.sortedByDescending { scores[it.id] ?: 0 }
    Text(
        ranking.joinToString("   ") { "${it.name}: ${scores[it.id] ?: 0}" },
        style = LocalPartyType.current.titleM,
        color = Palette.yellow,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
internal fun Note(text: String) {
    BodyText(text)
}

/** "Pass the phone to X" before showing something only they may see. */
@Composable
internal fun HandOver(player: Player, accent: Accent = Accents.orange, onShow: () -> Unit) {
    val grad = when (accent) {
        Accents.violet -> IconGrad.VIOLET
        Accents.teal -> IconGrad.TEAL
        Accents.yellow -> IconGrad.YELLOW
        else -> IconGrad.ORANGE
    }
    val language = player.language
    fun t(hu: String, en: String) = LocalizedText(hu, en)[language]
    val type = LocalPartyType.current
    Column(
        Modifier.fillMaxWidth().padding(vertical = Spacing.block),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.large),
    ) {
        Text(t("Add a telefont neki:", "Pass the phone to:"), style = type.bodyL, color = Palette.tx2)
        WholeWords(player.name, type.displayL.copy(brush = accent.brush))
        IconBox("eye-slash", grad, size = 92.dp)
        BodyText(t("A többiek ne nézzenek ide!", "Everyone else, look away!"), align = TextAlign.Center)
        Text(
            "pass it!",
            Modifier.padding(bottom = Spacing.medium).clearAndSetSemantics {}.graphicsLayer { rotationZ = -6f },
            style = type.displayL.copy(fontFamily = type.fonts.graffiti, fontWeight = FontWeight.Normal),
            color = accent.glow.copy(alpha = 0.5f),
        )
        BigButton(t("Én vagyok, mutasd", "It's me, show it"), onClick = onShow, accent = accent, icon = "eye")
    }
}

/** Counts down from [seconds]; restarts whenever [key] changes. */
@Composable
internal fun Countdown(seconds: Int, key: Any, ring: Accent? = null, caption: String? = null, onDone: () -> Unit) {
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
    val shown = if (left < 60 && ring == null) "$left" else "${left / 60}:${(left % 60).toString().padStart(2, '0')}"
    if (ring != null) {
        CountdownRing(shown, left.toFloat() / seconds.coerceAtLeast(1), left <= URGENT, ring, caption)
        return
    }
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Spacing.medium, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PartyIcon("timer", grad = IconGrad.YELLOW, size = 30.dp)
        Text(shown, style = LocalPartyType.current.numberL, color = Palette.yellow)
    }
}

private const val URGENT = 10
