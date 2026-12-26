package hu.partygames.ui.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import hu.partygames.games.cards.PlayingCard
import hu.partygames.games.cards.RaceAction
import hu.partygames.games.cards.RacePhase
import hu.partygames.games.cards.RaceState
import hu.partygames.ui.designsystem.Accents
import hu.partygames.ui.designsystem.BigButton
import hu.partygames.ui.designsystem.Caption
import hu.partygames.ui.designsystem.Chip
import hu.partygames.ui.designsystem.ChipRow
import hu.partygames.ui.designsystem.IconGrad
import hu.partygames.ui.designsystem.PickTiles
import hu.partygames.ui.designsystem.PlayCard
import hu.partygames.ui.designsystem.RaceLane
import hu.partygames.ui.designsystem.Shout
import hu.partygames.ui.designsystem.suitIcon
import kotlinx.coroutines.delay

private const val STEP_MILLIS = 900L
private const val MOST_SIPS = 5

private fun Play<RaceAction, RaceState>.horse(suit: Int) =
    listOf(t("Pikk", "Spades"), t("Kőr", "Hearts"), t("Káró", "Diamonds"), t("Treff", "Clubs"))[suit]

@Composable
internal fun HorseRaceScreen(play: Play<RaceAction, RaceState>) {
    val view = play.view
    var auto by remember { mutableStateOf(false) }
    val send by rememberUpdatedState(play.send)

    if (auto && view.phase == RacePhase.RACING) {
        LaunchedEffect(view.card, view.deck.size) {
            delay(STEP_MILLIS)
            send(RaceAction.Draw)
        }
    }

    val subtitle = when (view.phase) {
        RacePhase.BETTING -> play.t("fogadás", "bets")
        RacePhase.RACING -> play.t("futam", "race")
        else -> play.t("célfotó", "finish")
    }
    GameFrame(
        play = play,
        title = gameName(play.language, subtitle),
        end = RaceAction.End,
        heading = deckHeading(subtitle, "run!", "${view.bets.size}/${view.players.size}"),
        moment = "${view.phase}",
        actions = {
            when (view.phase) {
                RacePhase.BETTING -> Unit

                RacePhase.RACING -> {
                    BigButton(
                        play.t("Következő lap", "Next card"),
                        onClick = { play.send(RaceAction.Draw) },
                        accent = Accents.green,
                        icon = "cards",
                    )
                    SecondaryButton(
                        if (auto) play.t("Megállítom", "Pause") else play.t("Menjen magától", "Auto run"),
                    ) { auto = !auto }
                }

                else -> BigButton(
                    play.t("Vége", "Finish"),
                    onClick = { play.send(RaceAction.Next) },
                    accent = Accents.green,
                )
            }
        },
    ) {
        if (view.phase == RacePhase.BETTING) Betting(play) else Racing(play)
    }
}

@Composable
private fun Betting(play: Play<RaceAction, RaceState>) {
    val view = play.view
    var sips by remember(view.bets.size) { mutableIntStateOf(2) }
    BigName(play.t("fogad", "bets"), view.bettor?.name.orEmpty(), Accents.green)
    Caption(play.t("Hány kortyot teszel fel?", "How many sips do you bet?"))
    ChipRow {
        for (bet in 1..MOST_SIPS) {
            Chip("$bet", onClick = { sips = bet }, selected = bet == sips, accent = Accents.green)
        }
    }
    Caption(play.t("Melyik lóra?", "On which horse?"))
    PickTiles(List(PlayingCard.SUITS.size) { suitIcon(it) to play.horse(it) }) {
        play.send(RaceAction.Place(it, sips))
    }
}

/** The card just turned, the four tracks and, at the end, who pays. */
@Composable
private fun Racing(play: Play<RaceAction, RaceState>) {
    val view = play.view
    val winner = view.winner
    if (winner != null) {
        Shout(
            "trophy",
            play.t("Nyert: ${play.horse(winner)}", "${play.horse(winner)} wins"),
            Accents.yellow,
            IconGrad.YELLOW,
        )
    } else {
        view.card?.let { CardSpot { PlayCard(PlayingCard.RANKS[it.rank - 1], it.suit, big = true) } }
    }
    val lead = view.positions.max()
    view.positions.forEachIndexed { suit, position ->
        val backers = view.players.filter { view.bets[it.id]?.suit == suit }.joinToString(" · ") { it.name }
        RaceLane(suit, position, view.length, backers, leading = lead > 0 && position == lead)
    }
    view.setback?.let { Centered(play.t("Visszaesik: ${play.horse(it.suit)}", "Falls back: ${play.horse(it.suit)}")) }
    if (winner == null) return
    view.players.forEach { player ->
        val bet = view.bets[player.id] ?: return@forEach
        val line = if (bet.suit == winner) {
            "${player.name}: ${player.t("kioszt", "gives out")} ${bet.sips * 2}"
        } else {
            "${player.name}: ${player.t("iszik", "drinks")} ${bet.sips}"
        }
        RoleLine(if (bet.suit == winner) "trophy" else "beer-stein", line, IconGrad.GREEN)
    }
}
