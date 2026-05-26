package ai.pocketops.phone.voice

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject

object WearPaths {
    const val TRANSCRIPT = "/pocketops/voice/transcript"
    const val RESPONSE = "/pocketops/voice/response"
    const val STATUS = "/pocketops/voice/status"
}

@Serializable
data class VoiceRequest(
    val transcript: String,
    val telemetry: JsonObject = JsonObject(emptyMap()),
)

@Serializable
data class ServerFrame(
    val type: String,
    val text: String? = null,
    val message: String? = null,
)
