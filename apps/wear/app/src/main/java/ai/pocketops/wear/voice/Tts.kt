package ai.pocketops.wear.voice

import android.content.Context
import android.speech.tts.TextToSpeech
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean

class Tts(context: Context) {

    private val ready = AtomicBoolean(false)
    private val pending = ArrayDeque<String>()
    private lateinit var engine: TextToSpeech

    init {
        engine = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                engine.language = Locale.getDefault()
                ready.set(true)
                flushPending()
            }
        }
    }

    @Synchronized
    fun speak(text: String) {
        if (text.isBlank()) return
        if (ready.get()) {
            engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, text.hashCode().toString())
        } else {
            pending.addLast(text)
        }
    }

    @Synchronized
    private fun flushPending() {
        while (pending.isNotEmpty()) {
            val t = pending.removeFirst()
            engine.speak(t, TextToSpeech.QUEUE_FLUSH, null, t.hashCode().toString())
        }
    }

    fun shutdown() {
        if (this::engine.isInitialized) {
            engine.stop()
            engine.shutdown()
        }
        ready.set(false)
    }
}
