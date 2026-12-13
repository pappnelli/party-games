package hu.partygames.ui.app

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import hu.partygames.core.content.LocalizedText
import hu.partygames.core.model.Language
import kotlinx.coroutines.flow.StateFlow

/** A room server running on this very device, for playing without the internet. */
interface LocalServer {
    /** "192.168.1.5:8080" while it runs, null otherwise. */
    val address: StateFlow<String?>

    /** False if there is no network the others could reach this device on. */
    fun start(): Boolean

    fun stop()
}

/** Turns the phone into the server, and points the app at it while it runs. */
@Composable
internal fun HostHere(server: LocalServer, online: Online, language: Language) {
    fun t(hu: String, en: String) = LocalizedText(hu, en)[language]
    val address by server.address.collectAsState()
    var failed by remember { mutableStateOf(false) }
    LaunchedEffect(address) { address?.let { online.address = it } }

    val running = address
    if (running == null) {
        SecondaryButton(t("Ez a telefon legyen a szerver (internet nélkül)", "Host on this phone (no internet)")) {
            failed = !server.start()
        }
        if (failed) {
            Text(
                t(
                    "Kapcsolódj wifire, vagy kapcsold be a telefon hotspotját.",
                    "Join a Wi-Fi or switch on the phone's hotspot first.",
                ),
                color = MaterialTheme.colorScheme.error,
            )
        }
    } else {
        val same = t(
            "A telefonod a szerver. A többiek legyenek ugyanazon a wifin vagy a hotspotodon.",
            "Your phone is the server. The others need the same Wi-Fi or your hotspot.",
        )
        Note("$same TV: http://$running/tv")
        TextButton(onClick = {
            server.stop()
            online.address = CLOUD_SERVER
        }) { Text(t("Saját szerver leállítása", "Stop hosting")) }
    }
}
