package hu.partygames.app

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.graphics.Bitmap
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.VibrationEffect
import android.os.Vibrator
import android.provider.Settings
import android.speech.tts.TextToSpeech
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.core.content.FileProvider
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning
import hu.partygames.core.model.Language
import hu.partygames.ui.app.AirCamera
import hu.partygames.ui.app.Cue
import hu.partygames.ui.app.PartyPlatform
import hu.partygames.ui.app.PhotoSource
import hu.partygames.ui.app.Translator
import java.io.File
import java.util.Locale
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.emptyFlow

/** Sound, vibration, tilt and orientation. Missing hardware just means silence. */
// One class answers everything the shared UI asks of the phone.
@Suppress("TooManyFunctions")
class AndroidPlatform(private val activity: ComponentActivity) : PartyPlatform {
    override val opening = true

    private val vibrator = activity.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    private val sensors = activity.getSystemService(Context.SENSOR_SERVICE) as? SensorManager

    override val server = HostService.control(activity.applicationContext)
    override val photos: PhotoSource = AndroidPhotos(activity)
    override val air: AirCamera = HandCamera(activity)
    override val translator: Translator = AndroidTranslator()

    // Turning animations off in the system settings sets this scale to zero.
    override val systemReducedMotion: Boolean
        get() = Settings.Global.getFloat(activity.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f

    // Creating a ToneGenerator can fail when the audio system is busy.
    private val tones = runCatching { ToneGenerator(AudioManager.STREAM_MUSIC, VOLUME) }.getOrNull()

    // Starting the speech engine takes a moment, so the first sentence waits for it.
    private var speech: TextToSpeech? = null
    private var ready = false
    private var waiting: Pair<String, Language>? = null

    override fun speak(text: String, language: Language) {
        waiting = text to language
        if (ready) {
            say()
        } else if (speech == null) {
            speech = TextToSpeech(activity) { status ->
                ready = status == TextToSpeech.SUCCESS
                if (ready) say()
            }
        }
    }

    /** Without a voice for the language the sentence is only on the screen. */
    private fun say() {
        val (text, language) = waiting ?: return
        waiting = null
        speech?.language = Locale.forLanguageTag(if (language == Language.HU) "hu-HU" else "en-GB")
        speech?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "narration")
    }

    override fun share(picture: ImageBitmap) {
        val folder = File(activity.cacheDir, "shared").apply { mkdirs() }
        val file = File(folder, "awards.png")
        // The captured bitmap may live on the GPU; a software copy can always be compressed.
        val bitmap = picture.asAndroidBitmap().copy(Bitmap.Config.ARGB_8888, false)
        file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        send(file, "image/png")
    }

    override fun shareText(text: String) {
        val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
        activity.startActivity(Intent.createChooser(send, null))
    }

    override fun shareFile(bytes: ByteArray, name: String, mime: String) {
        val folder = File(activity.cacheDir, "shared").apply { mkdirs() }
        send(File(folder, name).apply { writeBytes(bytes) }, mime)
    }

    private fun send(file: File, mime: String) {
        val uri = FileProvider.getUriForFile(activity, "${activity.packageName}.shared", file)
        val send = Intent(Intent.ACTION_SEND).setType(mime).putExtra(Intent.EXTRA_STREAM, uri)
        send.clipData = ClipData.newRawUri(null, uri)
        send.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        activity.startActivity(Intent.createChooser(send, null))
    }

    override fun tick() {
        tones?.startTone(ToneGenerator.TONE_PROP_BEEP, TICK_MS)
        vibrate(TICK_MS.toLong())
    }

    override fun alarm() {
        tones?.startTone(ToneGenerator.TONE_CDMA_EMERGENCY_RINGBACK, ALARM_MS.toInt())
        vibrate(ALARM_MS)
    }

    override fun cue(cue: Cue) {
        val (tone, millis) = when (cue) {
            Cue.SUCCESS -> ToneGenerator.TONE_PROP_ACK to CUE_MS
            Cue.FAIL -> ToneGenerator.TONE_PROP_NACK to CUE_MS
            Cue.WIN -> ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD to WIN_MS
        }
        tones?.startTone(tone, millis)
    }

    private fun vibrate(millis: Long) {
        vibrator?.vibrate(VibrationEffect.createOneShot(millis, VibrationEffect.DEFAULT_AMPLITUDE))
    }

    override val tilt: Flow<Float>
        get() {
            val manager = sensors ?: return emptyFlow()
            val sensor = manager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) ?: return emptyFlow()
            return callbackFlow {
                val listener = object : SensorEventListener {
                    override fun onSensorChanged(event: SensorEvent) {
                        trySend(event.values[2])
                    }

                    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
                }
                manager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_GAME)
                awaitClose { manager.unregisterListener(listener) }
            }
        }

    override fun forceLandscape(enabled: Boolean) {
        activity.requestedOrientation = if (enabled) {
            ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        } else {
            ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    override val canScan: Boolean get() = true

    /** Google's own scanner screen, so the app needs no camera permission. */
    override fun scan(onText: (String) -> Unit) {
        val options = GmsBarcodeScannerOptions.Builder().setBarcodeFormats(Barcode.FORMAT_QR_CODE).build()
        GmsBarcodeScanning.getClient(activity, options).startScan()
            .addOnSuccessListener { code -> code.rawValue?.let(onText) }
            .addOnFailureListener {
                val text = "Nincs QR-olvasó, írd be a kódot. / No scanner, type the code."
                Toast.makeText(activity, text, Toast.LENGTH_LONG).show()
            }
    }

    fun release() {
        tones?.release()
        speech?.shutdown()
    }

    private companion object {
        const val VOLUME = 80
        const val TICK_MS = 40
        const val ALARM_MS = 900L
        const val CUE_MS = 300
        const val WIN_MS = 1_200
    }
}
