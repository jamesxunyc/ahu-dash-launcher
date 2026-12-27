package com.drivedash.launcher.core.data

import com.drivedash.launcher.core.contracts.CompassTelemetry
import com.drivedash.launcher.core.contracts.CompassUtils
import com.drivedash.launcher.core.contracts.GpsFixState
import com.drivedash.launcher.core.contracts.GpsStatusTelemetry
import com.drivedash.launcher.core.contracts.MotionDynamicsTelemetry
import com.drivedash.launcher.core.contracts.Obd2ConnectionState
import com.drivedash.launcher.core.contracts.Obd2Telemetry
import com.drivedash.launcher.core.contracts.TelemetrySource
import com.drivedash.launcher.core.contracts.WeatherCondition
import com.drivedash.launcher.core.contracts.WeatherTelemetry
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class SimulatedTick(
  val speedMps: Float,
  val deltaDistanceMeters: Double,
  val deltaTimeMs: Long,
  val compass: CompassTelemetry,
  val motion: MotionDynamicsTelemetry,
  val obd2: Obd2Telemetry,
  val gpsStatus: GpsStatusTelemetry,
  val sampleWeather: WeatherTelemetry,
  val timestampMs: Long,
)

/**
 * Built-in Driving Simulator so the dashboard, trip tracker, compass, and future
 * OBD2 module can be tested smoothly without driving.
 */
class SimulatedTelemetrySource(
  private val scope: CoroutineScope,
  private val onTick: (SimulatedTick) -> Unit,
) : TelemetrySource {
  override val id: String = "driving_simulator"
  override val displayName: String = "Driving Simulator"

  private val _isRunning = MutableStateFlow(false)
  override val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()

  private var job: Job? = null
  private var elapsedSec = 0.0
  private var headingDeg = 315f
  private var prevSpeedMps = 0f
  private var simPeakG = 0f

  override fun start() {
    if (_isRunning.value) return
    _isRunning.value = true
    job = scope.launch {
      var lastTickMs = System.currentTimeMillis()
      while (isActive) {
        delay(TICK_INTERVAL_MS)
        val nowMs = System.currentTimeMillis()
        val dtMs = (nowMs - lastTickMs).coerceIn(100L, 1_000L)
        lastTickMs = nowMs
        val dtSec = dtMs / 1000.0
        elapsedSec += dtSec

        // Smooth driving speed curve cycling ~0 -> 38 mph -> 64 mph -> gentle slowdown.
        val speedMph = (38.0 + 26.0 * sin(elapsedSec * 0.14) + 8.0 * sin(elapsedSec * 0.37))
          .coerceIn(0.0, 82.0)
        val speedMps = (speedMph / 2.2369363).toFloat()
        val deltaDistance = speedMps * dtSec

        // Smoothly sweep compass heading along gentle highway curves.
        val turnRateDegPerSec = (6.0 * sin(elapsedSec * 0.21) + 2.5 * sin(elapsedSec * 0.07)).toFloat()
        headingDeg = CompassUtils.normalizeDegrees(headingDeg + turnRateDegPerSec * dtSec.toFloat())
        val altitudeMeters = 262.0 + 28.0 * sin(elapsedSec * 0.05)

        // Realistic simulated OBD2 RPM with automatic 6-speed gear stepping.
        val gearThresholds = floatArrayOf(12f, 24f, 38f, 52f, 66f, 200f)
        val gearIndex = gearThresholds.indexOfFirst { speedMph <= it }.coerceAtLeast(0)
        val gearLow = if (gearIndex == 0) 0.0 else gearThresholds[gearIndex - 1].toDouble()
        val gearHigh = gearThresholds[gearIndex].toDouble()
        val gearProgress = ((speedMph - gearLow) / (gearHigh - gearLow)).coerceIn(0.0, 1.0)
        val rpm = if (speedMph < 1.5) 760 else (1500 + gearProgress * 1850 + gearIndex * 90).roundToInt()
        val coolantC = (74.0 + (elapsedSec * 0.45).coerceAtMost(16.0) + 1.5 * sin(elapsedSec * 0.1))
        val throttlePct = (10.0 + 28.0 * (sin(elapsedSec * 0.14 + PI / 4.0) * 0.5 + 0.5)).toFloat()
        val engineLoadPct = (throttlePct * 1.15f).coerceIn(12f, 92f)
        val simSatsUsed = (10 + (sin(elapsedSec * 0.18) + 1.0)).roundToInt().coerceIn(9, 13)
        val simLat = 37.7749 + 0.004 * sin(elapsedSec * 0.03)
        val simLon = -122.4194 + 0.004 * sin(elapsedSec * 0.02 + 0.8)

        val simLateralG = (0.38 * sin(elapsedSec * 0.42) + 0.14 * sin(elapsedSec * 0.17)).toFloat().coerceIn(-1f, 1f)
        val accelMps2 = if (dtSec > 0.01) ((speedMps - prevSpeedMps) / dtSec).toFloat() else 0f
        prevSpeedMps = speedMps
        val simLongG = (accelMps2 / 9.80665f * 2.2f).coerceIn(-0.9f, 0.9f)
        val combinedG = sqrt(simLateralG * simLateralG + simLongG * simLongG)
        simPeakG = max(simPeakG, combinedG)
        val simPitchDeg = (4.5 * sin(elapsedSec * 0.11)).toFloat()
        val simRollDeg = (3.8 * sin(elapsedSec * 0.23)).toFloat()

        onTick(
          SimulatedTick(
            speedMps = speedMps,
            deltaDistanceMeters = deltaDistance,
            deltaTimeMs = dtMs,
            compass = CompassTelemetry(
              bearingDegrees = headingDeg,
              altitudeMeters = altitudeMeters,
              hasHeading = true,
              sourceLabel = "SIM",
            ),
            motion = MotionDynamicsTelemetry(
              pitchDegrees = simPitchDeg,
              rollDegrees = simRollDeg,
              lateralG = simLateralG,
              longitudinalG = simLongG,
              peakG = simPeakG,
              hasSensor = true,
              isSimulated = true,
            ),
            obd2 = Obd2Telemetry(
              connectionState = Obd2ConnectionState.SIMULATED,
              rpm = rpm,
              coolantTempCelsius = coolantC,
              batteryVoltage = 14.1f,
              throttlePercent = throttlePct,
              fuelLevelPercent = 74f,
              engineLoadPercent = engineLoadPct,
            ),
            gpsStatus = GpsStatusTelemetry(
              fixState = GpsFixState.SIMULATED,
              hasPermission = true,
              isProviderEnabled = true,
              satellitesInView = 14,
              satellitesUsed = simSatsUsed,
              accuracyMeters = (3.0 + 0.8 * sin(elapsedSec * 0.25)).toFloat(),
              speedAccuracyMps = 0.2f,
              lastFixTimestampMs = nowMs,
              providerName = "SIM-GNSS",
              latitude = simLat,
              longitude = simLon,
            ),
            sampleWeather = WeatherTelemetry(
              temperatureCelsius = 22.2,
              feelsLikeCelsius = 21.8,
              windSpeedMps = 3.6f,
              humidityPercent = 48,
              condition = WeatherCondition.PARTLY_CLOUDY,
              conditionLabel = "Partly cloudy",
              isDay = true,
              updatedAtMs = nowMs,
              isCached = false,
              isSimulated = true,
              isLoading = false,
              errorMessage = null,
            ),
            timestampMs = nowMs,
          ),
        )
      }
    }
  }

  override fun stop() {
    job?.cancel()
    job = null
    _isRunning.value = false
  }

  companion object {
    private const val TICK_INTERVAL_MS = 250L
  }
}
