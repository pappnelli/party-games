package hu.partygames.games.online

import hu.partygames.core.content.Card
import hu.partygames.core.content.LocalizedText
import hu.partygames.core.engine.SetupContext
import hu.partygames.games.online.table.ProfileQuestions
import hu.partygames.games.online.table.answers
import hu.partygames.games.online.table.fill

/** Questions about the players themselves, built from their profile cards. */
internal fun personalCards(context: SetupContext): List<Card> = context.players.flatMap { player ->
    val facts = context.answers()[player.id].orEmpty()
    ProfileQuestions.mapNotNull { question ->
        facts[question.key]?.let { answer ->
            val about = question.about.fill("name", player.name)
            Card(
                id = "fact-${player.id.value}-${question.key}",
                text = LocalizedText("${about.hu}|$answer", "${about.en}|$answer"),
                tags = listOf(ABOUT + player.id.value),
            )
        }
    }
}.shuffled(context.random)

/** The decks of the games on one phone that take cards made of the answers. */
val AboutDecks = setOf("most-likely", "provocateur")

/** Cards for [deck] made of what these people answered about themselves. */
fun aboutCards(deck: String, answers: List<Map<String, String>>, spice: Int): List<Card> = answers.flatMap { given ->
    ProfileQuestions.filter { it.spice <= spice }.mapNotNull { question ->
        val answer = given[question.key]?.trim()?.takeIf { it.isNotEmpty() } ?: return@mapNotNull null
        val text = if (deck == "provocateur") {
            question.claim?.fill("answer", answer)
        } else {
            LocalizedText(
                "Kiről nézitek ki leginkább ezt a választ? ${question.ask.hu} „$answer”",
                "Who is most likely to have answered this? ${question.ask.en} “$answer”",
            )
        }
        text?.let { Card("about-${question.key}-${answer.hashCode()}", it, spice = question.spice) }
    }
}.distinctBy { it.text }

/** Every other card is a personal one while they last. */
internal fun mixed(general: List<Card>, personal: List<Card>): List<Card> =
    personal.zip(general).flatMap { listOf(it.first, it.second) } +
        general.drop(personal.size) + personal.drop(general.size)
