package hu.partygames.ui.app

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import hu.partygames.core.content.LocalizedText
import hu.partygames.core.model.Choice
import hu.partygames.core.model.EveningStage
import hu.partygames.core.model.MixCandidate
import hu.partygames.core.model.Mood
import hu.partygames.core.model.Suggestion
import hu.partygames.core.model.leader
import hu.partygames.core.model.suggest
import hu.partygames.ui.designsystem.BigButton
import hu.partygames.ui.designsystem.LinkRow
import hu.partygames.ui.designsystem.TextLink
import kotlin.random.Random

/** The tab of the evening shows what matters now: who is here, or how they stand. */
internal fun AppController.openEvening() =
    goTo(if (evening.stage == EveningStage.BEFORE) Screen.PARTY else Screen.AWARDS)

/** What somebody has already answered on this phone need not be typed again in the room. */
internal fun AppController.openRoom() {
    online.seats.forEachIndexed { index, seat ->
        val same = drafts.firstOrNull { it.name.isNotBlank() && it.name.trim() == seat.name.trim() }
        if (same != null) online.seats[index] = seat.copy(facts = same.facts + seat.facts)
    }
    goTo(Screen.ONLINE)
}

internal fun AppController.beginEvening() {
    evening.begin()
    tour.next()
    goTo(Screen.HOME)
}

/** Another evening: the last one is put away, and the names are there to be changed. */
internal fun AppController.newEvening() {
    evening.fresh()
    tour.next()
    goTo(Screen.PARTY)
}

private const val USUAL_MINUTES = 10

/** The games that suit this moment best, apart from those just waved away. */
internal fun AppController.suggestions(waved: Set<String>, random: Random = Random): List<Suggestion> {
    val here = company.size
    val choices = suitable(games, here, profile)
        .filter { it.family != GameFamily.COMPANION && it.id !in waved }
        .map { Choice(MixCandidate(it.id, it.family.name, Minutes[it.id] ?: USUAL_MINUTES), it.minPlayers) }
    return suggest(choices, Mood(here, tastes.habits, evening.played), random)
}

/** Where the evening stands, in one line. */
internal fun AppController.headline(): String {
    val games = evening.played.size
    val leader = evening.night.leader()
    return when (evening.stage) {
        EveningStage.BEFORE -> LocalizedText("Kik vannak itt?", "Who is here?")

        EveningStage.CLOSED -> LocalizedText("Jó buli volt!", "What a party!")

        EveningStage.ON -> when {
            games == 0 -> LocalizedText("Jöhet az első játék!", "Time for the first game!")

            leader == null -> LocalizedText(
                "$games játék után fej fej mellett",
                "Neck and neck after ${plural(games, "game")}",
            )

            else -> LocalizedText("$games játék után $leader vezet", "$leader leads after ${plural(games, "game")}")
        }
    }[language]
}

/** The one thing to do now, whichever part of the evening it is. */
@Composable
internal fun EveningButtons(controller: AppController) {
    val language = controller.language
    fun t(hu: String, en: String) = LocalizedText(hu, en)[language]
    controller.online.returnable()?.let { room ->
        LinkRow(t("Vissza a szobába", "Back to room"), {
            controller.goTo(Screen.ONLINE)
            controller.online.comeBack()
        }, room.code, icon = "broadcast")
    }
    when (controller.evening.stage) {
        EveningStage.BEFORE -> {
            BigButton(t("Buli indítása", "Start the party"), { controller.goTo(Screen.PARTY) }, icon = "confetti")
            // A guest with a code should not have to look for the way in.
            Box(Modifier.fillMaxWidth().dusk()) {
                TextLink(t("Csatlakozás szobához", "Join a room"), { controller.openRoom() }, icon = "broadcast")
            }
        }

        EveningStage.ON ->
            BigButton(t("Mi jöjjön?", "What next?"), { controller.goTo(Screen.NEXT) }, icon = "magic-wand")

        EveningStage.CLOSED -> {
            BigButton(t("Új buli", "A new party"), { controller.newEvening() }, icon = "confetti")
            Box(Modifier.fillMaxWidth().dusk()) {
                TextLink(t("Mégis folytatjuk", "Let's go on"), { controller.evening.begin() }, icon = "fast-forward")
            }
        }
    }
}

/** The quieter things that belong to the company. */
@Composable
internal fun EveningLinks(controller: AppController) {
    fun t(hu: String, en: String) = LocalizedText(hu, en)[controller.language]
    val packs = controller.library.packs.size
    val room = controller.online.lastRoom?.code.takeIf { controller.online.inRoom }
    LinkRow(
        t("Szoba", "Room"),
        { controller.openRoom() },
        room ?: t("mindenki a saját telefonján", "all on their own phones"),
    )
    TeamsForEvening(controller)
    if (controller.company.size > 1) {
        LinkRow(
            t("Buli-mix", "Party mix"),
            { controller.offerMix() },
            t("összeállítom a sorrendet", "a whole line-up for you"),
        )
    }
    val answered = controller.answeredAbout().takeIf { it > 0 }?.let { "$it/${controller.company.size}" }
    LinkRow(
        t("Rólunk", "About us"),
        { controller.goTo(Screen.ABOUT) },
        answered ?: t("belőletek lesznek a lapok", "cards made of you"),
    )
    LinkRow(t("Saját lapok", "Own cards"), {
        controller.library.editing = null
        controller.goTo(Screen.DECKS)
    }, if (packs == 0) t("írjatok ti is", "write some") else "$packs")
    LinkRow(
        t("Szabálykártyák", "Rule cards"),
        { controller.goTo(Screen.CHAOS) },
        t("egy kis plusz káosz", "a little extra chaos"),
    )
    val past = controller.evening.past.size
    if (past > 0) {
        LinkRow(t("Korábbi bulik", "Earlier parties"), { controller.goTo(Screen.PAST) }, "$past")
    }
}
