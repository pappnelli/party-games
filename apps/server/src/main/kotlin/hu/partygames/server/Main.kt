package hu.partygames.server

import hu.partygames.core.net.DEFAULT_PORT
import io.ktor.server.engine.embeddedServer
import io.ktor.server.netty.Netty
import java.io.File
import java.net.Inet4Address
import java.net.NetworkInterface

/** Addresses phones on the same network can use to reach this computer. */
private fun localAddresses(): List<String> = NetworkInterface.getNetworkInterfaces().toList()
    .filter { it.isUp && !it.isLoopback && !it.isVirtual }
    .flatMap { network -> network.inetAddresses.toList().filterIsInstance<Inet4Address>() }
    .filter { it.isSiteLocalAddress }
    .mapNotNull { it.hostAddress }

fun main() {
    val port = System.getenv("PORT")?.toIntOrNull() ?: DEFAULT_PORT
    // 127.0.0.1 keeps the server private to this computer.
    val host = System.getenv("HOST") ?: "0.0.0.0"
    println("Party Games server on port $port. In the app type one of: ${localAddresses().joinToString()}")
    localAddresses().forEach { println("  browser: http://$it:$port/     TV: http://$it:$port/tv") }
    val web = System.getenv("WEB_DIR")?.let(::File)
    val proxied = System.getenv("TRUST_PROXY") == "1"
    embeddedServer(Netty, port = port, host = host) { partyServer(web = web, proxied = proxied) }.start(wait = true)
}
