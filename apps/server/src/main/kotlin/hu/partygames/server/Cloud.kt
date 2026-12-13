package hu.partygames.server

import hu.partygames.core.content.Decks
import io.ktor.server.application.Application
import java.io.File

private fun resource(name: String) = Hub::class.java.classLoader.getResource("decks/$name")

internal fun bundledDeck(name: String) =
    Decks.parse(requireNotNull(resource("$name.json")) { "Missing deck: $name" }.readText())

/** The server as it runs on a computer, with the decks built into it. */
internal fun Application.cloudServer(web: File? = null, proxied: Boolean = false) =
    partyServer(partyHub(::bundledDeck), web, proxied) { resource(it)?.readBytes() }
