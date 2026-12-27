package com.drivedash.launcher.core.data

import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.location.GnssStatus
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import androidx.core.content.ContextCompat
import com.drivedash.launcher.core.contracts.CompassTelemetry
import com.drivedash.launcher.core.contracts.CompassUtils
import com.drivedash.launcher.core.contracts.GpsFixState
import com.drivedash.launcher.core.contracts.GpsStatusTelemetry
import com.drivedash.launcher.core.contracts.TelemetrySource
import kotlin.math.abs
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class GpsSample(
  val speedMps: Float,
  val deltaDistanceMeters: Double,
  val deltaTimeMs: Long,
  val accuracyMeters: Float?,
  val speedAccuracyMps: Float?,
  val bearingDegrees: Float?,
  val altitudeMeters: Double?,
  val providerName: String,
  val latitude: Double,
  val longitude: Double,
  val timestampMs: Long,
  val gpsTimeBootOffsetMs: Long? = null,
)

/**
 * Hardware GPS, GNSS satellite status, & rotation-vector compass source.
 * Uses location strictly for speed, heading, altitude, trip distance, GPS diagnostics, and local weather lookup.
 */
class GpsLocationTelemetrySource(
  private val context: Context,
  private val onSample: (GpsSample) -> Unit,
  private val onCompassOnlyUpdate: (CompassTelemetry) -> Unit,
  private val onGpsStatusUpdate: (GpsStatusTelemetry) -> Unit = {},
) : TelemetrySource {
  override val id: String = "gps_location"
  override val displayName: String = "Device GPS & Compass"

  private val _isRunning = MutableStateFlow(false)
  override val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()

  private val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
  private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
  private val rotationSensor: Sensor? = sensorManager?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)

  private var previousLocation: Location? = null
  private var lastSpeedMps: Float = 0f
  private var lastAltitudeMeters: Double? = null
  private var lastSensorHeading: Float? = null
  private var lastSatellitesInView: Int? = null
  private var lastSatellitesUsed: Int? = null
  private var lastStatus = GpsStatusTelemetry()
  private var gnssRegistered = false

  private val rotationMatrix = FloatArray(9)
  private val orientationAngles = FloatArray(3)

  private val gnssCallback = object : GnssStatus.Callback() {
    override fun onSatelliteStatusChanged(status: GnssStatus) {
      val inView = status.satelliteCount
      var used = 0
      for (i in 0 until inView) {
        if (status.usedInFix(i)) used++
      }
      lastSatellitesInView = inView
      lastSatellitesUsed = used
      lastStatus = lastStatus.copy(
        satellitesInView = inView,
        satellitesUsed = used,
      )
      onGpsStatusUpdate(lastStatus)
    }

    override fun onStarted() {
      if (lastStatus.fixState != GpsFixState.LOCKED) {
        lastStatus = lastStatus.copy(
          fixState = GpsFixState.SEARCHING,
          isProviderEnabled = true,
        )
        onGpsStatusUpdate(lastStatus)
      }
    }

    override fun onStopped() {
      val enabled = isAnyProviderEnabled()
      if (!enabled) {
        lastStatus = lastStatus.copy(
          fixState = GpsFixState.DISABLED,
          isProviderEnabled = false,
        )
        onGpsStatusUpdate(lastStatus)
      }
    }
  }

  private val locationListener = object : LocationListener {
    override fun onLocationChanged(location: Location) {
      val nowMs = if (location.time > 0L) location.time else System.currentTimeMillis()
      val prev = previousLocation
      val deltaTimeMs = if (prev != null) {
        val prevTime = if (prev.time > 0L) prev.time else nowMs
        (nowMs - prevTime).coerceAtLeast(0L)
      } else {
        0L
      }
      val deltaDistance = if (prev != null) prev.distanceTo(location).toDouble() else 0.0

      val speedMps = if (location.hasSpeed()) {
        location.speed.coerceAtLeast(0f)
      } else if (deltaTimeMs > 250L && deltaDistance > 0.0) {
        (deltaDistance / (deltaTimeMs / 1000.0)).toFloat()
      } else {
        0f
      }

      lastSpeedMps = speedMps
      val altitude = if (location.hasAltitude()) location.altitude else lastAltitudeMeters
      lastAltitudeMeters = altitude

      val bearing = when {
        location.hasBearing() && speedMps >= MOVING_BEARING_THRESHOLD_MPS ->
          CompassUtils.normalizeDegrees(location.bearing)
        lastSensorHeading != null -> lastSensorHeading
        location.hasBearing() -> CompassUtils.normalizeDegrees(location.bearing)
        else -> null
      }

      val accuracy = if (location.hasAccuracy()) location.accuracy else null
      val speedAccuracy = if (location.hasSpeedAccuracy()) location.speedAccuracyMetersPerSecond else null
      val providerLabel = when (location.provider) {
        LocationManager.GPS_PROVIDER -> "GPS"
        LocationManager.NETWORK_PROVIDER -> "NET"
        else -> (location.provider ?: "GPS").uppercase()
      }

      previousLocation = location
      lastStatus = GpsStatusTelemetry(
        fixState = GpsFixState.LOCKED,
        hasPermission = true,
        isProviderEnabled = true,
        satellitesInView = lastSatellitesInView,
        satellitesUsed = lastSatellitesUsed,
        accuracyMeters = accuracy,
        speedAccuracyMps = speedAccuracy,
        lastFixTimestampMs = nowMs,
        providerName = providerLabel,
        latitude = location.latitude,
        longitude = location.longitude,
      )
      onGpsStatusUpdate(lastStatus)

      val nowElapsedMs = SystemClock.elapsedRealtime()
      val fixElapsedMs = (location.elapsedRealtimeNanos / 1_000_000L).let { nanosMs ->
        if (nanosMs > 0L && abs(nowElapsedMs - nanosMs) <= 15_000L) nanosMs else nowElapsedMs
      }
      val gpsTimeBootOffsetMs = if (location.provider == LocationManager.GPS_PROVIDER) {
        GpsClockSync.computeBootOffsetMs(location.time, fixElapsedMs)
      } else {
        null
      }

      onSample(
        GpsSample(
          speedMps = speedMps,
          deltaDistanceMeters = deltaDistance,
          deltaTimeMs = deltaTimeMs,
          accuracyMeters = accuracy,
          speedAccuracyMps = speedAccuracy,
          bearingDegrees = bearing,
          altitudeMeters = altitude,
          providerName = providerLabel,
          latitude = location.latitude,
          longitude = location.longitude,
          timestampMs = nowMs,
          gpsTimeBootOffsetMs = gpsTimeBootOffsetMs,
        ),
      )
    }

    @Deprecated("Deprecated in Android API 29")
    override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit

    override fun onProviderEnabled(provider: String) {
      if (lastStatus.fixState != GpsFixState.LOCKED) {
        lastStatus = lastStatus.copy(
          fixState = GpsFixState.SEARCHING,
          isProviderEnabled = true,
        )
        onGpsStatusUpdate(lastStatus)
      }
    }

    override fun onProviderDisabled(provider: String) {
      if (!isAnyProviderEnabled()) {
        lastStatus = lastStatus.copy(
          fixState = GpsFixState.DISABLED,
          isProviderEnabled = false,
        )
        onGpsStatusUpdate(lastStatus)
      }
    }
  }

  private val sensorListener = object : SensorEventListener {
    override fun onSensorChanged(event: SensorEvent) {
      if (event.sensor.type != Sensor.TYPE_ROTATION_VECTOR) return
      SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
      SensorManager.getOrientation(rotationMatrix, orientationAngles)
      val azimuthDeg = CompassUtils.normalizeDegrees(Math.toDegrees(orientationAngles[0].toDouble()).toFloat())
      lastSensorHeading = azimuthDeg

      // Prefer sensor compass heading when stationary or moving very slowly.
      if (lastSpeedMps < MOVING_BEARING_THRESHOLD_MPS) {
        onCompassOnlyUpdate(
          CompassTelemetry(
            bearingDegrees = azimuthDeg,
            altitudeMeters = lastAltitudeMeters,
            hasHeading = true,
            sourceLabel = "SENSOR",
          ),
        )
      }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
  }

  fun hasLocationPermission(): Boolean {
    val fine = ContextCompat.checkSelfPermission(
      context,
      android.Manifest.permission.ACCESS_FINE_LOCATION,
    ) == PackageManager.PERMISSION_GRANTED
    val coarse = ContextCompat.checkSelfPermission(
      context,
      android.Manifest.permission.ACCESS_COARSE_LOCATION,
    ) == PackageManager.PERMISSION_GRANTED
    return fine || coarse
  }

  fun currentStatus(): GpsStatusTelemetry = lastStatus

  private fun isGpsProviderEnabled(): Boolean =
    runCatching { locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER) }.getOrDefault(false)

  private fun isNetworkProviderEnabled(): Boolean =
    runCatching { locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER) }.getOrDefault(false)

  private fun isAnyProviderEnabled(): Boolean = isGpsProviderEnabled() || isNetworkProviderEnabled()

  @SuppressLint("MissingPermission")
  override fun start() {
    if (_isRunning.value) return
    previousLocation = null
    if (!hasLocationPermission()) {
      lastStatus = GpsStatusTelemetry(
        fixState = GpsFixState.NO_PERMISSION,
        hasPermission = false,
        isProviderEnabled = isAnyProviderEnabled(),
      )
      onGpsStatusUpdate(lastStatus)
      _isRunning.value = false
      return
    }

    var registered = false
    val gpsEnabled = isGpsProviderEnabled()
    runCatching {
      if (gpsEnabled) {
        locationManager.requestLocationUpdates(
          LocationManager.GPS_PROVIDER,
          UPDATE_INTERVAL_MS,
          0f,
          locationListener,
          Looper.getMainLooper(),
        )
        registered = true
      }
    }
    if (!registered) {
      runCatching {
        if (isNetworkProviderEnabled()) {
          locationManager.requestLocationUpdates(
            LocationManager.NETWORK_PROVIDER,
            UPDATE_INTERVAL_MS,
            0f,
            locationListener,
            Looper.getMainLooper(),
          )
          registered = true
        }
      }
    }

    if (gpsEnabled) {
      runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
          locationManager.registerGnssStatusCallback(context.mainExecutor, gnssCallback)
        } else {
          @Suppress("DEPRECATION")
          locationManager.registerGnssStatusCallback(gnssCallback, Handler(Looper.getMainLooper()))
        }
        gnssRegistered = true
      }
    }

    lastStatus = GpsStatusTelemetry(
      fixState = if (registered) GpsFixState.SEARCHING else GpsFixState.DISABLED,
      hasPermission = true,
      isProviderEnabled = registered || isAnyProviderEnabled(),
      satellitesInView = lastSatellitesInView,
      satellitesUsed = lastSatellitesUsed,
      providerName = if (gpsEnabled) "GPS" else "NET",
    )
    onGpsStatusUpdate(lastStatus)

    if (rotationSensor != null) {
      sensorManager?.registerListener(
        sensorListener,
        rotationSensor,
        SensorManager.SENSOR_DELAY_UI,
      )
    }

    _isRunning.value = registered
  }

  override fun stop() {
    runCatching { locationManager.removeUpdates(locationListener) }
    if (gnssRegistered) {
      runCatching { locationManager.unregisterGnssStatusCallback(gnssCallback) }
      gnssRegistered = false
    }
    runCatching { sensorManager?.unregisterListener(sensorListener) }
    previousLocation = null
    _isRunning.value = false
  }

  companion object {
    private const val UPDATE_INTERVAL_MS = 1_000L
    private const val MOVING_BEARING_THRESHOLD_MPS = 1.5f
  }
}
