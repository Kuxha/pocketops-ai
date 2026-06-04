package ai.pocketops.wear

import ai.pocketops.wear.voice.Tts
import android.app.Application
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow

class PocketOpsApp : Application() {

    lateinit var tts: Tts
        private set

    private val _statusFlow = MutableSharedFlow<String>(replay = 1, extraBufferCapacity = 8)
    val statusFlow: SharedFlow<String> = _statusFlow

    override fun onCreate() {
        super.onCreate()
        tts = Tts(this)
    }

    fun onResponse(text: String) {
        tts.speak(text)
        _statusFlow.tryEmit("Spoken")
    }

    fun onStatus(text: String) {
        _statusFlow.tryEmit(text)
    }

    override fun onTerminate() {
        tts.shutdown()
        super.onTerminate()
    }
}
