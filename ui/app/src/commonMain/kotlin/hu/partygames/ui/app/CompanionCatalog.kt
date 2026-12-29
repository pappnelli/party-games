package hu.partygames.ui.app

import hu.partygames.games.cards.Rulebook
import hu.partygames.games.cards.Rulebooks
import hu.partygames.games.cards.ScoreKeeper
import hu.partygames.games.cards.ScoreRules
import hu.partygames.games.online.table.DuelKeeper
import hu.partygames.games.online.table.DuelKeeperRules

/** The companions for games played with real cards: one per rulebook, and one for the hidden-side fight. */
internal fun companionGames() = scoreCompanions() + duelCompanion()

private fun scoreCompanions() = Rulebooks.map { book ->
    GameEntry(
        ScoreKeeper(book),
        GameFamily.COMPANION,
        book.name,
        book.summary,
        companionRules(book),
    ) { CompanionScreen(book, it) }
}

private fun duelCompanion() = GameEntry(
    DuelKeeper(),
    GameFamily.COMPANION,
    text("Betyárok: életszámláló", "Outlaws: life counter"),
    text("Titkos oldalakat oszt és számolja az életet.", "Deals the hidden sides and counts the lives."),
    mapOf(DuelKeeperRules.LIFE to RuleText(text("Kezdő élet", "Lives at the start"))),
) { DuelKeeperScreen(it) }

private fun companionRules(book: Rulebook): Map<String, RuleText> = mapOf(
    ScoreRules.TARGET to RuleText(
        text("Eddig megy (pont)", "Play to (points)"),
        mapOf(0 to text("nincs határ", "no limit")),
    ),
    ScoreRules.PAIRS to RuleText(text("Párban, szemben ülő társsal", "In pairs, partners opposite")),
    ScoreRules.OWN to RuleText(text("Saját szabályotok", "Your own rule")),
) + book.houseRules.associate { it.key to RuleText(it.label) }
