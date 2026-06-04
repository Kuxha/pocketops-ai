package ai.pocketops.wear

import ai.pocketops.wear.voice.PhoneBridge
import ai.pocketops.wear.voice.SpeechCapture
import ai.pocketops.wear.voice.Telemetry
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.ComponentActivity
import androidx.core.app.ActivityCompat
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private lateinit var bridge: PhoneBridge
    private lateinit var telemetry: Telemetry
    private lateinit var speech: SpeechCapture
    private lateinit var status: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestRuntimePermissions()

        bridge = PhoneBridge(this)
        telemetry = Telemetry(this).also { it.start() }
        speech = SpeechCapture(
            context = this,
            onResult = ::dispatch,
            onError = ::setStatus,
        )

        setContentView(buildLayout())

        val app = application as PocketOpsApp
        lifecycleScope.launch {
            app.statusFlow.collectLatest { setStatus(it) }
        }
    }

    private fun dispatch(transcript: String) {
        setStatus(getString(R.string.status_sending))
        lifecycleScope.launch {
            val ok = bridge.sendTranscript(transcript, telemetry.snapshot())
            if (!ok) setStatus("phone-unreachable")
        }
    }

    private fun setStatus(text: String) {
        status.text = text
    }

    override fun onDestroy() {
        telemetry.stop()
        speech.destroy()
        super.onDestroy()
    }

    private fun requestRuntimePermissions() {
        val needed = mutableListOf<String>()
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) !=
            PackageManager.PERMISSION_GRANTED) {
            needed += Manifest.permission.RECORD_AUDIO
        }
        if (checkSelfPermission(Manifest.permission.BODY_SENSORS) !=
            PackageManager.PERMISSION_GRANTED) {
            needed += Manifest.permission.BODY_SENSORS
        }
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED) {
            needed += Manifest.permission.POST_NOTIFICATIONS
        }
        if (needed.isNotEmpty()) {
            ActivityCompat.requestPermissions(this, needed.toTypedArray(), REQ_PERMS)
        }
    }

    private fun buildLayout(): LinearLayout {
        val density = resources.displayMetrics.density
        val pad = (16 * density).toInt()
        val gap = (8 * density).toInt()

        status = TextView(this).apply {
            text = getString(R.string.status_idle)
            gravity = Gravity.CENTER
        }

        val button = Button(this).apply {
            text = getString(R.string.tap_to_talk)
            setOnClickListener {
                setStatus(getString(R.string.status_listening))
                speech.start()
            }
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT,
            ).also { it.topMargin = gap }
        }

        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(pad, pad, pad, pad)
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            )
            addView(status)
            addView(button)
        }
    }

    companion object {
        private const val REQ_PERMS = 2001
    }
}
