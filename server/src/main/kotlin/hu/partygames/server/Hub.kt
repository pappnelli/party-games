package hu.partygames.server

import hu.partygames.core.content.Card
import hu.partygames.core.content.heated
import hu.partygames.core.model.OwnPack
import hu.partygames.core.model.PartyProfile
import hu.partygames.core.model.Player
import hu.partygames.core.model.PlayerId
import hu.partygames.core.model.forSending
import hu.partygames.core.net.ClientMessage
import hu.partygames.core.net.Member
import hu.partygames.core.net.NetError
import hu.partygames.core.net.NetGame
import hu.partygames.core.net.PROTOCOL_VERSION
import hu.partygames.core.net.Seat
import hu.partygames.core.net.SentPhotos
import hu.partygames.core.net.ServerMessage
import java.security.SecureRandom
import java.util.UUID

private const val MAX_ROOMS = 200
private const val MAX_DEVICES = 30
private const val MAX_PLAYERS = 20
private const val MAX_NAME = 20
private const val CODE_LENGTH = 4
private const val MAX_FACTS = 8
private const val MAX_FACT = 40
private const val MAX_TEXTS = 16
private const val MAX_TEXT = 5000
private const val MAX_TWISTS = 8
private const val MAX_TWIST_KEY = 40

/** No vowels and no look-alikes, so a code is easy to read out and spells nothing. */
private const val CODE_LETTERS = "BCDFGHJKLMNPQRSTVWXZ"

/** How long an empty room waits for somebody to come back. */
private const val IDLE_MILLIS = 2 * 60 * 60 * 1000L

/** One connection of one device. */
class Connection internal constructor(
    private val hub: Hub,
    internal val client: String,
    internal val push: (ServerMessage) -> Boolean,
) {
    internal var room: Room? = null
    internal var device: Device? = null

    /** Set if the device keeps pictures; then each one goes to it only once. */
    internal var sentPhotos: SentPhotos? = null

    internal fun send(state: ServerMessage.Room) {
        sentPhotos?.send(state, push) ?: push(state)
    }

    fun receive(message: ClientMessage) = hub.handle(this, message)

    fun close() = hub.closed(this)
}

internal class Device(val token: String, var players: List<Player>) {
    var connection: Connection? = null
    val seats: Set<PlayerId> get() = players.map { it.id }.toSet()
}

internal class Room(val code: String) {
    val devices = mutableListOf<Device>()
    var match: Match<*, *, *>? = null
    var nextPlayer = 0
    var twists = emptyList<String>()

    /** The cards the running game draws from, and those the room has already seen, the oldest first. */
    var deck = emptyList<Card>()
    val seen = LinkedHashSet<Int>()
    val facts = mutableMapOf<PlayerId, Map<String, String>>()
    var emptySince: Long? = null

    /** The device that opened the room; only that one may close it. */
    var opener: Device? = null

    /** The first connected device with players runs the room, so it survives the creator leaving. */
    val host: Device?
        get() = devices.firstOrNull { it.connection != null && it.players.isNotEmpty() }
            ?: devices.firstOrNull { it.connection != null }
}

private const val MAX_BAD_CARDS = 1_000
private const val MAX_SEEN = 4_000

/** What a start brings along besides the game and its rules. */
class Cards(
    val packs: List<OwnPack>,
    val bad: Set<String>,
    val seen: List<Int>,
    val profile: PartyProfile,
    /** Filled with every deck the game loads. */
    val loaded: MutableList<Card> = mutableListOf(),
)

/** All rooms, in memory. Every entry point is synchronised; each message is tiny work. */
// One small function per message kind; they share the room map and its lock.
@Suppress("TooManyFunctions")
class Hub(
    private val games: List<NetGame<*, *, *>>,
    private val now: () -> Long = System::currentTimeMillis,
    /** A game built with the host's own cards and what the room has seen; null if this server cannot. */
    private val withCards: (String, Cards) -> NetGame<*, *, *>? = { _, _ -> null },
) {
    private val rooms = mutableMapOf<String, Room>()
    private val random = SecureRandom()
    private val attempts = Attempts(now)

    /**
     * @param client the address the connection comes from.
     * @param push says whether the message could be queued for sending.
     */
    fun connect(client: String = "", push: (ServerMessage) -> Boolean) = Connection(this, client, push)

    @Synchronized
    internal fun handle(from: Connection, message: ClientMessage) {
        val error = when (message) {
            is ClientMessage.Create -> entrance(from, message.version, message.keepsPhotos) {
                create(from, message.seats, message.replaces)
            }

            is ClientMessage.Join -> entrance(from, message.version, message.keepsPhotos) {
                join(from, message.code, message.seats)
            }

            is ClientMessage.Rejoin -> entrance(from, keepsPhotos = message.keepsPhotos) {
                rejoin(from, message.code, message.token)
            }

            is ClientMessage.Ping -> null.also { from.push(ServerMessage.Pong(message.sent, now())) }

            else -> inRoom(from, message)
        }
        if (error != null) from.push(ServerMessage.Failed(error))
    }

    /** Everything that gets somebody into a room goes through here. */
    private fun entrance(
        from: Connection,
        version: Int = PROTOCOL_VERSION,
        keepsPhotos: Boolean,
        enter: () -> NetError?,
    ): NetError? {
        val before = rooms.size
        from.sentPhotos = SentPhotos().takeIf { keepsPhotos }
        return when {
            version != PROTOCOL_VERSION -> NetError.OUTDATED

            attempts.blocked(from.client) -> NetError.TOO_MANY

            else -> enter().also {
                if (it == NetError.NO_SUCH_ROOM || rooms.size > before) attempts.count(from.client)
            }
        }
    }

    private fun create(from: Connection, seats: List<Seat>, replaces: String?): NetError? {
        rooms.values.firstOrNull { replaces != null && it.opener?.token == replaces }?.let(::shut)
        rooms.values.removeAll { room -> room.emptySince?.let { now() - it > IDLE_MILLIS } == true }
        if (rooms.size >= MAX_ROOMS) return NetError.ROOM_FULL
        val room = Room(generateSequence { newCode() }.first { it !in rooms })
        rooms[room.code] = room
        return enter(from, room, seats).also { room.opener = from.device }
    }

    private fun close(room: Room, by: Device): NetError? {
        if (room.opener !== by) return NetError.NOT_ALLOWED
        shut(room)
        return null
    }

    /** Everybody hears that it is over, and the code is free again. */
    private fun shut(room: Room) {
        rooms -= room.code
        room.devices.forEach { device ->
            device.connection?.let {
                it.room = null
                it.device = null
                it.push(ServerMessage.Failed(NetError.ROOM_CLOSED))
            }
            device.connection = null
        }
    }

    private fun newCode() = (1..CODE_LENGTH).map { CODE_LETTERS[random.nextInt(CODE_LETTERS.length)] }.joinToString("")

    private fun join(from: Connection, code: String, seats: List<Seat>): NetError? {
        val room = rooms[code.trim().uppercase()] ?: return NetError.NO_SUCH_ROOM
        val left = abandoned(room, seats)
        return if (left == null) {
            enter(from, room, seats)
        } else {
            leave(from)
            attach(from, room, left)
            null
        }
    }

    /** A closed browser tab or restarted app comes back under the same names and gets its seats again. */
    private fun abandoned(room: Room, seats: List<Seat>): Device? {
        val names = seats.map { it.name.trim().lowercase() }.filter { it.isNotEmpty() }
        return room.devices.firstOrNull { device ->
            device.connection == null && names.isNotEmpty() && device.players.map { it.name.lowercase() } == names
        }
    }

    private fun enter(from: Connection, room: Room, seats: List<Seat>): NetError? {
        val named = seats.filter { it.name.isNotBlank() }
        val seated = room.devices.sumOf { it.players.size }
        if (room.devices.size >= MAX_DEVICES || seated + named.size > MAX_PLAYERS) return NetError.ROOM_FULL
        leave(from)
        val device = Device(UUID.randomUUID().toString(), named.map { newPlayer(room, it) })
        room.devices += device
        attach(from, room, device)
        return null
    }

    private fun newPlayer(room: Room, seat: Seat): Player {
        val player = Player(PlayerId("p${room.nextPlayer++}"), seat.name.trim().take(MAX_NAME), seat.language)
        room.facts[player.id] = card(seat)
        return player
    }

    /** Somebody sat down at a device, got up, or answered a question. A running game keeps its players. */
    private fun reseat(from: Connection, room: Room, device: Device, seats: List<Seat>): NetError? {
        val named = seats.filter { it.name.isNotBlank() }
        val gone = device.players.toMutableList()
        val known = named.map { seat ->
            gone.firstOrNull { it.name == seat.name.trim().take(MAX_NAME) }?.also(gone::remove)
        }
        val others = room.devices.filter { it !== device }.sumOf { it.players.size }
        when {
            room.match != null -> named.zip(known).forEach { (seat, player) ->
                if (player != null) room.facts[player.id] = card(seat)
            }

            others + named.size > MAX_PLAYERS -> return NetError.ROOM_FULL

            else -> {
                device.players = named.zip(known).map { (seat, player) ->
                    player?.copy(language = seat.language)?.also { room.facts[it.id] = card(seat) }
                        ?: newPlayer(room, seat)
                }
                gone.forEach { room.facts -= it.id }
                welcome(from, room, device)
            }
        }
        return null
    }

    /** What a client may tell about a player: a few short answers. */
    private fun card(seat: Seat): Map<String, String> = seat.facts.entries.take(MAX_FACTS)
        .map { it.key to it.value.trim().replace('|', '/').take(MAX_FACT) }
        .filter { it.second.isNotEmpty() }
        .toMap()

    private fun rejoin(from: Connection, code: String, token: String): NetError? {
        val room = rooms[code]
        val device = room?.devices?.firstOrNull { it.token == token }
        if (room == null || device == null) return NetError.NO_SUCH_ROOM
        device.connection?.room = null
        attach(from, room, device)
        return null
    }

    private fun attach(from: Connection, room: Room, device: Device) {
        from.room = room
        from.device = device
        device.connection = from
        room.emptySince = null
        welcome(from, room, device)
        publish(room)
    }

    private fun welcome(to: Connection, room: Room, device: Device) {
        // A client starts afresh with every welcome.
        to.sentPhotos?.forget()
        val seats = device.players.map { it.id }
        to.push(ServerMessage.Welcome(room.code, device.token, seats, relaysTwists = true, takesSeats = true))
    }

    private fun inRoom(from: Connection, message: ClientMessage): NetError? {
        val room = from.room
        val device = from.device
        if (room == null || device == null) return NetError.NOT_ALLOWED
        val host = room.host === device
        val error = when {
            message is ClientMessage.Leave -> null.also { leave(from) }
            message is ClientMessage.Close -> close(room, device)
            message is ClientMessage.Seats -> reseat(from, room, device, message.seats)
            message is ClientMessage.Act -> act(room, device, message, host)
            !host -> NetError.NOT_ALLOWED
            else -> lead(room, message)
        }
        if (error == null) publish(room)
        return error
    }

    /** What only the host may ask for. */
    private fun lead(room: Room, message: ClientMessage): NetError? = when (message) {
        is ClientMessage.Start -> start(room, message)

        is ClientMessage.Twists -> twists(room, message)

        else -> null.also {
            room.match = null
            room.twists = emptyList()
        }
    }

    private fun act(room: Room, device: Device, message: ClientMessage.Act, host: Boolean): NetError? {
        val match = room.match ?: return NetError.NOT_ALLOWED
        return try {
            if (match.act(message.action, device.seats, host)) null else NetError.NOT_ALLOWED
        } catch (@Suppress("SwallowedException") e: IllegalArgumentException) {
            NetError.BAD_MESSAGE
        }
    }

    private fun start(room: Room, message: ClientMessage.Start): NetError? {
        val packs = message.packs.forSending()
        val bad = message.badCards.take(MAX_BAD_CARDS).toSet()
        // What the host's phone has shown counts as older than what this room has.
        val seen = (message.seen.takeLast(MAX_SEEN) - room.seen) + room.seen
        val cards = Cards(packs, bad, seen, message.profile.heated(message.rules))
        val own = withCards(message.game, cards)
        val game = own ?: games.firstOrNull { it.id == message.game }
        val players = room.devices.flatMap { it.players }
        val limits = game?.definition?.meta
        return when {
            game == null || limits == null -> NetError.BAD_MESSAGE

            players.size !in limits.minPlayers..limits.maxPlayers -> NetError.WRONG_PLAYER_COUNT

            else -> {
                val facts = room.facts.filterKeys { id -> players.any { it.id == id } }
                val texts = message.texts.entries.take(MAX_TEXTS).associate { it.key to it.value.take(MAX_TEXT) }
                val match = Match(game, players, cards.profile, message.rules, facts, now, texts = texts)
                if (match.playable) {
                    room.match = match
                    room.deck = cards.loaded
                    room.twists = emptyList()
                }
                if (match.playable) null else NetError.NO_CARDS
            }
        }
    }

    /** Late words about a game that is over are dropped without a fuss. */
    private fun twists(room: Room, message: ClientMessage.Twists): NetError? {
        if (room.match?.snapshot(emptySet())?.game == message.game) {
            room.twists = message.keys.take(MAX_TWISTS).map { it.take(MAX_TWIST_KEY) }
        }
        return null
    }

    /** Leaving on purpose gives up the seats, unless a running game still counts on them. */
    private fun leave(from: Connection) {
        val room = from.room ?: return
        val device = from.device ?: return
        from.room = null
        from.device = null
        device.connection = null
        if (room.match == null) room.devices -= device
        if (room.devices.none { it.connection != null }) room.emptySince = now()
    }

    @Synchronized
    internal fun closed(from: Connection) {
        val room = from.room ?: return
        from.device?.connection = null
        from.room = null
        if (room.devices.none { it.connection != null }) room.emptySince = now()
        publish(room)
    }

    /** Notes the cards on show, so that the next game of the room brings others. */
    private fun remember(room: Room) {
        val match = room.match ?: return
        val view = match.snapshot(room.devices.flatMap { device -> device.players.map { it.id } }.toSet())
        shownCards(room.deck, view.seats.values + view.shared).forEach(room.seen::add)
        while (room.seen.size > MAX_SEEN) room.seen.remove(room.seen.first())
    }

    private fun publish(room: Room) {
        remember(room)
        val members = room.devices.flatMap { device ->
            device.players.map { Member(it, device.connection != null) }
        }
        val host = room.host
        room.devices.forEach { device ->
            val leads = device === host
            // What the others said comes up in the games on the host's phone too.
            val facts = if (leads) {
                room.facts.filter {
                    it.key !in device.seats && it.value.isNotEmpty()
                }
            } else {
                emptyMap()
            }
            device.connection?.send(
                ServerMessage.Room(
                    members,
                    leads,
                    room.match?.snapshot(device.seats),
                    twists = room.twists,
                    facts = facts,
                ),
            )
        }
    }
}
