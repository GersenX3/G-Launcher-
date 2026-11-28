package com.gersenx3.glauncher.widgets

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import com.gersenx3.glauncher.data.Prefs
import java.time.LocalDate

/**
 * Cuenta los pasos de hoy con el sensor de pasos del teléfono (TYPE_STEP_COUNTER).
 *
 * El sensor da el TOTAL de pasos desde que se encendió el teléfono. Para sacar
 * los de hoy guardamos una "base" la primera vez que lo leemos cada día:
 *     pasos de hoy = lectura actual - base
 *
 * Limitación: los pasos entre la medianoche y la primera vez que abres el inicio
 * ese día se cuentan para el día anterior. Como el launcher se abre muy seguido,
 * en la práctica la diferencia es pequeña.
 */
class StepTracker(private val context: Context, private val prefs: Prefs) : SensorEventListener {

    private val sensorManager = context.getSystemService(SensorManager::class.java)
    private val sensor: Sensor? = sensorManager?.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)

    /** false si el teléfono no tiene sensor de pasos. */
    val available: Boolean get() = sensor != null

    /** Pasos de hoy. Es estado de Compose: la pantalla se actualiza sola al cambiar. */
    var steps by mutableIntStateOf(0)
        private set

    private var listening = false

    /** Desde Android 10 el sensor necesita el permiso de "Actividad física". */
    fun hasPermission(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.Q ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACTIVITY_RECOGNITION) ==
            PackageManager.PERMISSION_GRANTED

    /** Empieza a escuchar el sensor (se llama en onResume). */
    fun start() {
        if (listening || sensor == null || !hasPermission()) return
        listening = sensorManager?.registerListener(this, sensor, SensorManager.SENSOR_DELAY_UI) == true
    }

    /** Deja de escuchar para no gastar batería (se llama en onPause). */
    fun stop() {
        if (!listening) return
        sensorManager?.unregisterListener(this)
        listening = false
    }

    override fun onSensorChanged(event: SensorEvent) {
        val raw = event.values.firstOrNull() ?: return
        val today = LocalDate.now().toString()

        if (prefs.stepsDay != today) {
            // Nuevo día: la lectura actual se vuelve la base
            prefs.stepsDay = today
            prefs.stepsBase = raw
        } else if (raw < prefs.stepsLastRaw) {
            // El contador bajó => el teléfono se reinició y el sensor volvió a 0.
            // Movemos la base para conservar los pasos que ya llevábamos hoy.
            val alreadyToday = prefs.stepsLastRaw - prefs.stepsBase
            prefs.stepsBase = raw - alreadyToday
        }
        prefs.stepsLastRaw = raw
        steps = (raw - prefs.stepsBase).toInt().coerceAtLeast(0)
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
}
