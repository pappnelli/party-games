package hu.partygames.ui.app

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import hu.partygames.core.model.Language
import hu.partygames.core.net.ClientMessage
import hu.partygames.core.net.NetJson
import hu.partygames.core.net.RoomClient
import hu.partygames.core.net.Seat
import hu.partygames.core.net.parseJoinLink
import hu.partygames.games.online.PromptAction
import hu.partygames.games.online.table.TableAction
import kotlinx.coroutines.MainScope

/**
 * The public server on the internet, e.g. "partygames.onrender.com" (docs/FELHO.md). Empty until there is one;
 * then the app offers it, and people at home can still type their laptop's address.
 */
const val CLOUD_SERVER = ""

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

    /** The host is running a party mix in this room. */
    var mixing by mutableStateOf(false)

    // Created on first use, so a phone that never goes online never touches the network stack.
    val client: RoomClient by lazy { RoomClient(MainScope()) }

    val named: List<Seat> get() = seats.filter {
        it.name.isNotBlank()
    }.map { Seat(it.name.trim(), it.language, it.facts) }

    fun create() = client.connect(address, ClientMessage.Create(named))

    fun join() = client.connect(address, ClientMessage.Join(code, named))

    /** A device with no players shows only what everybody may see, e.g. on a TV. */
    fun watch() = client.connect(address, ClientMessage.Join(code, emptyList()))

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
        client.send(ClientMessage.Leave)
        client.disconnect()
    }
}
