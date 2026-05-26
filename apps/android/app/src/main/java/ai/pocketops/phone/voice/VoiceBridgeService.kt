package ai.pocketops.phone.voice

import ai.pocketops.phone.BuildConfig
import ai.pocketops.phone.MainActivity
import ai.pocketops.phone.R
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import java.util.concurrent.atomic.AtomicBoolean

class VoiceBridgeService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val json = Json { ignoreUnknownKeys = true }
    private val responseBuffer = StringBuilder()

    private lateinit var wear: WearBridge
    private var socket: VoiceWebSocketClient? = null
    private var networkCallback: ConnectivityManager.NetworkCallback? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        wear = WearBridge(this)
        createNotificationChannel()
        startForegroundCompat()
        socket = VoiceWebSocketClient(
            url = BuildConfig.WSS_URL,
            scope = scope,
            onFrame = ::onFrame,
            onState = { state -> scope.launch { wear.sendStatus(state.name.lowercase()) } },
        ).also { it.start() }
        registerNetworkCallback()
        running.set(true)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_SEND_TRANSCRIPT -> {
                intent.getStringExtra(EXTRA_PAYLOAD)?.let(::forwardTranscript)
            }
        }
        return START_STICKY
    }

    override fun onDestroy() {
        running.set(false)
        networkCallback?.let {
            getSystemService(ConnectivityManager::class.java)?.unregisterNetworkCallback(it)
        }
        socket?.stop()
        scope.cancel()
        super.onDestroy()
    }

    private fun forwardTranscript(raw: String) {
        val req = runCatching {
            json.decodeFromString(VoiceRequest.serializer(), raw)
        }.getOrNull() ?: return
        responseBuffer.setLength(0)
        socket?.send(json.encodeToString(VoiceRequest.serializer(), req))
    }

    private fun onFrame(frame: ServerFrame) {
        when (frame.type) {
            "delta" -> frame.text?.let(responseBuffer::append)
            "done" -> {
                val text = responseBuffer.toString()
                responseBuffer.setLength(0)
                if (text.isNotBlank()) scope.launch { wear.sendResponse(text) }
            }
            "error" -> scope.launch { wear.sendStatus("error:${frame.message.orEmpty()}") }
        }
    }

    private fun startForegroundCompat() {
        val notif = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_sys_data_bluetooth)
            .setContentTitle(getString(R.string.fgs_title))
            .setContentText(getString(R.string.fgs_text))
            .setContentIntent(launchPendingIntent())
            .setOngoing(true)
            .build()
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(NOTIF_ID, notif, ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE)
        } else {
            startForeground(NOTIF_ID, notif)
        }
    }

    private fun launchPendingIntent(): PendingIntent =
        PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

    private fun createNotificationChannel() {
        val nm = getSystemService(NotificationManager::class.java) ?: return
        nm.createNotificationChannel(
            NotificationChannel(
                CHANNEL_ID,
                getString(R.string.fgs_channel),
                NotificationManager.IMPORTANCE_LOW,
            ),
        )
    }

    private fun registerNetworkCallback() {
        val cm = getSystemService(ConnectivityManager::class.java) ?: return
        val req = NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .build()
        val cb = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                socket?.start()
            }
        }
        cm.registerNetworkCallback(req, cb)
        networkCallback = cb
    }

    companion object {
        const val ACTION_START = "ai.pocketops.phone.ACTION_START"
        const val ACTION_STOP = "ai.pocketops.phone.ACTION_STOP"
        const val ACTION_SEND_TRANSCRIPT = "ai.pocketops.phone.ACTION_SEND_TRANSCRIPT"
        const val EXTRA_PAYLOAD = "payload"

        private const val CHANNEL_ID = "pocketops_voice"
        private const val NOTIF_ID = 0xC0DE

        val running = AtomicBoolean(false)

        fun start(ctx: Context) {
            ctx.startForegroundService(
                Intent(ctx, VoiceBridgeService::class.java).setAction(ACTION_START),
            )
        }

        fun stop(ctx: Context) {
            ctx.startService(
                Intent(ctx, VoiceBridgeService::class.java).setAction(ACTION_STOP),
            )
        }
    }
}
