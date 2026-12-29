package hu.partygames.core.content

import hu.partygames.core.model.OwnCard
import hu.partygames.core.model.OwnPack

private const val ENOUGH = 10

/** The name in a "Name: a, b, c" card. */
private const val NAME = 40

private const val LIST = ": "

private fun t(hu: String, en: String) = LocalizedText(hu, en)

/**
 * A kind of card within a deck.
 *
 * @param atLeast so many own cards of this kind are needed before they may replace the built-in ones.
 */
data class CardTag(val tag: String, val label: LocalizedText, val atLeast: Int = 1)

/**
 * A deck the group can add cards to.
 *
 * @param fields what a card is made of.
 * @param enough below this many, own cards are only mixed in, never played alone.
 * @param join what stands between the parts of a card.
 * @param listed if above zero, the last part is a comma-separated list of at least this many.
 */
data class EditableDeck(
    val id: String,
    val title: LocalizedText,
    val fields: List<LocalizedText> = listOf(t("A kártya szövege", "Text of the card")),
    val tags: List<CardTag> = emptyList(),
    val enough: Int = ENOUGH,
    val join: String = "|",
    val listed: Int = 0,
) {
    /** Cards from somebody else may be broken; a game must never get one. */
    fun accepts(card: OwnCard): Boolean {
        val kind = if (tags.isEmpty()) card.tag.isEmpty() else tags.any { it.tag == card.tag }
        return kind && whole(card.text) && (card.en.isBlank() || whole(card.en)) && matching(card)
    }

    private fun whole(words: String): Boolean {
        val parts = if (join == "|") words.split(join) else words.split(join, limit = fields.size)
        return parts.size == fields.size && parts.all(String::isNotBlank) &&
            (listed == 0 || items(words).let { it.size >= listed && it.all(String::isNotBlank) })
    }

    private fun items(words: String) = words.substringAfter(join).split(',')

    /** Games pick from a list by position, so both languages need one of the same length. */
    private fun matching(card: OwnCard) =
        listed == 0 || card.en.isBlank() || items(card.text).size == items(card.en).size

    /** How long one part may be. */
    fun limit(field: Int): Int = when {
        listed == 0 -> OwnPack.MAX_TEXT / fields.size
        field == fields.lastIndex -> OwnPack.MAX_TEXT - NAME - join.length
        else -> NAME
    }

    /** A card's text from what was typed into its fields. */
    fun joined(parts: List<String>): String = parts.mapIndexed { field, typed ->
        val words = typed.replace('|', '/').trim()
        when {
            listed > 0 && field == fields.lastIndex ->
                words.split(',').map(String::trim).filter(String::isNotEmpty).joinToString()

            join != "|" && field < fields.lastIndex -> words.replace(":", " -")

            else -> words
        }
    }.joinToString(join)

    /** The kind of [card], as far as this deck has kinds. */
    fun kind(card: Card): String = card.tags.firstOrNull { tag -> tags.any { it.tag == tag } }.orEmpty()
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
        t("Te jössz! ({1}, {2}: játékosnevek)", "You're Up! ({1}, {2}: player names)"),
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
        t("Hol a skálán?", "Where on the Scale?"),
        fields = listOf(t("A skála bal széle", "Left end of the scale"), t("Jobb széle", "Right end")),
    ),
    EditableDeck("who-said-it", t("Ki írta?", "Who Wrote It?")),
    EditableDeck("tournament", t("Válaszok csatája", "Battle of Answers")),
    EditableDeck("ten-but", t("Tízes, de…", "A Ten, But…")),
    EditableDeck("green-flags", t("Elrontott randi: jó tulajdonságok", "Ruined Date: good traits")),
    EditableDeck("red-flags", t("Elrontott randi: hibák", "Ruined Date: flaws")),
    EditableDeck(
        "out-of-context",
        t("Kiforgatott szavak", "Twisted Words"),
        tags = listOf(CardTag("question", t("Kérdés", "Question")), CardTag("frame", t("Keret", "Frame"))),
    ),
    EditableDeck("speed-friending", t("Villámismerkedés", "Speed Friending")),
    EditableDeck("five-seconds", t("5 másodperc", "5 Seconds")),
    EditableDeck("categories", t("Kategóriák", "Categories")),
    EditableDeck(
        "bomb",
        t("Bomba", "Bomb"),
        tags = listOf(CardTag("category", t("Kategória", "Category")), CardTag("syllable", t("Szótag", "Syllable"))),
    ),
    EditableDeck("heads-up", t("Homlokra!", "On Your Forehead"), enough = 30),
    EditableDeck("activity", t("Activity", "Activity"), enough = 30),
    EditableDeck("just-one", t("Egyetlen szó", "Just One Word"), enough = 15),
    EditableDeck(
        "bluff",
        t("Blöffölő", "Bluffer"),
        fields = listOf(t("Kérdés", "Question"), t("A valódi válasz", "The true answer")),
    ),
    EditableDeck("herd", t("Csordaszellem", "Herd Mind")),
    EditableDeck("two-truths", t("Két igaz, egy kamu: témák", "Two Truths and a Lie: themes")),
    EditableDeck("country-city", t("Ország-város kategóriái", "Categories Race")),
    EditableDeck("bingo", t("Ismerkedős bingó", "Icebreaker Bingo"), enough = 16),
    EditableDeck("insider", t("Beépített ember: szavak", "Insider: words")),
    EditableDeck(
        "chameleon",
        t("Kakukktojás", "Chameleon"),
        fields = listOf(t("Téma", "Theme"), t("Szavak vesszővel (legalább 6)", "Words with commas (6 or more)")),
        enough = 8,
        join = LIST,
        listed = 6,
    ),
    EditableDeck(
        "spy",
        t("Kém", "Spy"),
        fields = listOf(t("Helyszín", "Place"), t("Szerepek vesszővel (legalább 6)", "Roles with commas (6 or more)")),
        enough = 8,
        join = LIST,
        listed = 6,
    ),
    EditableDeck(
        "alibi",
        t("Alibi", "Alibi"),
        tags = listOf(CardTag("case", t("Ügy", "Case")), CardTag("question", t("Kérdés", "Question"), atLeast = 5)),
        enough = 6,
    ),
    EditableDeck(
        "lifeboat",
        t("Mentsd meg a bőröd!", "Save Your Skin!"),
        tags = listOf(
            CardTag("scenario", t("Vészhelyzet", "Emergency")),
            CardTag("role", t("Szereplő", "Character"), atLeast = 12),
        ),
        enough = 13,
    ),
    EditableDeck(
        "emoji",
        t("Emojirejtvény", "Emoji Puzzle"),
        fields = listOf(t("A rejtvény", "The puzzle"), t("A megfejtés", "The answer")),
        tags = listOf(
            CardTag("film", t("Film", "Film")),
            CardTag("saying", t("Közmondás", "Saying")),
            CardTag("song", t("Dal", "Song")),
        ),
    ),
    EditableDeck(
        "hum",
        t("Dúdold el!", "Hum It!"),
        tags = listOf(
            CardTag("screen", t("Film és sorozat", "Screen")),
            CardTag("classic", t("Klasszikus", "Classics")),
            CardTag("kids", t("Gyerekdal", "Children")),
            CardTag("hungarian", t("Magyar", "Hungarian")),
            CardTag("80s", t("80-as évek", "80s")),
            CardTag("90s", t("90-es évek", "90s")),
            CardTag("2000s", t("2000-es évek", "2000s")),
            CardTag("2010s", t("2010-es évek", "2010s")),
        ),
    ),
    EditableDeck("song-association", t("Dalasszociáció: szavak", "Song Association: words")),
    EditableDeck("quick-sketch", t("Rajzos feladványok", "Drawing prompts")),
    EditableDeck(
        "fake-artist",
        t("Hamis művész", "Fake Artist"),
        fields = listOf(t("Téma", "Theme"), t("Amit le kell rajzolni", "What to draw")),
        join = LIST,
    ),
    EditableDeck("twenty-one", t("21: új szabályok", "21: new rules")),
    EditableDeck("chaos", t("Káosz mód szabályai", "Chaos rules")),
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
    val alone = rules != null && mine.any { it.only } && own.size >= rules.enough
    return if (alone) own + keptBeside(own, rules) else this + own
}

/** The built-in cards that stay when the group plays with its own: of the kinds with too few own ones. */
private fun List<Card>.keptBeside(own: List<Card>, rules: EditableDeck): List<Card> {
    if (rules.tags.isEmpty()) return emptyList()
    val written = own.groupingBy { rules.kind(it) }.eachCount()
    val replaced = rules.tags.filter { (written[it.tag] ?: 0) >= it.atLeast }.map { it.tag }.toSet()
    return filterNot { rules.kind(it) in replaced }
}
