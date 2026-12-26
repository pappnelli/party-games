package hu.partygames.ui.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import hu.partygames.core.content.LocalizedText
import hu.partygames.core.model.Language
import hu.partygames.ui.designsystem.SecondaryButton as OutlineButton
import hu.partygames.ui.designsystem.TextLink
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
        OutlineButton(t("Ez a telefon legyen a szerver", "Host on this phone"), {
            failed = !server.start()
        }, icon = "phone")
        Note(t("Internet nélkül is megy, egy wifin vagy hotspoton.", "Works without internet, on Wi-Fi or hotspot."))
        if (failed) {
            ErrorCard(
                t(
                    "Kapcsolódj wifire, vagy kapcsold be a telefon hotspotját.",
                    "Join a Wi-Fi or switch on the phone's hotspot first.",
                ),
            )
        }
    } else {
        val same = t(
            "A telefonod a szerver. A többiek legyenek ugyanazon a wifin vagy a hotspotodon.",
            "Your phone is the server. The others need the same Wi-Fi or your hotspot.",
        )
        Note("$same TV: http://$running/tv")
        TextLink(t("Saját szerver leállítása", "Stop hosting"), {
            server.stop()
            online.address = CLOUD_SERVER
        }, icon = "x-circle")
    }
}
