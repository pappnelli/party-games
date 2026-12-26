package hu.partygames.ui.app

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import hu.partygames.core.content.LocalizedText
import hu.partygames.core.model.Language
import hu.partygames.core.text.NameTemplate
import hu.partygames.games.deck.ParanoiaAction
import hu.partygames.games.deck.ParanoiaPhase
import hu.partygames.games.deck.ParanoiaState
import hu.partygames.games.deck.ProvocateurAction
import hu.partygames.games.deck.ProvocateurPhase
import hu.partygames.games.deck.ProvocateurState
import hu.partygames.games.deck.SpinnerAction
import hu.partygames.games.deck.SpinnerRules
import hu.partygames.games.deck.SpinnerState
import hu.partygames.games.deck.TruthOrDareAction
import hu.partygames.games.deck.TruthOrDareState
import hu.partygames.games.neverhaveiever.NhieAction
import hu.partygames.games.neverhaveiever.NhieView
import hu.partygames.ui.designsystem.BigButton
import hu.partygames.ui.designsystem.SectionCard

/** Used by "Never have I ever" and "Who is most likely to". */
@Composable
internal fun PickDeckScreen(play: Play<NhieAction, NhieView>, question: LocalizedText) {
    val view = play.view
    val statement = view.statement ?: return
    GameFrame(
        play = play,
        title = "${play.t("Kör", "Round")} ${view.round}/${view.totalRounds}",
        end = NhieAction.EndGame,
        actions = {
            BigButton(play.t("Következő", "Next"), onClick = { play.send(NhieAction.FinishRound) })
            TextButton(onClick = { play.send(NhieAction.SkipCard) }) {
                Text(play.t("Passz, másik kártyát", "Pass, another card"))
            }
        },
    ) {
        Text("${play.t("Felolvassa", "Reading")}: ${view.reader.name}", color = MaterialTheme.colorScheme.secondary)
        BilingualCard(view.players, view.reader.language, statement) { statement[it] }
        Text(shared(view.players, play.language) { question[it] }, style = MaterialTheme.typography.titleLarge)
        PlayerChips(view.players, view.confessed) { play.send(NhieAction.ToggleConfessed(it)) }
        if (view.storyMode && view.confessed.isNotEmpty()) {
            Text(play.t("Meséljétek el! (30 mp)", "Tell the story! (30 s)"), color = MaterialTheme.colorScheme.tertiary)
        }
    }
}

@Composable
internal fun SpinnerScreen(play: Play<SpinnerAction, SpinnerState>) {
    val view = play.view
    val card = view.card ?: return
    val names = view.cast.map { it.name }
    fun render(text: LocalizedText, language: Language, cast: List<String> = names) =
        NameTemplate.render(text[language], cast, language == Language.HU)

    GameFrame(
        play = play,
        title = "${view.round}/${view.totalRounds}",
        end = SpinnerAction.End,
        actions = {
            BigButton(play.t("Következő", "Next"), onClick = { play.send(SpinnerAction.Next) })
            TextButton(onClick = { play.send(SpinnerAction.Skip) }) { Text(play.t("Passz", "Pass")) }
        },
    ) {
        if ("rule" in card.tags) {
            Text(play.t("📌 Új szabály", "📌 New rule"), color = MaterialTheme.colorScheme.tertiary)
        }
        BilingualCard(view.players, play.language, card.text) { render(card.text, it) }
        if (play.profile.drinking == 0) {
            Note(play.t("Alkoholmentes mód: „igyál” helyett mínusz pont.", "Alcohol-free: lose points, don't drink."))
        }
        Note(play.t("Koppints arra, aki iszik:", "Tap whoever drinks:"))
        PlayerChips(view.players, view.selected) { play.send(SpinnerAction.Toggle(it)) }
        view.activeRules.forEach { rule ->
            SectionCard {
                Text("📌 ${render(rule.card.text, play.language, rule.names)}")
                if (rule.roundsLeft == SpinnerRules.UNTIL_NEXT) {
                    Note(play.t("A következő szabályig", "Until the next rule"))
                } else {
                    Note("${play.t("Még", "Rounds left")}: ${rule.roundsLeft}")
                }
            }
        }
    }
}

@Composable
internal fun TruthOrDareScreen(play: Play<TruthOrDareAction, TruthOrDareState>) {
    val view = play.view
    val card = view.card
    val language = view.current.language
    fun t(hu: String, en: String) = LocalizedText(hu, en)[language]

    GameFrame(
        play = play,
        title = view.current.name,
        end = TruthOrDareAction.End,
        actions = {
            if (card != null) {
                BigButton(t("Megcsináltam", "Done"), onClick = { play.send(TruthOrDareAction.Done) })
                SecondaryButton(t("Nem vállalom", "I refuse")) { play.send(TruthOrDareAction.Refuse) }
                TextButton(onClick = { play.send(TruthOrDareAction.Skip) }) {
                    Text(t("Másik kártya", "Another card"))
                }
            }
        },
    ) {
        if (card == null) {
            BigButton(t("Felelek", "Truth"), onClick = { play.send(TruthOrDareAction.Choose(true)) })
            BigButton(t("Merek", "Dare"), onClick = { play.send(TruthOrDareAction.Choose(false)) })
        } else {
            BilingualCard(view.players, language, card.text) { card.text[it] }
        }
    }
}

@Composable
internal fun ParanoiaScreen(play: Play<ParanoiaAction, ParanoiaState>) {
    val view = play.view
    val asker = view.asker
    val question = view.question
    fun t(hu: String, en: String) = LocalizedText(hu, en)[asker.language]

    GameFrame(play = play, title = "${view.round}/${view.totalRounds}", end = ParanoiaAction.End) {
        when (view.phase) {
            ParanoiaPhase.PASS -> HandOver(asker) { play.send(ParanoiaAction.ShowQuestion) }

            ParanoiaPhase.SECRET -> {
                Note(t("Magadban olvasd el:", "Read it silently:"))
                question?.let {
                    SectionCard { Text(it.text[asker.language], style = MaterialTheme.typography.titleLarge) }
                    BadCardButton(it.text, asker.language)
                }
                Note(t("Mondd ki hangosan a nevet, és koppints rá:", "Say the name out loud, then tap it:"))
                PlayerChips(view.players.filter { it.id != asker.id }, emptySet()) {
                    play.send(ParanoiaAction.Name(it))
                }
            }

            ParanoiaPhase.COIN -> {
                Headline(view.named?.name.orEmpty())
                Note(play.t("Vajon mi volt a kérdés? Döntsön az érme!", "What was the question? Let the coin decide!"))
                BigButton(play.t("🪙 Pénzfeldobás", "🪙 Flip the coin"), onClick = {
                    play.send(ParanoiaAction.FlipCoin)
                })
            }

            ParanoiaPhase.RESULT -> {
                if (view.revealed && question != null) {
                    Headline(play.t("Kiderült!", "Revealed!"))
                    BilingualCard(view.players, play.language, question.text) { question.text[it] }
                } else {
                    Headline(play.t("Titok marad 🤫", "It stays secret 🤫"))
                    SecondaryButton(
                        play.t("${view.named?.name} iszik, és megtudja", "${view.named?.name} drinks to find out"),
                    ) { play.send(ParanoiaAction.PayToKnow) }
                }
                BigButton(play.t("Következő", "Next"), onClick = { play.send(ParanoiaAction.Next) })
            }
        }
    }
}

@Composable
internal fun ProvocateurScreen(play: Play<ProvocateurAction, ProvocateurState>) {
    val view = play.view
    val statement = view.statement ?: return

    GameFrame(play = play, title = "${view.round}/${view.totalRounds}", end = ProvocateurAction.End) {
        Text(
            "😈 ${play.t("Provokátor", "Provocateur")}: ${view.provocateur.name}",
            style = MaterialTheme.typography.titleLarge,
        )
        BilingualCard(view.players, view.provocateur.language, statement.text) { statement.text[it] }
        when (view.phase) {
            ProvocateurPhase.INTRO -> {
                Note(
                    play.t(
                        "Védd meg ezt az állítást, akár hiszel benne, akár nem. A cél: felhúzni a többieket.",
                        "Defend this statement whether you believe it or not. Goal: wind the others up.",
                    ),
                )
                BigButton(play.t("Indulhat a vita", "Start the debate"), onClick = {
                    play.send(ProvocateurAction.StartDebate)
                })
            }

            ProvocateurPhase.DEBATE -> {
                Countdown(view.seconds, view.round) { play.send(ProvocateurAction.EndDebate) }
                SecondaryButton(play.t("Elég, szavazzunk", "Enough, let's vote")) {
                    play.send(ProvocateurAction.EndDebate)
                }
            }

            ProvocateurPhase.VOTE -> {
                Note(play.t("Ki kapta fel legjobban a vizet?", "Who got the most worked up?"))
                PlayerChips(view.players.filter { it.id != view.provocateur.id }, emptySet()) {
                    play.send(ProvocateurAction.Vote(it))
                }
                SecondaryButton(play.t("Senki, mindenki higgadt maradt", "Nobody, all stayed cool")) {
                    play.send(ProvocateurAction.Vote(null))
                }
            }
        }
    }
}
