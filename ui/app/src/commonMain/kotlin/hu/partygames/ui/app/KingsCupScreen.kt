package hu.partygames.ui.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import hu.partygames.core.content.LocalizedText
import hu.partygames.games.cards.CardRuleType
import hu.partygames.games.cards.KingsCupAction
import hu.partygames.games.cards.KingsCupState
import hu.partygames.games.cards.KingsCupTexts
import hu.partygames.games.cards.PlayingCard
import hu.partygames.ui.designsystem.Accents
import hu.partygames.ui.designsystem.BigButton
import hu.partygames.ui.designsystem.BodyText
import hu.partygames.ui.designsystem.Caption
import hu.partygames.ui.designsystem.CrownMeter
import hu.partygames.ui.designsystem.Field
import hu.partygames.ui.designsystem.IconGrad
import hu.partygames.ui.designsystem.Palette
import hu.partygames.ui.designsystem.PlayCard
import hu.partygames.ui.designsystem.SectionCard
import hu.partygames.ui.designsystem.Shout

private const val KINGS = 4
private const val LONGEST_RULE = 80

internal val CardRuleNames: Map<CardRuleType, LocalizedText> = mapOf(
    CardRuleType.TEXT_ONLY to LocalizedText("csak szöveg", "text only"),
    CardRuleType.DRAWER_DRINKS to LocalizedText("a húzó iszik", "drawer drinks"),
    CardRuleType.EVERYONE_DRINKS to LocalizedText("mindenki iszik", "everyone drinks"),
    CardRuleType.CHOSEN_DRINK to LocalizedText("kijelöltek isznak", "chosen drink"),
    CardRuleType.LASTING_ROLE to LocalizedText("tartós szerep", "lasting role"),
    CardRuleType.NEW_RULE to LocalizedText("új szabály", "new rule"),
    CardRuleType.KINGS_CUP to LocalizedText("királykupa", "king's cup"),
    CardRuleType.MINI_GAME to LocalizedText("mini-játék", "mini game"),
)

/** The group's own wording of a rank, or the built-in one in every language at the table. */
@Composable
private fun Play<KingsCupAction, KingsCupState>.wording(rank: Int): String = view.texts[rank]
    ?: (listOf(language) + otherLanguages(view.players, language)).joinToString("\n") { KingsCupTexts[rank - 1][it] }

@Composable
internal fun KingsCupScreen(play: Play<KingsCupAction, KingsCupState>) {
    val view = play.view
    val card = view.card
    var newRule by remember(view.turn) { mutableStateOf("") }
    val left = "${view.cardsLeft} ${play.t("lap", "cards")}"

    GameFrame(
        play = play,
        title = gameName(play.language, left),
        end = KingsCupAction.End,
        heading = deckHeading(play.t("húzás", "draw"), "king!", left),
        moment = "${view.turn}",
        actions = {
            if (card == null) {
                BigButton(
                    play.t("Húzz lapot", "Draw a card"),
                    onClick = { play.send(KingsCupAction.Draw) },
                    accent = Accents.green,
                    icon = "cards",
                )
            } else {
                BigButton(play.t("Következő játékos", "Next player"), accent = Accents.green, onClick = {
                    play.send(KingsCupAction.AddRule(newRule))
                    play.send(KingsCupAction.Next)
                })
            }
        },
    ) {
        CrownMeter(view.kings, KINGS, play.t("királyok", "kings"))
        BigName(play.t("most húz", "drawing now"), view.drawer.name, Accents.green)
        if (card != null) {
            CardSpot { PlayCard(PlayingCard.RANKS[card.rank - 1], card.suit, big = true) }
            SectionCard(accent = Palette.green) {
                view.type?.let { Caption(CardRuleNames.getValue(it)[play.language], Palette.green) }
                BodyText(play.wording(card.rank))
            }
            Drawn(play, newRule) { newRule = it.take(LONGEST_RULE) }
        }
        InForce(play)
    }
}

/** What the drawn card asks for, beyond reading it. */
@Composable
private fun Drawn(play: Play<KingsCupAction, KingsCupState>, newRule: String, write: (String) -> Unit) {
    val view = play.view
    when (view.type) {
        CardRuleType.CHOSEN_DRINK -> {
            Centered(play.t("Koppints arra, aki iszik:", "Tap whoever drinks:"))
            PlayerChips(view.players, view.selected) { play.send(KingsCupAction.Toggle(it)) }
        }

        CardRuleType.NEW_RULE -> Field(newRule, write, label = play.t("Az új szabály", "The new rule"))

        CardRuleType.KINGS_CUP -> if (view.kings >= KINGS) {
            Shout("wine", play.t("A kupa a tiéd!", "The cup is yours!"), Accents.yellow, IconGrad.YELLOW)
        }

        CardRuleType.MINI_GAME -> {
            val side = LocalSideGame.current
            SecondaryButton(play.t("Bomba most", "Play Bomb now")) { side("bomb") }
            SecondaryButton(play.t("Kategóriák most", "Play Categories now")) { side("categories") }
        }

        else -> Unit
    }
}

@Composable
private fun InForce(play: Play<KingsCupAction, KingsCupState>) {
    val view = play.view
    if (view.roles.isEmpty() && view.houseRules.isEmpty()) return
    SectionCard {
        Caption(play.t("Érvényben", "In force"))
        view.roles.forEach { (rank, player) ->
            BodyText("${PlayingCard.RANKS[rank - 1]} · ${player.name}: ${play.wording(rank)}")
        }
        view.houseRules.forEach { RoleLine("push-pin", it, IconGrad.GREEN) }
    }
}
