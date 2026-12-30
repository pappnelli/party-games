package hu.partygames.ui.app

import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.input.KeyboardCapitalization
import hu.partygames.core.content.Card
import hu.partygames.core.content.LocalizedText
import hu.partygames.core.model.Language
import hu.partygames.core.model.PartyProfile
import hu.partygames.core.model.Player
import hu.partygames.core.model.PlayerId
import hu.partygames.core.net.deviceNow
import hu.partygames.games.online.AboutDecks
import hu.partygames.games.online.aboutCards
import hu.partygames.games.online.table.ProfileQuestion
import hu.partygames.games.online.table.questionsOf
import hu.partygames.ui.designsystem.BigButton
import hu.partygames.ui.designsystem.EmptyState
import hu.partygames.ui.designsystem.Field
import hu.partygames.ui.designsystem.Heading
import hu.partygames.ui.designsystem.LinkRow
import hu.partygames.ui.designsystem.Palette
import hu.partygames.ui.designsystem.PartyScreen

private const val DAY = 86_400_000L

/** An evening ends at noon, not at midnight. */
private const val NOON = DAY / 2
private const val LONGEST = 40

/** So many ordinary cards stay beside those about the company, so that they come up about every fourth time. */
private const val OTHERS_BESIDE = 24

/** The same four for everybody tonight, as bold as the party likes them. */
fun AppController.aboutQuestions() = questionsOf((deviceNow() - NOON) / DAY, profile.spice)

private fun PlayerDraft.answered(questions: List<ProfileQuestion>) = questions.any { !facts[it.key].isNullOrBlank() }

internal fun AppController.answeredAbout(): Int {
    val questions = aboutQuestions()
    return own.count { it.name.isNotBlank() && it.answered(questions) }
}

/** How many of those on this phone have answered; empty while nobody has. */
internal fun AppController.aboutCount(): String {
    val here = own.count { it.name.isNotBlank() }
    return answeredAbout().takeIf { it > 0 }?.let { "$it/$here" }.orEmpty()
}

/** What those at the table said about themselves, by their seats in the next game. */
internal fun AppController.answers(): Map<PlayerId, Map<String, String>> = players.associate { player ->
    player.id to (own + online.guests).first { it.name.trim() == player.name }.facts
}

/** The deck with cards about the company in it, where the game can use them. */
internal fun AppController.withAbout(deck: String, cards: List<Card>, party: PartyProfile): List<Card> {
    if (deck !in AboutDecks) return cards
    val about = aboutCards(deck, answers().values.toList(), party.spice)
    return if (about.isEmpty()) cards else about + cards.shuffled().take(maxOf(OTHERS_BESIDE, about.size * 2))
}

/** Four quick questions each; the phone goes round, and nobody sees what the others wrote. */
@Composable
internal fun AboutScreen(controller: AppController) {
    val language = controller.language
    fun t(hu: String, en: String) = LocalizedText(hu, en)[language]
    val questions = remember(controller.profile.spice) { controller.aboutQuestions() }
    var writing by remember { mutableStateOf<String?>(null) }
    // Those who came with a phone of their own answer there.
    val here = controller.own.map { it.name.trim() }
    val company = controller.company.filter { it.name in here }
    val writer = company.firstOrNull { it.name == writing }
    if (writer != null) {
        Writing(controller, writer, questions) { writing = null }
        return
    }
    fun draftOf(player: Player) = controller.own.first { it.name.trim() == player.name }
    val next = company.firstOrNull { !draftOf(it).answered(questions) }
    PartyScreen(
        title = t("Rólunk", "About us"),
        heading = Heading(onBack = { controller.back() }, backLabel = strings(language).back),
        bottomBar = {
            if (next != null) {
                BigButton(t("${next.name} jön", "${next.name}'s turn"), { writing = next.name })
            } else if (controller.online.visiting) {
                BigButton(t("Kész", "Done"), { controller.back() })
            } else if (company.isNotEmpty()) {
                BigButton(t("Kész, mehet a játék", "Done, let's play"), { controller.goTo(Screen.NEXT) })
            }
        },
    ) {
        Text(
            t(
                "Négy gyors kérdés, titokban. A válaszaitok felbukkannak a játékokban: vajon ki írta?",
                "Four quick questions, in secret. Your answers turn up in the games: who wrote that?",
            ),
            color = Palette.tx2,
        )
        if (company.isEmpty()) {
            EmptyState(
                "users-three",
                t("Még nincs névsor", "No names yet"),
                t("Előbb írjátok be, kik vannak itt.", "First write down who is here."),
            )
        }
        company.forEach { player ->
            val count = questions.count { !draftOf(player).facts[it.key].isNullOrBlank() }
            LinkRow(player.name, { writing = player.name }, "$count/${questions.size}")
        }
        if (controller.online.guests.isNotEmpty() && !controller.online.visiting) {
            Note(
                t(
                    "Aki saját telefonnal van itt, az ott válaszol: Buli fül, Rólunk.",
                    "Those with their own phone answer there: Party tab, About us.",
                ),
            )
        }
    }
}

@Composable
private fun Writing(controller: AppController, writer: Player, questions: List<ProfileQuestion>, onDone: () -> Unit) {
    val at = controller.own.indexOfFirst { it.name.trim() == writer.name }
    PartyScreen(
        title = writer.name,
        heading = Heading(onBack = onDone, backLabel = strings(controller.language).back),
        bottomBar = { BigButton(writer.t("Kész", "Done"), onDone) },
    ) {
        OnlyFor(writer)
        AboutFields(questions, controller.own[at], writer.language) { controller.own[at] = it }
    }
}

/** One line for each question; an empty one is simply not asked about. */
@Composable
private fun AboutFields(
    questions: List<ProfileQuestion>,
    draft: PlayerDraft,
    language: Language,
    onChange: (PlayerDraft) -> Unit,
) = questions.forEach { question ->
    Text(question.ask[language], color = Palette.tx)
    Field(
        draft.facts[question.key].orEmpty(),
        { onChange(draft.copy(facts = draft.facts + (question.key to it.take(LONGEST)))) },
        placeholder = LocalizedText("röviden", "in short")[language],
        keyboard = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
    )
}
