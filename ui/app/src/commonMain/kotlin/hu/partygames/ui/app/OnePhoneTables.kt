package hu.partygames.ui.app

import androidx.compose.runtime.Composable
import hu.partygames.core.content.Card
import hu.partygames.core.net.deviceNow
import hu.partygames.games.online.table.BoardRules
import hu.partygames.games.online.table.CountryCity
import hu.partygames.games.online.table.CupNight
import hu.partygames.games.online.table.CupRules
import hu.partygames.games.online.table.DarkHumour
import hu.partygames.games.online.table.JustOne
import hu.partygames.games.online.table.KnowMe
import hu.partygames.games.online.table.NightRules
import hu.partygames.games.online.table.OneNight
import hu.partygames.games.online.table.OutOfContext
import hu.partygames.games.online.table.PartyBoard
import hu.partygames.games.online.table.RedFlags
import hu.partygames.games.online.table.ShadeRules
import hu.partygames.games.online.table.Shades
import hu.partygames.games.online.table.TableAction
import hu.partygames.games.online.table.TableRules
import hu.partygames.games.online.table.TableView
import hu.partygames.games.online.table.TenBut
import hu.partygames.games.online.table.TenRules
import hu.partygames.games.online.table.Tournament
import hu.partygames.games.online.table.miniGames
import hu.partygames.ui.designsystem.ScoreRow

/** Games that also work on one phone handed around. */
internal fun passAroundGames(deck: (String) -> List<Card>) = guessingGames(deck) + writtenGames(deck)

/** The board game; it starts rounds of other games on its own. */
internal fun boardGames(deck: (String) -> List<Card>) = listOf(
    GameEntry(
        PartyBoard(deck("board"), miniGames(deck)),
        GameFamily.BOARD,
        text("Bulitábla", "Party Board"),
        text("Dobj, lépj, teljesíts, és közben mini-játékok!", "Roll, move, do the dare, with mini games on the way!"),
        mapOf(
            BoardRules.LENGTH to RuleText(text("A tábla hossza (mező)", "Board length (squares)")),
            BoardRules.GAMES to RuleText(text("Mini-játékok a táblán", "Mini games on the board")),
            BoardRules.BOARD to RuleText(text("Saját tábla", "Your own board")),
        ),
    ) { OnePhoneTable(it) },
)

private fun guessingGames(deck: (String) -> List<Card>) = listOf(
    GameEntry(
        JustOne(deck("just-one")),
        GameFamily.WRITING,
        text("Egyetlen szó", "Just One Word"),
        text("Segítsetek egy szóval, de ne ugyanazzal!", "One-word clues, but not the same one!"),
        mapOf(TableRules.ROUNDS to Rounds),
    ) { OnePhoneTable(it) },
    GameEntry(
        Shades(),
        GameFamily.SCALE,
        text("Árnyalat", "Shades"),
        text("Egy szóval írd körül a színt!", "Describe a colour with one word!"),
        mapOf(
            TableRules.ROUNDS to Rounds,
            ShadeRules.LABELS to RuleText(text("Mezőkódok (színtévesztőknek)", "Cell codes (colour blindness)")),
        ),
    ) { OnePhoneTable(it) },
    GameEntry(
        TenBut(deck("ten-but")),
        GameFamily.SCALE,
        text("Tízes, de…", "A Ten, But…"),
        text("Tökéletes randipartner, egy apró hibával.", "A perfect date with one small flaw."),
        mapOf(TableRules.ROUNDS to Rounds, TenRules.FINAL to RuleText(text("Döntő a végén", "A final at the end"))),
    ) { OnePhoneTable(it) },
    GameEntry(
        KnowMe(deck("know-me")),
        GameFamily.SOCIAL,
        text("Ki ismer jobban?", "Who Knows Me?"),
        text("Tippeld meg, mit válaszolt a másik!", "Guess what the other one answered!"),
        mapOf(TableRules.ROUNDS to Rounds),
    ) { OnePhoneTable(it) },
    GameEntry(
        OneNight(),
        GameFamily.ROLES,
        text("Egy éjszaka", "One Night"),
        text("Titkos lapok, egy éjszaka, egy szavazás.", "Secret cards, one night, one vote."),
        mapOf(
            TableRules.ROUNDS to Rounds,
            TableRules.SECONDS to RuleText(text("Idő (másodperc)", "Time (seconds)")),
            NightRules.NARRATED to RuleText(text("A telefon narrál", "The phone narrates")),
            NightRules.EXTRAS to RuleText(text("Vadász és Szabadkőművesek", "Hunter and Masons")),
        ),
    ) { OnePhoneTable(it) },
)

private fun writtenGames(deck: (String) -> List<Card>) = listOf(
    GameEntry(
        DarkHumour(deck("dark-prompts"), deck("dark-answers")),
        GameFamily.WRITING,
        text("Fekete humor", "Dark Humour"),
        text("Kézből választott kártyákkal a legjobb poén nyer.", "The best card from your hand wins."),
        mapOf(TableRules.ROUNDS to Rounds),
    ) { OnePhoneTable(it) },
    GameEntry(
        RedFlags(deck("green-flags"), deck("red-flags")),
        GameFamily.WRITING,
        text("Vörös zászló", "Red Flags"),
        text("Tökéletes randipartner, amíg valaki el nem rontja.", "A perfect date until somebody ruins it."),
        mapOf(TableRules.ROUNDS to Rounds),
    ) { OnePhoneTable(it) },
    GameEntry(
        CountryCity(deck("country-city")),
        GameFamily.WRITING,
        text("Ország-város", "Categories Race"),
        text("Egy betű, sok kategória, körbeadva.", "One letter, many categories, passed around."),
        mapOf(TableRules.ROUNDS to Rounds, TableRules.SECONDS to Seconds),
    ) { OnePhoneTable(it) },
    GameEntry(
        OutOfContext(deck("out-of-context")),
        GameFamily.WRITING,
        text("Kontextus nélkül", "Out of Context"),
        text("A válaszod egészen máshol köt ki.", "Your answer ends up somewhere else entirely."),
        mapOf(TableRules.ROUNDS to Rounds),
    ) { OnePhoneTable(it) },
    GameEntry(
        Tournament(deck("tournament")),
        GameFamily.WRITING,
        text("Bajnokság", "Knockout"),
        text("A válaszok kieséses ágon küzdenek.", "Answers fight it out in a knockout."),
        mapOf(TableRules.ROUNDS to Rounds),
    ) { OnePhoneTable(it) },
    GameEntry(
        CupNight(),
        GameFamily.SOCIAL,
        text("Sörpong / flip cup kupa", "Beer Pong Cup"),
        text("Csapatok, ágrajz és eredmények a nagy kupához.", "Teams, bracket and results for the cup."),
        mapOf(CupRules.TEAM to RuleText(text("Csapatlétszám", "Team size"))),
    ) { OnePhoneTable(it) },
)

@Composable
private fun OnePhoneTable(play: Play<TableAction, TableView>) {
    val view = play.view
    val seats = Seats(
        shared = view,
        mine = view.players,
        viewFor = play.viewFor,
        language = play.language,
        send = play.send,
        now = ::deviceNow,
    )
    val round = if (view.totalRounds > 1) "${view.round}/${view.totalRounds}" else ""
    GameFrame(
        play = play,
        title = gameName(play.language, round),
        end = TableAction.End,
        heading = deckHeading(
            if (view.resting) play.t("eredmény", "result") else play.t("játék", "play"),
            "go!",
            round,
        ),
        moment = view.step,
        actions = { TableButtons(view, play::t, play.send) {} },
    ) {
        TableBody(seats)
        if (view.resting) Points(view, play)
    }
}

/** The team's points, or everybody's in order of merit. */
@Composable
private fun Points(view: TableView, play: Play<TableAction, TableView>) {
    view.teamScore?.let { Headline("${play.t("Közös pont", "Team score")}: $it") }
    val ranking = view.players.filter { it.id in view.scores }.sortedByDescending { view.scores[it.id] }
    ranking.forEachIndexed { place, player -> ScoreRow(place + 1, player.name, "${view.scores[player.id]}") }
}
