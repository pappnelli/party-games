package hu.partygames.core.content

import hu.partygames.core.model.OwnCard
import hu.partygames.core.model.OwnPack

private const val ENOUGH = 10

private fun t(hu: String, en: String) = LocalizedText(hu, en)

/** A kind of card within a deck. */
data class CardTag(val tag: String, val label: LocalizedText)

/**
 * A deck the group can add cards to.
 *
 * @param fields what a card is made of.
 * @param enough below this many, own cards are only mixed in, never played alone.
 */
data class EditableDeck(
    val id: String,
    val title: LocalizedText,
    val fields: List<LocalizedText> = listOf(t("A kártya szövege", "Text of the card")),
    val tags: List<CardTag> = emptyList(),
    val enough: Int = ENOUGH,
) {
    /** Cards from somebody else may be broken; a game must never get one. */
    fun accepts(card: OwnCard): Boolean {
        val kind = if (tags.isEmpty()) card.tag.isEmpty() else tags.any { it.tag == card.tag }
        return kind && whole(card.text) && (card.en.isBlank() || whole(card.en))
    }

    private fun whole(words: String) = words.split('|').let { it.size == fields.size && it.all(String::isNotBlank) }
}

val EditableDecks: List<EditableDeck> = listOf(
    EditableDeck("never-have-i-ever", t("Én még soha", "Never Have I Ever")),
    EditableDeck("most-likely", t("Ki a legvalószínűbb?", "Most Likely To")),
    EditableDeck(
        "truth-or-dare",
        t("Felelsz vagy mersz", "Truth or Dare"),
        tags = listOf(CardTag("truth", t("Felelsz", "Truth")), CardTag("dare", t("Mersz", "Dare"))),
    ),
    EditableDeck("paranoia", t("Paranoia", "Paranoia")),
    EditableDeck(
        "spinner",
        t("Pörgő ({1}, {2}: játékosnevek)", "Spinner ({1}, {2}: player names)"),
        tags = listOf(CardTag("", t("Feladat", "Dare")), CardTag("rule", t("Tartós szabály", "Lasting rule"))),
    ),
    EditableDeck("photo-challenge", t("Fotókihívás feladatai", "Photo Challenge tasks")),
    EditableDeck("board", t("Bulitábla feladatkártyái", "Party Board dare cards")),
    EditableDeck("provocateur", t("Provokátor", "Provocateur")),
    EditableDeck("punchline", t("Poénpárbaj", "Punchline Duel")),
    EditableDeck("dark-prompts", t("Fekete humor: mondatok (___)", "Dark Humour: sentences (___)")),
    EditableDeck("dark-answers", t("Fekete humor: válaszok", "Dark Humour: answers"), enough = 60),
    EditableDeck(
        "quiz",
        t("Bulikvíz", "Party Quiz"),
        fields = listOf(
            t("Kérdés", "Question"),
            t("A jó válasz", "The right answer"),
            t("Rossz válasz 1", "Wrong answer 1"),
            t("Rossz válasz 2", "Wrong answer 2"),
            t("Rossz válasz 3", "Wrong answer 3"),
        ),
    ),
    EditableDeck(
        "would-you-rather",
        t("Ezt vagy azt?", "Would You Rather?"),
        fields = listOf(t("Az egyik", "The one"), t("A másik", "The other")),
    ),
    EditableDeck(
        "know-me",
        t("Ki ismer jobban?", "Who Knows Me?"),
        fields = listOf(
            t("Kérdés", "Question"),
            t("Válasz 1", "Answer 1"),
            t("Válasz 2", "Answer 2"),
            t("Válasz 3", "Answer 3"),
        ),
    ),
    EditableDeck(
        "frequency",
        t("Frekvencia", "Frequency"),
        fields = listOf(t("A skála bal széle", "Left end of the scale"), t("Jobb széle", "Right end")),
    ),
    EditableDeck("who-said-it", t("Ki mondta?", "Who Said It?")),
    EditableDeck("tournament", t("Bajnokság", "Knockout")),
    EditableDeck("ten-but", t("Tízes, de…", "A Ten, But…")),
    EditableDeck("green-flags", t("Vörös zászló: jó tulajdonságok", "Red Flags: good traits")),
    EditableDeck("red-flags", t("Vörös zászló: hibák", "Red Flags: flaws")),
    EditableDeck(
        "out-of-context",
        t("Kontextus nélkül", "Out of Context"),
        tags = listOf(CardTag("question", t("Kérdés", "Question")), CardTag("frame", t("Keret", "Frame"))),
    ),
    EditableDeck("speed-friending", t("Körforgó beszélgetés", "Speed Friending")),
    EditableDeck("five-seconds", t("5 másodperc", "5 Seconds")),
    EditableDeck("categories", t("Kategóriák", "Categories")),
    EditableDeck(
        "bomb",
        t("Bomba", "Bomb"),
        tags = listOf(CardTag("category", t("Kategória", "Category")), CardTag("syllable", t("Szótag", "Syllable"))),
    ),
    EditableDeck("heads-up", t("Homlokra!", "Heads Up!"), enough = 30),
    EditableDeck("activity", t("Activity", "Activity"), enough = 30),
    EditableDeck("just-one", t("Egyetlen szó", "Just One Word"), enough = 15),
)

fun editableDeck(id: String): EditableDeck? = EditableDecks.firstOrNull { it.id == id }

/**
 * The deck with the group's own cards. They are mixed in; a pack marked "only" replaces the built-in cards of
 * the same kind as soon as there are enough own ones.
 */
fun List<Card>.withOwn(deck: String, packs: List<OwnPack>): List<Card> {
    val mine = packs.filter { it.on && it.deck == deck }
    val rules = editableDeck(deck)
    val own = mine.flatMap { pack ->
        pack.cards.filter { rules?.accepts(it) == true }.mapIndexed { index, card ->
            val text = LocalizedText(card.text, card.en.ifBlank { card.text })
            Card("own-${pack.id}-$index", text, listOfNotNull(card.tag.ifEmpty { null }))
        }
    }
    val alone = mine.any { it.only } && own.size >= (rules?.enough ?: ENOUGH)
    if (!alone) return this + own
    val kinds = own.map { it.tags }.toSet()
    // Kinds nobody wrote a card for keep the built-in ones.
    return own + filterNot { it.tags in kinds }
}
