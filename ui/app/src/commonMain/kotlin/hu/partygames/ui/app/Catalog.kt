package hu.partygames.ui.app

import hu.partygames.core.content.Card
import hu.partygames.core.content.Heat
import hu.partygames.core.content.LocalizedText
import hu.partygames.games.cards.CardRuleType
import hu.partygames.games.cards.KingsCup
import hu.partygames.games.cards.KingsCupRules
import hu.partygames.games.cards.KingsCupTexts
import hu.partygames.games.cards.PlayingCard
import hu.partygames.games.deck.Paranoia
import hu.partygames.games.deck.ParanoiaRules
import hu.partygames.games.deck.Provocateur
import hu.partygames.games.deck.ProvocateurRules
import hu.partygames.games.deck.Spinner
import hu.partygames.games.deck.SpinnerRules
import hu.partygames.games.deck.TruthOrDare
import hu.partygames.games.deck.TruthOrDareRules
import hu.partygames.games.neverhaveiever.NeverHaveIEver
import hu.partygames.games.neverhaveiever.NhieRules
import hu.partygames.games.quick.Bomb
import hu.partygames.games.quick.BombRules
import hu.partygames.games.quick.Categories
import hu.partygames.games.quick.CategoriesRules
import hu.partygames.games.quick.FiveSeconds
import hu.partygames.games.quick.FiveSecondsRules
import hu.partygames.games.quick.HeadsUp
import hu.partygames.games.quick.HeadsUpRules
import hu.partygames.games.roles.Alibi
import hu.partygames.games.roles.AlibiRules
import hu.partygames.games.roles.Chameleon
import hu.partygames.games.roles.ChameleonRules
import hu.partygames.games.roles.Frequency
import hu.partygames.games.roles.FrequencyRules
import hu.partygames.games.roles.Insider
import hu.partygames.games.roles.InsiderRules
import hu.partygames.games.roles.Lifeboat
import hu.partygames.games.roles.LifeboatRules
import hu.partygames.games.roles.Murderer
import hu.partygames.games.roles.MurdererRules
import hu.partygames.games.roles.Spy
import hu.partygames.games.roles.SpyRules

internal fun text(hu: String, en: String) = LocalizedText(hu, en)

internal val Rounds = RuleText(text("Körök száma", "Number of rounds"))
internal val TurnsEach = RuleText(text("Körök száma játékosonként", "Rounds per player"))
internal val Seconds = RuleText(text("Idő (másodperc)", "Time (seconds)"))

/** All games of the app. [deck] loads a bundled deck by its file name. */
fun gameCatalog(deck: (String) -> List<Card>): List<GameEntry<*, *, *>> =
    questionGames(deck) + quickGames(deck) + secretGames(deck) + performanceGames(deck) + writingGames(deck) +
        drawingGames(deck) +
        musicGames(deck) + socialGames(deck) + cardGames() + tableGames(deck) + passAroundGames(deck) +
        companionGames() + boardGames(deck)

@Suppress("LongMethod")
private fun questionGames(deck: (String) -> List<Card>) = listOf(
    GameEntry(
        Spinner(deck("spinner")),
        GameFamily.QUESTIONS,
        text("Te jössz!", "You're Up!"),
        text(
            "A telefon diktál: igyál, ha… csináld meg… új szabály!",
            "The phone calls the shots: drinks, dares, rules!",
        ),
        mapOf(
            SpinnerRules.ROUNDS to Rounds,
            SpinnerRules.RULE_LENGTH to RuleText(
                text("Szabályok hossza (kör)", "Rules last (rounds)"),
                mapOf(SpinnerRules.UNTIL_NEXT to text("a következő szabályig", "until the next rule")),
            ),
        ),
    ) { SpinnerScreen(it) },
    GameEntry(
        NeverHaveIEver(deck("never-have-i-ever")),
        GameFamily.QUESTIONS,
        text("Én még soha", "Never Have I Ever"),
        text("Elhangzik egy állítás. Aki már csinálta, bevallja.", "A statement is read. Whoever did it, owns up."),
        mapOf(
            NhieRules.ROUNDS to Rounds,
            NhieRules.WEIGHT to RuleText(text("A büntetés súlya", "Penalty weight")),
            NhieRules.STORY to RuleText(text("Aki csinálta, elmeséli", "Tell the story if you did it")),
        ),
    ) { PickDeckScreen(it, text("Ki csinálta már?", "Who has done it?")) },
    GameEntry(
        NeverHaveIEver(deck("most-likely"), id = "most-likely", minPlayers = 3),
        GameFamily.QUESTIONS,
        text("Ki a legvalószínűbb?", "Most Likely To"),
        text("3, 2, 1, mutass rá! Akire mutatnak, az fizet.", "3, 2, 1, point! The chosen one pays."),
        mapOf(
            NhieRules.ROUNDS to Rounds,
            NhieRules.WEIGHT to RuleText(text("A büntetés súlya", "Penalty weight")),
            NhieRules.STORY to RuleText(text("Meg is kell indokolni", "Explain your choice")),
        ),
    ) { PickDeckScreen(it, text("Kire mutattak a legtöbben?", "Who got the most fingers?")) },
    GameEntry(
        TruthOrDare(deck("truth-or-dare")),
        GameFamily.QUESTIONS,
        text("Felelsz vagy mersz", "Truth or Dare"),
        text("A klasszikus, a beállított vadsággal.", "The classic, as wild as you set it."),
        mapOf(TruthOrDareRules.ROUNDS to TurnsEach),
    ) { TruthOrDareScreen(it) },
    GameEntry(
        Paranoia(deck("paranoia")),
        GameFamily.QUESTIONS,
        text("Paranoia", "Paranoia"),
        text("Titkos kérdés, hangos válasz. Megtudod, mi volt?", "Secret question, public answer. Will you find out?"),
        mapOf(ParanoiaRules.ROUNDS to Rounds),
    ) { ParanoiaScreen(it) },
    GameEntry(
        Provocateur(deck("provocateur")),
        GameFamily.QUESTIONS,
        text("Provokátor", "Provocateur"),
        text("Védj meg egy megosztó állítást, és húzd fel a többieket!", "Defend a hot take and wind the others up!"),
        mapOf(ProvocateurRules.ROUNDS to Rounds, ProvocateurRules.SECONDS to Seconds),
    ) { ProvocateurScreen(it) },
)

@Suppress("LongMethod")
private fun quickGames(deck: (String) -> List<Card>) = listOf(
    GameEntry(
        Bomb(deck("bomb")),
        GameFamily.QUICK,
        text("Bomba", "Bomb"),
        text("Mondj egyet és passzold, mielőtt robban!", "Say one and pass it on before it blows!"),
        mapOf(
            BombRules.MODE to RuleText(
                text("Mód", "Mode"),
                mapOf(
                    BombRules.CATEGORY to text("kategória", "category"),
                    BombRules.SYLLABLE to text("szótag", "letters"),
                ),
            ),
            BombRules.FUSE to RuleText(
                text("Kanóc", "Fuse"),
                mapOf(0 to text("rövid", "short"), 1 to text("közepes", "medium"), 2 to text("hosszú", "long")),
            ),
            BombRules.ROUNDS to Rounds,
        ),
    ) { BombScreen(it) },
    GameEntry(
        FiveSeconds(deck("five-seconds")),
        GameFamily.QUICK,
        text("5 másodperc", "5 Seconds"),
        text("Mondj 3-at, mielőtt lejár az idő!", "Name 3 before time runs out!"),
        mapOf(FiveSecondsRules.SECONDS to Seconds, FiveSecondsRules.ROUNDS to TurnsEach),
    ) { FiveSecondsScreen(it) },
    GameEntry(
        Categories(deck("categories")),
        GameFamily.QUICK,
        text("Kategóriák", "Categories"),
        text("Körben soroltok; aki elakad, kiesik.", "Go round naming things; get stuck and you're out."),
        mapOf(
            CategoriesRules.SECONDS to RuleText(
                text("Gondolkodási idő (mp)", "Thinking time (s)"),
                mapOf(0 to text("nincs", "none")),
            ),
            CategoriesRules.ROUNDS to Rounds,
        ),
    ) { CategoriesScreen(it) },
    GameEntry(
        HeadsUp(deck("heads-up")),
        GameFamily.QUICK,
        text("Homlokra!", "On Your Forehead"),
        text("A szó a homlokodon, a többiek körülírják.", "The word is on your forehead, others describe it."),
        mapOf(HeadsUpRules.SECONDS to Seconds, HeadsUpRules.ROUNDS to TurnsEach),
    ) { HeadsUpScreen(it) },
)

private fun performanceGames(deck: (String) -> List<Card>) = listOf(
    GameEntry(
        Chameleon(deck("chameleon")),
        GameFamily.ROLES,
        text("Kakukktojás", "Chameleon"),
        text("Egy valaki nem tudja a titkos szót. Ki az?", "One of you doesn't know the secret word. Who?"),
        mapOf(ChameleonRules.ROUNDS to Rounds),
    ) { ChameleonScreen(it) },
    GameEntry(
        Lifeboat(deck("lifeboat")),
        GameFamily.ROLES,
        text("Mentsd meg a bőröd!", "Save Your Skin!"),
        text("Egy hely maradt. Győzd meg a többieket!", "One seat left. Convince the others!"),
        mapOf(LifeboatRules.SECONDS to Seconds, LifeboatRules.ROUNDS to Rounds),
    ) { LifeboatScreen(it) },
    GameEntry(
        Frequency(deck("frequency")),
        GameFamily.SCALE,
        text("Hol a skálán?", "Where on the Scale?"),
        text("Egy kulcsszóból találjátok el a célt a skálán!", "Hit the target on the scale from one clue!"),
        mapOf(
            FrequencyRules.ROUNDS to Rounds,
            FrequencyRules.HEAT to RuleText(
                text("Szint", "Level"),
                mapOf(
                    Heat.AS_PARTY to text("A társaság szerint", "As the party is set"),
                    Heat.LIGHT to text("Könnyed", "Light"),
                    Heat.PERSONAL to text("Személyes", "Personal"),
                    Heat.SPICY to text("Pikáns", "Spicy"),
                ),
            ),
            FrequencyRules.ZONES to RuleText(
                text("Pontozási zónák", "Scoring zones"),
                mapOf(0 to text("szűk", "narrow"), 1 to text("normál", "normal"), 2 to text("tág", "wide")),
            ),
        ),
    ) { FrequencyScreen(it) },
)

private fun cardGames() = listOf(
    GameEntry(
        KingsCup(),
        GameFamily.CARDS,
        text("Királykupa", "Kings Cup"),
        text("Húzz lapot, kövesd a szabályt, amit ti írtatok.", "Draw a card, follow the rule you wrote."),
        PlayingCard.RANKS.indices.associate { index ->
            KingsCupRules.key(index + 1) to RuleText(
                text(
                    "${PlayingCard.RANKS[index]}: ${KingsCupTexts[index].hu}",
                    "${PlayingCard.RANKS[index]}: ${KingsCupTexts[index].en}",
                ),
                CardRuleType.entries.associate { it.ordinal to CardRuleNames.getValue(it) },
            )
        },
    ) { KingsCupScreen(it) },
)

private fun secretGames(deck: (String) -> List<Card>) = listOf(
    GameEntry(
        Insider(deck("insider")),
        GameFamily.ROLES,
        text("Beépített ember", "Insider"),
        text("Találjátok ki a szót, de valaki titokban terel.", "Find the word while someone secretly steers you."),
        mapOf(InsiderRules.ROUNDS to Rounds, InsiderRules.SECONDS to Seconds),
    ) { InsiderScreen(it) },
    GameEntry(
        Spy(deck("spy")),
        GameFamily.ROLES,
        text("Kém", "Spy"),
        text("Mindenki tudja, hol vagytok, kivéve a kémet.", "Everyone knows where you are, except the spy."),
        mapOf(SpyRules.ROUNDS to Rounds, SpyRules.SECONDS to Seconds),
    ) { SpyScreen(it) },
    GameEntry(
        Murderer(),
        GameFamily.ROLES,
        text("Ki a gyilkos?", "Who Is the Murderer?"),
        text("A telefon a mesélő. Ki a gyilkos?", "The phone narrates. Who is the murderer?"),
        mapOf(
            MurdererRules.MURDERERS to RuleText(text("Gyilkosok száma", "Number of murderers")),
            MurdererRules.DOCTOR to RuleText(text("Van orvos", "There is a doctor")),
            MurdererRules.DETECTIVE to RuleText(text("Van nyomozó", "There is a detective")),
        ),
    ) { MurdererScreen(it) },
    GameEntry(
        Alibi(deck("alibi")),
        GameFamily.ROLES,
        text("Alibi", "Alibi"),
        text(
            "Két gyanúsított, ugyanazok a kérdések. Egyezik a sztori?",
            "Two suspects, same questions. Do they match?",
        ),
        mapOf(
            AlibiRules.PREPARE to RuleText(text("Egyeztetési idő (mp)", "Time to prepare (s)")),
            AlibiRules.QUESTIONS to RuleText(text("Kérdések száma", "Number of questions")),
            AlibiRules.TOLERANCE to RuleText(text("Ennyi eltérés még belefér", "Mismatches allowed")),
        ),
    ) { AlibiScreen(it) },
)
