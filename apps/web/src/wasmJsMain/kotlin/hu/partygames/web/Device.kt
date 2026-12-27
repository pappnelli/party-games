@file:OptIn(ExperimentalWasmJsInterop::class)

package hu.partygames.web

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asSkiaBitmap
import hu.partygames.core.model.Language
import hu.partygames.ui.app.Cue
import hu.partygames.ui.app.PartyPlatform
import hu.partygames.ui.app.PhotoSource
import kotlin.io.encoding.Base64
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image

private const val TICK_HERTZ = 880
private const val TICK_MILLIS = 60
private const val ALARM_HERTZ = 440
private const val ALARM_MILLIS = 900

/**
 * Browsers only let a page make sound, or keep the screen on, after it has been touched: both are set up on
 * the first touch, and the screen lock is asked for again when the page comes back to the front.
 */
internal fun prepareDevice(): Unit = js(
    """{
    const awake = () => { if (navigator.wakeLock) navigator.wakeLock.request('screen').catch(() => {}); };
    window.addEventListener('pointerdown', () => {
        const Audio = window.AudioContext || window.webkitAudioContext;
        if (Audio && !window.partyAudio) window.partyAudio = new Audio();
        if (window.partyAudio) window.partyAudio.resume();
        awake();
    }, { once: true });
    document.addEventListener('visibilitychange', () => { if (document.visibilityState === 'visible') awake(); });
    }""",
)

private fun beep(hertz: Int, millis: Int): Unit = js(
    """{
    if (navigator.vibrate) navigator.vibrate(millis);
    const audio = window.partyAudio;
    if (!audio) return;
    const tone = audio.createOscillator();
    const volume = audio.createGain();
    tone.frequency.value = hertz;
    volume.gain.value = 0.2;
    tone.connect(volume);
    volume.connect(audio.destination);
    tone.start();
    tone.stop(audio.currentTime + millis / 1000);
    }""",
)

private fun say(text: String, language: String): Unit = js(
    """{
    if (!window.speechSynthesis) return;
    window.speechSynthesis.cancel();
    const sentence = new SpeechSynthesisUtterance(text);
    sentence.lang = language;
    window.speechSynthesis.speak(sentence);
    }""",
)

private fun download(url: String, name: String): Unit =
    js("{ const a = document.createElement('a'); a.href = url; a.download = name; a.click(); }")

// Browsers only offer a clipboard to secure pages.
private fun copy(text: String): Unit = js("{ if (navigator.clipboard) navigator.clipboard.writeText(text); }")

// The browser's own file chooser; on a phone it offers the camera too. The picture is redrawn small,
// which also drops what the camera stored beside it.
private fun choosePicture(camera: Boolean, onPhoto: (String) -> Unit): Unit = js(
    """{
    const input = document.createElement('input');
    input.type = 'file';
    input.accept = 'image/*';
    if (camera) input.capture = 'environment';
    input.onchange = async () => {
        const file = input.files[0];
        if (!file) return;
        const picture = await createImageBitmap(file, { imageOrientation: 'from-image' });
        const scale = Math.min(1, 560 / Math.max(picture.width, picture.height));
        const canvas = document.createElement('canvas');
        canvas.width = Math.max(1, Math.round(picture.width * scale));
        canvas.height = Math.max(1, Math.round(picture.height * scale));
        canvas.getContext('2d').drawImage(picture, 0, 0, canvas.width, canvas.height);
        let data = canvas.toDataURL('image/jpeg', 0.7);
        if (data.length > 120000) data = canvas.toDataURL('image/jpeg', 0.45);
        onPhoto(data.substring(data.indexOf(',') + 1));
    };
    input.click();
    }""",
)

private object BrowserPhotos : PhotoSource {
    override fun pick(onPhoto: (String) -> Unit) = choosePicture(false, onPhoto)

    override fun take(onPhoto: (String) -> Unit) = choosePicture(true, onPhoto)
}

// iPhone asks the person before a page may feel the phone move, and only in answer to a tap.
private fun expectMotion(wanted: Boolean): Unit = js(
    """{
    window.partyTilt = wanted;
    const Motion = window.DeviceMotionEvent;
    if (!wanted || window.partyTiltAsked || !Motion || !Motion.requestPermission) return;
    window.addEventListener('pointerup', () => {
        if (!window.partyTilt || window.partyTiltAsked) return;
        window.partyTiltAsked = true;
        Motion.requestPermission().catch(() => { window.partyTiltAsked = false; });
    }, { once: true });
    }""",
)

// Gravity towards the screen's normal, as Android counts it; iPhone reports it with the opposite sign.
private fun watchMotion(onZ: (Double) -> Unit): JsAny = js(
    """{
    const sign = window.DeviceMotionEvent && window.DeviceMotionEvent.requestPermission ? -1 : 1;
    const listener = event => {
        const gravity = event.accelerationIncludingGravity;
        if (gravity && gravity.z !== null) onZ(sign * gravity.z);
    };
    window.addEventListener('devicemotion', listener);
    return listener;
    }""",
)

private fun unwatchMotion(listener: JsAny): Unit = js("window.removeEventListener('devicemotion', listener)")

/** What a browser can do of a phone's jobs. */
private fun android(): Boolean = js("/Android/i.test(navigator.userAgent)")

private fun visit(address: String): Unit = js("window.location.href = address")

private val prefersReducedMotion: Boolean = js("window.matchMedia('(prefers-reduced-motion: reduce)').matches")

internal object WebPlatform : PartyPlatform {
    override val systemReducedMotion: Boolean get() = prefersReducedMotion

    override val photos: PhotoSource = BrowserPhotos

    override val tilt: Flow<Float>
        get() = callbackFlow {
            val listener = watchMotion { trySend(it.toFloat()) }
            awaitClose { unwatchMotion(listener) }
        }

    /** A browser cannot turn the screen; this is only the sign that tilting is about to matter. */
    override fun forceLandscape(enabled: Boolean) = expectMotion(enabled)

    override fun tick() = beep(TICK_HERTZ, TICK_MILLIS)

    override fun alarm() = beep(ALARM_HERTZ, ALARM_MILLIS)

    override fun cue(cue: Cue) = when (cue) {
        Cue.SUCCESS -> tune("660,880")
        Cue.FAIL -> tune("330,220")
        Cue.WIN -> tune("523,659,784,1047")
    }

    override fun speak(text: String, language: Language) = say(text, if (language == Language.HU) "hu-HU" else "en-GB")

    override fun shareText(text: String) = copy(text)

    override val canOpenApp: Boolean get() = android()

    override fun openApp(link: String) = visit(link)

    override fun shareFile(bytes: ByteArray, name: String, mime: String) =
        download("data:$mime;base64,${Base64.encode(bytes)}", name)

    override fun share(picture: ImageBitmap) {
        val png = Image.makeFromBitmap(picture.asSkiaBitmap()).encodeToData(EncodedImageFormat.PNG) ?: return
        shareFile(png.bytes, "awards.png", "image/png")
    }
}
