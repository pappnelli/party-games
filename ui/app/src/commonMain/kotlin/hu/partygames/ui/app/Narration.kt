package hu.partygames.ui.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import hu.partygames.games.online.table.TableAction
import kotlinx.coroutines.delay

private const val MILLIS = 1000L

/** A shared phone or the big screen speaks, and moves on when there is nobody to wait for. */
@Composable
internal fun Narration(seats: Seats) {
    val view = seats.shared
    if (seats.mine.size == 1) return
    val platform = LocalPlatform.current
    LaunchedEffect(view.step) {
        view.narration?.let { platform.speak(it[seats.language], seats.language) }
        view.pause?.let {
            delay(it * MILLIS)
            seats.send(TableAction.Next)
        }
    }
}
