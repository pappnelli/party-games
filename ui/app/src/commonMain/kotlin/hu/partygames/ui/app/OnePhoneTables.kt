package hu.partygames.ui.app

import androidx.compose.runtime.Composable
import hu.partygames.core.content.Card
import hu.partygames.core.net.deviceNow
import hu.partygames.games.online.table.JustOne
import hu.partygames.games.online.table.KnowMe
import hu.partygames.games.online.table.OneNight
import hu.partygames.games.online.table.ShadeRules
import hu.partygames.games.online.table.Shades
import hu.partygames.games.online.table.TableAction
import hu.partygames.games.online.table.TableRules
import hu.partygames.games.online.table.TableView
import hu.partygames.games.online.table.TenBut

/** Games that also work on one phone handed around. */
internal fun passAroundGames(deck: (String) -> List<Card>) = listOf(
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
        mapOf(TableRules.ROUNDS to Rounds),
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
        mapOf(TableRules.ROUNDS to Rounds, TableRules.SECONDS to RuleText(text("Idő (másodperc)", "Time (seconds)"))),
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
    GameFrame(
        play = play,
        title = "${view.round}/${view.totalRounds}",
        end = TableAction.End,
        actions = { TableButtons(view, play::t, play.send) {} },
    ) {
        TableBody(seats)
        if (view.resting && (view.scores.isNotEmpty() || view.teamScore != null)) {
            view.teamScore?.let { Headline("${play.t("Közös pont", "Team score")}: $it") }
            view.players.filter { it.id in view.scores }.sortedByDescending { view.scores[it.id] }.forEach {
                Note("${it.name}: ${view.scores[it.id]}")
            }
        }
    }
}
