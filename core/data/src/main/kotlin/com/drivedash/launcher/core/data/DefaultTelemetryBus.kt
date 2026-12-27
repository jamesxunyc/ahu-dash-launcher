package com.drivedash.launcher.core.data

import android.content.Context
import com.drivedash.launcher.core.contracts.CompassTelemetry
import com.drivedash.launcher.core.contracts.GpsFixState
import com.drivedash.launcher.core.contracts.GpsStatusTelemetry
import com.drivedash.launcher.core.contracts.MotionDynamicsTelemetry
import com.drivedash.launcher.core.contracts.Obd2ConnectionState
import com.drivedash.launcher.core.contracts.Obd2Telemetry
import com.drivedash.launcher.core.contracts.SpeedTelemetry
import com.drivedash.launcher.core.contracts.TelemetryBus
import com.drivedash.launcher.core.contracts.TelemetryOrigin
import com.drivedash.launcher.core.contracts.TelemetrySnapshot
import com.drivedash.launcher.core.contracts.TripSlot
import kotlin.math.abs
import kotlin.math.max
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Default [TelemetryBus] coordinating real GPS/compass, the built-in Driving Simulator,
 * persistent trip tracking, Open-Meteo weather updates, and future OBD2 feeds.
 */
class DefaultTelemetryBus(
  context: Context,
  private val settingsRepository: SettingsRepository,
  private val weatherRepository: WeatherRepository,
  private val scope: CoroutineScope,
) : TelemetryBus {
  private val tripEngine = TripTrackerEngine().apply {
    restore(settingsRepository.loadTripTelemetry())
  }
  private val driveSessionEngine = DriveSessionEngine(
    initialThresholdMinutes = settingsRepository.loadFatigueThresholdMinutes(),
  )

  private val _snapshot = MutableStateFlow(
    TelemetrySnapshot(
      trip = tripEngine.currentState(),
      driveSession = driveSessionEngine.currentState(),
      weather = weatherRepository.weather.value,
      obd2 = Obd2Telemetry(connectionState = Obd2ConnectionState.READY_STUB),
      demoModeEnabled = settingsRepository.settings.value.demoModeEnabled,
    ),
  )
  override val snapshot: StateFlow<TelemetrySnapshot> = _snapshot.asStateFlow()

  private var sessionMaxSpeedMps: Float = 0f
  private var lastTripPersistMs: Long = 0L
  private var lastSavedCoords: Pair<Double, Double>? = settingsRepository.loadLastCoordinates()
  private var weatherJob: Job? = null
  private var started = false
  private var demoModeActive = settingsRepository.settings.value.demoModeEnabled

  private val gpsSource = GpsLocationTelemetrySource(
    context = context,
    onSample = { sample -> handleGpsSample(sample) },
    onCompassOnlyUpdate = { compass -> handleCompassOnly(compass) },
    onGpsStatusUpdate = { status -> handleGpsStatus(status) },
  )

  private val motionMonitor = MotionDynamicsMonitor(
    context = context,
    settingsRepository = settingsRepository,
    onUpdate = { motion -> handleMotionUpdate(motion) },
  )

  private val simulatorSource = SimulatedTelemetrySource(
    scope = scope,
    onTick = { tick -> handleSimulatedTick(tick) },
  )

  fun hasLocationPermission(): Boolean = gpsSource.hasLocationPermission()

  fun start() {
    if (started) return
    started = true
    motionMonitor.start()
    weatherJob = scope.launch {
      weatherRepository.weather.collect { w ->
        if (!demoModeActive || w.temperatureCelsius != null) {
          _snapshot.update { it.copy(weather = w) }
        }
      }
    }
    activateSourceForMode(settingsRepository.settings.value.demoModeEnabled)
  }

  fun stop() {
    if (!started) return
    started = false
    motionMonitor.stop()
    gpsSource.stop()
    simulatorSource.stop()
    weatherJob?.cancel()
    weatherJob = null
    settingsRepository.saveTripTelemetry(tripEngine.currentState())
  }

  fun setDemoMode(enabled: Boolean) {
    demoModeActive = enabled
    sessionMaxSpeedMps = 0f
    _snapshot.update { current ->
      current.copy(
        demoModeEnabled = enabled,
        speed = SpeedTelemetry(
          origin = if (enabled) TelemetryOrigin.SIMULATED else TelemetryOrigin.NONE,
        ),
        obd2 = if (enabled) {
          current.obd2.copy(connectionState = Obd2ConnectionState.SIMULATED)
        } else {
          Obd2Telemetry(connectionState = Obd2ConnectionState.READY_STUB)
        },
        gpsStatus = if (enabled) {
          GpsStatusTelemetry(
            fixState = GpsFixState.SIMULATED,
            hasPermission = true,
            isProviderEnabled = true,
            providerName = "SIM-GNSS",
          )
        } else {
          GpsStatusTelemetry(
            fixState = if (gpsSource.hasLocationPermission()) GpsFixState.SEARCHING else GpsFixState.NO_PERMISSION,
            hasPermission = gpsSource.hasLocationPermission(),
          )
        },
        weather = if (!enabled) weatherRepository.weather.value else current.weather,
      )
    }
    if (started) {
      activateSourceForMode(enabled)
    }
  }

  fun onLocationPermissionChanged() {
    if (started && !demoModeActive) {
      gpsSource.stop()
      gpsSource.start()
    }
  }

  fun selectTripSlot(slot: TripSlot) {
    val updated = tripEngine.selectSlot(slot)
    settingsRepository.saveTripTelemetry(updated)
    _snapshot.update { it.copy(trip = updated) }
  }

  fun resetActiveTrip() {
    val updated = tripEngine.resetActiveTrip()
    sessionMaxSpeedMps = 0f
    settingsRepository.saveTripTelemetry(updated)
    _snapshot.update {
      it.copy(
        trip = updated,
        speed = it.speed.copy(maxSpeedMps = 0f),
      )
    }
  }

  fun resetOdometer() {
    val updated = tripEngine.resetOdometer()
    settingsRepository.saveTripTelemetry(updated)
    _snapshot.update { it.copy(trip = updated) }
  }

  fun resetDriveSession() {
    val updated = driveSessionEngine.reset()
    _snapshot.update { it.copy(driveSession = updated) }
  }

  fun cycleFatigueThreshold() {
    val updated = driveSessionEngine.cycleFatigueThreshold()
    settingsRepository.saveFatigueThresholdMinutes(updated.fatigueThresholdMinutes)
    _snapshot.update { it.copy(driveSession = updated) }
  }

  fun setFatigueThresholdMinutes(minutes: Int) {
    val updated = driveSessionEngine.setFatigueThresholdMinutes(minutes)
    settingsRepository.saveFatigueThresholdMinutes(updated.fatigueThresholdMinutes)
    _snapshot.update { it.copy(driveSession = updated) }
  }

  fun calibrateInclinometer() {
    motionMonitor.calibrateZero()
  }

  fun resetPeakG() {
    motionMonitor.resetPeakG()
  }

  fun refreshWeather() {
    weatherRepository.refreshNow()
  }

  /**
   * Publishes live vehicle telemetry from a Bluetooth ELM327 OBD2 adapter into the shared bus.
   * Ignored while the built-in Driving Simulator (Demo Mode) is actively running.
   */
  fun publishExternalObd2(obd2: Obd2Telemetry) {
    if (demoModeActive) return
    _snapshot.update { it.copy(obd2 = obd2) }
  }

  private fun activateSourceForMode(demoEnabled: Boolean) {
    if (demoEnabled) {
      gpsSource.stop()
      simulatorSource.start()
    } else {
      simulatorSource.stop()
      gpsSource.start()
    }
  }

  private fun handleGpsSample(sample: GpsSample) {
    if (demoModeActive) return
    val updatedTrip = tripEngine.recordSample(
      speedMps = sample.speedMps,
      deltaDistanceMeters = sample.deltaDistanceMeters,
      deltaTimeMs = sample.deltaTimeMs,
      accuracyMeters = sample.accuracyMeters,
    )
    val updatedSession = driveSessionEngine.recordSample(
      speedMps = sample.speedMps,
      deltaTimeMs = sample.deltaTimeMs,
    )
    maybePersistTrip(sample.timestampMs)
    sessionMaxSpeedMps = max(sessionMaxSpeedMps, sample.speedMps)
    val prevCoords = lastSavedCoords
    if (prevCoords == null ||
      abs(sample.latitude - prevCoords.first) > 0.05 ||
      abs(sample.longitude - prevCoords.second) > 0.05
    ) {
      settingsRepository.saveLastCoordinates(sample.latitude, sample.longitude)
      lastSavedCoords = sample.latitude to sample.longitude
    }
    weatherRepository.onLocationAvailable(sample.latitude, sample.longitude, sample.timestampMs)

    _snapshot.update { current ->
      val compass = if (sample.bearingDegrees != null) {
        CompassTelemetry(
          bearingDegrees = sample.bearingDegrees,
          altitudeMeters = sample.altitudeMeters,
          hasHeading = true,
          sourceLabel = if (sample.speedMps >= 1.5f) "GPS" else "SENSOR",
        )
      } else {
        current.compass.copy(altitudeMeters = sample.altitudeMeters)
      }
      current.copy(
        speed = SpeedTelemetry(
          speedMps = sample.speedMps,
          maxSpeedMps = max(sessionMaxSpeedMps, updatedTrip.activeTrip.maxSpeedMps),
          accuracyMeters = sample.accuracyMeters,
          hasFix = true,
          origin = TelemetryOrigin.LIVE_GPS,
          timestampMs = sample.timestampMs,
        ),
        trip = updatedTrip,
        driveSession = updatedSession,
        compass = compass,
        latitude = sample.latitude,
        longitude = sample.longitude,
        gpsTimeBootOffsetMs = sample.gpsTimeBootOffsetMs ?: current.gpsTimeBootOffsetMs,
      )
    }
  }

  private fun handleCompassOnly(compass: CompassTelemetry) {
    if (demoModeActive) return
    _snapshot.update { current ->
      current.copy(compass = compass.copy(altitudeMeters = current.compass.altitudeMeters))
    }
  }

  private fun handleGpsStatus(status: GpsStatusTelemetry) {
    if (demoModeActive) return
    _snapshot.update { current ->
      current.copy(gpsStatus = status)
    }
  }

  private fun handleMotionUpdate(motion: MotionDynamicsTelemetry) {
    if (demoModeActive) return
    _snapshot.update { current ->
      current.copy(motion = motion)
    }
  }

  private fun handleSimulatedTick(tick: SimulatedTick) {
    if (!demoModeActive) return
    val updatedTrip = tripEngine.recordSample(
      speedMps = tick.speedMps,
      deltaDistanceMeters = tick.deltaDistanceMeters,
      deltaTimeMs = tick.deltaTimeMs,
      accuracyMeters = null,
    )
    val updatedSession = driveSessionEngine.recordSample(
      speedMps = tick.speedMps,
      deltaTimeMs = tick.deltaTimeMs,
    )
    maybePersistTrip(tick.timestampMs)
    sessionMaxSpeedMps = max(sessionMaxSpeedMps, tick.speedMps)

    _snapshot.update { current ->
      val weather = if (current.weather.temperatureCelsius == null || current.weather.isSimulated) {
        tick.sampleWeather
      } else {
        current.weather
      }
      current.copy(
        speed = SpeedTelemetry(
          speedMps = tick.speedMps,
          maxSpeedMps = max(sessionMaxSpeedMps, updatedTrip.activeTrip.maxSpeedMps),
          accuracyMeters = null,
          hasFix = true,
          origin = TelemetryOrigin.SIMULATED,
          timestampMs = tick.timestampMs,
        ),
        trip = updatedTrip,
        driveSession = updatedSession,
        compass = tick.compass,
        motion = tick.motion,
        obd2 = tick.obd2,
        gpsStatus = tick.gpsStatus,
        weather = weather,
        latitude = tick.gpsStatus.latitude,
        longitude = tick.gpsStatus.longitude,
        demoModeEnabled = true,
      )
    }
  }

  private fun maybePersistTrip(nowMs: Long) {
    if (nowMs - lastTripPersistMs >= TRIP_PERSIST_INTERVAL_MS) {
      lastTripPersistMs = nowMs
      settingsRepository.saveTripTelemetry(tripEngine.currentState())
    }
  }

  companion object {
    private const val TRIP_PERSIST_INTERVAL_MS = 10_000L
  }
}
