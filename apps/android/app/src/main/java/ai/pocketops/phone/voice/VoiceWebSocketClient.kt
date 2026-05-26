package ai.pocketops.phone.voice

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.min

class VoiceWebSocketClient(
    private val url: String,
    private val scope: CoroutineScope,
    private val onFrame: (ServerFrame) -> Unit,
    private val onState: (State) -> Unit,
) {
    enum class State { CONNECTING, OPEN, CLOSED }

    private val json = Json { ignoreUnknownKeys = true }
    private val client = OkHttpClient.Builder()
        .readTimeout(0, TimeUnit.MILLISECONDS)
        .pingInterval(20, TimeUnit.SECONDS)
        .build()

    private val shouldRun = AtomicBoolean(false)
    private var socket: WebSocket? = null
    private var reconnectJob: Job? = null
    private var attempt = 0

    fun start() {
        if (shouldRun.getAndSet(true)) {
            if (socket == null) connect()
            return
        }
        connect()
    }

    fun stop() {
        shouldRun.set(false)
        reconnectJob?.cancel()
        reconnectJob = null
        socket?.close(NORMAL_CLOSURE, "client stop")
        socket = null
        onState(State.CLOSED)
    }

    fun send(payload: String): Boolean = socket?.send(payload) ?: false

    private fun connect() {
        if (!shouldRun.get()) return
        onState(State.CONNECTING)
        socket = client.newWebSocket(Request.Builder().url(url).build(), listener)
    }

    private fun scheduleReconnect() {
        if (!shouldRun.get()) return
        val backoffMs = min(MAX_BACKOFF_MS, BASE_BACKOFF_MS shl min(attempt, BACKOFF_CAP_SHIFT))
        attempt += 1
        reconnectJob?.cancel()
        reconnectJob = scope.launch(Dispatchers.IO) {
            delay(backoffMs)
            connect()
        }
    }

    private val listener = object : WebSocketListener() {
        override fun onOpen(webSocket: WebSocket, response: Response) {
            attempt = 0
            onState(State.OPEN)
        }

        override fun onMessage(webSocket: WebSocket, text: String) {
            val frame = runCatching {
                json.decodeFromString(ServerFrame.serializer(), text)
            }.getOrNull() ?: return
            onFrame(frame)
        }

        override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
            webSocket.close(NORMAL_CLOSURE, null)
        }

        override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
            socket = null
            onState(State.CLOSED)
            if (shouldRun.get()) scheduleReconnect()
        }

        override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
            socket = null
            onState(State.CLOSED)
            scheduleReconnect()
        }
    }

    companion object {
        private const val NORMAL_CLOSURE = 1000
        private const val BASE_BACKOFF_MS = 1_000L
        private const val MAX_BACKOFF_MS = 30_000L
        private const val BACKOFF_CAP_SHIFT = 5
    }
}
