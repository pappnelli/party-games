package hu.partygames.app

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Matrix
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.Size
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.google.mediapipe.framework.image.BitmapImageBuilder
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.vision.core.RunningMode
import com.google.mediapipe.tasks.vision.handlandmarker.HandLandmarker
import com.google.mediapipe.tasks.vision.handlandmarker.HandLandmarkerResult
import hu.partygames.games.drawing.AirPoint
import hu.partygames.ui.app.AirCamera
import java.util.concurrent.Executors
import kotlin.math.hypot

private const val MODEL = "hand_landmarker.task"
private const val WIDTH = 640
private const val HEIGHT = 480

// Points of the hand as MediaPipe numbers them.
private const val WRIST = 0
private const val THUMB_TIP = 4
private const val INDEX_TIP = 8
private const val MIDDLE_KNUCKLE = 9

/** Fingertips this close, compared with the size of the hand, are pinched; further than [APART] they are not. */
private const val PINCHED = 0.35f
private const val APART = 0.55f

internal fun Context.hasCamera() = checkSelfPermission(Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED

/** The front camera with MediaPipe's hand tracking. Pictures are looked at on the phone and never kept. */
internal class HandCamera(private val activity: ComponentActivity) : AirCamera {
    @Composable
    override fun Preview(modifier: Modifier, onHand: (AirPoint?) -> Unit) {
        var granted by remember { mutableStateOf(activity.hasCamera()) }
        val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted = it }
        LaunchedEffect(Unit) { if (!granted) ask.launch(Manifest.permission.CAMERA) }

        var frame by remember { mutableStateOf<ImageBitmap?>(null) }
        var failed by remember { mutableStateOf(false) }
        val report = rememberUpdatedState(onHand)
        if (granted) {
            DisposableEffect(Unit) {
                val tracking = Tracking(activity, { frame = it.asImageBitmap() }, { report.value(it) })
                tracking.start { failed = true }
                onDispose { tracking.stop() }
            }
        }
        Box(modifier, contentAlignment = Alignment.Center) {
            frame?.let { Image(it, contentDescription = null, modifier, contentScale = ContentScale.Crop) }
            val trouble = when {
                !granted -> "Engedélyezd a kamerát, vagy rajzolj ujjal. / Allow the camera, or draw with a finger."
                failed -> "A kamera most nem használható. / The camera cannot be used now."
                else -> null
            }
            trouble?.let {
                Text(it, Modifier.padding(24.dp), color = Color.White, textAlign = TextAlign.Center)
            }
        }
    }
}

/** One stretch of tracking: from [start] to [stop] the camera runs and every picture is searched for a hand. */
private class Tracking(
    private val activity: ComponentActivity,
    private val onFrame: (Bitmap) -> Unit,
    private val onHand: (AirPoint?) -> Unit,
) {
    private val main = Handler(Looper.getMainLooper())
    private val worker = Executors.newSingleThreadExecutor()
    private var landmarker: HandLandmarker? = null
    private var provider: ProcessCameraProvider? = null
    private var analysis: ImageAnalysis? = null
    private var pinched = false

    @Volatile
    private var stopped = false

    // MediaPipe and the camera report a missing part with all kinds of exceptions; each means "no camera".
    @Suppress("TooGenericExceptionCaught")
    fun start(onFailure: () -> Unit) {
        val future = ProcessCameraProvider.getInstance(activity)
        future.addListener({
            if (stopped) return@addListener
            try {
                landmarker = landmarker()
                bind(future.get())
            } catch (e: Exception) {
                unusable(e, onFailure)
            } catch (e: LinkageError) {
                // MediaPipe brings no library for 32 bit phones.
                unusable(e, onFailure)
            }
        }, ContextCompat.getMainExecutor(activity))
    }

    private fun unusable(cause: Throwable, onFailure: () -> Unit) {
        android.util.Log.w("HandCamera", "no hand tracking", cause)
        onFailure()
    }

    fun stop() {
        stopped = true
        analysis?.let { provider?.unbind(it) }
        // Closed on the worker, after the picture it may be looking at.
        worker.execute { landmarker?.close() }
        worker.shutdown()
    }

    private fun landmarker(): HandLandmarker = HandLandmarker.createFromOptions(
        activity,
        HandLandmarker.HandLandmarkerOptions.builder()
            .setBaseOptions(BaseOptions.builder().setModelAssetPath(MODEL).build())
            .setRunningMode(RunningMode.LIVE_STREAM)
            .setNumHands(1)
            .setResultListener { result, input -> found(result, input.width, input.height) }
            .setErrorListener { android.util.Log.w("HandCamera", "tracking failed", it) }
            .build(),
    )

    private fun bind(cameras: ProcessCameraProvider) {
        provider = cameras
        val size = ResolutionStrategy(Size(WIDTH, HEIGHT), ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER)
        val use = ImageAnalysis.Builder()
            .setResolutionSelector(ResolutionSelector.Builder().setResolutionStrategy(size).build())
            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
            .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888)
            .build()
        use.setAnalyzer(worker, ::look)
        analysis = use
        val front = cameras.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA)
        val which = if (front) CameraSelector.DEFAULT_FRONT_CAMERA else CameraSelector.DEFAULT_BACK_CAMERA
        cameras.bindToLifecycle(activity, which, use)
    }

    private fun look(image: ImageProxy) {
        val upright = image.use {
            val turn = Matrix().apply {
                postRotate(it.imageInfo.rotationDegrees.toFloat())
                // As in a mirror, so that the hand on the screen moves the way the real one does.
                postScale(-1f, 1f)
            }
            val bitmap = it.toBitmap()
            Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, turn, true)
        }
        if (stopped) return
        landmarker?.detectAsync(BitmapImageBuilder(upright).build(), SystemClock.uptimeMillis())
        main.post { if (!stopped) onFrame(upright) }
    }

    private fun found(result: HandLandmarkerResult, width: Int, height: Int) {
        val hand = result.landmarks().firstOrNull()
        val point = hand?.let { marks ->
            // Fractions of the picture, turned into fractions of the square cut from its middle.
            val side = minOf(width, height).toFloat()
            fun x(i: Int) = (marks[i].x() * width - (width - side) / 2) / side
            fun y(i: Int) = (marks[i].y() * height - (height - side) / 2) / side
            fun apart(a: Int, b: Int) = hypot(x(a) - x(b), y(a) - y(b))
            val pinch = apart(THUMB_TIP, INDEX_TIP) / apart(WRIST, MIDDLE_KNUCKLE).coerceAtLeast(TINY)
            pinched = if (pinched) pinch < APART else pinch < PINCHED
            val middleX = (x(THUMB_TIP) + x(INDEX_TIP)) / 2
            val middleY = (y(THUMB_TIP) + y(INDEX_TIP)) / 2
            AirPoint(middleX, middleY, pinched)
        }
        main.post { if (!stopped) onHand(point) }
    }

    private companion object {
        const val TINY = 0.01f
    }
}
