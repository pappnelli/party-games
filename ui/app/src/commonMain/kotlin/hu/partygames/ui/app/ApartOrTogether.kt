package hu.partygames.ui.app

import hu.partygames.games.online.OnlineCatalog

/** The one game whose room version goes by another name. */
private val RoomNames = mapOf("emoji" to "emoji-puzzle")

internal val GameEntry<*, *, *>.roomId: String get() = RoomNames[id] ?: id

/** Whether it can also be played with everybody on their own phone. */
internal val GameEntry<*, *, *>.forRooms: Boolean get() = OnlineCatalog.any { it.id == roomId }
