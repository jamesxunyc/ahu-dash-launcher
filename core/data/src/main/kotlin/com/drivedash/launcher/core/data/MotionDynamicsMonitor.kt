package com.drivedash.launcher.core.data

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import com.drivedash.launcher.core.contracts.MotionDynamicsTelemetry
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.max
import kotlin.math.sqrt

/**
 * Pure Kotlin low-pass filter separating gravity (for pitch/roll inclinometer) from
 * linear acceleration (for lateral/longitudinal G-force and peak G tracking).
 */
class MotionDynamicsFilter(
  initialZeroPitchDeg: Float = 0f,
  initialZeroRollDeg: Float = 0f,
  private val alpha: Float = 0.85f,
) {
  private var hasSample = false
  private var gravX = 0f
  private var gravY = 0f
  private var gravZ = 0f
  private var rawPitchDeg = 0f
  private var rawRollDeg = 0f
  private var zeroPitchDeg = initialZeroPitchDeg
  private var zeroRollDeg = initialZeroRollDeg
  private var peakG = 0f
  private var lastState = MotionDynamicsTelemetry()

  fun update(ax: Float, ay: Float, az: Float): MotionDynamicsTelemetry {
    if (!hasSample) {
      hasSample = true
      gravX = ax
      gravY = ay
      gravZ = az
    } else {
      gravX = alpha * gravX + (1f - alpha) * ax
      gravY = alpha * gravY + (1f - alpha) * ay
      gravZ = alpha * gravZ + (1f - alpha) * az
    }

    val linX = ax - gravX
    val linY = ay - gravY
    val linZ = az - gravZ

    // Landscape automotive mounting assumption: Y = lateral tilt, Z/X = pitch forward/back.
    rawPitchDeg = Math.toDegrees(atan2(gravZ.toDouble(), sqrt((gravX * gravX + gravY * gravY).toDouble()))).toFloat()
    rawRollDeg = Math.toDegrees(atan2(gravY.toDouble(), gravX.toDouble())).toFloat()

    // Normalize roll around 0° when horizontal
    if (rawRollDeg > 90f) rawRollDeg -= 180f
    if (rawRollDeg < -90f) rawRollDeg += 180f

    val pitch = (rawPitchDeg - zeroPitchDeg).coerceIn(-60f, 60f)
    val roll = (rawRollDeg - zeroRollDeg).coerceIn(-60f, 60f)
    val lateralG = (linY / GRAVITY_MPS2).coerceIn(-2f, 2f)
    val longitudinalG = (linZ / GRAVITY_MPS2).coerceIn(-2f, 2f)
    val combinedG = sqrt(lateralG * lateralG + longitudinalG * longitudinalG)
    peakG = max(peakG, combinedG)

    lastState = MotionDynamicsTelemetry(
      pitchDegrees = pitch,
      rollDegrees = roll,
      lateralG = lateralG,
      longitudinalG = longitudinalG,
      peakG = peakG,
      hasSensor = true,
      isSimulated = false,
    )
    return lastState
  }

  fun calibrateZero(): Pair<Float, Float> {
    zeroPitchDeg = rawPitchDeg
    zeroRollDeg = rawRollDeg
    lastState = lastState.copy(pitchDegrees = 0f, rollDegrees = 0f)
    return zeroPitchDeg to zeroRollDeg
  }

  fun resetPeakG(): MotionDynamicsTelemetry {
    peakG = 0f
    lastState = lastState.copy(peakG = 0f)
    return lastState
  }

  fun currentState(): MotionDynamicsTelemetry = lastState

  companion object {
    const val GRAVITY_MPS2 = 9.80665f
    private const val RAD_TO_DEG = (180.0 / PI).toFloat()
  }
}

/**
 * Hardware accelerometer listener producing real-time pitch, roll, and G-force telemetry.
 */
class MotionDynamicsMonitor(
  context: Context,
  private val settingsRepository: SettingsRepository,
  private val onUpdate: (MotionDynamicsTelemetry) -> Unit,
) {
  private val sensorManager = context.applicationContext.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
  private val accelerometer: Sensor? = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
  private val filter = MotionDynamicsFilter(
    initialZeroPitchDeg = settingsRepository.loadInclinometerZeroPitch(),
    initialZeroRollDeg = settingsRepository.loadInclinometerZeroRoll(),
  )
  private var registered = false

  private val listener = object : SensorEventListener {
    override fun onSensorChanged(event: SensorEvent?) {
      if (event?.sensor?.type != Sensor.TYPE_ACCELEROMETER) return
      val values = event.values
      if (values.size < 3) return
      onUpdate(filter.update(values[0], values[1], values[2]))
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
  }

  fun hasSensor(): Boolean = accelerometer != null

  fun start() {
    if (registered) return
    val sensor = accelerometer
    if (sensor == null) {
      onUpdate(MotionDynamicsTelemetry(hasSensor = false))
      return
    }
    registered = sensorManager?.registerListener(
      listener,
      sensor,
      SensorManager.SENSOR_DELAY_UI,
    ) ?: false
  }

  fun stop() {
    if (!registered) return
    sensorManager?.unregisterListener(listener)
    registered = false
  }

  fun calibrateZero() {
    val (pitch, roll) = filter.calibrateZero()
    settingsRepository.saveInclinometerZero(pitch, roll)
    onUpdate(filter.currentState())
  }

  fun resetPeakG() {
    onUpdate(filter.resetPeakG())
  }
}
