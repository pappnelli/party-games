package hu.partygames.ui.app

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import hu.partygames.core.model.Language
import hu.partygames.core.model.SavedRoom
import hu.partygames.core.net.ClientMessage
import hu.partygames.core.net.ClientState
import hu.partygames.core.net.NetError
import hu.partygames.core.net.NetJson
import hu.partygames.core.net.RoomClient
import hu.partygames.core.net.Seat
import hu.partygames.core.net.deviceNow
import hu.partygames.core.net.parseJoinLink
import hu.partygames.games.online.PromptAction
import hu.partygames.games.online.table.TableAction
import kotlinx.coroutines.MainScope

/**
 * The public server on the internet (docs/FELHO.md). The app offers it first; people at home can still
 * type the address of their own computer.
 */
const val CLOUD_SERVER = "party-games-by-nelli.onrender.com"

/** Longer than a party lasts; rooms left empty are dropped by the server much sooner. */
private const val SEAT_KEPT_MILLIS = 12 * 60 * 60 * 1000L

/** Playing over several phones: what was typed into the join form, and the connection. */
@Stable
class Online(deviceLanguage: Language) {
    var address by mutableStateOf(CLOUD_SERVER)
    var code by mutableStateOf("")

    /** In a browser the server is the page's own, so nobody types an address. */
    var browser = false

    /** This device is only a big screen. */
    var screenOnly = false

    /** The people who share this phone. */
    val seats = mutableStateListOf(PlayerDraft(language = deviceLanguage))

    /** The finished game on screen is already in the evening's tally. */
    var recorded = false

    /** The seat this device last had, so a reloaded page or a restarted app can take it again. */
    var lastRoom by mutableStateOf<SavedRoom?>(null)

    /** This device is sitting in a room, whatever page is open. */
    var inRoom by mutableStateOf(false)
        private set

    /** The game somebody wanted to play on several phones, until the lobby has offered it. */
    var wanted by mutableStateOf<String?>(null)

    /** The connection being made is a return to [lastRoom]. */
    private var returning = false

    /** The host is running a party mix in this room. */
    var mixing by mutableStateOf(false)

    // Created on first use, so a phone that never goes online never touches the network stack.
    val client: RoomClient by lazy { RoomClient(MainScope()) }

    val named: List<Seat> get() = seats.filter {
        it.name.isNotBlank()
    }.map { Seat(it.name.trim(), it.language, it.facts) }

    fun create() = enter(ClientMessage.Create(named))

    fun join() = enter(ClientMessage.Join(code, named))

    /** A device with no players shows only what everybody may see, e.g. on a TV. */
    fun watch() = enter(ClientMessage.Join(code, emptyList()))

    private fun enter(message: ClientMessage) {
        returning = false
        client.connect(address, message)
    }

    /** The room there is a way back to; a browser can only reach the server of its own page. */
    fun returnable(): SavedRoom? = lastRoom?.takeIf {
        !screenOnly && deviceNow() - it.at < SEAT_KEPT_MILLIS && (!browser || it.server == address)
    }

    fun comeBack() {
        val room = returnable() ?: return
        address = room.server
        enter(ClientMessage.Rejoin(room.code, room.token))
        returning = true
    }

    /** Keeps [lastRoom] in step with the connection: a seat is noted, a vanished room forgotten. */
    fun follow(state: ClientState) {
        val welcome = state.welcome
        inRoom = welcome != null
        if (welcome != null && welcome.seats.isNotEmpty()) {
            lastRoom = SavedRoom(address, welcome.code, welcome.token, deviceNow())
        } else if (returning && state.error == NetError.NO_SUCH_ROOM) {
            lastRoom = null
        }
    }

    fun act(action: PromptAction) =
        client.send(ClientMessage.Act(NetJson.encodeToJsonElement(PromptAction.serializer(), action)))

    fun act(action: TableAction) =
        client.send(ClientMessage.Act(NetJson.encodeToJsonElement(TableAction.serializer(), action)))

    /** Fills the form from the link a scanned QR code holds; anything else is ignored. */
    fun invited(link: String) {
        val (server, room) = parseJoinLink(link) ?: return
        address = server
        code = room
    }

    fun leave() {
        mixing = false
        inRoom = false
        lastRoom = null
        client.send(ClientMessage.Leave)
        client.disconnect()
    }
}
