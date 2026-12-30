package hu.partygames.ui.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import hu.partygames.core.content.LocalizedText
import hu.partygames.core.net.Seat
import kotlinx.coroutines.delay

/** A name is told to the others once its typing seems to be over. */
private const val TYPED_MILLIS = 800L

/** The others still have to hear that the room has closed. */
private const val LAST_WORDS_MILLIS = 2_500L

/** Those on this phone, as the room knows them. */
internal val AppController.roomSeats: List<Seat>
    get() = own.filter { it.name.isNotBlank() }.map { Seat(it.name.trim(), it.language, it.facts) }

/** Opens the room of this party with everybody written down on this phone. */
internal fun AppController.openRoom() {
    if (!online.browser) online.address = online.hosted ?: CLOUD_SERVER
    online.create(roomSeats)
}

/** To the page for going into somebody else's room. */
internal fun AppController.joinRoom() {
    online.forgetForm()
    goTo(Screen.ONLINE)
}

/** Takes the seat again that this phone had before it was closed. */
internal fun AppController.returnToRoom() {
    val own = online.returnable()?.opened == true
    online.comeBack()
    goTo(if (own) Screen.PARTY else Screen.ONLINE)
}

/** How many are here, and the room if there is one. */
internal fun AppController.crowd(): String {
    val people = LocalizedText("${company.size} fő", "${company.size} people")[language]
    val room = online.lastRoom?.code?.takeIf { online.inRoom } ?: return people
    return "$people · $room"
}

/** Whoever was written down here and then came in on a phone of their own is not listed twice. */
private fun AppController.makeWay() {
    val new = online.newcomers()
    if (!online.opened) return
    new.forEach { name ->
        val at = drafts.indexOfFirst { it.name.trim().equals(name, ignoreCase = true) }
        if (at >= 0 && drafts.count { it.name.isNotBlank() } > 1) drafts.removeAt(at)
    }
}

/** Keeps the party and its room in step, whichever page is open. */
@Composable
internal fun RoomKeeper(controller: AppController, server: LocalServer?) {
    val online = controller.online
    val served = server?.address?.collectAsState()?.value
    LaunchedEffect(served) { online.hosted = served }
    if (!online.used) return

    val state by online.client.state.collectAsState()
    LaunchedEffect(state) {
        online.follow(state)
        controller.makeWay()
    }
    val people = controller.roomSeats
    LaunchedEffect(state.welcome?.token, state.online, online.playing, people) {
        if (!state.online || online.playing) return@LaunchedEffect
        delay(TYPED_MILLIS)
        online.tell(people)
    }
    LaunchedEffect(online.playing) {
        if (!online.playing) {
            online.recorded = false
        } else if (controller.screen != Screen.PLAYING) {
            controller.goTo(Screen.ONLINE)
        }
    }
    LaunchedEffect(online.inRoom, served) {
        if (served == null || online.inRoom || !online.served) return@LaunchedEffect
        delay(LAST_WORDS_MILLIS)
        server.stop()
        online.unserved()
    }
}
