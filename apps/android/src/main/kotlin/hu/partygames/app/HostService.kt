package hu.partygames.app

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.wifi.WifiManager
import android.os.IBinder
import android.os.PowerManager
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import hu.partygames.server.partyHub
import hu.partygames.server.partyServer
import hu.partygames.ui.app.LocalServer
import io.ktor.server.cio.CIO
import io.ktor.server.engine.EmbeddedServer
import io.ktor.server.engine.embeddedServer
import java.io.File
import java.io.IOException
import java.net.ServerSocket
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

private const val TAG = "HostService"
private const val CHANNEL = "hosting"
private const val NOTIFICATION = 1
private const val STOP = "hu.partygames.app.STOP_HOSTING"
private const val ADDRESS = "address"
private const val PORT = "port"
private const val FIRST_PORT = 8080
private const val PORTS = 10
private const val MAX_WAKE_MS = 6L * 60 * 60 * 1000

/** The room server on the phone. A foreground service, so switching apps does not end everybody's game. */
class HostService : Service() {
    private var server: EmbeddedServer<*, *>? = null
    private val scope = CoroutineScope(Job() + Dispatchers.IO)
    private var wake: PowerManager.WakeLock? = null
    private var wifi: WifiManager.WifiLock? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val address = intent?.getStringExtra(ADDRESS)
        if (intent?.action == STOP || address == null) {
            stopSelf()
        } else {
            val type = ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE
            ServiceCompat.startForeground(this, NOTIFICATION, notification(address), type)
            if (server == null) run(address, intent.getIntExtra(PORT, FIRST_PORT))
        }
        return START_NOT_STICKY
    }

    private fun run(address: String, port: Int) {
        keepAwake()
        scope.launch {
            // Copying the browser client takes a moment; the app retries until the server answers.
            val web = webFolder()
            val decks = deckUpdates(applicationContext)
            val started = embeddedServer(CIO, port = port, host = "0.0.0.0") {
                partyServer(partyHub(decks::deck), web) { file ->
                    // Browsers that play on their own fetch the decks from here.
                    runCatching { assets.open("decks/$file").use { it.readBytes() } }.getOrNull()
                }
            }.also { it.start() }
            // Stopping may have been asked for while it was still starting.
            synchronized(this@HostService) {
                if (isActive) {
                    server = started
                    running.value = address
                } else {
                    started.stop(0, 0)
                }
            }
        }
    }

    /** The browser client travels in the app; the server can only serve it from real files. */
    private fun webFolder(): File? {
        val folder = File(filesDir, "web")
        folder.deleteRecursively()
        return try {
            copyAssets("web", folder)
            folder.takeIf { File(it, "index.html").isFile }
        } catch (failure: IOException) {
            Log.w(TAG, "No browser client, only the app can join", failure)
            null
        }
    }

    private fun copyAssets(path: String, target: File) {
        val children = assets.list(path).orEmpty()
        if (children.isEmpty()) {
            target.parentFile?.mkdirs()
            assets.open(path).use { source -> target.outputStream().use { source.copyTo(it) } }
        } else {
            children.forEach { copyAssets("$path/$it", File(target, it)) }
        }
    }

    // With the screen off, the phone would otherwise stop answering the others.
    private fun keepAwake() {
        wake = getSystemService(PowerManager::class.java)
            .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "partygames:host")
            .apply { acquire(MAX_WAKE_MS) }
        @Suppress("DEPRECATION")
        val mode = WifiManager.WIFI_MODE_FULL_HIGH_PERF
        wifi = applicationContext.getSystemService(WifiManager::class.java)
            ?.createWifiLock(mode, "partygames:host")?.apply { acquire() }
    }

    private fun notification(address: String): Notification {
        val manager = getSystemService(NotificationManager::class.java)
        val channel = NotificationChannel(CHANNEL, "Szerver / Server", NotificationManager.IMPORTANCE_LOW)
        manager.createNotificationChannel(channel)
        val stop = PendingIntent.getService(
            this,
            0,
            Intent(this, HostService::class.java).setAction(STOP),
            PendingIntent.FLAG_IMMUTABLE,
        )
        return NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(android.R.drawable.stat_sys_upload_done)
            .setContentTitle("Party Games")
            .setContentText("A telefon a szerver / Hosting at $address")
            .addAction(0, "Leállítás / Stop", stop)
            .setOngoing(true)
            .build()
    }

    // Swiping the app away ends the party, so the server goes too.
    override fun onTaskRemoved(rootIntent: Intent?) = stopSelf()

    override fun onDestroy() {
        synchronized(this) {
            scope.cancel()
            running.value = null
            server?.stop(0, 0)
            server = null
        }
        wake?.takeIf { it.isHeld }?.release()
        wifi?.takeIf { it.isHeld }?.release()
        super.onDestroy()
    }

    companion object {
        private val running = MutableStateFlow<String?>(null)

        /** The server as the shared screens see it. */
        fun control(context: Context): LocalServer = object : LocalServer {
            override val address: StateFlow<String?> get() = running

            override fun start(): Boolean {
                val ip = lanAddress()
                val port = (FIRST_PORT until FIRST_PORT + PORTS).firstOrNull(::free)
                if (ip == null || port == null) return false
                val intent = Intent(context, HostService::class.java)
                    .putExtra(ADDRESS, "$ip:$port")
                    .putExtra(PORT, port)
                ContextCompat.startForegroundService(context, intent)
                return true
            }

            override fun stop() {
                context.stopService(Intent(context, HostService::class.java))
            }
        }

        private fun free(port: Int): Boolean = try {
            ServerSocket(port).close()
            true
        } catch (_: IOException) {
            false
        }
    }
}
