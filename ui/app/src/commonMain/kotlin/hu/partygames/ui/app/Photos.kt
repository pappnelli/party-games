package hu.partygames.ui.app

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import hu.partygames.core.content.LocalizedText
import hu.partygames.core.model.Language
import hu.partygames.games.online.table.Task
import hu.partygames.ui.designsystem.BigButton
import hu.partygames.ui.designsystem.Palette
import hu.partygames.ui.designsystem.SecondaryButton as PartySecondaryButton
import hu.partygames.ui.designsystem.TextLink
import kotlin.io.encoding.Base64
import org.jetbrains.compose.resources.decodeToImageBitmap

/** Null for anything that is not a picture; it came from somebody else's phone. */
private fun decoded(photo: String): ImageBitmap? =
    runCatching { Base64.decode(photo).decodeToImageBitmap() }.getOrNull()

@Composable
private fun Photo(photo: String, modifier: Modifier = Modifier, height: Int) {
    val picture = remember(photo) { decoded(photo) } ?: return
    Image(picture, contentDescription = null, modifier.heightIn(max = height.dp), contentScale = ContentScale.Fit)
}

/** The pictures everybody looks at; several are numbered, as they are voted on by number. */
@Composable
internal fun SharedPhotos(photos: List<String>, bigScreen: Boolean) {
    if (photos.size == 1) {
        Photo(photos.single(), Modifier.fillMaxWidth(), if (bigScreen) TV_ONE else PHONE_ONE)
        return
    }
    val across = if (bigScreen) TV_ACROSS else PHONE_ACROSS
    photos.withIndex().chunked(across).forEach { row ->
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            row.forEach { (index, photo) ->
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Photo(photo, height = if (bigScreen) TV_EACH else PHONE_EACH)
                    Text("${index + 1}.")
                }
            }
            // Keeps the pictures of a short row as wide as the others.
            repeat(across - row.size) { Box(Modifier.weight(1f)) }
        }
    }
}

/** Choosing or taking the asked number of pictures; each can be thrown out before sending. */
@Composable
internal fun PhotoInput(task: Task.Photo, key: Any, language: Language, send: (List<String>) -> Unit) {
    fun t(hu: String, en: String) = LocalizedText(hu, en)[language]
    val source = LocalPlatform.current.photos
    val chosen = remember(key) { mutableStateListOf<String>() }
    // Somebody busy with the camera must not be skipped by the clock.
    var busy by remember(key) { mutableStateOf(false) }
    task.seconds?.let { seconds -> Countdown(seconds, key) { if (!busy) send(listOf(Task.SKIP)) } }
    if (source == null) {
        Note(t("Ezen a készüléken nem lehet képet választani.", "This device cannot pick pictures."))
        return
    }
    val add = { photo: String -> if (chosen.size < task.count) chosen.add(photo) }
    chosen.forEachIndexed { index, photo ->
        Photo(photo, Modifier.fillMaxWidth(), PHONE_EACH)
        TextLink(t("Ezt inkább ne", "Not this one"), { chosen.removeAt(index) }, Palette.err, icon = "trash")
    }
    if (chosen.size < task.count) {
        if (task.camera) {
            PartySecondaryButton(t("Fotózás", "Take a photo"), icon = "camera", onClick = {
                busy = true
                source.take { add(it) }
            })
        }
        val gallery = "${t("Kép a galériából", "From the gallery")} (${chosen.size}/${task.count})"
        PartySecondaryButton(gallery, icon = "image", onClick = {
            busy = true
            source.pick { add(it) }
        })
    }
    BigButton(t("Beküldöm", "Send"), onClick = { send(chosen.toList()) }, enabled = chosen.isNotEmpty())
    Note(t("A kép csak a játék idejére kerül a szobába.", "The picture stays in the room only for the game."))
}

private const val PHONE_ONE = 360
private const val TV_ONE = 420
private const val PHONE_EACH = 180
private const val TV_EACH = 220
private const val PHONE_ACROSS = 2
private const val TV_ACROSS = 4
