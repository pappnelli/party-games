package hu.partygames.ui.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import hu.partygames.core.content.LocalizedText
import hu.partygames.games.deck.ParanoiaAction
import hu.partygames.games.deck.ParanoiaPhase
import hu.partygames.games.deck.ParanoiaState
import hu.partygames.games.deck.ProvocateurAction
import hu.partygames.games.deck.ProvocateurPhase
import hu.partygames.games.deck.ProvocateurState
import hu.partygames.ui.designsystem.Accents
import hu.partygames.ui.designsystem.BigButton
import hu.partygames.ui.designsystem.BodyText
import hu.partygames.ui.designsystem.Caption
import hu.partygames.ui.designsystem.Gradients
import hu.partygames.ui.designsystem.IconGrad
import hu.partygames.ui.designsystem.LocalPartyType
import hu.partygames.ui.designsystem.Palette
import hu.partygames.ui.designsystem.PartyIcon
import hu.partygames.ui.designsystem.SecondaryButton as PartySecondaryButton
import hu.partygames.ui.designsystem.SectionCard
import hu.partygames.ui.designsystem.Spacing
import hu.partygames.ui.designsystem.WholeWords

@Composable
internal fun ParanoiaScreen(play: Play<ParanoiaAction, ParanoiaState>) {
    val view = play.view
    val round = "${view.round}/${view.totalRounds}"

    GameFrame(
        play = play,
        title = gameName(play.language, round),
        end = ParanoiaAction.End,
        heading = deckHeading(play.t("titkos kérdés", "secret question"), "psst", "${play.t("Kör", "Round")} $round"),
        moment = round,
        actions = {
            if (view.phase == ParanoiaPhase.RESULT) {
                BigButton(play.t("Következő", "Next"), onClick = { play.send(ParanoiaAction.Next) })
            }
        },
    ) {
        when (view.phase) {
            ParanoiaPhase.PASS -> HandOver(view.asker) { play.send(ParanoiaAction.ShowQuestion) }
            ParanoiaPhase.SECRET -> Secret(play)
            ParanoiaPhase.COIN -> Coin(play)
            ParanoiaPhase.RESULT -> Outcome(play)
        }
    }
}

/** The question only the asker reads, and the names to answer with. */
@Composable
private fun Secret(play: Play<ParanoiaAction, ParanoiaState>) {
    val view = play.view
    val language = view.asker.language
    fun t(hu: String, en: String) = LocalizedText(hu, en)[language]
    view.question?.let {
        SectionCard(accent = Palette.pink) {
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.small)) {
                PartyIcon("eye-slash", grad = IconGrad.PINK, size = 20.dp)
                Caption(t("csak te látod", "only you can see this"), Palette.pink)
            }
            val style = LocalPartyType.current.titleL.copy(fontSize = 24.sp, lineHeight = 29.sp)
            Text(it.text[language], style = style, color = Palette.tx)
        }
        BadCardButton(it.text, language)
    }
    BodyText(
        t("Mondd ki hangosan a nevet, aztán koppints rá:", "Say the name out loud, then tap it:"),
        Modifier.fillMaxWidth(),
        TextAlign.Center,
    )
    PlayerChips(view.players.filter { it.id != view.asker.id }, emptySet()) {
        play.send(ParanoiaAction.Name(it))
    }
}

/** The name is out; the coin decides whether the question follows. */
@Composable
private fun Coin(play: Play<ParanoiaAction, ParanoiaState>) {
    val named = play.view.named?.name.orEmpty()
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Caption(play.t("a válasz", "the answer"))
        WholeWords(named, LocalPartyType.current.displayL.copy(brush = Gradients.title))
    }
    BigButton(
        play.t("Pénzfeldobás", "Flip the coin"),
        onClick = { play.send(ParanoiaAction.FlipCoin) },
        accent = Accents.gold,
        icon = "coin",
    )
    BodyText(
        play.t(
            "Vajon mi volt a kérdés? Döntsön az érme!",
            "What was the question? Let the coin decide!",
        ),
        Modifier.fillMaxWidth(),
        TextAlign.Center,
    )
}

@Composable
private fun Outcome(play: Play<ParanoiaAction, ParanoiaState>) {
    val view = play.view
    val question = view.question
    if (view.revealed && question != null) {
        Headline(play.t("Kiderült!", "Revealed!"))
        DeckCard(view.players, play.language, play.t("A kérdés volt", "The question was")) { question.text[it] }
    } else {
        Headline(play.t("Titok marad", "It stays secret"))
        PartySecondaryButton(
            play.t("${view.named?.name} iszik, és megtudja", "${view.named?.name} drinks to find out"),
            { play.send(ParanoiaAction.PayToKnow) },
            icon = "beer-stein",
        )
    }
}

@Composable
internal fun ProvocateurScreen(play: Play<ProvocateurAction, ProvocateurState>) {
    val view = play.view
    val statement = view.statement ?: return
    val round = "${view.round}/${view.totalRounds}"

    GameFrame(
        play = play,
        title = gameName(play.language, round),
        end = ProvocateurAction.End,
        heading = deckHeading(play.t("vita", "debate"), "fight!", "${play.t("Kör", "Round")} $round"),
        moment = round,
        actions = {
            when (view.phase) {
                ProvocateurPhase.INTRO -> BigButton(play.t("Indulhat a vita", "Start the debate"), onClick = {
                    play.send(ProvocateurAction.StartDebate)
                })

                ProvocateurPhase.DEBATE -> BigButton(
                    play.t("Elég, szavazzunk", "Enough, let's vote"),
                    onClick = { play.send(ProvocateurAction.EndDebate) },
                    icon = "users-three",
                )

                ProvocateurPhase.VOTE -> Unit
            }
        },
    ) {
        RoleLine("mask-happy", "${play.t("Provokátor", "Provocateur")}: ${view.provocateur.name}")
        DeckCard(view.players, view.provocateur.language, play.t("Állítás", "Statement")) { statement.text[it] }
        Debate(play)
    }
}

/** What is under the statement: the task, the clock, or the vote. */
@Composable
private fun Debate(play: Play<ProvocateurAction, ProvocateurState>) {
    val view = play.view
    fun note(hu: String, en: String) = play.t(hu, en)
    when (view.phase) {
        ProvocateurPhase.INTRO -> BodyText(
            note(
                "Védd meg ezt az állítást, akár hiszel benne, akár nem. A cél: felhúzni a többieket.",
                "Defend this statement whether you believe it or not. Goal: wind the others up.",
            ),
            Modifier.fillMaxWidth(),
            TextAlign.Center,
        )

        ProvocateurPhase.DEBATE ->
            Countdown(view.seconds, view.round, ring = Accents.pink, caption = note("vita", "debate")) {
                play.send(ProvocateurAction.EndDebate)
            }

        ProvocateurPhase.VOTE -> {
            Note(note("Ki kapta fel legjobban a vizet?", "Who got the most worked up?"))
            PlayerChips(view.players.filter { it.id != view.provocateur.id }, emptySet()) {
                play.send(ProvocateurAction.Vote(it))
            }
            SecondaryButton(note("Senki, mindenki higgadt maradt", "Nobody, all stayed cool")) {
                play.send(ProvocateurAction.Vote(null))
            }
        }
    }
}
