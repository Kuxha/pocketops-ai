package ai.pocketops.phone

import ai.pocketops.phone.voice.VoiceBridgeService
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

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestNotificationPermissionIfNeeded()
        setContentView(buildLayout())
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT < 33) return
        val granted = checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
        if (!granted) {
            ActivityCompat.requestPermissions(
                this,
                arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                REQ_NOTIF,
            )
        }
    }

    private fun buildLayout(): LinearLayout {
        val density = resources.displayMetrics.density
        val pad = (24 * density).toInt()
        val gap = (12 * density).toInt()

        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(pad, pad, pad, pad)
            layoutParams = ViewGroup.LayoutParams(MATCH_PARENT, MATCH_PARENT)

            addView(TextView(this@MainActivity).apply {
                text = getString(R.string.app_name)
                textSize = 28f
            })
            addView(TextView(this@MainActivity).apply {
                text = getString(R.string.subtitle)
                setPadding(0, gap, 0, gap * 2)
            })
            addView(Button(this@MainActivity).apply {
                text = getString(R.string.start_service)
                setOnClickListener { VoiceBridgeService.start(this@MainActivity) }
            })
            addView(Button(this@MainActivity).apply {
                text = getString(R.string.stop_service)
                setOnClickListener { VoiceBridgeService.stop(this@MainActivity) }
            })
        }
    }

    companion object {
        private const val REQ_NOTIF = 1001
        private const val MATCH_PARENT = ViewGroup.LayoutParams.MATCH_PARENT
    }
}
