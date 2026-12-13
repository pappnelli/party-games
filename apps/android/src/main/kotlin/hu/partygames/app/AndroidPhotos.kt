package hu.partygames.app

import android.Manifest
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.util.Base64
import androidx.activity.ComponentActivity
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.FileProvider
import hu.partygames.ui.app.PhotoSource
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException

private const val SIDE = 560
private const val QUALITY = 70
private const val LOWER_QUALITY = 45
private const val MAX_BYTES = 90_000

/**
 * The system's photo picker and camera app, so the app asks for no permission and sees only what the
 * player chose.
 */
internal class AndroidPhotos(private val activity: ComponentActivity) : PhotoSource {
    private var waiting: ((String) -> Unit)? = null
    private val shot get() = File(activity.cacheDir, "shared").apply { mkdirs() }.resolve("shot.jpg")
    private val shotUri get() = FileProvider.getUriForFile(activity, "${activity.packageName}.shared", shot)

    private val picker = activity.activityResultRegistry.register(
        "photo-pick",
        ActivityResultContracts.PickVisualMedia(),
    ) { uri -> uri?.let(::deliver) }

    private val camera = activity.activityResultRegistry.register(
        "photo-take",
        ActivityResultContracts.TakePicture(),
    ) { taken ->
        if (taken) deliver(shotUri)
        // Only the small copy that was sent is kept, and that only in the room.
        shot.delete()
    }

    private val permission = activity.activityResultRegistry.register(
        "photo-permission",
        ActivityResultContracts.RequestPermission(),
    ) { granted -> if (granted) camera.launch(shotUri) }

    override fun pick(onPhoto: (String) -> Unit) {
        waiting = onPhoto
        picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }

    override fun take(onPhoto: (String) -> Unit) {
        waiting = onPhoto
        if (activity.hasCamera()) camera.launch(shotUri) else permission.launch(Manifest.permission.CAMERA)
    }

    private fun deliver(uri: Uri) {
        val small = try {
            small(uri)
        } catch (_: IOException) {
            null
        }
        small?.let { waiting?.invoke(it) }
    }

    private fun small(uri: Uri): String? {
        val picture = load(uri) ?: return null
        var bytes = jpeg(picture, QUALITY)
        if (bytes.size > MAX_BYTES) bytes = jpeg(picture, LOWER_QUALITY)
        return Base64.encodeToString(bytes, Base64.NO_WRAP)
    }

    private fun jpeg(picture: Bitmap, quality: Int) =
        ByteArrayOutputStream().also { picture.compress(Bitmap.CompressFormat.JPEG, quality, it) }.toByteArray()

    private fun load(uri: Uri): Bitmap? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        ImageDecoder.decodeBitmap(ImageDecoder.createSource(activity.contentResolver, uri)) { decoder, info, _ ->
            // The GPU keeps bitmaps the compressor cannot read.
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            val (width, height) = fit(info.size.width, info.size.height)
            decoder.setTargetSize(width, height)
        }
    } else {
        // Before Android 9 a picture may arrive turned on its side.
        val whole = activity.contentResolver.openInputStream(uri)?.use(BitmapFactory::decodeStream)
        whole?.let {
            val (width, height) = fit(it.width, it.height)
            Bitmap.createScaledBitmap(it, width, height, true)
        }
    }

    private fun fit(width: Int, height: Int): Pair<Int, Int> {
        val scale = minOf(1f, SIDE.toFloat() / maxOf(width, height))
        return maxOf(1, (width * scale).toInt()) to maxOf(1, (height * scale).toInt())
    }
}
