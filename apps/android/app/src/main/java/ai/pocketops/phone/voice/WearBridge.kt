package ai.pocketops.phone.voice

import android.content.Context
import com.google.android.gms.tasks.Tasks
import com.google.android.gms.wearable.Wearable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class WearBridge(context: Context) {
    private val nodeClient = Wearable.getNodeClient(context.applicationContext)
    private val messageClient = Wearable.getMessageClient(context.applicationContext)

    suspend fun sendResponse(text: String) =
        sendToAll(WearPaths.RESPONSE, text.toByteArray(Charsets.UTF_8))

    suspend fun sendStatus(status: String) =
        sendToAll(WearPaths.STATUS, status.toByteArray(Charsets.UTF_8))

    private suspend fun sendToAll(path: String, payload: ByteArray) =
        withContext(Dispatchers.IO) {
            val nodes = runCatching { Tasks.await(nodeClient.connectedNodes) }
                .getOrNull() ?: return@withContext
            nodes.forEach { node ->
                runCatching { Tasks.await(messageClient.sendMessage(node.id, path, payload)) }
            }
        }
}
