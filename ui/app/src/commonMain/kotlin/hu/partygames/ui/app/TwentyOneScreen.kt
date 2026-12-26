package hu.partygames.ui.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import hu.partygames.games.cards.TwentyOneAction
import hu.partygames.games.cards.TwentyOneState
import hu.partygames.ui.designsystem.Accents
import hu.partygames.ui.designsystem.BigButton
import hu.partygames.ui.designsystem.BodyText
import hu.partygames.ui.designsystem.Caption
import hu.partygames.ui.designsystem.Field
import hu.partygames.ui.designsystem.IconGrad
import hu.partygames.ui.designsystem.NeonWord
import hu.partygames.ui.designsystem.Palette
import hu.partygames.ui.designsystem.SectionCard
import hu.partygames.ui.designsystem.Segmented

private const val LONGEST_RULE = 120
private const val SIGN_SIZE = 120

@Composable
internal fun TwentyOneScreen(play: Play<TwentyOneAction, TwentyOneState>) {
    val view = play.view
    val inventor = view.inventor
    var rule by remember(view.houseRules.size) { mutableStateOf("") }
    var saidIt by remember { mutableStateOf(false) }
    val subtitle = if (inventor != null) play.t("új szabály", "new rule") else play.t("számolás", "counting")
    val rules = "${view.houseRules.size} ${play.t("szabály", "rules")}"

    GameFrame(
        play = play,
        title = gameName(play.language, subtitle),
        end = TwentyOneAction.End,
        heading = deckHeading(subtitle, "21!", rules),
        moment = rules,
        actions = {
            if (inventor != null) {
                BigButton(
                    inventor.t("Hozzáadom", "Add it"),
                    onClick = { play.send(TwentyOneAction.AddRule(rule)) },
                    enabled = rule.isNotBlank(),
                    accent = Accents.green,
                )
                if (view.idea != null) {
                    SecondaryButton(inventor.t("Másik ötlet", "Another idea")) {
                        play.send(TwentyOneAction.OtherIdea)
                    }
                }
            }
        },
    ) {
        if (inventor != null) {
            BigName(inventor.t("szabályt hoz", "makes a rule"), inventor.name, Accents.green)
            view.idea?.let { idea ->
                SectionCard(accent = Palette.green, onClick = { rule = idea.text[inventor.language] }) {
                    Caption(inventor.t("Ötlet · koppints, ha tetszik", "Idea · tap to take it"), Palette.green)
                    BodyText(idea.text[inventor.language])
                }
                BadCardButton(idea.text, inventor.language)
            }
            Field(rule, { rule = it.take(LONGEST_RULE) }, label = inventor.t("Az új szabály", "The new rule"))
        } else {
            CardSpot { NeonWord("21", Palette.green, SIGN_SIZE) }
            Centered(
                play.t(
                    "Számoljatok körben 1-től 21-ig! Aki a 21-et mondja, új szabályt hoz.",
                    "Count round from 1 to 21! Whoever says 21 makes a rule.",
                ),
            )
            Segmented(
                listOf(play.t("Ki rontott?", "Who slipped?"), play.t("Ki mondta a 21-et?", "Who said 21?")),
                if (saidIt) 1 else 0,
            ) { saidIt = it == 1 }
            PlayerChips(view.players, emptySet()) {
                play.send(if (saidIt) TwentyOneAction.Reached(it) else TwentyOneAction.Mistake(it))
                saidIt = false
            }
        }
        if (view.houseRules.isNotEmpty()) {
            SectionCard { view.houseRules.forEach { RoleLine("push-pin", it, IconGrad.GREEN) } }
        }
        val slips = view.players.filter { (view.mistakes[it.id] ?: 0) > 0 }
        if (slips.isNotEmpty()) Centered(slips.joinToString { "${it.name}: ${view.mistakes[it.id]}×" })
    }
}
