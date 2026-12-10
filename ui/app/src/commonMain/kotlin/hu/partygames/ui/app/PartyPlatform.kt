package hu.partygames.ui.app

import androidx.compose.runtime.staticCompositionLocalOf
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow

/** The few things only the device can do. Every method may silently do nothing. */
interface PartyPlatform {
    /** Short tick of the bomb. */
    fun tick() = Unit

    /** Time is up. */
    fun alarm() = Unit

    /** Acceleration towards the screen's normal: positive when the screen faces the ceiling. */
    val tilt: Flow<Float> get() = emptyFlow()

    fun forceLandscape(enabled: Boolean) = Unit
}

val LocalPlatform = staticCompositionLocalOf<PartyPlatform> { object : PartyPlatform {} }
