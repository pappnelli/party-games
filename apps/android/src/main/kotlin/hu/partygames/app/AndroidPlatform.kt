package hu.partygames.app

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.VibrationEffect
import android.os.Vibrator
import hu.partygames.ui.app.PartyPlatform
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.emptyFlow

/** Sound, vibration, tilt and orientation. Missing hardware just means silence. */
class AndroidPlatform(private val activity: Activity) : PartyPlatform {
    private val vibrator = activity.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    private val sensors = activity.getSystemService(Context.SENSOR_SERVICE) as? SensorManager

    // Creating a ToneGenerator can fail when the audio system is busy.
    private val tones = runCatching { ToneGenerator(AudioManager.STREAM_MUSIC, VOLUME) }.getOrNull()

    override fun share(text: String) {
        val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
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

    fun release() {
        tones?.release()
    }

    private companion object {
        const val VOLUME = 80
        const val TICK_MS = 40
        const val ALARM_MS = 900L
    }
}
