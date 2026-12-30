package hu.partygames.ui.app

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import hu.partygames.core.model.Language
import hu.partygames.core.model.Player
import hu.partygames.core.model.PlayerId
import hu.partygames.core.model.SavedRoom
import hu.partygames.core.net.ClientMessage
import hu.partygames.core.net.ClientState
import hu.partygames.core.net.Member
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
 * The public server on the internet (docs/FELHO.md), where every room is unless there is no internet.
 */
const val CLOUD_SERVER = "party-games-by-nelli.onrender.com"

/** Longer than a party lasts; rooms left empty are dropped by the server much sooner. */
private const val SEAT_KEPT_MILLIS = 12 * 60 * 60 * 1000L

/** Playing over several phones: what was typed into the join form, and the connection. */
@Stable
// The one door to the room; everything the pages ask of it is a line or two.
@Suppress("TooManyFunctions")
class Online(deviceLanguage: Language) {
    var address by mutableStateOf(CLOUD_SERVER)
    var code by mutableStateOf("")

    /** In a browser the server is the page's own, so nobody types an address. */
    var browser = false

    /** This device is only a big screen. */
    var screenOnly = false

    /** The people who share this phone in somebody else's room; in an own room they are the names of the party. */
    val seats = mutableStateListOf(PlayerDraft(language = deviceLanguage))

    /** The finished game on screen is already in the evening's tally. */
    var recorded = false

    /** The seat this device last had, so a reloaded page or a restarted app can take it again. */
    var lastRoom by mutableStateOf<SavedRoom?>(null)

    /** This device is sitting in a room, whatever page is open. */
    var inRoom by mutableStateOf(false)
        private set

    /** This device opened the room it is in, or is just opening it. */
    var opened by mutableStateOf(false)
        private set

    /** This device came into a room that another one opened. */
    val visiting: Boolean get() = inRoom && !opened

    /** This device chooses the games of the room. */
    var leads by mutableStateOf(false)
        private set

    /** A game is being played in the room. */
    var playing by mutableStateOf(false)
        private set

    var members by mutableStateOf(emptyList<Member>())
        private set

    /** Those of the room who came in on another device. */
    val guests = mutableStateListOf<PlayerDraft>()
    private val greeted = mutableSetOf<PlayerId>()

    /** Where this phone's own server can be reached while it runs, for a party without the internet. */
    var hosted by mutableStateOf<String?>(null)

    /** The own server has had its room, so it can stop once that is closed. */
    var served = false
        private set

    /** Whether the connection has ever been needed. */
    var used by mutableStateOf(false)
        private set

    /** What the server knows about the people on this device. */
    private var told: List<Seat>? = null

    /** The connection being made is a return to [lastRoom]. */
    private var returning = false

    // Created on first use, so a phone that never goes online never touches the network stack.
    val client: RoomClient by lazy { RoomClient(MainScope()) }

    val named: List<Seat> get() = seats.filter {
        it.name.isNotBlank()
    }.map { Seat(it.name.trim(), it.language, it.facts) }

    /** Opens a room. A device has one at a time: the one it had before closes for everybody. */
    fun create(people: List<Seat> = named) {
        val before = lastRoom?.takeIf { it.opened }?.token
        enter(ClientMessage.Create(people, replaces = before), people, own = true)
    }

    fun join() = enter(ClientMessage.Join(code, named), named, own = false)

    /** A device with no players shows only what everybody may see, e.g. on a TV. */
    fun watch() = enter(ClientMessage.Join(code, emptyList()), emptyList(), own = false)

    private fun enter(message: ClientMessage, people: List<Seat>?, own: Boolean) {
        if (inRoom) client.part(goodbye())
        inRoom = false
        returning = false
        opened = own
        told = people
        greeted.clear()
        used = true
        client.connect(address, message)
    }

    private fun goodbye(): ClientMessage = if (opened) ClientMessage.Close else ClientMessage.Leave

    /** Tells the server who plays on this device now; an older one cannot be told. */
    fun tell(people: List<Seat>) {
        val takes = !screenOnly && client.state.value.welcome?.takesSeats == true
        if (!takes || people.isEmpty() || people == told) return
        told = people
        client.send(ClientMessage.Seats(people))
    }

    /** Names of those who have come in since the last time this was asked. */
    fun newcomers(): List<String> {
        val new = others().filter { greeted.add(it.player.id) }
        return new.map { it.player.name }
    }

    private fun others() = members.filterNot { it.player.id in client.state.value.welcome?.seats.orEmpty() }

    /** The room there is a way back to; a browser can only reach the server of its own page. */
    fun returnable(): SavedRoom? = lastRoom?.takeIf {
        val free = !screenOnly && !inRoom
        free && deviceNow() - it.at < SEAT_KEPT_MILLIS && reachable(it)
    }

    /** A room that ran on this very phone is gone once the phone no longer serves it. */
    private fun reachable(room: SavedRoom) = when {
        browser -> room.server == address
        room.opened -> room.server == CLOUD_SERVER || room.server == hosted
        else -> true
    }

    fun comeBack() {
        val room = returnable() ?: return
        address = room.server
        enter(ClientMessage.Rejoin(room.code, room.token), null, room.opened)
        returning = true
    }

    /** Keeps [lastRoom] in step with the connection: a seat is noted, a vanished room forgotten. */
    fun follow(state: ClientState) {
        val welcome = state.welcome
        val gone = state.error == NetError.ROOM_CLOSED || state.error == NetError.NO_SUCH_ROOM
        val belonged = inRoom || returning
        if (welcome == null && gone && belonged) lastRoom = null
        inRoom = welcome != null
        if (inRoom && address == hosted) served = true
        if (welcome != null && welcome.seats.isNotEmpty() && lastRoom?.token != welcome.token) {
            lastRoom = SavedRoom(address, welcome.code, welcome.token, deviceNow(), opened)
        }
        leads = state.room?.host == true
        playing = state.room?.game != null
        members = state.room?.members.orEmpty()
        val facts = state.room?.facts.orEmpty()
        val now = others().map { it.player.draft(facts[it.player.id].orEmpty()) }
        if (now != guests.toList()) {
            guests.clear()
            guests.addAll(now)
        }
    }

    private fun Player.draft(facts: Map<String, String>) =
        PlayerDraft(name, language, facts, resting = guests.any { it.name == name && it.resting })

    /** The own server was stopped. */
    fun unserved() {
        served = false
    }

    fun act(action: PromptAction) =
        client.send(ClientMessage.Act(NetJson.encodeToJsonElement(PromptAction.serializer(), action)))

    fun act(action: TableAction) =
        client.send(ClientMessage.Act(NetJson.encodeToJsonElement(TableAction.serializer(), action)))

    /** A code typed by hand is of a room on the internet; only a scanned one can be of a phone nearby. */
    fun type(letters: String) {
        code = letters
        if (!browser) address = CLOUD_SERVER
    }

    /** A clean form for another room; the name stays. */
    fun forgetForm() {
        code = ""
        if (inRoom) return
        opened = false
        if (!browser) address = CLOUD_SERVER
        if (used) client.disconnect()
    }

    /** Fills the form from the link a scanned QR code holds; anything else is ignored. */
    fun invited(link: String) {
        val (server, room) = parseJoinLink(link) ?: return
        address = server
        code = room
    }

    /** Out of the room; whoever opened it closes it for everybody. */
    fun leave() {
        client.part(goodbye())
        inRoom = false
        opened = false
        lastRoom = null
        code = ""
        follow(ClientState())
    }
}
