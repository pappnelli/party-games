package hu.partygames.ui.app

import androidx.compose.runtime.Composable
import hu.partygames.core.content.LocalizedText
import hu.partygames.core.engine.RuleSetting
import hu.partygames.core.model.MixCandidate
import hu.partygames.core.model.MixWish
import hu.partygames.core.model.Player
import hu.partygames.core.model.planMix
import hu.partygames.core.net.ClientMessage
import hu.partygames.games.online.OnlineCatalog
import hu.partygames.games.online.OnlineGroups
import hu.partygames.ui.designsystem.BigButton
import hu.partygames.ui.designsystem.BodyText
import hu.partygames.ui.designsystem.Caption
import hu.partygames.ui.designsystem.Palette
import hu.partygames.ui.designsystem.SecondaryButton as OutlineButton
import hu.partygames.ui.designsystem.SectionCard
import hu.partygames.ui.designsystem.SectionTitle
import hu.partygames.ui.designsystem.TextLink
import kotlin.random.Random

/** Usual length in minutes of the games that are not about ten minutes long. */
private val NetMinutes = mapOf(
    "punchline" to 8,
    "bluff" to 12,
    "herd" to 8,
    "quiz" to 8,
    "bingo" to 15,
    "fastest-hand" to 3, "bomb" to 6, "harmony" to 15, "out-of-context" to 12, "tournament" to 12, "cup-night" to 30,
    "spy" to 15, "one-night" to 20, "traitors-quest" to 25, "traitors-law" to 35,
    "doodle-duel" to 15, "telephone" to 15, "quick-sketch" to 8, "air-draw" to 10,
    "speed-friending" to 12,
    "party-board" to 30,
    "thirty-one" to 12, "makao" to 15, "president" to 15, "duel" to 25,
)
private const val USUAL_MINUTES = 10

/** About three quarters of an hour of several-phone games that this many people can play. */
private fun roomMix(players: Int, wish: MixWish, random: Random): List<MixCandidate> = planMix(
    OnlineGroups.flatMap { (group, games) ->
        games.filter { game ->
            val meta = game.create { emptyList() }.definition.meta
            players in meta.minPlayers..meta.maxPlayers
        }.map { MixCandidate(it.id, group.en, NetMinutes[it.id] ?: USUAL_MINUTES) }
    },
    random,
    // The groups of the room are others than those the mood is made of.
    wish.copy(mood = emptySet()),
)

/** The host's party mix: a ready list of games, one button for the next one, and the standings so far. */
@Composable
internal fun RoomMix(controller: AppController, players: List<Player>) {
    val online = controller.online
    val evening = controller.evening
    val language = controller.language
    fun t(hu: String, en: String) = LocalizedText(hu, en)[language]
    fun name(id: String) = OnlineCatalog.first { it.id == id }.name[language]
    fun offer() {
        evening.offer(roomMix(players.size, evening.wish(controller.tastes.habits), Random))
        online.mixing = evening.plan.isNotEmpty()
    }

    if (!online.mixing) {
        OutlineButton(t("Buli-mix", "Party mix"), { offer() }, icon = "dice-five")
        return
    }
    SectionCard(accent = Palette.pink) {
        val total = evening.plan.sumOf { it.minutes }
        SectionTitle("${t("Buli-mix", "Party mix")} · ~$total ${t("perc", "min")}")
        evening.plan.forEachIndexed { index, game ->
            val line = "${index + 1}. ${name(game.id)}"
            if (index < evening.step) Caption("$line · ${t("kész", "done")}", Palette.green) else BodyText(line)
        }
        evening.plan.getOrNull(evening.step)?.let { next ->
            BigButton("${t("Indítás", "Start")}: ${name(next.id)}", onClick = {
                evening.advance()
                online.client.send(
                    ClientMessage.Start(
                        next.id,
                        controller.profile,
                        shortRules(controller, next.id),
                        seen = controller.seenForRoom(),
                    ),
                )
            })
        }
        if (evening.step == 0) {
            MixTime(controller) { offer() }
            TextLink(t("Másik összeállítás", "Shuffle again"), { offer() }, icon = "shuffle")
        }
        TextLink(t("Mix befejezése", "End the mix"), {
            evening.stopMix()
            online.mixing = false
        }, icon = "x-circle")
    }
    MixStandings(controller)
}

/** The saved house rules, with the shortest game length. */
private fun shortRules(controller: AppController, id: String): Map<String, Int> {
    val definition = OnlineCatalog.first { it.id == id }.create { emptyList() }.definition
    val shortest = definition.rules.settings
        .filterIsInstance<RuleSetting.Choice>()
        .filter { it.key == "rounds" }
        .associate { it.key to it.options.min() }
    return controller.houseRules.numbersOf("net:$id") + shortest
}
