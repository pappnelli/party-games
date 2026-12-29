package hu.partygames.ui.app

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import hu.partygames.core.model.Habits
import hu.partygames.core.model.with
import hu.partygames.core.net.deviceNow

/** Whoever ends a game this soon did not like it; a longer one was just enough. */
private const val SOON = 2 * 60 * 1000L

/** Learns from what the company does which games it likes. Nothing of it leaves the phone. */
@Stable
class Tastes {
    var habits by mutableStateOf<Habits>(emptyMap())
    private var since = 0L

    fun started(game: String) {
        since = deviceNow()
        habits = habits.with(game) { copy(started = started + 1) }
    }

    /** @param stopped somebody ended the game before its time. */
    fun finished(game: String, stopped: Boolean) {
        val dropped = stopped && deviceNow() - since < SOON
        habits = habits.with(game) {
            if (dropped) copy(this.started, finished, again, this.dropped + 1) else copy(finished = finished + 1)
        }
    }

    fun again(game: String) {
        habits = habits.with(game) { copy(again = again + 1) }
    }
}
