package com.drivedash.launcher.core.contracts

import kotlin.math.roundToInt

enum class TelemetryOrigin {
  LIVE_GPS,
  SIMULATED,
  NONE,
}

data class SpeedTelemetry(
  val speedMps: Float = 0f,
  val maxSpeedMps: Float = 0f,
  val accuracyMeters: Float? = null,
  val hasFix: Boolean = false,
  val origin: TelemetryOrigin = TelemetryOrigin.NONE,
  val timestampMs: Long = 0L,
)

enum class TripSlot {
  TRIP_A,
  TRIP_B,
}

data class TripMetrics(
  val distanceMeters: Double = 0.0,
  val elapsedMovingMs: Long = 0L,
  val maxSpeedMps: Float = 0f,
) {
  val averageSpeedMps: Float
    get() {
      val seconds = elapsedMovingMs / 1000.0
      return if (seconds > 0.5) (distanceMeters / seconds).toFloat() else 0f
    }
}

data class TripTelemetry(
  val activeSlot: TripSlot = TripSlot.TRIP_A,
  val tripA: TripMetrics = TripMetrics(),
  val tripB: TripMetrics = TripMetrics(),
  val odometerMeters: Double = 0.0,
) {
  val activeTrip: TripMetrics
    get() = when (activeSlot) {
      TripSlot.TRIP_A -> tripA
      TripSlot.TRIP_B -> tripB
    }
}

enum class CompassStyle(val label: String) {
  ROUND("Round Compass"),
  TAPE("Horizontal Tape"),
}

data class CompassTelemetry(
  val bearingDegrees: Float = 0f,
  val altitudeMeters: Double? = null,
  val hasHeading: Boolean = false,
  val sourceLabel: String = "NONE",
)

object CompassUtils {
  private val CARDINALS = arrayOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")

  fun normalizeDegrees(degrees: Float): Float {
    val mod = degrees % 360f
    return if (mod < 0f) mod + 360f else mod
  }

  fun cardinalDirection(degrees: Float): String {
    val normalized = normalizeDegrees(degrees)
    val index = ((normalized + 22.5f) / 45f).toInt() % 8
    return CARDINALS[index]
  }

  fun formatDegrees(degrees: Float): String {
    val rounded = normalizeDegrees(degrees).roundToInt() % 360
    return "${rounded}°"
  }

  fun shortestAngleDelta(fromDegrees: Float, toDegrees: Float): Float {
    return ((toDegrees - fromDegrees + 540f) % 360f + 360f) % 360f - 180f
  }

  fun accumulateShortestAngle(currentContinuousDegrees: Float, targetDegrees: Float): Float {
    return currentContinuousDegrees + shortestAngleDelta(currentContinuousDegrees, targetDegrees)
  }
}

enum class WeatherCondition {
  CLEAR,
  PARTLY_CLOUDY,
  CLOUDY,
  FOG,
  DRIZZLE,
  RAIN,
  SNOW,
  THUNDERSTORM,
  UNKNOWN,
}

data class WeatherTelemetry(
  val temperatureCelsius: Double? = null,
  val feelsLikeCelsius: Double? = null,
  val windSpeedMps: Float? = null,
  val humidityPercent: Int? = null,
  val condition: WeatherCondition = WeatherCondition.UNKNOWN,
  val conditionLabel: String = "No data",
  val isDay: Boolean = true,
  val updatedAtMs: Long? = null,
  val isCached: Boolean = false,
  val isSimulated: Boolean = false,
  val isLoading: Boolean = false,
  val errorMessage: String? = null,
)

enum class Obd2ConnectionState {
  DISCONNECTED,
  READY_STUB,
  SIMULATED,
  CONNECTING,
  CONNECTED,
}

data class Obd2Telemetry(
  val connectionState: Obd2ConnectionState = Obd2ConnectionState.READY_STUB,
  val rpm: Int? = null,
  val vehicleSpeedMps: Float? = null,
  val coolantTempCelsius: Double? = null,
  val batteryVoltage: Float? = null,
  val throttlePercent: Float? = null,
  val fuelLevelPercent: Float? = null,
  val engineLoadPercent: Float? = null,
  val dtcs: List<String> = emptyList(),
  val connectedDeviceName: String? = null,
  val statusMessage: String? = null,
)

enum class GpsFixState {
  NO_PERMISSION,
  DISABLED,
  SEARCHING,
  LOCKED,
  SIMULATED,
}

data class GpsStatusTelemetry(
  val fixState: GpsFixState = GpsFixState.NO_PERMISSION,
  val hasPermission: Boolean = false,
  val isProviderEnabled: Boolean = false,
  val satellitesInView: Int? = null,
  val satellitesUsed: Int? = null,
  val accuracyMeters: Float? = null,
  val speedAccuracyMps: Float? = null,
  val lastFixTimestampMs: Long? = null,
  val providerName: String = "GPS",
  val latitude: Double? = null,
  val longitude: Double? = null,
)

data class TelemetrySnapshot(
  val speed: SpeedTelemetry = SpeedTelemetry(),
  val trip: TripTelemetry = TripTelemetry(),
  val compass: CompassTelemetry = CompassTelemetry(),
  val weather: WeatherTelemetry = WeatherTelemetry(),
  val obd2: Obd2Telemetry = Obd2Telemetry(),
  val gpsStatus: GpsStatusTelemetry = GpsStatusTelemetry(),
  val latitude: Double? = null,
  val longitude: Double? = null,
  val gpsTimeBootOffsetMs: Long? = null,
  val demoModeEnabled: Boolean = false,
)
