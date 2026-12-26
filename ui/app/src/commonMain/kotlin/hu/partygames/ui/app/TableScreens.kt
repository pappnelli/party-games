package hu.partygames.ui.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import hu.partygames.games.cards.BusAction
import hu.partygames.games.cards.BusGuess
import hu.partygames.games.cards.BusPhase
import hu.partygames.games.cards.BusState
import hu.partygames.games.cards.PlayingCard
import hu.partygames.games.cards.RaceAction
import hu.partygames.games.cards.RacePhase
import hu.partygames.games.cards.RaceState
import hu.partygames.games.cards.TwentyOneAction
import hu.partygames.games.cards.TwentyOneState
import hu.partygames.ui.designsystem.BigButton
import hu.partygames.ui.designsystem.SectionCard
import kotlinx.coroutines.delay

@Composable
internal fun BusScreen(play: Play<BusAction, BusState>) {
    val view = play.view

    @Composable
    fun Guesses(vararg options: Pair<BusGuess, String>) {
        options.forEach { (guess, label) ->
            BigButton(label, onClick = { play.send(BusAction.Guess(guess)) })
        }
    }

    val higher = BusGuess.HIGHER to play.t("Magasabb", "Higher")
    val lower = BusGuess.LOWER to play.t("Alacsonyabb", "Lower")
    GameFrame(play = play, title = "🚌", end = BusAction.End) {
        when (view.phase) {
            BusPhase.GUESS -> {
                Headline(view.player.name)
                Note(view.hands[view.player.id].orEmpty().joinToString("  ") { it.label })
                when (view.question) {
                    0 -> Guesses(
                        BusGuess.RED to play.t("Piros", "Red"),
                        BusGuess.BLACK to play.t("Fekete", "Black"),
                    )

                    1 -> Guesses(higher, lower)

                    2 -> Guesses(
                        BusGuess.INSIDE to play.t("Közte", "Between"),
                        BusGuess.OUTSIDE to play.t("Kívül", "Outside"),
                    )

                    else -> Guesses(
                        BusGuess.SPADES to "♠",
                        BusGuess.HEARTS to "♥",
                        BusGuess.DIAMONDS to "♦",
                        BusGuess.CLUBS to "♣",
                    )
                }
            }

            BusPhase.ANSWER -> {
                Headline(view.player.name)
                Headline(view.card?.label.orEmpty())
                if (view.correct) {
                    Note(play.t("Talált! Oszd ki a kortyokat:", "Right! Hand out the sips:") + " ${view.question + 1}")
                    PlayerChips(view.players - view.player, view.selected) { play.send(BusAction.Toggle(it)) }
                } else {
                    Note(play.t("Nem talált, iszol:", "Wrong, you drink:") + " ${view.question + 1}")
                }
                BigButton(play.t("Tovább", "Next"), onClick = { play.send(BusAction.Next) })
            }

            BusPhase.PYRAMID -> {
                Note("${play.t("Piramis", "Pyramid")} ${view.step}/${view.pyramid.size} · ${view.rowValue}×")
                Headline(view.card?.label.orEmpty())
                view.matching.forEach { (player, count) ->
                    Text(
                        "${player.name}: ${play.t("kioszthat", "gives out")} ${count * view.rowValue}",
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
                if (view.matching.isNotEmpty()) {
                    Note(play.t("Koppints arra, aki kapja:", "Tap who receives:"))
                    PlayerChips(view.players, view.selected) { play.send(BusAction.Toggle(it)) }
                }
                BigButton(play.t("Következő lap", "Next card"), onClick = { play.send(BusAction.Next) })
            }

            BusPhase.BUS -> {
                Headline("🚌 ${view.rider?.name}")
                Headline(view.card?.label.orEmpty())
                Note("${view.streak}/${view.busLength}")
                Guesses(higher, lower)
            }

            BusPhase.ARRIVED -> {
                Headline(view.card?.label.orEmpty())
                Headline(play.t("${view.rider?.name} leszállhat!", "${view.rider?.name} may get off!"))
                BigButton(play.t("Vége", "Finish"), onClick = { play.send(BusAction.Next) })
            }
        }
    }
}

@Composable
internal fun HorseRaceScreen(play: Play<RaceAction, RaceState>) {
    val view = play.view
    var sips by remember(view.bets.size) { mutableStateOf(2) }
    var auto by remember { mutableStateOf(false) }
    val send by rememberUpdatedState(play.send)

    if (auto && view.phase == RacePhase.RACING) {
        LaunchedEffect(view.card, view.deck.size) {
            delay(900)
            send(RaceAction.Draw)
        }
    }

    GameFrame(play = play, title = "🏇", end = RaceAction.End) {
        if (view.phase == RacePhase.BETTING) {
            Headline(view.bettor?.name.orEmpty())
            Note(play.t("Hány kortyot teszel fel?", "How many sips do you bet?"))
            ChipRow((1..5).toList(), sips, { "$it" }) { sips = it }
            Note(play.t("Melyik lóra?", "On which horse?"))
            PlayingCard.SUITS.forEachIndexed { suit, symbol ->
                BigButton(symbol, onClick = { play.send(RaceAction.Place(suit, sips)) })
            }
            return@GameFrame
        }
        view.positions.forEachIndexed { suit, position ->
            val backers = view.players.filter { view.bets[it.id]?.suit == suit }.joinToString { it.name }
            Text("${PlayingCard.SUITS[suit]} 🐎 $backers", style = MaterialTheme.typography.titleMedium)
            LinearProgressIndicator(progress = { position / view.length.toFloat() }, Modifier.fillMaxWidth())
        }
        view.card?.let { Headline(it.label) }
        view.setback?.let { Note(play.t("Visszaesik: ${it.label}", "Falls back: ${it.label}")) }
        if (view.phase == RacePhase.RACING) {
            BigButton(play.t("Következő lap", "Next card"), onClick = { play.send(RaceAction.Draw) })
            SecondaryButton(if (auto) "⏸" else play.t("▶ Menjen magától", "▶ Auto run")) { auto = !auto }
        } else {
            Headline("🏆 ${view.winner?.let { PlayingCard.SUITS[it] }}")
            view.players.forEach { player ->
                val bet = view.bets[player.id] ?: return@forEach
                Text(
                    if (bet.suit == view.winner) {
                        "${player.name}: ${player.t("kioszt", "gives out")} ${bet.sips * 2}"
                    } else {
                        "${player.name}: ${player.t("iszik", "drinks")} ${bet.sips}"
                    },
                )
            }
            BigButton(play.t("Vége", "Finish"), onClick = { play.send(RaceAction.Next) })
        }
    }
}

@Composable
internal fun <T> ChipRow(options: List<T>, selected: T, label: (T) -> String, onClick: (T) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { option ->
            FilterChip(selected = option == selected, onClick = { onClick(option) }, label = { Text(label(option)) })
        }
    }
}

@Composable
internal fun TwentyOneScreen(play: Play<TwentyOneAction, TwentyOneState>) {
    val view = play.view
    val inventor = view.inventor
    var rule by remember(view.houseRules.size) { mutableStateOf("") }
    var saidIt by remember { mutableStateOf(false) }

    GameFrame(play = play, title = "21", end = TwentyOneAction.End) {
        if (inventor != null) {
            Headline(inventor.name)
            Note(inventor.t("Hozz egy új szabályt!", "Make up a new rule!"))
            view.idea?.let { idea ->
                SectionCard(onClick = { rule = idea.text[inventor.language] }) {
                    Text("💡 ${idea.text[inventor.language]}")
                }
                SecondaryButton(inventor.t("Másik ötlet", "Another idea")) { play.send(TwentyOneAction.OtherIdea) }
                BadCardButton(idea.text, inventor.language)
            }
            OutlinedTextField(
                value = rule,
                onValueChange = { rule = it.take(120) },
                label = { Text(inventor.t("Az új szabály", "The new rule")) },
                modifier = Modifier.fillMaxWidth(),
            )
            BigButton(
                inventor.t("Hozzáadom", "Add it"),
                onClick = { play.send(TwentyOneAction.AddRule(rule)) },
                enabled = rule.isNotBlank(),
            )
        } else {
            Note(
                play.t(
                    "Számoljatok körben 1-től 21-ig! Aki a 21-et mondja, új szabályt hoz.",
                    "Count round from 1 to 21! Whoever says 21 makes a rule.",
                ),
            )
            ChipRow(listOf(false, true), saidIt, {
                if (it) play.t("Ki mondta a 21-et?", "Who said 21?") else play.t("Ki rontott?", "Who slipped?")
            }) { saidIt = it }
            PlayerChips(view.players, emptySet()) {
                play.send(if (saidIt) TwentyOneAction.Reached(it) else TwentyOneAction.Mistake(it))
                saidIt = false
            }
        }
        if (view.houseRules.isNotEmpty()) {
            SectionCard { view.houseRules.forEach { Text("📌 $it") } }
        }
        val slips = view.players.filter { (view.mistakes[it.id] ?: 0) > 0 }
        if (slips.isNotEmpty()) Note(slips.joinToString { "${it.name}: ${view.mistakes[it.id]}×" })
    }
}
