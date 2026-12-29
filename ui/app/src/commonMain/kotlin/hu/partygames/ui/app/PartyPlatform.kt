package hu.partygames.ui.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import hu.partygames.core.model.Language
import hu.partygames.games.drawing.AirPoint
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow

/**
 * Getting a picture from the device. It arrives as a small JPEG in base64: scaled down, and without the
 * data a camera stores beside the picture, such as where it was taken.
 */
interface PhotoSource {
    /** The system's photo picker; the app sees only the chosen picture. */
    fun pick(onPhoto: (String) -> Unit)

    fun take(onPhoto: (String) -> Unit)
}

interface AirCamera {
    /** Shows what the front camera sees and reports the hand, frame by frame; null when there is none. */
    @Composable
    fun Preview(modifier: Modifier, onHand: (AirPoint?) -> Unit)
}

/** Translating what players typed. */
interface Translator {
    /** Null if it could not be done. */
    suspend fun translate(text: String, from: Language, to: Language): String?
}

/** A short signal made by the device itself, with no sound file. */
enum class Cue {
    SUCCESS,
    FAIL,
    WIN,
}

/** The few things only the device can do. Every method may silently do nothing. */
interface PartyPlatform {
    /** Whether the app greets with its opening picture; a browser shows its own while it loads. */
    val opening: Boolean get() = false

    /** Short tick of the bomb. */
    fun tick() = Unit

    /** Something went well, badly, or somebody won. */
    fun cue(cue: Cue) = Unit

    /** Hands a picture to another app, if the person chooses one. */
    fun share(picture: ImageBitmap) = Unit

    /** Hands a file to another app, or saves it where the browser puts downloads. */
    fun shareFile(bytes: ByteArray, name: String, mime: String) = Unit

    /** Hands a text to another app, such as a messenger. */
    fun shareText(text: String) = Unit

    /** The system asks for less movement. */
    val systemReducedMotion: Boolean get() = false

    /** In a browser on a phone that may have the app installed. */
    val canOpenApp: Boolean get() = false

    fun openApp(link: String) = Unit

    /** Null where the device has no pictures to give. */
    val photos: PhotoSource? get() = null

    /** Null where the device cannot follow a hand with its camera. */
    val air: AirCamera? get() = null

    /** Null where the device cannot translate. */
    val translator: Translator? get() = null

    /** Null where the device cannot run the room server itself. */
    val server: LocalServer? get() = null

    /** Reads a sentence aloud. */
    fun speak(text: String, language: Language) = Unit

    /** Time is up. */
    fun alarm() = Unit

    /** Acceleration towards the screen's normal: positive when the screen faces the ceiling. */
    val tilt: Flow<Float> get() = emptyFlow()

    fun forceLandscape(enabled: Boolean) = Unit

    /** Whether the device can read a QR code with its camera. */
    val canScan: Boolean get() = false

    /** Opens the scanner and hands over the code's text; nothing happens if the person gives up. */
    fun scan(onText: (String) -> Unit) = Unit
}

val LocalPlatform = staticCompositionLocalOf<PartyPlatform> { object : PartyPlatform {} }
