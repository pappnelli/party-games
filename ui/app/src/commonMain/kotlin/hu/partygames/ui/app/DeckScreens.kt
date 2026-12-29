package hu.partygames.ui.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import hu.partygames.core.content.LocalizedText
import hu.partygames.core.model.Language
import hu.partygames.core.model.Player
import hu.partygames.core.text.NameTemplate
import hu.partygames.games.deck.SpinnerAction
import hu.partygames.games.deck.SpinnerRules
import hu.partygames.games.deck.SpinnerState
import hu.partygames.games.deck.TruthOrDareAction
import hu.partygames.games.deck.TruthOrDareState
import hu.partygames.games.neverhaveiever.NhieAction
import hu.partygames.games.neverhaveiever.NhieView
import hu.partygames.ui.designsystem.BigButton
import hu.partygames.ui.designsystem.BigTitle
import hu.partygames.ui.designsystem.BodyText
import hu.partygames.ui.designsystem.IconGrad
import hu.partygames.ui.designsystem.LocalPartyType
import hu.partygames.ui.designsystem.NoteRow
import hu.partygames.ui.designsystem.Notice
import hu.partygames.ui.designsystem.Palette
import hu.partygames.ui.designsystem.SecondaryButton as PartySecondaryButton
import hu.partygames.ui.designsystem.SectionTitle
import hu.partygames.ui.designsystem.TextLink

/** Used by "Never have I ever" and "Who is most likely to". */
@Composable
internal fun PickDeckScreen(play: Play<NhieAction, NhieView>, question: LocalizedText) {
    val view = play.view
    val statement = view.statement ?: return
    val round = "${play.t("Kör", "Round")} ${view.round}/${view.totalRounds}"
    val most = LocalGame.current?.id == "most-likely"
    val name = gameName(play.language, round)
    GameFrame(
        play = play,
        title = name,
        end = NhieAction.EndGame,
        heading = deckHeading(
            play.t("kérdés-pakli", "question deck"),
            "${view.round}/${view.totalRounds}",
        ),
        moment = round,
        actions = {
            BigButton(play.t("Következő", "Next"), onClick = { play.send(NhieAction.FinishRound) })
        },
        aside = {
            TextLink(
                play.t("Passz", "Pass"),
                { play.send(NhieAction.SkipCard) },
                color = Palette.pink,
                icon = "caret-right",
            )
        },
    ) {
        RoleLine("megaphone", "${play.t("Felolvassa", "Reading")}: ${view.reader.name}", IconGrad.TEAL)
        DeckCard(view.players, view.reader.language, name) { statement[it] }
        if (most) TogetherCount(play.language)
        Text(
            shared(view.players, play.language) { question[it] },
            Modifier.fillMaxWidth(),
            style = LocalPartyType.current.titleM,
            color = Palette.tx,
            textAlign = TextAlign.Center,
        )
        PlayerChips(view.players, view.confessed) { play.send(NhieAction.ToggleConfessed(it)) }
        if (view.storyMode && view.confessed.isNotEmpty()) {
            Notice(play.t("Meséljétek el! (30 mp)", "Tell the story! (30 s)"))
        }
    }
}

@Composable
internal fun SpinnerScreen(play: Play<SpinnerAction, SpinnerState>) {
    val view = play.view
    val card = view.card ?: return
    val names = view.cast.map { it.name }
    fun render(text: LocalizedText, language: Language) =
        NameTemplate.render(text[language], names, language == Language.HU)

    val count = "${view.round}/${view.totalRounds}"
    val name = gameName(play.language, count)
    GameFrame(
        play = play,
        title = name,
        end = SpinnerAction.End,
        heading = deckHeading(null, count),
        moment = count,
        actions = {
            BigButton(play.t("Következő", "Next"), onClick = { play.send(SpinnerAction.Next) })
        },
        aside = {
            TextLink(
                play.t("Passz", "Pass"),
                { play.send(SpinnerAction.Skip) },
                color = Palette.pink,
                icon = "caret-right",
            )
        },
    ) {
        if ("rule" in card.tags) NoteRow(play.t("Új szabály!", "New rule!"))
        DeckCard(view.players, play.language, "$name · ${play.t("kártya", "card")} ${view.round}") {
            render(card.text, it)
        }
        if (play.profile.drinking == 0) {
            Note(play.t("Alkoholmentes mód: „igyál” helyett mínusz pont.", "Alcohol-free: lose points, don't drink."))
        }
        Text(
            play.t("Koppints arra, aki iszik:", "Tap whoever drinks:"),
            style = LocalPartyType.current.titleM,
            color = Palette.tx,
        )
        PlayerChips(view.players, view.selected) { play.send(SpinnerAction.Toggle(it)) }
        ActiveRules(play)
    }
}

/** The rules drawn earlier that still hold. */
@Composable
private fun ActiveRules(play: Play<SpinnerAction, SpinnerState>) {
    val view = play.view
    if (view.activeRules.isEmpty()) return
    SectionTitle(play.t("Érvényes szabályok", "Rules in force"))
    view.activeRules.forEach { rule ->
        val left = if (rule.roundsLeft == SpinnerRules.UNTIL_NEXT) {
            play.t("A köv. szabályig", "Until the next rule")
        } else {
            "${play.t("Még", "Left")}: ${rule.roundsLeft}"
        }
        val language = play.language
        val text = NameTemplate.render(rule.card.text[language], rule.names, language == Language.HU)
        NoteRow(text, trailing = left)
    }
}

@Composable
internal fun TruthOrDareScreen(play: Play<TruthOrDareAction, TruthOrDareState>) {
    val view = play.view
    val card = view.card
    val language = view.current.language
    fun t(hu: String, en: String) = LocalizedText(hu, en)[language]

    val kind = when (view.chosenTruth) {
        true -> t("felelsz", "truth")
        false -> t("mersz", "dare")
        null -> null
    }
    GameFrame(
        play = play,
        title = view.current.name,
        end = TruthOrDareAction.End,
        heading = deckHeading(
            kind ?: t("felelsz vagy mersz", "truth or dare"),
            "${t("Kör", "Turn")} ${view.turn + 1}",
        ),
        actions = {
            if (card != null) {
                BigButton(t("Megcsináltam", "Done"), icon = "check-circle", onClick = {
                    play.send(TruthOrDareAction.Done)
                })
                FlowRow(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                    TextLink(t("Nem vállalom", "I refuse"), { play.send(TruthOrDareAction.Refuse) }, icon = "x-circle")
                    val other = t("Másik kártya", "Another card")
                    TextLink(other, { play.send(TruthOrDareAction.Skip) }, icon = "shuffle")
                }
            }
        },
    ) {
        if (card == null) {
            Choice(play, view.current, ::t)
        } else {
            val wild = strings(language).spiceLevels.getOrNull(card.spice)
            val title = (kind ?: "").replaceFirstChar { it.uppercase() }
            DeckCard(view.players, language, title, wild?.let { "${strings(language).spice}: $it" }) { card.text[it] }
        }
    }
}

/** Truth or dare, before the player has picked. */
@Composable
private fun Choice(play: Play<TruthOrDareAction, TruthOrDareState>, player: Player, t: (String, String) -> String) {
    val type = LocalPartyType.current
    Column {
        BodyText(t("Most te jössz:", "Your turn:"))
        BigTitle(player.name, 84, player.light)
        BodyText(
            t("Válassz, mielőtt a többiek döntenek helyetted.", "Choose before the others choose for you."),
        )
    }
    BigButton(t("Felelek", "Truth"), icon = "question", onClick = { play.send(TruthOrDareAction.Choose(true)) })
    PartySecondaryButton(
        t("Merek", "Dare"),
        { play.send(TruthOrDareAction.Choose(false)) },
        icon = "fire",
    )
}
