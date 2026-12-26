package hu.partygames.ui.app.twists

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlin.random.Random

/** The twists in force during one game: all of the chosen ones, or with [shuffle] one drawn at a time. */
@Stable
class TwistTable(val chosen: List<Twist>, val shuffle: Boolean, private val random: Random = Random.Default) {
    private var moment: String? = null

    var drawn by mutableStateOf(chosen.firstOrNull())
        private set

    val inForce: List<Twist> get() = if (shuffle) listOfNotNull(drawn) else chosen

    /** A new round or turn draws anew; the same one again changes nothing. */
    fun at(next: String) {
        if (next == moment) return
        moment = next
        redraw()
    }

    /** Never the same twice in a row when there is another. */
    fun redraw() {
        val others = chosen.filter { it != drawn }.ifEmpty { chosen }
        drawn = others.randomOrNull(random)
    }
}
