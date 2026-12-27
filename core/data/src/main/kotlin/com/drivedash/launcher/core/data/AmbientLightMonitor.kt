package com.drivedash.launcher.core.data

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.SystemClock
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Monitors the device's ambient light sensor ([Sensor.TYPE_LIGHT]) only when the Activity is
 * started and Auto Light Sensor mode is actively selected.
 */
class AmbientLightMonitor(context: Context) {
  private val sensorManager = context.applicationContext.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
  private val lightSensor: Sensor? = sensorManager?.getDefaultSensor(Sensor.TYPE_LIGHT)
  private val hysteresis = LightSensorHysteresis()

  private val _state = MutableStateFlow(AmbientLightState(hasSensor = lightSensor != null))
  val state: StateFlow<AmbientLightState> = _state.asStateFlow()

  private var lifecycleStarted = false
  private var featureEnabled = false
  private var registered = false

  private val listener = object : SensorEventListener {
    override fun onSensorChanged(event: SensorEvent?) {
      val lux = event?.values?.firstOrNull() ?: return
      val isDark = hysteresis.update(lux = lux, nowMs = SystemClock.elapsedRealtime())
      _state.value = AmbientLightState(
        hasSensor = true,
        lux = lux,
        isDark = isDark,
      )
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
  }

  fun onActivityStart() {
    lifecycleStarted = true
    updateRegistration()
  }

  fun onActivityStop() {
    lifecycleStarted = false
    updateRegistration()
  }

  fun setEnabled(enabled: Boolean) {
    if (featureEnabled == enabled) return
    featureEnabled = enabled
    if (!enabled) {
      hysteresis.reset()
      _state.value = AmbientLightState(hasSensor = lightSensor != null)
    }
    updateRegistration()
  }

  private fun updateRegistration() {
    val shouldRegister = lifecycleStarted && featureEnabled && lightSensor != null
    if (shouldRegister && !registered) {
      registered = sensorManager?.registerListener(
        listener,
        lightSensor,
        SensorManager.SENSOR_DELAY_NORMAL,
      ) ?: false
    } else if (!shouldRegister && registered) {
      sensorManager?.unregisterListener(listener)
      registered = false
    }
  }
}
