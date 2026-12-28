package hu.partygames.ui.app

import androidx.compose.runtime.Composable
import hu.partygames.core.model.Language
import hu.partygames.games.roles.ChameleonAction
import hu.partygames.games.roles.ChameleonPhase
import hu.partygames.games.roles.ChameleonState
import hu.partygames.games.roles.LifeboatAction
import hu.partygames.games.roles.LifeboatPhase
import hu.partygames.games.roles.LifeboatState
import hu.partygames.games.roles.topicName
import hu.partygames.games.roles.topicWords
import hu.partygames.ui.designsystem.Accents
import hu.partygames.ui.designsystem.BigButton
import hu.partygames.ui.designsystem.Caption
import hu.partygames.ui.designsystem.IconGrad
import hu.partygames.ui.designsystem.RoleReveal
import hu.partygames.ui.designsystem.SecondaryButton as PartySecondaryButton
import hu.partygames.ui.designsystem.SectionCard
import hu.partygames.ui.designsystem.Shout
import hu.partygames.ui.designsystem.VoteRow
import hu.partygames.ui.designsystem.WordGrid

@Composable
internal fun ChameleonScreen(play: Play<ChameleonAction, ChameleonState>) {
    val view = play.view
    view.topic ?: return
    val round = "${view.round}/${view.totalRounds}"
    val (subtitle, tag) = when (view.phase) {
        ChameleonPhase.PASS, ChameleonPhase.SECRET -> play.t("titkos", "secret") to "shhh"
        ChameleonPhase.DISCUSS -> play.t("beszélgetés", "talk") to "talk"
        ChameleonPhase.VOTE -> play.t("szavazás", "vote") to "vote!"
        ChameleonPhase.GUESS -> play.t("utolsó esély", "last chance") to "guess!"
        ChameleonPhase.RESULT -> play.t("eredmény", "result") to if (view.chameleonWon) "shhh" else "busted"
    }

    GameFrame(
        play = play,
        title = gameName(play.language, round),
        end = ChameleonAction.End,
        heading = deckHeading(subtitle, tag, round),
        moment = round,
        actions = { ChameleonButtons(play) },
    ) {
        when (view.phase) {
            ChameleonPhase.PASS -> HandOver(view.peeker, Accents.violet) { play.send(ChameleonAction.Peek) }

            ChameleonPhase.SECRET -> ChameleonSecret(play)

            ChameleonPhase.DISCUSS -> {
                Centered(
                    play.t(
                        "Körben mindenki mond egy szót a titkos szóról. Kezd: ${view.starter.name}.",
                        "Everyone says one word about the secret. ${view.starter.name} starts.",
                    ),
                )
                Words(play, play.language, null)
            }

            ChameleonPhase.VOTE -> {
                Shout("hand-pointing", play.t("3, 2, 1, mutass rá!", "3, 2, 1, point!"))
                Centered(play.t("Kire mutattak a legtöbben?", "Who got the most fingers?"))
                TogetherCount(play.language)
                PlayerChips(view.players, emptySet()) { play.send(ChameleonAction.Accuse(it)) }
                Words(play, play.language, null)
            }

            ChameleonPhase.GUESS -> {
                Shout("ghost", play.t("Lebukott: ${view.accused?.name}!", "Caught: ${view.accused?.name}!"))
                Centered(play.t("Utolsó esély: tippelje meg a szót!", "Last chance: guess the word!"))
                Words(play, play.language, null)
            }

            ChameleonPhase.RESULT -> {
                val chameleon = view.players.firstOrNull { it.id == view.chameleon }
                val verdict = if (view.chameleonWon) {
                    play.t("A kakukktojás nyert!", "The chameleon wins!")
                } else {
                    play.t("A társaság nyert!", "The group wins!")
                }
                RoleReveal("ghost", play.t("a kakukktojás", "the chameleon"), chameleon?.name.orEmpty())
                Shout("trophy", verdict, grad = IconGrad.GOLD)
                Words(play, play.language, view.secretWord)
            }
        }
    }
}

@Composable
private fun ChameleonButtons(play: Play<ChameleonAction, ChameleonState>) {
    val violet = Accents.violet
    when (play.view.phase) {
        ChameleonPhase.SECRET -> BigButton(
            play.view.peeker.t("Láttam, elrejtem", "Got it, hide"),
            onClick = { play.send(ChameleonAction.Hide) },
            accent = violet,
            icon = "eye-slash",
        )

        ChameleonPhase.DISCUSS -> BigButton(
            play.t("Szavazzunk", "Let's vote"),
            onClick = { play.send(ChameleonAction.GoVote) },
            accent = violet,
        )

        ChameleonPhase.GUESS -> {
            BigButton(
                play.t("Eltalálta", "Guessed it"),
                onClick = { play.send(ChameleonAction.Guess(true)) },
                accent = Accents.green,
                icon = "check-circle",
            )
            PartySecondaryButton(
                play.t("Nem találta el", "Missed"),
                { play.send(ChameleonAction.Guess(false)) },
                accent = violet,
                icon = "x-circle",
            )
        }

        ChameleonPhase.RESULT -> BigButton(
            play.t("Következő", "Next"),
            onClick = { play.send(ChameleonAction.Next) },
            accent = violet,
        )

        ChameleonPhase.PASS, ChameleonPhase.VOTE -> Unit
    }
}

@Composable
private fun ChameleonSecret(play: Play<ChameleonAction, ChameleonState>) {
    val view = play.view
    val topic = view.topic ?: return
    val peeker = view.peeker
    val kicker = peeker.t("titkos szereped", "your secret role")
    if (view.chameleon == peeker.id) {
        RoleReveal("ghost", kicker, peeker.t("Te vagy a kakukktojás!", "You are the chameleon!"))
        Centered(peeker.t("Nem tudod a szót. Blöffölj!", "You don't know the word. Bluff!"))
    } else {
        val word = view.secretWord?.let { topic.text[peeker.language].topicWords()[it] }.orEmpty()
        RoleReveal("eye", peeker.t("a titkos szó", "the secret word"), word)
        Centered(peeker.t("Mindenki tudja, csak a kakukktojás nem.", "Everyone knows it except the chameleon."))
    }
    Words(play, peeker.language, view.secretWord.takeIf { view.chameleon != peeker.id })
}

/** The topic's words, with the group's other languages where the whole table reads them. */
@Composable
private fun Words(play: Play<ChameleonAction, ChameleonState>, language: Language, picked: Int?) {
    val view = play.view
    val topic = view.topic ?: return
    val others = if (language == play.language) otherLanguages(view.players, language) else emptyList()
    fun joined(pick: (String) -> String) =
        (listOf(language) + others).map { pick(topic.text[it]) }.distinct().joinToString(" / ")
    SectionCard(accent = Accents.violet.glow) {
        Caption(joined { it.topicName() })
        WordGrid(topic.text[language].topicWords().indices.map { index -> joined { it.topicWords()[index] } }, picked)
    }
    BadCardButton(topic.text, language)
}

@Composable
internal fun LifeboatScreen(play: Play<LifeboatAction, LifeboatState>) {
    val view = play.view
    val scenario = view.scenario ?: return
    val round = "${view.round}/${view.totalRounds}"
    val subtitle = when (view.phase) {
        LifeboatPhase.SCENARIO -> play.t("helyzet", "scenario")
        LifeboatPhase.SPEECH -> play.t("beszéd", "speech")
        LifeboatPhase.VOTE -> play.t("szavazás", "vote")
        LifeboatPhase.RESULT -> play.t("eredmény", "result")
    }

    GameFrame(
        play = play,
        title = gameName(play.language, round),
        end = LifeboatAction.End,
        heading = deckHeading(subtitle, "save me", round),
        moment = round,
        actions = { LifeboatButtons(play) },
    ) {
        if (view.phase != LifeboatPhase.VOTE) {
            DeckCard(view.players, play.language, play.t("Szcenárió", "Scenario"), accent = Accents.violet) {
                scenario.text[it]
            }
        }
        when (view.phase) {
            LifeboatPhase.SCENARIO -> Centered(
                play.t(
                    "Mindenki kap egy szerepet, és ennyi ideje van megvédeni magát: ${view.seconds} mp.",
                    "Everyone gets a role and ${view.seconds} seconds to plead their case.",
                ),
            )

            LifeboatPhase.SPEECH -> Speech(play)

            LifeboatPhase.VOTE -> {
                Shout("lifebuoy", play.t("Kit mentetek meg?", "Who do you save?"))
                view.players.forEachIndexed { index, player ->
                    val role = shared(view.players, play.language) { view.roleOf(index).text[it] }
                    VoteRow(player.name, role, "lifebuoy") { play.send(LifeboatAction.Save(player.id)) }
                }
            }

            LifeboatPhase.RESULT ->
                RoleReveal("lifebuoy", play.t("megmenekült", "saved"), view.saved?.name.orEmpty())
        }
    }
}

@Composable
private fun Speech(play: Play<LifeboatAction, LifeboatState>) {
    val view = play.view
    val speaker = view.speakingPlayer
    BigName(play.t("most beszél", "speaking now"), speaker.name, Accents.violet)
    DeckCard(view.players, speaker.language, speaker.t("Szerepe", "Role"), accent = Accents.violet) {
        view.roleOf(view.speaker).text[it]
    }
    if (play.profile.intimacy >= 2) {
        Caption(play.t("Mondj egy valódi képességedet is!", "Mention one real skill of yours too!"))
    }
    Countdown(view.seconds, view.round to view.speaker, ring = Accents.violet) {}
}

@Composable
private fun LifeboatButtons(play: Play<LifeboatAction, LifeboatState>) {
    val (text, action) = when (play.view.phase) {
        LifeboatPhase.SCENARIO -> play.t("Kezdjük", "Begin") to LifeboatAction.Begin
        LifeboatPhase.SPEECH -> play.t("Következő beszélő", "Next speaker") to LifeboatAction.NextSpeaker
        LifeboatPhase.RESULT -> play.t("Következő", "Next") to LifeboatAction.Next
        LifeboatPhase.VOTE -> return
    }
    BigButton(text, onClick = { play.send(action) }, accent = Accents.violet)
}
