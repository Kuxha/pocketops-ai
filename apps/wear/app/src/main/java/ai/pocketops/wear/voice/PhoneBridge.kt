package ai.pocketops.wear.voice

import android.content.Context
import com.google.android.gms.tasks.Tasks
import com.google.android.gms.wearable.Wearable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject

class PhoneBridge(context: Context) {

    private val nodeClient = Wearable.getNodeClient(context.applicationContext)
    private val messageClient = Wearable.getMessageClient(context.applicationContext)
    private val json = Json { encodeDefaults = true }

    suspend fun sendTranscript(transcript: String, telemetry: JsonObject): Boolean =
        withContext(Dispatchers.IO) {
            val payload = json.encodeToString(
                VoiceRequest.serializer(),
                VoiceRequest(transcript = transcript, telemetry = telemetry),
            ).toByteArray(Charsets.UTF_8)

            val nodes = runCatching { Tasks.await(nodeClient.connectedNodes) }
                .getOrNull() ?: return@withContext false

            var delivered = false
            nodes.forEach { node ->
                runCatching {
                    Tasks.await(messageClient.sendMessage(node.id, WearPaths.TRANSCRIPT, payload))
                    delivered = true
                }
            }
            delivered
        }
}
