package ai.pocketops.phone.voice

import android.content.Intent
import com.google.android.gms.wearable.MessageEvent
import com.google.android.gms.wearable.WearableListenerService

class WearListenerService : WearableListenerService() {

    override fun onMessageReceived(event: MessageEvent) {
        if (event.path != WearPaths.TRANSCRIPT) return
        // Foreground-service start from background is disallowed on Android 12+,
        // so we only deliver when the user has already started the gateway.
        if (!VoiceBridgeService.running.get()) return
        val payload = String(event.data, Charsets.UTF_8)
        startService(
            Intent(this, VoiceBridgeService::class.java)
                .setAction(VoiceBridgeService.ACTION_SEND_TRANSCRIPT)
                .putExtra(VoiceBridgeService.EXTRA_PAYLOAD, payload),
        )
    }
}
