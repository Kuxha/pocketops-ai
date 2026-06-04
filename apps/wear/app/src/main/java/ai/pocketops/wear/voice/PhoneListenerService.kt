package ai.pocketops.wear.voice

import ai.pocketops.wear.PocketOpsApp
import com.google.android.gms.wearable.MessageEvent
import com.google.android.gms.wearable.WearableListenerService

class PhoneListenerService : WearableListenerService() {

    override fun onMessageReceived(event: MessageEvent) {
        val text = String(event.data, Charsets.UTF_8)
        val app = application as? PocketOpsApp ?: return
        when (event.path) {
            WearPaths.RESPONSE -> app.onResponse(text)
            WearPaths.STATUS -> app.onStatus(text)
        }
    }
}
