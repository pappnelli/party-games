package hu.partygames.ui.app

import kotlinx.coroutines.flow.StateFlow

/** A room server running on this very device, for playing without the internet. */
interface LocalServer {
    /** "192.168.1.5:8080" while it runs, null otherwise. */
    val address: StateFlow<String?>

    /** False if there is no network the others could reach this device on. */
    fun start(): Boolean

    fun stop()
}
