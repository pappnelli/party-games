package hu.partygames.server

private const val WINDOW_MILLIS = 10 * 60 * 1000L

/** New rooms and wrong codes one address may try in the window; a household shares one address. */
private const val PER_CLIENT = 60

/** The same for everybody together, in case the addresses are forged. */
private const val OVERALL = 3000

private const val BURST = 60.0
private const val PER_SECOND = 20.0

/**
 * Keeps a server on the open internet from being used to guess room codes or to fill it with empty rooms.
 * Not thread safe: the hub calls it under its lock.
 */
class Attempts(private val now: () -> Long) {
    private val counts = mutableMapOf<String, Int>()
    private var total = 0
    private var since = now()

    fun blocked(client: String): Boolean {
        if (now() - since > WINDOW_MILLIS) {
            counts.clear()
            total = 0
            since = now()
        }
        return total >= OVERALL || (counts[client] ?: 0) >= PER_CLIENT
    }

    fun count(client: String) {
        counts[client] = (counts[client] ?: 0) + 1
        total++
    }
}

/** A token bucket for one connection: no player taps twenty times a second for long. */
class MessageBudget(private val now: () -> Long = System::currentTimeMillis) {
    private var tokens = BURST
    private var last = now()

    fun spend(): Boolean {
        val time = now()
        tokens = minOf(BURST, tokens + (time - last) * PER_SECOND / 1000)
        last = time
        if (tokens < 1) return false
        tokens--
        return true
    }
}
