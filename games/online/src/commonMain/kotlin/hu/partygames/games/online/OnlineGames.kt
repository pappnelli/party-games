package hu.partygames.games.online

import hu.partygames.core.content.Card
import hu.partygames.core.content.LocalizedText
import hu.partygames.core.net.NetGame
import hu.partygames.games.online.table.AlibiNet
import hu.partygames.games.online.table.Bingo
import hu.partygames.games.online.table.BombNet
import hu.partygames.games.online.table.BusNet
import hu.partygames.games.online.table.ChameleonNet
import hu.partygames.games.online.table.CountryCity
import hu.partygames.games.online.table.CupNight
import hu.partygames.games.online.table.DarkHumour
import hu.partygames.games.online.table.DialNet
import hu.partygames.games.online.table.DoodleDuel
import hu.partygames.games.online.table.DuelNet
import hu.partygames.games.online.table.EitherNet
import hu.partygames.games.online.table.EmojiNet
import hu.partygames.games.online.table.FakeArtistNet
import hu.partygames.games.online.table.FriendingNet
import hu.partygames.games.online.table.Harmony
import hu.partygames.games.online.table.InsiderNet
import hu.partygames.games.online.table.JustOne
import hu.partygames.games.online.table.KingsCupNet
import hu.partygames.games.online.table.KnowMe
import hu.partygames.games.online.table.LifeboatNet
import hu.partygames.games.online.table.Makao
import hu.partygames.games.online.table.MostLikelyNet
import hu.partygames.games.online.table.NeverNet
import hu.partygames.games.online.table.OneNight
import hu.partygames.games.online.table.OutOfContext
import hu.partygames.games.online.table.PartyBoard
import hu.partygames.games.online.table.PhotoChallenge
import hu.partygames.games.online.table.President
import hu.partygames.games.online.table.ProvocateurNet
import hu.partygames.games.online.table.QuickSketchNet
import hu.partygames.games.online.table.Quiz
import hu.partygames.games.online.table.RaceNet
import hu.partygames.games.online.table.RedFlags
import hu.partygames.games.online.table.ReflexNet
import hu.partygames.games.online.table.Shades
import hu.partygames.games.online.table.SpinnerNet
import hu.partygames.games.online.table.SpyNet
import hu.partygames.games.online.table.TableAction
import hu.partygames.games.online.table.TableGame
import hu.partygames.games.online.table.TableView
import hu.partygames.games.online.table.Telephone
import hu.partygames.games.online.table.TenBut
import hu.partygames.games.online.table.ThirtyOne
import hu.partygames.games.online.table.Tournament
import hu.partygames.games.online.table.TraitorsLaw
import hu.partygames.games.online.table.TraitorsQuest
import hu.partygames.games.online.table.TwoTruthsNet
import hu.partygames.games.online.table.WhoSaidNet
import hu.partygames.games.online.table.WhosePhoto
import hu.partygames.games.online.table.actor
import hu.partygames.games.online.table.miniGames

private typealias Decks = (String) -> List<Card>

private fun prompt(id: String, mode: PromptMode, deck: Decks) =
    NetGame(PromptGame(id, mode, deck(id)), PromptAction.serializer(), PromptView.serializer()) { it.actor }

private fun <D : Any> table(game: TableGame<D>) =
    NetGame(game, TableAction.serializer(), TableView.serializer()) { it.actor }

/** A game the server can run: its names and how to build it. [create] gets the loader of bundled decks. */
class OnlineGame(val id: String, val name: LocalizedText, val create: (Decks) -> NetGame<*, *, *>)

private fun game(id: String, hu: String, en: String, create: (Decks) -> NetGame<*, *, *>) =
    OnlineGame(id, LocalizedText(hu, en), create)

private val WriteAndVote = listOf(
    game("punchline", "Poénpárbaj", "Punchline Duel") { prompt("punchline", PromptMode.PUNCHLINE, it) },
    game("bluff", "Blöffölő", "Bluffer") { prompt("bluff", PromptMode.BLUFF, it) },
    game("herd", "Csordaszellem", "Herd Mind") { prompt("herd", PromptMode.HERD, it) },
    game("dark-humour", "Fekete humor", "Dark Humour") {
        table(DarkHumour(it("dark-prompts"), it("dark-answers")))
    },
    game("red-flags", "Elrontott randi", "Ruined Date") { table(RedFlags(it("green-flags"), it("red-flags"))) },
    game("ten-but", "Tízes, de…", "A Ten, But…") { table(TenBut(it("ten-but"))) },
    game("country-city", "Ország-város", "Categories Race") { table(CountryCity(it("country-city"))) },
    game("who-said-it", "Ki írta?", "Who Wrote It?") { table(WhoSaidNet(it("who-said-it"))) },
    game("two-truths", "Két igaz, egy kamu", "Two Truths and a Lie") { table(TwoTruthsNet(it("two-truths"))) },
    game("out-of-context", "Kiforgatott szavak", "Twisted Words") { table(OutOfContext(it("out-of-context"))) },
    game("tournament", "Válaszok csatája", "Battle of Answers") { table(Tournament(it("tournament"))) },
)

private val Guessing = listOf(
    game("just-one", "Egyetlen szó", "Just One Word") { table(JustOne(it("just-one"))) },
    game("shades", "Találd el a színt!", "Find the Colour!") { table(Shades()) },
    game("frequency", "Hol a skálán?", "Where on the Scale?") { table(DialNet(it("frequency"))) },
    game("know-me", "Ki ismer jobban?", "Who Knows Me?") { table(KnowMe(it("know-me"))) },
    game("emoji-puzzle", "Emojirejtvény", "Emoji Puzzle") { table(EmojiNet(it("emoji"))) },
    game("quiz", "Bulikvíz", "Party Quiz") { table(Quiz(it("quiz"))) },
    game("harmony", "Szó nélkül", "Without a Word") { table(Harmony()) },
)

private val Voting = listOf(
    game("never-have-i-ever", "Én még soha", "Never Have I Ever") { table(NeverNet(it("never-have-i-ever"))) },
    game("most-likely", "Ki a legvalószínűbb?", "Most Likely To") { table(MostLikelyNet(it("most-likely"))) },
    game("would-you-rather", "Ezt vagy azt?", "Would You Rather") { table(EitherNet(it("would-you-rather"))) },
    game("provocateur", "Provokátor", "Provocateur") { table(ProvocateurNet(it("provocateur"))) },
    game("lifeboat", "Mentsd meg a bőröd!", "Save Your Skin!") { table(LifeboatNet(it("lifeboat"))) },
)

private val Roles = listOf(
    game("chameleon", "Kakukktojás", "Chameleon") { table(ChameleonNet(it("chameleon"))) },
    game("spy", "Kém", "Spy") { table(SpyNet(it("spy"))) },
    game("insider", "Beépített ember", "Insider") { table(InsiderNet(it("insider"))) },
    game("alibi", "Alibi", "Alibi") { table(AlibiNet(it("alibi"))) },
    game("one-night", "Vérfarkasok", "Werewolves") { table(OneNight()) },
    game("traitors-quest", "Árulók a küldetésen", "Traitors on a Quest") { table(TraitorsQuest()) },
    game("traitors-law", "Árulók a hajón", "Traitors on Board") { table(TraitorsLaw()) },
)

private val Drawings = listOf(
    game("doodle-duel", "Firkapárbaj", "Doodle Duel") { table(DoodleDuel(it("quick-sketch"))) },
    game("telephone", "Rajztelefon", "Sketch Telephone") { table(Telephone()) },
    game("quick-sketch", "Gyorsfirka", "Quick Sketch") { table(QuickSketchNet(it("quick-sketch"))) },
    game("air-draw", "Légrajz", "Air Drawing") { table(QuickSketchNet(it("activity"), air = true)) },
    game("fake-artist", "Hamis művész", "Fake Artist") { table(FakeArtistNet(it("fake-artist"))) },
)

private val Photos = listOf(
    game("whose-photo", "Kié ez a kép?", "Whose Photo?") { table(WhosePhoto()) },
    game("photo-challenge", "Fotókihívás", "Photo Challenge") { table(PhotoChallenge(it("photo-challenge"))) },
)

private val Others = listOf(
    game("bingo", "Ismerkedős bingó", "Icebreaker Bingo") { table(Bingo(it("bingo"))) },
    game("speed-friending", "Villámismerkedés", "Speed Friending") { table(FriendingNet(it("speed-friending"))) },
    game("fastest-hand", "Csapj le!", "Slam It!") { table(ReflexNet()) },
    game("bomb", "Bomba", "Bomb") { table(BombNet(it("bomb"))) },
    game("horse-race", "Lóverseny", "Horse Race") { table(RaceNet()) },
    game("cup-night", "Sörpong-bajnokság", "Beer Pong Cup") { table(CupNight()) },
)

private val Drinking = listOf(
    game("spinner", "Te jössz!", "You're Up!") { table(SpinnerNet(it("spinner"))) },
    game("kings-cup", "Királykupa", "King's Cup") { table(KingsCupNet()) },
    game("bus", "Busz", "Bus") { table(BusNet()) },
)

private val CardTableGames = listOf(
    game("thirty-one", "Harmincegy", "Thirty-One") { table(ThirtyOne()) },
    game("makao", "Makaó", "Makao") { table(Makao()) },
    game("president", "Elnök", "President") { table(President()) },
    game("duel", "Betyárok", "Outlaws") { table(DuelNet()) },
)

private val BoardGames = listOf(
    game("party-board", "Bulitábla", "Party Board") {
        NetGame(PartyBoard(it("board"), miniGames(it)), TableAction.serializer(), TableView.serializer()) { a ->
            a.actor
        }
    },
)

/** The groups the lobby lists them in. */
val OnlineGroups: List<Pair<LocalizedText, List<OnlineGame>>> = listOf(
    LocalizedText("Írj és szavazz", "Write and vote") to WriteAndVote,
    LocalizedText("Találd ki", "Guessing") to Guessing,
    LocalizedText("Szavazós", "Voting") to Voting,
    LocalizedText("Rejtett szerep", "Hidden roles") to Roles,
    LocalizedText("Rajzos", "Drawing") to Drawings,
    LocalizedText("Fotós", "Photos") to Photos,
    LocalizedText("Tábla", "Board") to BoardGames,
    LocalizedText("Kártyaasztal", "Card table") to CardTableGames,
    LocalizedText("Ivós klasszikusok", "Drinking classics") to Drinking,
    LocalizedText("Ismerkedős és ügyességi", "Icebreakers and reflexes") to Others,
)

val OnlineCatalog: List<OnlineGame> = OnlineGroups.flatMap { it.second }

/** Every game the server can run. [deck] loads a bundled deck by its file name. */
fun onlineGames(deck: (String) -> List<Card>): List<NetGame<*, *, *>> = OnlineCatalog.map { it.create(deck) }
