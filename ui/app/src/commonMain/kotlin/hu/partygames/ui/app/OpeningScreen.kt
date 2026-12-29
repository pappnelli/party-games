package hu.partygames.ui.app

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import hu.partygames.core.content.LocalizedText
import hu.partygames.ui.designsystem.City
import hu.partygames.ui.designsystem.Opening
import kotlinx.coroutines.delay

private const val STAY_MILLIS = 1_800L
private const val FADE_MILLIS = 600

private val Preparations = listOf(
    LocalizedText("Hűtjük az italokat…", "Chilling the drinks…"),
    LocalizedText("Keverjük a lapokat…", "Shuffling the cards…"),
    LocalizedText("Felkapcsoljuk a fényeket…", "Turning on the lights…"),
    LocalizedText("Elrejtjük a kémet…", "Hiding the spy…"),
    LocalizedText("Meggyújtjuk a kanócot…", "Lighting the fuse…"),
    LocalizedText("Letagadjuk a tavalyi bulit…", "Denying last year's party…"),
)

/** A short welcome over the home page of the same city, once for each start of the app. */
@Composable
internal fun OpeningScreen(controller: AppController, city: City) {
    var shown by rememberSaveable { mutableStateOf(true) }
    val line = remember { Preparations.random() }
    LaunchedEffect(Unit) {
        delay(STAY_MILLIS)
        shown = false
    }
    AnimatedVisibility(shown, enter = EnterTransition.None, exit = fadeOut(tween(FADE_MILLIS))) {
        Opening(city, line[controller.language]) { shown = false }
    }
}
