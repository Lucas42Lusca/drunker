package com.example.drunker.device

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlin.math.atan2

/** Lê o acelerómetro e calcula quanto o telemóvel está inclinado (o nosso "nível de bolha"). */
class TiltSensor(context: Context) {

    private val manager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val accelerometer: Sensor? = manager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

    val isAvailable: Boolean get() = accelerometer != null

    /**
     * Ângulo em graus entre o telemóvel (em pé) e a vertical: 0 = direitinho.
     * O sensor só está ligado enquanto alguém está a "ouvir" este Flow.
     */
    fun tiltDegrees(): Flow<Float> {
        val sensor = accelerometer ?: return emptyFlow()
        return callbackFlow {
            val listener = object : SensorEventListener {
                override fun onSensorChanged(event: SensorEvent) {
                    val x = event.values[0]
                    val y = event.values[1]
                    val degrees = Math.toDegrees(atan2(x.toDouble(), y.toDouble())).toFloat()
                    trySend(degrees)
                }

                override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
            }
            manager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
            awaitClose { manager.unregisterListener(listener) }   // desliga o sensor
        }
    }
}
