package hu.partygames.games.online

import hu.partygames.core.content.Card
import hu.partygames.core.content.LocalizedText
import hu.partygames.core.engine.SetupContext
import hu.partygames.games.online.table.ProfileQuestions
import hu.partygames.games.online.table.fill

/** Questions about the players themselves, built from their profile cards. */
internal fun personalCards(context: SetupContext): List<Card> = context.players.flatMap { player ->
    val facts = context.facts[player.id].orEmpty()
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

/** Every other card is a personal one while they last. */
internal fun mixed(general: List<Card>, personal: List<Card>): List<Card> =
    personal.zip(general).flatMap { listOf(it.first, it.second) } +
        general.drop(personal.size) + personal.drop(general.size)
