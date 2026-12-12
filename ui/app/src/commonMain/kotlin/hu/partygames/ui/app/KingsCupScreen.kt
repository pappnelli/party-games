package hu.partygames.ui.app

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import hu.partygames.core.content.LocalizedText
import hu.partygames.games.cards.CardRuleType
import hu.partygames.games.cards.KingsCupAction
import hu.partygames.games.cards.KingsCupState
import hu.partygames.games.cards.KingsCupTexts
import hu.partygames.games.cards.PlayingCard
import hu.partygames.ui.designsystem.BigButton
import hu.partygames.ui.designsystem.SectionCard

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

@Composable
internal fun KingsCupScreen(play: Play<KingsCupAction, KingsCupState>) {
    val view = play.view
    val card = view.card
    var newRule by remember(view.turn) { mutableStateOf("") }
    val others = otherLanguages(view.players, play.language)
    fun wording(rank: Int) = view.texts[rank]
        ?: (listOf(play.language) + others).joinToString("\n") { KingsCupTexts[rank - 1][it] }

    GameFrame(
        play = play,
        title = "👑 ${view.kings}/4 · ${view.cardsLeft}",
        end = KingsCupAction.End,
        actions = {
            if (card == null) {
                BigButton(play.t("Húzz lapot", "Draw a card"), onClick = { play.send(KingsCupAction.Draw) })
            } else {
                BigButton(play.t("Következő játékos", "Next player"), onClick = {
                    play.send(KingsCupAction.AddRule(newRule))
                    play.send(KingsCupAction.Next)
                })
            }
        },
    ) {
        Headline(view.drawer.name)
        if (card != null) {
            Headline(card.label)
            SectionCard {
                Text(wording(card.rank), style = MaterialTheme.typography.titleLarge)
            }
            when (view.type) {
                CardRuleType.CHOSEN_DRINK -> {
                    Note(play.t("Koppints arra, aki iszik:", "Tap whoever drinks:"))
                    PlayerChips(view.players, view.selected) { play.send(KingsCupAction.Toggle(it)) }
                }

                CardRuleType.NEW_RULE -> OutlinedTextField(
                    value = newRule,
                    onValueChange = { newRule = it.take(80) },
                    label = { Text(play.t("Az új szabály", "The new rule")) },
                    modifier = Modifier.fillMaxWidth(),
                )

                CardRuleType.KINGS_CUP -> if (view.kings >= 4) {
                    Headline(play.t("🍷 A kupa a tiéd!", "🍷 The cup is yours!"))
                }

                CardRuleType.MINI_GAME -> {
                    val side = LocalSideGame.current
                    SecondaryButton(play.t("💣 Bomba most", "💣 Play Bomb now")) { side("bomb") }
                    SecondaryButton(play.t("🗂 Kategóriák most", "🗂 Play Categories now")) { side("categories") }
                }

                else -> Unit
            }
        }
        if (view.roles.isNotEmpty() || view.houseRules.isNotEmpty()) {
            SectionCard {
                Text(play.t("Érvényben", "In force"), style = MaterialTheme.typography.titleMedium)
                view.roles.forEach { (rank, player) ->
                    Text("${PlayingCard.RANKS[rank - 1]} · ${player.name}: ${wording(rank)}")
                }
                view.houseRules.forEach { Text("📌 $it") }
            }
        }
    }
}
