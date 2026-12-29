package hu.partygames.games.cards

import hu.partygames.core.content.LocalizedText

private fun t(hu: String, en: String) = LocalizedText(hu, en)

data class RuleSection(val title: LocalizedText, val body: LocalizedText)

/** A rule the group may switch on; [text] is what the rulebook then says. */
data class HouseRule(val key: String, val label: LocalizedText, val text: LocalizedText, val on: Boolean = false)

/** A shortcut that adds points while writing down a round. */
data class Bonus(val label: LocalizedText, val points: Int)

/**
 * Everything the companion knows about a game played with real cards.
 *
 * @param targets reaching one of these ends the match; 0: nothing does.
 * @param pairs the game is often played two against two.
 */
data class Rulebook(
    val id: String,
    val name: LocalizedText,
    val summary: LocalizedText,
    val players: IntRange,
    val sections: List<RuleSection>,
    val houseRules: List<HouseRule>,
    val targets: List<Int>,
    val target: Int,
    val lowestWins: Boolean,
    val bonuses: List<Bonus> = emptyList(),
    val pairs: Boolean = false,
)

private val Aim = t("A cél", "Aim")
private val Deal = t("Osztás", "Deal")
private val Turn = t("Egy kör", "A turn")
private val Scoring = t("Pontozás", "Scoring")
private val Drinks = t("Ivós javaslat", "For a drinking night")

val Rummy = Rulebook(
    id = "rummy",
    name = t("Römi", "Rummy"),
    summary = t("Pontozó és szabálytár fizikai kártyákhoz.", "Score keeper and rules for real cards."),
    players = 2..6,
    sections = listOf(
        RuleSection(
            Aim,
            t(
                "Elsőként szabadulj meg a lapjaidtól sorozatok és csoportok letételével.",
                "Get rid of your cards first by laying down sets and runs.",
            ),
        ),
        RuleSection(
            Deal,
            t(
                "Két francia pakli jokerekkel (108 lap). Mindenki 14 lapot kap, a kezdő 15-öt.",
                "Two French decks with jokers (108 cards). Everyone gets 14 cards, the starter 15.",
            ),
        ),
        RuleSection(
            t("Kombinációk", "Melds"),
            t(
                "Csoport: 3–4 azonos értékű, különböző színű lap. Sorozat: legalább 3 egymást követő lap " +
                    "egy színből. A joker bármit helyettesíthet. Az első letételnek legalább 51 pontot kell érnie.",
                "Set: 3 or 4 cards of one rank in different suits. Run: at least 3 cards in sequence in one " +
                    "suit. A joker stands for anything. Your first lay-down must be worth at least 51.",
            ),
        ),
        RuleSection(
            Turn,
            t(
                "Húzz a pakliból vagy vedd el a felső dobott lapot, tegyél le vagy illessz, majd dobj egy lapot. " +
                    "Aki az utolsó lapját is eldobja, kiszállt.",
                "Draw from the stock or take the top discard, lay down or add to melds, then discard one. " +
                    "Whoever discards the last card is out.",
            ),
        ),
        RuleSection(
            Scoring,
            t(
                "A kézben maradt lapok büntetőpontok: számok névértéken, figurák 10, ász 11, joker 25. " +
                    "A legkevesebb pont a legjobb.",
                "Cards left in hand count against you: numbers at face value, court cards 10, ace 11, " +
                    "joker 25. The lowest score is best.",
            ),
        ),
        RuleSection(
            Drinks,
            t(
                "Aki a legtöbb pontot kapja a körben, iszik egyet; jokerrel a kézben kettőt.",
                "The most points in a round means a sip; two if a joker was left in hand.",
            ),
        ),
    ),
    houseRules = listOf(
        HouseRule(
            "low-opening",
            t("Elég 30 pont a nyitáshoz", "30 points are enough to open"),
            t("Házi szabály: az első letételhez 30 pont is elég.", "House rule: 30 points are enough to open."),
        ),
        HouseRule(
            "hand",
            t("Kéz-römi duplán számít", "Going out at once counts double"),
            t(
                "Házi szabály: aki egyszerre teszi le az egészet, a többiek pontjai duplán számítanak.",
                "House rule: going out all at once doubles everyone else's points.",
            ),
        ),
        HouseRule(
            "swap-joker",
            t("A letett joker kiváltható", "A joker on the table can be redeemed"),
            t(
                "Házi szabály: a letett jokert a helyettesített lappal magadhoz veheted, ha rögtön felhasználod.",
                "House rule: swap the real card for a tabled joker if you use the joker at once.",
            ),
        ),
    ),
    targets = listOf(0, 200, 500, 1000),
    target = 500,
    lowestWins = true,
    bonuses = listOf(Bonus(t("Joker +25", "Joker +25"), 25), Bonus(t("Ász +11", "Ace +11"), 11)),
)

val Canasta = Rulebook(
    id = "canasta",
    name = t("Kanaszta", "Canasta"),
    summary = t("Párban vagy egyénileg, bónuszgombokkal.", "In pairs or alone, with bonus buttons."),
    players = 2..6,
    sections = listOf(
        RuleSection(
            Aim,
            t("Gyűjts 5000 pontot kanasztákkal.", "Collect 5000 points with canastas."),
        ),
        RuleSection(
            Deal,
            t(
                "Két francia pakli és 4 joker (108 lap). 2 játékos: 15 lap, 3 játékos: 13, 4 vagy több: 11.",
                "Two French decks and 4 jokers (108 cards). 2 players get 15, 3 get 13, 4 or more get 11.",
            ),
        ),
        RuleSection(
            t("Kombinációk", "Melds"),
            t(
                "Legalább 3 azonos értékű lap, ebből legalább 2 természetes, legfeljebb 3 vad (joker vagy kettes). " +
                    "7 lap a kanaszta: tiszta, ha nincs benne vad, különben vegyes.",
                "At least 3 cards of one rank, at least 2 of them natural and at most 3 wild (jokers and twos). " +
                    "Seven cards make a canasta: natural without wild cards, otherwise mixed.",
            ),
        ),
        RuleSection(
            t("Nyitás", "Opening"),
            t(
                "Az első letétel értéke legalább: mínuszban 15, 0–1495 pontnál 50, 1500–2995 között 90, " +
                    "3000-től 120.",
                "The first meld must be worth: below zero 15, from 0 to 1495 50, from 1500 to 2995 90, " +
                    "from 3000 on 120.",
            ),
        ),
        RuleSection(
            Scoring,
            t(
                "Joker 50, ász és kettes 20, K–8 10, 7–4 5, fekete hármas 5. Tiszta kanaszta 500, vegyes 300, " +
                    "kiszállás 100, rejtett kiszállás 200, piros hármas 100 (mind a négy 800). " +
                    "A kézben maradt lapok levonandók.",
                "Joker 50, aces and twos 20, K to 8 10, 7 to 4 5, black three 5. Natural canasta 500, mixed " +
                    "300, going out 100, concealed 200, red three 100 (all four 800). Cards in hand are deducted.",
            ),
        ),
        RuleSection(
            Drinks,
            t(
                "Minden ellenfél-kanaszta egy korty.",
                "A sip for every canasta the other side completes.",
            ),
        ),
    ),
    houseRules = listOf(
        HouseRule(
            "two-canastas",
            t("Kiszálláshoz két kanaszta kell", "Two canastas to go out"),
            t("Házi szabály: csak két kész kanasztával lehet kiszállni.", "House rule: going out takes two canastas."),
        ),
        HouseRule(
            "frozen",
            t("A dobott lapok mindig fagyottak", "The discard pile is always frozen"),
            t(
                "Házi szabály: a dobott paklit csak természetes párral (két azonos, nem vad lappal) lehet felvenni.",
                "House rule: the pile is taken only with a natural pair.",
            ),
        ),
    ),
    targets = listOf(0, 3000, 5000, 8000),
    target = 5000,
    lowestWins = false,
    bonuses = listOf(
        Bonus(t("Tiszta +500", "Natural +500"), 500),
        Bonus(t("Vegyes +300", "Mixed +300"), 300),
        Bonus(t("Kiszállás +100", "Out +100"), 100),
        Bonus(t("Piros 3 +100", "Red 3 +100"), 100),
    ),
    pairs = true,
)

private val MakaoBook = Rulebook(
    id = "makao-table",
    name = t("Makaó (asztalnál)", "Makao (at the table)"),
    summary = t("Szabályok és büntetőpontok a saját paklihoz.", "Rules and penalty points for your own deck."),
    players = 2..8,
    sections = listOf(
        RuleSection(Deal, t("Mindenki 5 lapot kap, egy lapot felfordítunk.", "Five cards each, one turned up.")),
        RuleSection(
            Turn,
            t(
                "Azonos színt vagy értéket teszel, különben húzol. Hetes: a következő 2 lapot húz (halmozható). " +
                    "Nyolcas: kimarad. Ász: fordul a sorrend. Alsó / bubi: kért szín. " +
                    "Az utolsó előtti lapnál mondd: Makaó!",
                "Match the suit or the rank, else draw. Seven: the next draws 2 (stackable). Eight: skip. " +
                    "Ace: the order turns round. Jack: ask for a suit. Call Makao when you are down to one.",
            ),
        ),
        RuleSection(
            Scoring,
            t(
                "A kézben maradt lapok száma a büntetőpont.",
                "The number of cards left in hand is your penalty.",
            ),
        ),
        RuleSection(Drinks, t("Aki hetest kap és felveszi, iszik.", "Taking the sevens costs a sip.")),
    ),
    houseRules = listOf(
        HouseRule(
            "several",
            t("Több azonos értékű lap egyszerre", "Several of a rank at once"),
            t("Házi szabály: azonos értékű lapok együtt is letehetők.", "House rule: equal ranks go together."),
            on = true,
        ),
        HouseRule(
            "four",
            t("Négyes megállít", "A four stops"),
            t("Házi szabály: a négyes négy körre megállítja a következőt.", "House rule: a four skips four turns."),
        ),
    ),
    targets = listOf(0, 30, 50, 100),
    target = 50,
    lowestWins = true,
)

private val PresidentBook = Rulebook(
    id = "president-table",
    name = t("Elnök (asztalnál)", "President (at the table)"),
    summary = t("Rangok körről körre, pontokkal.", "Ranks round after round, with points."),
    players = 3..8,
    sections = listOf(
        RuleSection(
            Deal,
            t("A teljes francia paklit kiosztjuk.", "The whole French deck is dealt out."),
        ),
        RuleSection(
            Turn,
            t(
                "Egy vagy több azonos lap; a következő ugyanannyi magasabbal üt vagy passzol. " +
                    "3 a leggyengébb, 2 a legerősebb. Aki utoljára ütött, ő indít újra.",
                "Play one or more of a rank; beat it with as many higher ones or pass. Three is lowest, two " +
                    "highest. Whoever played last leads again.",
            ),
        ),
        RuleSection(
            t("Rangok", "Ranks"),
            t(
                "Az első kiszálló az Elnök, az utolsó a Balek. Köv. körben a Balek a 2 legjobb lapját adja az " +
                    "Elnöknek, az 2 tetszőlegeset ad vissza (alelnök–albalek: 1-1).",
                "First out is President, last out is Scum. Next round the Scum gives the two best cards to the " +
                    "President, who returns any two (vice ranks: one each).",
            ),
        ),
        RuleSection(Scoring, t("Elnök 2 pont, alelnök 1.", "President 2 points, vice president 1.")),
        RuleSection(
            Drinks,
            t("A Balek iszik, és ő keveri a paklit.", "The Scum drinks and shuffles the deck."),
        ),
    ),
    houseRules = listOf(
        HouseRule(
            "revolution",
            t("Forradalom", "Revolution"),
            t(
                "Házi szabály: négy egyforma lap megfordítja az erősorrendet a kör végéig.",
                "House rule: four of a kind turns the order upside down until the round ends.",
            ),
        ),
        HouseRule(
            "eight",
            t("A nyolcas söpör", "Eights clear the pile"),
            t("Házi szabály: nyolcas után az asztal törlődik, és te indítasz.", "House rule: an 8 clears the pile."),
        ),
        HouseRule(
            "equalSkip",
            t("Azonos értékre kimaradás", "An equal rank skips"),
            t(
                "Házi szabály: azonos értéket is rátehetsz, és ekkor a következő játékos kimarad.",
                "House rule: you may lay the same rank on top, and then the next player is skipped.",
            ),
        ),
        HouseRule(
            "doubleDeck",
            t("Dupla pakli", "Two decks"),
            t(
                "Nagy társaságnak: két francia paklit osztunk ki, így mindenkinek több lapja van.",
                "For big groups: deal two French decks, so everybody holds more cards.",
            ),
        ),
    ),
    targets = listOf(0, 10, 15, 20),
    target = 10,
    lowestWins = false,
)

private val ThirtyOneBook = Rulebook(
    id = "thirty-one-table",
    name = t("Harmincegy (asztalnál)", "Thirty-One (at the table)"),
    summary = t("Elvesztett életek számolása.", "Counts the lives lost."),
    players = 2..8,
    sections = listOf(
        RuleSection(Deal, t("Mindenki 3 lapot kap.", "Three cards each.")),
        RuleSection(
            Turn,
            t(
                "Húzz a pakliból vagy a dobottból, majd dobj el egyet. Ha elég jó a kezed, kopogj: a többiek " +
                    "még egyszer jönnek.",
                "Draw from the stock or the discard, then discard one. Knock when your hand is good enough: " +
                    "everyone else gets one more turn.",
            ),
        ),
        RuleSection(
            Scoring,
            t(
                "Egy szín lapjai adódnak össze: ász 11, figurák 10. A leggyengébb kéz életet veszít (itt 1 pont).",
                "Add the cards of one suit: aces 11, court cards 10. The weakest hand loses a life (1 point here).",
            ),
        ),
        RuleSection(Drinks, t("Életvesztés = egy korty.", "A lost life is a sip.")),
    ),
    houseRules = listOf(
        HouseRule(
            "trips",
            t("Három egyforma 30 és fél", "Three of a kind is 30.5"),
            t("Házi szabály: három azonos értékű lap 30 és fél pont.", "House rule: three of a rank score 30.5."),
        ),
        HouseRule(
            "three-aces",
            t("Három ász azonnal nyer", "Three aces win at once"),
            t("Házi szabály: három ásszal mindenki más veszít egy életet.", "House rule: three aces beat everyone."),
        ),
    ),
    targets = listOf(0, 1, 3, 5),
    target = 3,
    lowestWins = true,
    bonuses = listOf(Bonus(t("Vesztett +1", "Lost +1"), 1)),
)

val Rulebooks = listOf(Rummy, Canasta, MakaoBook, PresidentBook, ThirtyOneBook)
