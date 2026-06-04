package ai.pocketops.wear.voice

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import java.util.concurrent.atomic.AtomicReference

class Telemetry(context: Context) : SensorEventListener {

    private val sm = context.getSystemService(SensorManager::class.java)
    private val hrSensor: Sensor? = sm?.getDefaultSensor(Sensor.TYPE_HEART_RATE)
    private val lastBpm = AtomicReference<Int?>(null)

    fun start() {
        hrSensor?.let {
            sm?.registerListener(this, it, SensorManager.SENSOR_DELAY_NORMAL)
        }
    }

    fun stop() {
        sm?.unregisterListener(this)
    }

    fun snapshot(): JsonObject = buildJsonObject {
        lastBpm.get()?.let { put("heart_rate", JsonPrimitive(it)) }
    }

    override fun onSensorChanged(event: SensorEvent) {
        if (event.sensor.type == Sensor.TYPE_HEART_RATE) {
            val v = event.values.firstOrNull()?.toInt()
            if (v != null && v > 0) lastBpm.set(v)
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
}
