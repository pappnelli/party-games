package hu.partygames.ui.app

import hu.partygames.games.cards.Rulebook
import hu.partygames.games.cards.Rulebooks
import hu.partygames.games.cards.ScoreKeeper
import hu.partygames.games.cards.ScoreRules

/** The companions for games played with real cards: one per rulebook. */
internal fun companionGames() = Rulebooks.map { book ->
    GameEntry(
        ScoreKeeper(book),
        GameFamily.COMPANION,
        book.name,
        book.summary,
        companionRules(book),
    ) { CompanionScreen(book, it) }
}

private fun companionRules(book: Rulebook): Map<String, RuleText> = mapOf(
    ScoreRules.TARGET to RuleText(
        text("Eddig megy (pont)", "Play to (points)"),
        mapOf(0 to text("nincs határ", "no limit")),
    ),
    ScoreRules.PAIRS to RuleText(text("Párban, szemben ülő társsal", "In pairs, partners opposite")),
    ScoreRules.OWN to RuleText(text("Saját szabályotok", "Your own rule")),
) + book.houseRules.associate { it.key to RuleText(it.label) }
