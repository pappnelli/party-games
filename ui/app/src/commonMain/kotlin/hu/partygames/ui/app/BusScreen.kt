package hu.partygames.ui.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import hu.partygames.games.cards.BusAction
import hu.partygames.games.cards.BusGuess
import hu.partygames.games.cards.BusPhase
import hu.partygames.games.cards.BusState
import hu.partygames.games.cards.PlayingCard
import hu.partygames.ui.designsystem.Accents
import hu.partygames.ui.designsystem.BigButton
import hu.partygames.ui.designsystem.CardBack
import hu.partygames.ui.designsystem.IconGrad
import hu.partygames.ui.designsystem.Palette
import hu.partygames.ui.designsystem.PickTiles
import hu.partygames.ui.designsystem.PlayCard
import hu.partygames.ui.designsystem.Shout
import hu.partygames.ui.designsystem.Spacing
import hu.partygames.ui.designsystem.StepBar
import hu.partygames.ui.designsystem.suitIcon

private const val QUESTIONS = 4

@Composable
internal fun BusScreen(play: Play<BusAction, BusState>) {
    val view = play.view
    val (subtitle, who) = when (view.phase) {
        BusPhase.GUESS, BusPhase.ANSWER -> play.t("tippelés", "guessing") to view.player.name
        BusPhase.PYRAMID -> play.t("piramis", "pyramid") to "${view.step}/${view.pyramid.size}"
        BusPhase.BUS, BusPhase.ARRIVED -> play.t("buszút", "the ride") to view.rider?.name.orEmpty()
    }

    GameFrame(
        play = play,
        title = gameName(play.language, subtitle),
        end = BusAction.End,
        heading = deckHeading(subtitle, who),
        moment = "${view.phase}",
        actions = { BusButtons(play) },
    ) {
        when (view.phase) {
            BusPhase.GUESS -> Guessing(play)

            BusPhase.ANSWER -> Answered(play)

            BusPhase.PYRAMID -> Pyramid(play)

            BusPhase.BUS -> {
                BigName(
                    play.t("a buszon ül", "on the bus"),
                    view.rider?.name.orEmpty(),
                    view.rider?.light ?: Palette.pink,
                )
                view.card?.let { Turned(it) }
                Centered("${view.streak} / ${view.busLength}")
                HigherLower(play)
            }

            BusPhase.ARRIVED -> {
                view.card?.let { Turned(it) }
                val name = view.rider?.name.orEmpty()
                Shout("bus", play.t("$name leszállhat!", "$name may get off!"), Accents.green, IconGrad.GREEN)
            }
        }
    }
}

@Composable
private fun Turned(card: PlayingCard) {
    CardSpot { PlayCard(PlayingCard.RANKS[card.rank - 1], card.suit, big = true) }
}

/** The four questions in turn, over the cards already drawn. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Guessing(play: Play<BusAction, BusState>) {
    val view = play.view
    val names = listOf(
        play.t("Szín", "Colour"),
        play.t("Fel / le", "Up / down"),
        play.t("Köztes", "Between"),
        play.t("Jel", "Suit"),
    )
    StepBar(names, view.question)
    val hand = view.hands[view.player.id].orEmpty()
    FlowRow(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Spacing.small, Alignment.CenterHorizontally),
    ) {
        hand.forEach { PlayCard(PlayingCard.RANKS[it.rank - 1], it.suit) }
        repeat(QUESTIONS - hand.size) { CardBack() }
    }
    BigName(play.t("tippel", "guesses"), view.player.name, view.player.light)
    fun guess(options: List<BusGuess>, choices: List<Pair<String, String>>): @Composable () -> Unit =
        { PickTiles(choices) { play.send(BusAction.Guess(options[it])) } }
    when (view.question) {
        0 -> guess(
            listOf(BusGuess.RED, BusGuess.BLACK),
            listOf("heart" to play.t("Piros", "Red"), "spade" to play.t("Fekete", "Black")),
        )()

        1 -> HigherLower(play)

        2 -> guess(
            listOf(BusGuess.INSIDE, BusGuess.OUTSIDE),
            listOf("arrows-clockwise" to play.t("Közte", "Between"), "sign-out" to play.t("Kívül", "Outside")),
        )()

        else -> guess(
            listOf(BusGuess.SPADES, BusGuess.HEARTS, BusGuess.DIAMONDS, BusGuess.CLUBS),
            listOf(
                suitIcon(0) to play.t("Pikk", "Spades"),
                suitIcon(1) to play.t("Kőr", "Hearts"),
                suitIcon(2) to play.t("Káró", "Diamonds"),
                suitIcon(3) to play.t("Treff", "Clubs"),
            ),
        )()
    }
}

@Composable
private fun HigherLower(play: Play<BusAction, BusState>) {
    val options = listOf(BusGuess.HIGHER, BusGuess.LOWER)
    PickTiles(
        listOf("arrow-up" to play.t("Magasabb", "Higher"), "arrow-down" to play.t("Alacsonyabb", "Lower")),
    ) { play.send(BusAction.Guess(options[it])) }
}

@Composable
private fun Answered(play: Play<BusAction, BusState>) {
    val view = play.view
    val sips = view.question + 1
    view.card?.let { Turned(it) }
    val platform = LocalPlatform.current
    LaunchedEffect(view.card) { platform.cue(if (view.correct) Cue.SUCCESS else Cue.FAIL) }
    if (view.correct) {
        Shout("check-circle", play.t("Talált!", "Right!"), Accents.green, IconGrad.GREEN)
        Centered(play.t("Oszd ki a kortyokat: $sips", "Hand out the sips: $sips"))
        PlayerChips(view.players - view.player, view.selected) { play.send(BusAction.Toggle(it)) }
    } else {
        Shout("x-circle", play.t("Nem talált", "Wrong"), Accents.pink, IconGrad.PINK)
        Centered(play.t("Iszol: $sips", "You drink: $sips"))
    }
}

@Composable
private fun Pyramid(play: Play<BusAction, BusState>) {
    val view = play.view
    Centered("${play.t("Piramis", "Pyramid")} ${view.step}/${view.pyramid.size} · ${view.rowValue}×")
    view.card?.let { Turned(it) }
    view.matching.forEach { (player, count) ->
        RoleLine(
            "beer-stein",
            "${player.name}: ${play.t("kioszthat", "gives out")} ${count * view.rowValue}",
            IconGrad.GREEN,
        )
    }
    if (view.matching.isNotEmpty()) {
        Centered(play.t("Koppints arra, aki kapja:", "Tap who receives:"))
        PlayerChips(view.players, view.selected) { play.send(BusAction.Toggle(it)) }
    }
}

@Composable
private fun BusButtons(play: Play<BusAction, BusState>) {
    val text = when (play.view.phase) {
        BusPhase.GUESS, BusPhase.BUS -> return
        BusPhase.ANSWER -> play.t("Tovább", "Next")
        BusPhase.PYRAMID -> play.t("Következő lap", "Next card")
        BusPhase.ARRIVED -> play.t("Vége", "Finish")
    }
    BigButton(text, onClick = { play.send(BusAction.Next) })
}
