package hu.partygames.ui.app

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf

/** The "end the game?" question of the running game, which the back button asks too. */
class LeaveRequest {
    var asked by mutableStateOf(false)

    /** The game is ending because somebody said so, not by itself. */
    var confirmed = false

    /** Whether a game on the screen can put the question; without one, back just goes back. */
    var listening = false

    /** Back asks first, a second back withdraws the question; false when nothing listens. */
    fun toggle(): Boolean {
        if (listening) asked = !asked
        return listening
    }
}

internal val LocalLeave = staticCompositionLocalOf { LeaveRequest() }
