package hu.partygames.ui.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import hu.partygames.core.content.LocalizedText
import hu.partygames.core.engine.GameView
import hu.partygames.core.model.Language
import hu.partygames.core.model.Player
import hu.partygames.core.model.PlayerId
import hu.partygames.ui.designsystem.BigButton
import hu.partygames.ui.designsystem.BigTitle
import hu.partygames.ui.designsystem.BodyText
import hu.partygames.ui.designsystem.ChaosBar
import hu.partygames.ui.designsystem.CountdownRing
import hu.partygames.ui.designsystem.Heading
import hu.partygames.ui.designsystem.IconGrad
import hu.partygames.ui.designsystem.LocalPartyType
import hu.partygames.ui.designsystem.NoteRow
import hu.partygames.ui.designsystem.Palette
import hu.partygames.ui.designsystem.PartyDialog
import hu.partygames.ui.designsystem.PartyIcon
import hu.partygames.ui.designsystem.PartyScreen
import hu.partygames.ui.designsystem.PersonLight
import hu.partygames.ui.designsystem.SecondaryButton as PartySecondaryButton
import hu.partygames.ui.designsystem.SecretSign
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
    aside: @Composable RowScope.() -> Unit = {},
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
        heading = heading.copy(
            onBack = { leave.asked = true },
            backLabel = play.t("Játék vége", "End game"),
            backIcon = "x",
            small = true,
            low = true,
            beat = moment,
        ),
        bottomBar = {
            // A small link such as passing a card stands beside the main button, not under it.
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Spacing.medium, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f, fill = false), Arrangement.spacedBy(Spacing.small)) { actions() }
                aside()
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
                BadCardButton(it.text, play.language, trade = false)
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
            title = play.t("Vége a játéknak?", "End the game?"),
            body = play.t(
                "A gyűjtött pontok megmaradnak, és az eredményhez ugrunk.",
                "The points so far are kept, and we jump to the results.",
            ),
        ) {
            BigButton(play.t("Jöhet az eredmény", "On to the results"), onClick = {
                leave.asked = false
                leave.confirmed = true
                play.send(end)
            })
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                TextLink(play.t("Maradunk", "Stay"), { leave.asked = false }, icon = "caret-left")
            }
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

/** Everybody as a light, in full rows; without [onClick] it only shows who is meant. */
@Composable
internal fun PlayerChips(players: List<Player>, selected: Set<PlayerId>, onClick: ((PlayerId) -> Unit)?) {
    val inRow = when (players.size) {
        in 0..4 -> maxOf(players.size, 3)
        5, 9, 10 -> 5
        6 -> 3
        else -> 4
    }
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.tiny)) {
        players.chunked(inRow).forEach { row ->
            Row(Modifier.fillMaxWidth()) {
                row.forEach { player ->
                    val size = if (players.size > FEW) 50.dp else 62.dp
                    PersonLight(
                        player.name,
                        player.light,
                        player.id in selected,
                        Modifier.weight(1f),
                        size,
                        onClick?.let { tap -> { tap(player.id) } },
                    )
                }
                repeat(inRow - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

private const val FEW = 4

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
        color = Palette.tx,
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
internal fun HandOver(player: Player, onShow: () -> Unit) {
    val language = player.language
    fun t(hu: String, en: String) = LocalizedText(hu, en)[language]
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.medium)) {
        Column {
            BodyText(t("Add a telefont neki:", "Pass the phone to:"))
            BigTitle(player.name, 88, player.light)
        }
        SecretSign(t("A többiek ne nézzenek ide!", "Everyone else, look away!"), open = false)
        BigButton(t("Én vagyok, mutasd", "It's me, show it"), onClick = onShow)
    }
}

/** Counts down from [seconds]; restarts whenever [key] changes. */
@Composable
internal fun Countdown(seconds: Int, key: Any, ring: Boolean = false, caption: String? = null, onDone: () -> Unit) {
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
    val shown = if (left < 60 && !ring) "$left" else "${left / 60}:${(left % 60).toString().padStart(2, '0')}"
    if (ring) {
        CountdownRing(shown, left.toFloat() / seconds.coerceAtLeast(1), left <= URGENT, caption = caption)
        return
    }
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Spacing.medium, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PartyIcon("timer", grad = IconGrad.LIGHT, size = 28.dp)
        Text(shown, style = LocalPartyType.current.numberL, color = Palette.tx)
    }
}

private const val URGENT = 10
