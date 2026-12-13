package hu.partygames.app

import java.net.Inet4Address
import java.net.NetworkInterface

/** One address of one network interface. */
internal data class Address(val network: String, val ip: String)

// The mobile network also hands out private addresses, but nobody around the table can reach those.
private val Mobile = Regex("^(rmnet|ccmni|pdp|v4-|tun|ppp|dummy).*")
private val Wireless = Regex("^(wlan|swlan|ap|softap).*")

/** The address the others most likely reach this phone on: Wi-Fi or hotspot before anything else. */
internal fun pickAddress(addresses: List<Address>): String? = addresses
    .filterNot { Mobile.matches(it.network) }
    .minByOrNull { (if (Wireless.matches(it.network)) 0 else 2) + (if (it.ip.startsWith("192.168.")) 0 else 1) }
    ?.ip

internal fun lanAddress(): String? = pickAddress(
    NetworkInterface.getNetworkInterfaces()?.toList().orEmpty()
        .filter { it.isUp && !it.isLoopback }
        .flatMap { network ->
            network.inetAddresses.toList().filterIsInstance<Inet4Address>()
                .filter { it.isSiteLocalAddress }
                .mapNotNull { address -> address.hostAddress?.let { Address(network.name, it) } }
        },
)
