package hu.partygames.ui.app

import androidx.compose.runtime.Composable
import hu.partygames.core.content.LocalizedText
import hu.partygames.games.online.OnlineCatalog

/** The one game whose room version goes by another name. */
private val RoomNames = mapOf("emoji" to "emoji-puzzle")

private val GameEntry<*, *, *>.roomId: String get() = RoomNames[id] ?: id

/** Whether it can also be played with everybody on their own phone. */
internal val GameEntry<*, *, *>.forRooms: Boolean get() = OnlineCatalog.any { it.id == roomId }

/** Goes to the room with this game chosen; whoever has no room yet opens one on the way. */
internal fun AppController.playInRoom(game: GameEntry<*, *, *>) {
    online.wanted = game.roomId
    openRoom()
}

/** Somebody of the company holds this phone: one tap instead of typing the name again. */
@Composable
internal fun WhosePhone(controller: AppController) {
    val seats = controller.online.seats
    if (seats.any { it.name.isNotBlank() }) return
    StarterRow(
        LocalizedText("Kié ez a telefon?", "Whose phone is this?")[controller.language],
        controller.company,
        null,
    ) { name ->
        controller.drafts.firstOrNull { it.name.trim() == name }?.let { seats[0] = it }
    }
}
