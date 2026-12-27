package com.drivedash.launcher.core.data

import android.location.Location
import com.drivedash.launcher.core.contracts.WeatherTelemetry
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Fetches current local weather from Open-Meteo, throttling background requests and
 * preserving the last cached result whenever the head unit is offline.
 */
class WeatherRepository(
  private val settingsRepository: SettingsRepository,
  private val scope: CoroutineScope,
) {
  private val _weather = MutableStateFlow(
    settingsRepository.loadCachedWeather() ?: WeatherTelemetry(),
  )
  val weather: StateFlow<WeatherTelemetry> = _weather.asStateFlow()

  private var lastLatitude: Double? = null
  private var lastLongitude: Double? = null
  private var lastFetchLat: Double? = null
  private var lastFetchLon: Double? = null
  private var lastFetchTimeMs: Long = 0L

  fun onLocationAvailable(latitude: Double, longitude: Double, nowMs: Long = System.currentTimeMillis()) {
    lastLatitude = latitude
    lastLongitude = longitude

    val timeElapsed = nowMs - lastFetchTimeMs
    val movedEnough = hasMovedMoreThan(lastFetchLat, lastFetchLon, latitude, longitude, MIN_REFETCH_DISTANCE_METERS)
    if (lastFetchTimeMs == 0L || timeElapsed >= REFETCH_INTERVAL_MS || movedEnough) {
      fetch(latitude, longitude, nowMs)
    }
  }

  fun refreshNow(nowMs: Long = System.currentTimeMillis()) {
    val lat = lastLatitude
    val lon = lastLongitude
    if (lat != null && lon != null) {
      fetch(lat, lon, nowMs)
    } else {
      _weather.value = _weather.value.copy(
        errorMessage = "Waiting for GPS location",
        isLoading = false,
      )
    }
  }

  private fun fetch(latitude: Double, longitude: Double, nowMs: Long) {
    if (_weather.value.isLoading) return
    _weather.value = _weather.value.copy(isLoading = true, errorMessage = null)

    scope.launch {
      val result = OpenMeteoClient.fetchCurrentWeather(latitude, longitude, nowMs)
      result.onSuccess { fresh ->
        lastFetchTimeMs = nowMs
        lastFetchLat = latitude
        lastFetchLon = longitude
        settingsRepository.saveCachedWeather(fresh)
        _weather.value = fresh
      }.onFailure { err ->
        val cached = settingsRepository.loadCachedWeather() ?: _weather.value
        _weather.value = cached.copy(
          isCached = cached.temperatureCelsius != null,
          isLoading = false,
          errorMessage = if (cached.temperatureCelsius != null) "Offline — showing cached" else (err.message ?: "Weather unavailable"),
        )
      }
    }
  }

  private fun hasMovedMoreThan(
    prevLat: Double?,
    prevLon: Double?,
    newLat: Double,
    newLon: Double,
    thresholdMeters: Float,
  ): Boolean {
    if (prevLat == null || prevLon == null) return true
    val results = FloatArray(1)
    Location.distanceBetween(prevLat, prevLon, newLat, newLon, results)
    return results[0] >= thresholdMeters
  }

  companion object {
    const val REFETCH_INTERVAL_MS = 15L * 60L * 1000L
    const val MIN_REFETCH_DISTANCE_METERS = 5_000f
  }
}
