package hu.partygames.ui.app

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import hu.partygames.core.content.LocalizedText
import hu.partygames.core.model.Language
import hu.partygames.games.roles.ChameleonAction
import hu.partygames.games.roles.ChameleonPhase
import hu.partygames.games.roles.ChameleonState
import hu.partygames.games.roles.FrequencyAction
import hu.partygames.games.roles.FrequencyPhase
import hu.partygames.games.roles.FrequencyState
import hu.partygames.games.roles.LifeboatAction
import hu.partygames.games.roles.LifeboatPhase
import hu.partygames.games.roles.LifeboatState
import hu.partygames.games.roles.topicName
import hu.partygames.games.roles.topicWords
import hu.partygames.ui.designsystem.BigButton
import hu.partygames.ui.designsystem.SectionCard

@Composable
internal fun ChameleonScreen(play: Play<ChameleonAction, ChameleonState>) {
    val view = play.view
    val topic = view.topic ?: return

    @Composable
    fun WordList(language: Language, highlight: Int?) {
        val others = if (language == play.language) otherLanguages(view.players, language) else emptyList()
        fun joined(pick: (String) -> String) =
            (listOf(language) + others).map { pick(topic.text[it]) }.distinct().joinToString(" / ")
        SectionCard {
            Text(joined { it.topicName() }, style = MaterialTheme.typography.titleLarge)
            BadCardButton(topic.text, language)
            topic.text[language].topicWords().indices.forEach { index ->
                val word = joined { it.topicWords()[index] }
                Text(
                    if (index == highlight) "👉 $word" else word,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (index == highlight) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                )
            }
        }
    }

    GameFrame(play = play, title = "${view.round}/${view.totalRounds}", end = ChameleonAction.End) {
        when (view.phase) {
            ChameleonPhase.PASS -> HandOver(view.peeker) { play.send(ChameleonAction.Peek) }

            ChameleonPhase.SECRET -> {
                val language = view.peeker.language
                fun t(hu: String, en: String) = LocalizedText(hu, en)[language]
                if (view.chameleon == view.peeker.id) {
                    Headline(t("🦎 Te vagy a kakukktojás!", "🦎 You are the chameleon!"))
                    Note(t("Nem tudod a szót. Blöffölj!", "You don't know the word. Bluff!"))
                } else {
                    Note(t("A titkos szó a kijelölt:", "The secret word is highlighted:"))
                }
                WordList(language, view.secretWord)
                BigButton(t("Láttam, elrejtem", "Got it, hide"), onClick = { play.send(ChameleonAction.Hide) })
            }

            ChameleonPhase.DISCUSS -> {
                Note(
                    play.t(
                        "Körben mindenki mond egy szót a titkos szóról. Kezd: ${view.starter.name}.",
                        "Everyone says one word about the secret. ${view.starter.name} starts.",
                    ),
                )
                WordList(play.language, null)
                BigButton(play.t("Szavazzunk", "Let's vote"), onClick = { play.send(ChameleonAction.GoVote) })
            }

            ChameleonPhase.VOTE -> {
                Headline(play.t("3, 2, 1, mutass rá!", "3, 2, 1, point!"))
                Note(play.t("Kire mutattak a legtöbben?", "Who got the most fingers?"))
                PlayerChips(view.players, emptySet()) { play.send(ChameleonAction.Accuse(it)) }
            }

            ChameleonPhase.GUESS -> {
                Headline(play.t("Lebukott: ${view.accused?.name}!", "Caught: ${view.accused?.name}!"))
                Note(play.t("Utolsó esély: tippelje meg a szót!", "Last chance: guess the word!"))
                WordList(play.language, null)
                BigButton(play.t("Eltalálta", "Guessed it"), onClick = { play.send(ChameleonAction.Guess(true)) })
                SecondaryButton(play.t("Nem találta el", "Missed")) { play.send(ChameleonAction.Guess(false)) }
            }

            ChameleonPhase.RESULT -> {
                val chameleon = view.players.firstOrNull { it.id == view.chameleon }
                Headline("🦎 ${chameleon?.name}")
                Note(
                    if (view.chameleonWon) {
                        play.t("A kakukktojás nyert!", "The chameleon wins!")
                    } else {
                        play.t("A társaság nyert!", "The group wins!")
                    },
                )
                WordList(play.language, view.secretWord)
                BigButton(play.t("Következő", "Next"), onClick = { play.send(ChameleonAction.Next) })
            }
        }
    }
}

@Composable
internal fun LifeboatScreen(play: Play<LifeboatAction, LifeboatState>) {
    val view = play.view
    val scenario = view.scenario ?: return

    GameFrame(play = play, title = "${view.round}/${view.totalRounds}", end = LifeboatAction.End) {
        BilingualCard(view.players, play.language, scenario.text) { scenario.text[it] }
        when (view.phase) {
            LifeboatPhase.SCENARIO -> {
                Note(
                    play.t(
                        "Mindenki kap egy szerepet, és ennyi ideje van megvédeni magát: ${view.seconds} mp.",
                        "Everyone gets a role and ${view.seconds} seconds to plead their case.",
                    ),
                )
                BigButton(play.t("Kezdjük", "Begin"), onClick = { play.send(LifeboatAction.Begin) })
            }

            LifeboatPhase.SPEECH -> {
                val speaker = view.speakingPlayer
                Headline(speaker.name)
                val role = view.roleOf(view.speaker).text
                BilingualCard(view.players, speaker.language, role) { role[it] }
                if (play.profile.intimacy >= 2) {
                    Note(play.t("Mondj egy valódi képességedet is!", "Mention one real skill of yours too!"))
                }
                Countdown(view.seconds, view.round to view.speaker) {}
                BigButton(play.t("Következő beszélő", "Next speaker"), onClick = {
                    play.send(LifeboatAction.NextSpeaker)
                })
            }

            LifeboatPhase.VOTE -> {
                Headline(play.t("Kit mentetek meg?", "Who do you save?"))
                view.players.forEachIndexed { index, player ->
                    val role = shared(view.players, play.language) { view.roleOf(index).text[it] }
                    SecondaryButton("${player.name}: $role") {
                        play.send(LifeboatAction.Save(player.id))
                    }
                }
            }

            LifeboatPhase.RESULT -> {
                Headline("🛟 ${view.saved?.name}")
                BigButton(play.t("Következő", "Next"), onClick = { play.send(LifeboatAction.Next) })
            }
        }
    }
}

@Composable
internal fun FrequencyScreen(play: Play<FrequencyAction, FrequencyState>) {
    val view = play.view
    val spectrum = view.spectrum ?: return

    @OptIn(ExperimentalLayoutApi::class)
    @Composable
    fun Ends(language: Language) {
        val ends = spectrum.text[language].split('|')
        BadCardButton(spectrum.text, language)
        val others = if (language == play.language) otherLanguages(view.players, language) else emptyList()
        val (left, right) = ends.indices.map { side ->
            (listOf(ends[side]) + others.map { spectrum.text[it].split('|')[side] }).joinToString(" / ")
        }
        // Side by side where they fit, under one another where they do not.
        FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("◀ $left", style = MaterialTheme.typography.titleMedium)
            Text("$right ▶", style = MaterialTheme.typography.titleMedium)
        }
    }

    GameFrame(
        play = play,
        title = "${view.round}/${view.totalRounds} · ${view.teamScore} ★",
        end = FrequencyAction.End,
    ) {
        when (view.phase) {
            FrequencyPhase.PASS -> HandOver(view.psychic) { play.send(FrequencyAction.ShowTarget) }

            FrequencyPhase.SECRET -> {
                val language = view.psychic.language
                fun t(hu: String, en: String) = LocalizedText(hu, en)[language]
                Ends(language)
                Dial(guess = null, target = view.target, zones = view.zones)
                Note(t("Jegyezd meg a célt, és találj ki egy kulcsszót!", "Remember the target and think of a clue!"))
                BigButton(t("Elrejtem a célt", "Hide the target"), onClick = {
                    play.send(FrequencyAction.HideTarget)
                })
            }

            FrequencyPhase.GUESS -> {
                Ends(play.language)
                Note(
                    play.t(
                        "${view.psychic.name} mondja a kulcsszót, ti tekerjétek!",
                        "${view.psychic.name} gives the clue, you turn the dial!",
                    ),
                )
                Dial(guess = view.guess, target = null, zones = view.zones) { play.send(FrequencyAction.Turn(it)) }
                BigButton(play.t("Ez a tippünk", "Lock it in"), onClick = { play.send(FrequencyAction.Lock) })
            }

            FrequencyPhase.REVEAL -> {
                Ends(play.language)
                Dial(guess = view.guess, target = view.target, zones = view.zones)
                Headline("+${view.points} ★")
                BigButton(play.t("Következő", "Next"), onClick = { play.send(FrequencyAction.Next) })
            }
        }
    }
}

/** A horizontal scale from 0 to 100 with the scoring zones and the guess marker. */
@Composable
private fun Dial(guess: Int?, target: Int?, zones: List<Int>, onTurn: ((Int) -> Unit)? = null) {
    val track = MaterialTheme.colorScheme.surfaceVariant
    val zone = MaterialTheme.colorScheme.tertiary
    val marker = MaterialTheme.colorScheme.primary
    val turn = rememberUpdatedState(onTurn)
    Canvas(
        Modifier.fillMaxWidth().height(96.dp)
            .pointerInput(Unit) {
                detectTapGestures { turn.value?.invoke((it.x * 100 / size.width).toInt()) }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures { change, _ ->
                    turn.value?.invoke((change.position.x * 100 / size.width).toInt())
                }
            },
    ) {
        val unit = size.width / 100
        drawRoundRect(track, size = size, cornerRadius = CornerRadius(24f))
        if (target != null) {
            // Wider zones first, so the best one is drawn on top.
            zones.reversed().forEachIndexed { index, distance ->
                val from = (target - distance).coerceAtLeast(0)
                val to = (target + distance).coerceAtMost(100)
                drawRect(
                    zone.copy(alpha = 0.3f + 0.3f * index),
                    topLeft = Offset(from * unit, 0f),
                    size = Size((to - from) * unit, size.height),
                )
            }
        }
        if (guess != null) {
            drawLine(marker, Offset(guess * unit, 0f), Offset(guess * unit, size.height), strokeWidth = 12f)
        }
    }
}
