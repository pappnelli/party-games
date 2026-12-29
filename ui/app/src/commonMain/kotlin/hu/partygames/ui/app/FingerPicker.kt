package hu.partygames.ui.app

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import hu.partygames.core.content.LocalizedText
import hu.partygames.core.engine.drawFingers
import hu.partygames.core.model.Language
import hu.partygames.core.model.Player
import hu.partygames.ui.designsystem.BigButton
import hu.partygames.ui.designsystem.Chip
import hu.partygames.ui.designsystem.LocalPartyType
import hu.partygames.ui.designsystem.Palette
import hu.partygames.ui.designsystem.Spacing
import hu.partygames.ui.designsystem.TextLink
import kotlin.random.Random
import kotlinx.coroutines.delay

/** How long the fingers have to stay as they are before the draw. */
private const val HOLD_MS = 2_500L
private const val MAX_TEAMS = 4
internal val TEAM_COLORS = listOf(Color(0xFFFF4D8D), Color(0xFF22C3E6), Color(0xFFFFB627), Color(0xFF7ED957))

private class Finger(val at: Offset, val team: Int? = null)

/** Everybody puts a finger on the screen, and the phone picks who starts or splits them into teams. */
@Composable
internal fun FingerPicker(
    language: Language,
    names: List<Player>,
    onStarter: (String) -> Unit,
    onTeams: (Map<String, Int>) -> Unit,
    onClose: () -> Unit,
) {
    fun t(hu: String, en: String) = LocalizedText(hu, en)[language]
    val platform = LocalPlatform.current
    var teams by remember { mutableStateOf(1) }
    val fingers = remember { mutableStateMapOf<Long, Finger>() }
    var drawn by remember { mutableStateOf(false) }
    val needed = maxOf(teams, 2)
    // Changes when a finger arrives or leaves, not when one moves: that restarts the countdown.
    val who = fingers.keys.sorted().joinToString()

    LaunchedEffect(who, teams, drawn) {
        if (drawn || fingers.size < needed) return@LaunchedEffect
        delay(HOLD_MS)
        val ids = fingers.keys.sorted()
        val result = drawFingers(ids.size, teams, Random)
        ids.forEachIndexed { index, id -> fingers[id]?.let { fingers[id] = Finger(it.at, result[index]) } }
        drawn = true
        platform.alarm()
    }

    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxSize(), color = Palette.bg, contentColor = Palette.tx) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                // Scrolls sideways where the four do not fit, so that none of them wraps.
                Row(Modifier.horizontalScroll(rememberScrollState()), Arrangement.spacedBy(Spacing.small)) {
                    for (option in 1..MAX_TEAMS) {
                        val teamsLabel = "$option ${t("csapat", "teams")}"
                        Chip(
                            if (option == 1) t("Ki kezd?", "Who starts?") else teamsLabel,
                            selected = teams == option,
                            onClick = {
                                teams = option
                                fingers.clear()
                                drawn = false
                            },
                        )
                    }
                }
                val hint = when {
                    drawn && teams == 1 -> t("A kiszínezett ujj kezd!", "The coloured finger starts!")
                    drawn -> t("Az egyforma színűek egy csapat.", "Same colour, same team.")
                    fingers.size >= needed -> t("Tartsátok…", "Hold still…")
                    else -> t("Mindenki tegye le egy ujját, és tartsa ott.", "Everyone put a finger down and hold it.")
                }
                Text(
                    hint,
                    Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center,
                    style = LocalPartyType.current.titleM,
                    color = Palette.tx,
                )
                val idle = Palette.tx3
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    Canvas(
                        Modifier.fillMaxSize().pointerInput(Unit) {
                            awaitPointerEventScope {
                                while (true) {
                                    val event = awaitPointerEvent()
                                    event.changes.filter { it.type != PointerType.Mouse }.forEach { change ->
                                        val id = change.id.value
                                        change.consume()
                                        if (change.pressed) {
                                            // A new finger after a draw starts the next one.
                                            if (drawn && id !in fingers) {
                                                fingers.clear()
                                                drawn = false
                                            }
                                            fingers[id] = Finger(change.position, fingers[id]?.team)
                                        } else if (!drawn) {
                                            fingers.remove(id)
                                        }
                                    }
                                }
                            }
                        },
                    ) {
                        fingers.values.forEach { finger ->
                            val color = finger.team?.let { TEAM_COLORS[it] } ?: idle
                            if (finger.team != null) drawCircle(color.copy(alpha = 0.4f), 48.dp.toPx(), finger.at)
                            drawCircle(color, 48.dp.toPx(), finger.at, style = Stroke(8.dp.toPx()))
                        }
                    }
                }
                // The phone cannot tell whose finger it was, so the table says it.
                if (drawn && teams == 1 && names.isNotEmpty()) {
                    StarterRow(t("Kié az ujj?", "Whose finger?"), names, null) { it?.let(onStarter) }
                }
                if (drawn && teams > 1 && names.size >= teams) Colours(language, names, teams, onTeams)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                    TextLink(t("Bezárás", "Close"), onClose, icon = "x-circle")
                }
            }
        }
    }
}

/** Everybody taps themselves until the colour is that of their finger; then these are the teams of the evening. */
@Composable
private fun Colours(language: Language, names: List<Player>, teams: Int, onTeams: (Map<String, Int>) -> Unit) {
    fun t(hu: String, en: String) = LocalizedText(hu, en)[language]
    var given by remember(teams) { mutableStateOf(emptyMap<String, Int>()) }
    val light = { player: Player -> TEAM_COLORS[given[player.name] ?: 0] }
    PeopleRow(t("Koppints magadra a színedig.", "Tap yourself to your colour."), names, { it.name in given }, light) {
        given = given + (it.name to ((given[it.name] ?: -1) + 1) % teams)
    }
    if (given.size == names.size && given.values.toSet().size > 1) {
        BigButton(t("Legyenek ezek a csapatok", "Keep these teams"), { onTeams(given) })
    }
}
