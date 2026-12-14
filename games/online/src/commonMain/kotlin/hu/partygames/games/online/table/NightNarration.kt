@file:Suppress("MatchingDeclarationName")

package hu.partygames.games.online.table

import hu.partygames.core.content.LocalizedText

object NightRules {
    const val NARRATED = "narrated"
    const val EXTRAS = "extras"
}

/** The roles that open their eyes, in the order of the night. */
internal val WakeOrder = listOf(
    NightRole.WOLF,
    NightRole.MINION,
    NightRole.MASON,
    NightRole.SEER,
    NightRole.ROBBER,
    NightRole.TROUBLEMAKER,
    NightRole.DRUNK,
    NightRole.INSOMNIAC,
)

/** What the phone says before a role's move; everybody else keeps their eyes shut. */
internal fun wakeCall(role: NightRole): LocalizedText {
    val (hu, en) = when (role) {
        NightRole.WOLF -> "Vérfarkasok" to "Werewolves"
        NightRole.MINION -> "Csatlós" to "Minion"
        NightRole.MASON -> "Szabadkőművesek" to "Masons"
        NightRole.SEER -> "Látó" to "Seer"
        NightRole.ROBBER -> "Rabló" to "Robber"
        NightRole.TROUBLEMAKER -> "Bajkeverő" to "Troublemaker"
        NightRole.DRUNK -> "Részeges" to "Drunk"
        else -> "Álmatlan" to "Insomniac"
    }
    return text("Mindenki hunyja be a szemét. $hu, ébredj!", "Everyone, eyes closed. $en, wake up!")
}

internal val MorningCall =
    text("Felkelt a nap. Mindenki nyissa ki a szemét!", "The sun is up. Everyone, open your eyes!")
