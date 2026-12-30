package hu.partygames.server

import hu.partygames.core.model.Language
import hu.partygames.core.model.OwnCard
import hu.partygames.core.model.OwnPack
import hu.partygames.core.model.PartyProfile
import hu.partygames.core.model.PlayerId
import hu.partygames.core.net.ClientMessage
import hu.partygames.core.net.ClientState
import hu.partygames.core.net.NetError
import hu.partygames.core.net.NetJson
import hu.partygames.core.net.RoomClient
import hu.partygames.core.net.Seat
import hu.partygames.core.net.ServerMessage
import hu.partygames.core.net.joinLink
import hu.partygames.core.net.parseJoinLink
import hu.partygames.core.net.serverUrl
import hu.partygames.games.online.PromptAction
import hu.partygames.games.online.PromptPhase
import hu.partygames.games.online.PromptView
import hu.partygames.games.online.table.TableAction
import hu.partygames.games.online.table.TableView
import io.ktor.client.HttpClient
import io.ktor.client.engine.cio.CIO as ClientCIO
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import io.ktor.server.cio.CIO
import io.ktor.server.engine.embeddedServer
import io.ktor.server.netty.Netty
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout

/** A real server and real clients over a local socket: the same path a phone takes. */
class ServerTest {
    private class Party(val address: String, val scope: CoroutineScope) {
        fun device() = RoomClient(scope, HttpClient(ClientCIO))
    }

    private fun party(test: suspend Party.() -> Unit) = runBlocking {
        val server = embeddedServer(Netty, port = 0, host = "127.0.0.1") { cloudServer() }.start()
        val scope = CoroutineScope(coroutineContext + Job())
        try {
            val port = server.engine.resolvedConnectors().first().port
            withTimeout(30_000) { Party("127.0.0.1:$port", scope).test() }
        } finally {
            scope.cancel()
            server.stop(0, 0)
        }
    }

    private fun seat(name: String) = Seat(name, Language.EN)

    private suspend fun RoomClient.await(condition: (ClientState) -> Boolean) = state.first(condition)

    private fun ClientState.view(): PromptView? =
        room?.game?.let { NetJson.decodeFromJsonElement(PromptView.serializer(), it.shared) }

    private fun RoomClient.answer(player: PlayerId, text: String) = send(
        ClientMessage.Act(
            NetJson.encodeToJsonElement(PromptAction.serializer(), PromptAction.Answer(player, text)),
        ),
    )

    private fun ClientState.table(): TableView? =
        room?.game?.let { NetJson.decodeFromJsonElement(TableView.serializer(), it.shared) }

    @Test
    fun picturesArriveWholeThoughEachIsSentOnce() = party {
        val host = device().apply { connect(address, ClientMessage.Create(listOf(seat("Ann")))) }
        val code = host.await { it.welcome != null }.welcome!!.code
        val others = device().apply { connect(address, ClientMessage.Join(code, listOf(seat("Bob"), seat("Cid")))) }
        others.await { it.welcome != null }
        host.await { it.room?.members?.size == 3 }
        host.send(ClientMessage.Start("photo-challenge", PartyProfile()))

        val sent = mutableListOf<String>()
        for (device in listOf(host, others)) {
            val state = device.await { it.table() != null }
            state.welcome!!.seats.forEach { player ->
                // The game takes JPEG pictures only.
                val picture = "/9j/" + "picture-of-${player.value}".repeat(100)
                sent += picture
                val reply = TableAction.Send(player, listOf(picture))
                device.send(ClientMessage.Act(NetJson.encodeToJsonElement(TableAction.serializer(), reply)))
            }
        }
        val shown = others.await { it.table()?.photos?.size == sent.size }.table()!!.photos
        assertEquals(sent.toSet(), shown.toSet())

        // A vote changes the room again; the pictures are only references on the wire and still whole here.
        val voter = host.state.value.welcome!!.seats.single()
        val vote = TableAction.Send(voter, listOf("0"))
        host.send(ClientMessage.Act(NetJson.encodeToJsonElement(TableAction.serializer(), vote)))
        val after = others.await { voter in (it.table()?.done ?: emptySet()) }
        assertEquals(shown, after.table()!!.photos)
    }

    @Test
    fun aMixedRoomPlaysARound() = party {
        // A phone with one player, a shared phone with two, and a big screen with none.
        val host = device().apply { connect(address, ClientMessage.Create(listOf(seat("Ann")))) }
        val code = host.await { it.welcome != null }.welcome!!.code
        val shared = device().apply { connect(address, ClientMessage.Join(code, listOf(seat("Bob"), seat("Cid")))) }
        shared.await { it.welcome != null }
        val screen = device().apply { connect(address, ClientMessage.Join(code.lowercase(), emptyList())) }
        screen.await { it.room != null }
        host.await { it.room?.members?.size == 3 }

        host.send(ClientMessage.Start("punchline", PartyProfile()))
        val mine = host.await { it.view() != null }.welcome!!.seats.single()
        val theirs = shared.await { it.view() != null }.welcome!!.seats

        host.answer(mine, "first")
        theirs.forEachIndexed { index, player -> shared.answer(player, "answer $index") }

        val voting = screen.await { it.view()?.phase == PromptPhase.VOTE }
        assertEquals(3, voting.view()!!.options.size)
        assertTrue(voting.view()!!.options.all { it.authors.isEmpty() && !it.mine })
        assertTrue(voting.room!!.game!!.seats.isEmpty())
    }

    @Test
    fun theHostsTwistsReachEveryScreenUntilTheGameEnds() = party {
        val host = device().apply { connect(address, ClientMessage.Create(listOf(seat("Ann")))) }
        val welcome = host.await { it.welcome != null }.welcome!!
        assertTrue(welcome.relaysTwists)
        val guest = device().apply {
            connect(address, ClientMessage.Join(welcome.code, listOf(seat("Bob"), seat("Cid"))))
        }
        host.await { it.room?.members?.size == 3 }
        host.send(ClientMessage.Start("punchline", PartyProfile()))
        host.await { it.view() != null }

        host.send(ClientMessage.Twists("punchline", listOf("whisper")))
        guest.await { it.room?.twists == listOf("whisper") }

        guest.send(ClientMessage.Twists("punchline", listOf("mine")))
        assertEquals(NetError.NOT_ALLOWED, guest.await { it.error != null }.error)

        host.send(ClientMessage.EndGame)
        val lobby = guest.await { it.room?.game == null }
        assertEquals(emptyList(), lobby.room!!.twists)
    }

    @Test
    fun nobodyCanPlayForSomebodyElse() = party {
        val host = device().apply { connect(address, ClientMessage.Create(listOf(seat("Ann")))) }
        val code = host.await { it.welcome != null }.welcome!!.code
        val guest = device().apply { connect(address, ClientMessage.Join(code, listOf(seat("Bob"), seat("Cid")))) }
        val ann = host.await { it.room?.members?.size == 3 }.welcome!!.seats.single()

        guest.await { it.room != null }
        guest.send(ClientMessage.Start("herd", PartyProfile()))
        assertEquals(NetError.NOT_ALLOWED, guest.await { it.error != null }.error)

        host.send(ClientMessage.Start("herd", PartyProfile()))
        guest.await { it.view() != null }
        guest.answer(ann, "forged")
        assertEquals(NetError.NOT_ALLOWED, guest.await { it.error != null }.error)
        assertTrue(host.await { it.view() != null }.view()!!.answered.isEmpty())
    }

    @Test
    fun aReturningDeviceGetsItsSeatBack() = party {
        val host = device().apply { connect(address, ClientMessage.Create(listOf(seat("Ann")))) }
        val code = host.await { it.welcome != null }.welcome!!.code
        val guest = device().apply { connect(address, ClientMessage.Join(code, listOf(seat("Bob")))) }
        val bob = guest.await { it.welcome != null }.welcome!!
        guest.disconnect()
        host.await { state -> state.room?.members?.any { !it.connected } == true }

        val back = device().apply { connect(address, ClientMessage.Rejoin(code, bob.token)) }
        assertEquals(bob.seats, back.await { it.welcome != null }.welcome!!.seats)
        host.await { state -> state.room?.members?.all { it.connected } == true }
    }

    @Test
    fun whoeverLeavesDisappearsFromTheList() = party {
        val host = device().apply { connect(address, ClientMessage.Create(listOf(seat("Ann")))) }
        val code = host.await { it.welcome != null }.welcome!!.code
        val guest = device().apply { connect(address, ClientMessage.Join(code, listOf(seat("Bob")))) }
        host.await { it.room?.members?.size == 2 }

        guest.part(ClientMessage.Leave)

        assertNull(guest.state.value.welcome)
        assertEquals(listOf("Ann"), host.await { it.room?.members?.size == 1 }.names())
    }

    @Test
    fun aSecondRoomClosesTheFirst() = party {
        val first = device().apply { connect(address, ClientMessage.Create(listOf(seat("Ann")))) }
        val old = first.await { it.welcome != null }.welcome!!
        val guest = device().apply { connect(address, ClientMessage.Join(old.code, listOf(seat("Bob")))) }
        guest.await { it.room != null }
        // The app was closed in between, so only the token tells whose room it was.
        first.disconnect()

        val again = device().apply {
            connect(address, ClientMessage.Create(listOf(seat("Ann")), replaces = old.token))
        }

        assertEquals(NetError.ROOM_CLOSED, guest.await { it.error != null }.error)
        assertNull(guest.state.value.welcome)
        val new = again.await { it.room != null }
        assertTrue(new.welcome!!.code != old.code)
        assertEquals(listOf("Ann"), new.names())
        val late = device().apply { connect(address, ClientMessage.Join(old.code, listOf(seat("Cid")))) }
        assertEquals(NetError.NO_SUCH_ROOM, late.await { it.error != null }.error)
    }

    @Test
    fun onlyTheOneWhoOpenedTheRoomClosesIt() = party {
        val host = device().apply { connect(address, ClientMessage.Create(listOf(seat("Ann")))) }
        val opened = host.await { it.welcome != null }.welcome!!
        val guest = device().apply { connect(address, ClientMessage.Join(opened.code, listOf(seat("Bob")))) }
        guest.await { it.room != null }
        guest.send(ClientMessage.Close)
        assertEquals(NetError.NOT_ALLOWED, guest.await { it.error != null }.error)

        host.part(ClientMessage.Close)

        assertEquals(NetError.ROOM_CLOSED, guest.await { it.welcome == null }.error)
    }

    @Test
    fun theListOfADeviceCanChangeWhileTheRoomIsOpen() = party {
        val host = device().apply { connect(address, ClientMessage.Create(listOf(seat("Ann"), seat("Bob")))) }
        val before = host.await { it.room != null }
        val guest = device().apply {
            connect(address, ClientMessage.Join(before.welcome!!.code, listOf(seat("Dan"))))
        }
        host.await { it.room?.members?.size == 3 }

        host.send(ClientMessage.Seats(listOf(seat("Bob"), seat("Cid"))))

        val after = guest.await { state -> state.names() == listOf("Bob", "Cid", "Dan") }
        assertEquals(before.room!!.members[1].player.id, after.room!!.members[0].player.id)
        assertEquals(2, host.await { it.names().size == 3 && "Cid" in it.names() }.welcome!!.seats.size)

        // The answers of the others reach the host only.
        guest.send(ClientMessage.Seats(listOf(Seat("Dan", Language.EN, mapOf("food" to "pizza")))))
        assertEquals(
            listOf("pizza"),
            host.await {
                it.room!!.facts.isNotEmpty()
            }.room!!.facts.values.flatMap { it.values },
        )
        assertTrue(guest.state.value.room!!.facts.isEmpty())

        // A running game keeps its players.
        host.send(ClientMessage.Start("herd", PartyProfile()))
        host.await { it.view() != null }
        host.send(ClientMessage.Seats(listOf(seat("Bob"))))
        host.send(ClientMessage.EndGame)
        assertEquals(3, host.await { it.room?.game == null }.names().size)
    }

    @Test
    fun aTvCanOpenTheRoomAndTheFirstPhoneLeadsIt() = party {
        val tv = device().apply { connect(address, ClientMessage.Create(emptyList())) }
        val code = tv.await { it.room != null }.welcome!!.code
        val phone = device().apply { connect(address, ClientMessage.Join(code, listOf(seat("Ann"), seat("Bob")))) }
        assertTrue(phone.await { it.room != null }.room!!.host)
        assertTrue(!tv.await { it.names().size == 2 }.room!!.host)
    }

    private fun ClientState.names() = room?.members.orEmpty().map { it.player.name }

    @Test
    fun theSameNameTakesAnAbandonedSeat() = party {
        val host = device().apply { connect(address, ClientMessage.Create(listOf(seat("Ann")))) }
        val code = host.await { it.welcome != null }.welcome!!.code
        val guest = device().apply { connect(address, ClientMessage.Join(code, listOf(seat("Bob")))) }
        val bob = guest.await { it.welcome != null }.welcome!!
        guest.disconnect()
        host.await { state -> state.room?.members?.any { !it.connected } == true }

        val reopened = device().apply { connect(address, ClientMessage.Join(code, listOf(seat("bob")))) }
        assertEquals(bob.seats, reopened.await { it.welcome != null }.welcome!!.seats)
        assertEquals(2, host.await { state -> state.room?.members?.all { it.connected } == true }.room!!.members.size)
    }

    @Test
    fun theInvitationLinkPointsAtTheSameServer() {
        assertEquals("http://192.168.1.5:8080/?room=ABCD", joinLink("192.168.1.5", "ABCD"))
        assertEquals("https://example.org/?room=ABCD", joinLink("wss://example.org", "ABCD"))
        listOf("192.168.1.5:8080", "wss://example.org").forEach {
            assertEquals(it to "ABCD", parseJoinLink(joinLink(it, "ABCD")))
        }
        assertNull(parseJoinLink("https://example.org/buy?room=ABCD"))
    }

    @Test
    fun theHostsOwnCardsAreDealtInTheRoom() = party {
        val host = device().apply { connect(address, ClientMessage.Create(listOf(seat("Ann"), seat("Bob")))) }
        host.await { it.welcome != null }
        // As much as a phone ever sends, so the frame limit is tried too.
        val packs = List(2) { pack ->
            val cards = List(300) { OwnCard("saját kártya $pack-$it " + "ő".repeat(150)) }
            OwnPack("p$pack", "Ours", "never-have-i-ever", cards, only = true)
        }
        host.send(ClientMessage.Start("never-have-i-ever", PartyProfile(), packs = packs))
        val dealt = host.await { it.room?.game != null }.room!!.game!!.shared.toString()
        assertTrue("saját kártya" in dealt, dealt)
    }

    @Test
    fun theAppsCertificateIsPublishedForDirectLinks() = runBlocking {
        val server = embeddedServer(CIO, port = 0, host = "127.0.0.1") { partyServer(partyHub(::bundledDeck)) }
        server.startSuspend()
        val client = HttpClient(ClientCIO)
        try {
            val port = server.engine.resolvedConnectors().first().port
            val links = client.get("http://127.0.0.1:$port/.well-known/assetlinks.json").bodyAsText()
            assertTrue("hu.partygames.app" in links && "11:44:32:48" in links, links)
        } finally {
            client.close()
            server.stopSuspend()
        }
    }

    @Test
    fun aPhoneCanHostWithItsOwnEngine() = runBlocking {
        val server = embeddedServer(CIO, port = 0, host = "127.0.0.1") { partyServer(partyHub(::bundledDeck)) }
        server.startSuspend()
        val scope = CoroutineScope(coroutineContext + Job())
        try {
            val port = server.engine.resolvedConnectors().first().port
            val host = RoomClient(scope, HttpClient(ClientCIO))
            host.connect("127.0.0.1:$port", ClientMessage.Create(listOf(seat("Ann"))))
            assertTrue(withTimeout(30_000) { host.await { it.welcome != null } }.welcome!!.code.isNotEmpty())
        } finally {
            scope.cancel()
            server.stopSuspend(0, 0)
        }
    }

    @Test
    fun anOldAppIsToldToUpdate() = party {
        val old = device().apply { connect(address, ClientMessage.Create(listOf(seat("Ann")), version = 0)) }
        assertEquals(NetError.OUTDATED, old.await { it.error != null }.error)
    }

    @Test
    fun guessingRoomCodesIsStopped() {
        val replies = mutableListOf<ServerMessage>()
        val hub = Hub(emptyList())
        val guesser = hub.connect("10.0.0.1") { replies.add(it) }
        repeat(100) { guesser.receive(ClientMessage.Join("NOPE", listOf(seat("Eve")))) }
        assertEquals(ServerMessage.Failed(NetError.TOO_MANY), replies.last())
    }

    @Test
    fun addressesAtHomeAndOnTheInternetAreToldApart() {
        assertEquals("ws://192.168.1.5:8080/ws", serverUrl("192.168.1.5"))
        assertEquals("ws://localhost:8080/ws", serverUrl("localhost"))
        assertEquals("ws://laptop.local:8080/ws", serverUrl("laptop.local"))
        assertEquals("wss://party.example.org/ws", serverUrl("party.example.org"))
        assertEquals("wss://party.example.org/ws", serverUrl("https://party.example.org/"))
    }

    @Test
    fun anUnknownRoomIsRefused() = party {
        val lost = device().apply { connect(address, ClientMessage.Join("NOPE", listOf(seat("Ann")))) }
        assertEquals(NetError.NO_SUCH_ROOM, lost.await { it.error != null }.error)
    }
}
