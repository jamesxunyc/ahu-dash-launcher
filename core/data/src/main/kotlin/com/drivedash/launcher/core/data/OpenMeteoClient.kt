package com.drivedash.launcher.core.data

import com.drivedash.launcher.core.contracts.WeatherTelemetry
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

/**
 * Keyless Open-Meteo HTTP client. Requires only current latitude/longitude and performs
 * zero map or routing lookups.
 */
object OpenMeteoClient {
  private const val CONNECT_TIMEOUT_MS = 8_000
  private const val READ_TIMEOUT_MS = 8_000

  fun buildUrl(latitude: Double, longitude: Double): String {
    val lat = String.format(Locale.US, "%.4f", latitude)
    val lon = String.format(Locale.US, "%.4f", longitude)
    return "https://api.open-meteo.com/v1/forecast" +
      "?latitude=$lat&longitude=$lon" +
      "&current=temperature_2m,apparent_temperature,relative_humidity_2m,weather_code,wind_speed_10m,is_day" +
      "&wind_speed_unit=ms&timezone=auto"
  }

  fun parseOpenMeteoJson(jsonString: String, fetchedAtMs: Long): WeatherTelemetry {
    val root = JSONObject(jsonString)
    val current = root.getJSONObject("current")
    val temperature = current.getDouble("temperature_2m")
    val feelsLike = current.optDouble("apparent_temperature", temperature)
    val humidity = if (current.has("relative_humidity_2m") && !current.isNull("relative_humidity_2m")) {
      current.getInt("relative_humidity_2m")
    } else {
      null
    }
    val windSpeed = if (current.has("wind_speed_10m") && !current.isNull("wind_speed_10m")) {
      current.getDouble("wind_speed_10m").toFloat()
    } else {
      null
    }
    val code = current.optInt("weather_code", -1)
    val isDay = current.optInt("is_day", 1) == 1
    val (condition, label) = WeatherCodeMapper.map(code)

    return WeatherTelemetry(
      temperatureCelsius = temperature,
      feelsLikeCelsius = feelsLike,
      windSpeedMps = windSpeed,
      humidityPercent = humidity,
      condition = condition,
      conditionLabel = label,
      isDay = isDay,
      updatedAtMs = fetchedAtMs,
      isCached = false,
      isSimulated = false,
      isLoading = false,
      errorMessage = null,
    )
  }

  suspend fun fetchCurrentWeather(
    latitude: Double,
    longitude: Double,
    nowMs: Long = System.currentTimeMillis(),
  ): Result<WeatherTelemetry> = withContext(Dispatchers.IO) {
    var connection: HttpURLConnection? = null
    try {
      val url = URL(buildUrl(latitude, longitude))
      connection = (url.openConnection() as HttpURLConnection).apply {
        requestMethod = "GET"
        connectTimeout = CONNECT_TIMEOUT_MS
        readTimeout = READ_TIMEOUT_MS
        setRequestProperty("Accept", "application/json")
      }
      val statusCode = connection.responseCode
      if (statusCode !in 200..299) {
        return@withContext Result.failure(IllegalStateException("Weather HTTP $statusCode"))
      }
      val body = BufferedReader(InputStreamReader(connection.inputStream)).use { it.readText() }
      Result.success(parseOpenMeteoJson(body, nowMs))
    } catch (t: Throwable) {
      Result.failure(t)
    } finally {
      connection?.disconnect()
    }
  }
}
