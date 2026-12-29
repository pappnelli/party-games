package hu.partygames.ui.app

import hu.partygames.core.content.Card
import hu.partygames.core.content.LocalizedText
import hu.partygames.games.cards.Bus
import hu.partygames.games.cards.BusRules
import hu.partygames.games.cards.HorseRace
import hu.partygames.games.cards.HorseRules
import hu.partygames.games.cards.TwentyOne
import hu.partygames.games.deck.SpeedFriending
import hu.partygames.games.deck.SpeedFriendingRules
import hu.partygames.games.drawing.FakeArtist
import hu.partygames.games.drawing.FakeArtistRules
import hu.partygames.games.drawing.Sketch
import hu.partygames.games.drawing.SketchRules
import hu.partygames.games.quick.FastestHand
import hu.partygames.games.quick.FastestRules
import hu.partygames.games.quick.FiveSeconds
import hu.partygames.games.quick.FiveSecondsRules
import hu.partygames.games.quick.Riddle
import hu.partygames.games.quick.RiddleRules
import hu.partygames.games.writing.RatherRules
import hu.partygames.games.writing.WouldYouRather
import hu.partygames.games.writing.WritingGame

internal fun writingGames(deck: (String) -> List<Card>) = listOf(
    GameEntry(
        WritingGame("who-said-it", deck("who-said-it"), lines = 1),
        GameFamily.WRITING,
        text("Ki írta?", "Who Wrote It?"),
        text("Titokban írtok, aztán kitaláljátok, melyik kié.", "Write in secret, then guess whose is whose."),
        emptyMap(),
    ) { WritingScreen(it, listOf(text("A te mondatod", "Your line"))) },
    GameEntry(
        WritingGame("two-truths", deck("two-truths"), lines = 3),
        GameFamily.WRITING,
        text("Két igaz, egy kamu", "Two Truths and a Lie"),
        text("Írj három állítást magadról. Melyik a hazugság?", "Three statements about you. Which is the lie?"),
        emptyMap(),
    ) {
        WritingScreen(
            it,
            listOf(text("Igaz", "True"), text("Ez is igaz", "Also true"), text("Kamu", "The lie")),
        )
    },
    GameEntry(
        WouldYouRather(deck("would-you-rather")),
        GameFamily.WRITING,
        text("Ezt vagy azt?", "Would You Rather?"),
        text("Titkos szavazás, a kisebbség fizet.", "Secret vote, the minority pays."),
        mapOf(
            RatherRules.ROUNDS to Rounds,
            RatherRules.ANONYMOUS to RuleText(text("Névtelen eredmény", "Anonymous result")),
        ),
    ) { WouldYouRatherScreen(it) },
)

internal fun musicGames(deck: (String) -> List<Card>) = listOf(
    GameEntry(
        FiveSeconds(
            deck("song-association"),
            id = "song-association",
            defaultSeconds = 20,
            times = listOf(10, 20, 30, 45),
            canRace = true,
        ),
        GameFamily.MUSIC,
        text("Dalra fel!", "Song Association"),
        text("Egy szó, és már énekelni is kell!", "One word, and you have to sing!"),
        mapOf(
            FiveSecondsRules.MODE to RuleText(
                text("Játékmód", "Mode"),
                mapOf(
                    FiveSecondsRules.TURNS to text("Sorban", "Taking turns"),
                    FiveSecondsRules.RACE to text("Verseny", "Race"),
                ),
            ),
            FiveSecondsRules.SECONDS to Seconds,
            FiveSecondsRules.ROUNDS to TurnsEach,
        ),
    ) { SongScreen(it) },
    GameEntry(
        Riddle("hum", deck("hum"), true, HumTags),
        GameFamily.MUSIC,
        text("Dúdold el!", "Hum It!"),
        text("Dúdolsz, a többiek kitalálják a dalt.", "You hum, the others name the tune."),
        mapOf(RiddleRules.ROUNDS to Rounds, RiddleRules.PACK to HumPacks),
    ) { RiddleScreen(it) },
    GameEntry(
        Riddle("emoji", deck("emoji"), false, listOf("film", "saying", "song")),
        GameFamily.MUSIC,
        text("Emojirejtvény", "Emoji Puzzle"),
        text("Film vagy közmondás képjelekből.", "A film or a saying in picture signs."),
        mapOf(RiddleRules.ROUNDS to Rounds, RiddleRules.PACK to EmojiPacks),
    ) { RiddleScreen(it) },
)

/** In the order of the pack choices below; 0 there means every song. */
private val HumTags = listOf("screen", "classic", "kids", "hungarian", "80s", "90s", "2000s", "2010s")

private val HumPacks = RuleText(
    text("Dalok", "Songs"),
    mapOf(
        0 to text("Vegyes", "Mixed"),
        1 to text("Film és sorozat", "Film and TV"),
        2 to text("Klasszikus", "Classical"),
        3 to text("Gyerekdal, ünnep", "Kids and holidays"),
        4 to text("Magyar", "Hungarian"),
        5 to text("80-as évek", "The 80s"),
        6 to text("90-es évek", "The 90s"),
        7 to text("2000-es évek", "The 2000s"),
        8 to text("2010-es évek", "The 2010s"),
    ),
)

private val EmojiPacks = RuleText(
    text("Rejtvények", "Puzzles"),
    mapOf(
        0 to text("Vegyes", "Mixed"),
        1 to text("Filmek", "Films"),
        2 to text("Közmondások", "Sayings"),
        3 to text("Dalok", "Songs"),
    ),
)

internal fun socialGames(deck: (String) -> List<Card>) = listOf(
    GameEntry(
        SpeedFriending(deck("speed-friending")),
        GameFamily.SOCIAL,
        text("Villámismerkedés", "Speed Friending"),
        text("Új pár, új kérdés, pár percenként.", "New partner, new question, every few minutes."),
        mapOf(SpeedFriendingRules.SECONDS to Seconds, SpeedFriendingRules.ROUNDS to Rounds),
    ) { SpeedFriendingScreen(it) },
    GameEntry(
        FastestHand(),
        GameFamily.QUICK,
        text("Csapj le!", "Slam It!"),
        text("Figyeld a feladatot, és csapj le elsőként!", "Watch for your moment, then tap first!"),
        mapOf(
            FastestRules.ROUNDS to Rounds,
            FastestRules.TASKS to RuleText(
                text("Feladatok", "Tasks"),
                mapOf(
                    FastestRules.MIXED to text("Vegyes", "Mixed"),
                    FastestRules.CLASSIC to text("Csak piros-zöld", "Red and green only"),
                ),
            ),
            FastestRules.LEVEL to RuleText(
                text("Nehézség", "Difficulty"),
                mapOf(0 to text("Könnyű", "Easy"), 1 to text("Közepes", "Medium"), 2 to text("Nehéz", "Hard")),
            ),
        ),
    ) { FastestHandScreen(it) },
)

internal fun tableGames(deck: (String) -> List<Card>) = listOf(
    GameEntry(
        Bus(),
        GameFamily.CARDS,
        text("Busz", "Ride the Bus"),
        text("Tippek, piramis, és valaki buszozik.", "Guesses, a pyramid, and someone rides the bus."),
        mapOf(
            BusRules.ROWS to RuleText(text("A piramis sorai", "Pyramid rows")),
            BusRules.BUS to RuleText(text("A buszút hossza", "Length of the ride")),
        ),
    ) { BusScreen(it) },
    GameEntry(
        HorseRace(),
        GameFamily.CARDS,
        text("Lóverseny", "Horse Race"),
        text("Fogadj egy színre, és szurkolj!", "Bet on a suit and cheer!"),
        mapOf(
            HorseRules.LENGTH to RuleText(text("A pálya hossza", "Track length")),
            HorseRules.SETBACKS to RuleText(text("Visszaesések", "Setbacks")),
        ),
    ) { HorseRaceScreen(it) },
    GameEntry(
        TwentyOne(deck("twenty-one")),
        GameFamily.CARDS,
        text("Számolj 21-ig!", "Count to 21"),
        text("Számoljatok 21-ig; az app őrzi a szabályokat.", "Count to 21; the app keeps the rules."),
        emptyMap(),
    ) { TwentyOneScreen(it) },
)

private val SketchRuleTexts = mapOf(
    SketchRules.SECONDS to Seconds,
    SketchRules.LINES to RuleText(
        LocalizedText("Vonalkorlát", "Line limit"),
        mapOf(0 to LocalizedText("nincs", "none")),
    ),
    SketchRules.ROUNDS to TurnsEach,
)

internal fun drawingGames(deck: (String) -> List<Card>) = listOf(
    GameEntry(
        Sketch(deck("quick-sketch"), teams = false),
        GameFamily.DRAWING,
        text("Gyorsfirka", "Quick Sketch"),
        text("Pár vonal, pár másodperc, fura feladványok.", "A few lines, a few seconds, odd prompts."),
        SketchRuleTexts,
    ) { SketchScreen(it) },
    GameEntry(
        Sketch(deck("activity"), teams = false, air = true),
        GameFamily.DRAWING,
        text("Légrajz", "Air Drawing"),
        text("Rajzolj a levegőbe, a kamera követi a kezed.", "Draw in the air; the camera follows your hand."),
        SketchRuleTexts,
    ) { SketchScreen(it) },
    GameEntry(
        Sketch(deck("activity"), teams = true),
        GameFamily.DRAWING,
        text("Mutasd meg!", "Show Me!"),
        text("Rajzolj, mutogass vagy írd körül a csapatodnak!", "Draw, mime or describe it for your team!"),
        SketchRuleTexts,
    ) { SketchScreen(it) },
    GameEntry(
        FakeArtist(deck("fake-artist")),
        GameFamily.DRAWING,
        text("Hamis művész", "Fake Artist"),
        text("Közös rajz, de egyvalaki nem tudja, mit.", "One drawing, but one of you has no idea of what."),
        mapOf(
            FakeArtistRules.ROUNDS to Rounds,
            FakeArtistRules.LAPS to RuleText(text("Vonal játékosonként", "Lines per player")),
        ),
    ) { FakeArtistScreen(it) },
)
