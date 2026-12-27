package com.drivedash.launcher.core.data

import com.drivedash.launcher.core.contracts.AutoThemeTrigger
import com.drivedash.launcher.core.contracts.ThemeMode
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlin.math.PI
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.tan

data class SolarTimes(
  val isDay: Boolean,
  val elevationDeg: Double,
  val sunriseMinutesLocal: Int?,
  val sunsetMinutesLocal: Int?,
)

/**
 * Offline NOAA solar elevation and sunrise/sunset calculator.
 * Uses only date/time, timezone offset, and latitude/longitude — zero network or maps.
 */
object SolarCalculator {
  private const val SUNRISE_ZENITH_DEG = 90.833
  private const val DAY_ELEVATION_THRESHOLD_DEG = -0.833

  fun evaluate(
    latitudeDeg: Double,
    longitudeDeg: Double,
    epochMillis: Long,
    timeZone: TimeZone = TimeZone.getDefault(),
  ): SolarTimes {
    val calendar = Calendar.getInstance(timeZone).apply { timeInMillis = epochMillis }
    val utcOffsetHours = timeZone.getOffset(epochMillis) / 3_600_000.0
    val localMinutes = calendar.get(Calendar.HOUR_OF_DAY) * 60.0 +
      calendar.get(Calendar.MINUTE) +
      calendar.get(Calendar.SECOND) / 60.0

    val julianDay = (epochMillis / 86_400_000.0) + 2_440_587.5
    val julianCentury = (julianDay - 2_451_545.0) / 36_525.0

    val geomMeanLongSunDeg = wrapDegrees(
      280.46646 + julianCentury * (36_000.76983 + julianCentury * 0.0003032),
    )
    val geomMeanAnomSunDeg = 357.52911 + julianCentury * (35_999.05029 - 0.0001537 * julianCentury)
    val geomMeanAnomRad = toRadians(geomMeanAnomSunDeg)

    val eccentEarthOrbit = 0.016708634 -
      julianCentury * (0.000042037 + 0.0000001267 * julianCentury)

    val sunEqOfCtr = sin(geomMeanAnomRad) * (1.914602 - julianCentury * (0.004817 + 0.000014 * julianCentury)) +
      sin(2.0 * geomMeanAnomRad) * (0.019993 - 0.000101 * julianCentury) +
      sin(3.0 * geomMeanAnomRad) * 0.000289

    val sunTrueLongDeg = geomMeanLongSunDeg + sunEqOfCtr
    val sunAppLongDeg = sunTrueLongDeg - 0.00569 -
      0.00478 * sin(toRadians(125.04 - 1934.136 * julianCentury))

    val meanObliqEcliptic = 23.0 + (
      26.0 + (21.448 - julianCentury * (46.815 + julianCentury * (0.00059 - julianCentury * 0.001813))) / 60.0
      ) / 60.0
    val obliqCorrDeg = meanObliqEcliptic +
      0.00256 * cos(toRadians(125.04 - 1934.136 * julianCentury))
    val obliqCorrRad = toRadians(obliqCorrDeg)

    val declRad = asin(sin(obliqCorrRad) * sin(toRadians(sunAppLongDeg)))
    val y = tan(obliqCorrRad / 2.0) * tan(obliqCorrRad / 2.0)
    val geomMeanLongRad = toRadians(geomMeanLongSunDeg)

    val eqOfTimeMin = 4.0 * toDegrees(
      y * sin(2.0 * geomMeanLongRad) -
        2.0 * eccentEarthOrbit * sin(geomMeanAnomRad) +
        4.0 * eccentEarthOrbit * y * sin(geomMeanAnomRad) * cos(2.0 * geomMeanLongRad) -
        0.5 * y * y * sin(4.0 * geomMeanLongRad) -
        1.25 * eccentEarthOrbit * eccentEarthOrbit * sin(2.0 * geomMeanAnomRad),
    )

    val trueSolarTimeMin = wrapMinutes(localMinutes + eqOfTimeMin + 4.0 * longitudeDeg - 60.0 * utcOffsetHours)
    val hourAngleDeg = if (trueSolarTimeMin / 4.0 < 0.0) {
      trueSolarTimeMin / 4.0 + 180.0
    } else {
      trueSolarTimeMin / 4.0 - 180.0
    }

    val latRad = toRadians(latitudeDeg)
    val cosZenith = (
      sin(latRad) * sin(declRad) +
        cos(latRad) * cos(declRad) * cos(toRadians(hourAngleDeg))
      ).coerceIn(-1.0, 1.0)
    val elevationDeg = 90.0 - toDegrees(acos(cosZenith))

    val cosLat = cos(latRad)
    val (sunriseMinutes, sunsetMinutes) = if (kotlin.math.abs(cosLat) > 1e-6 && kotlin.math.abs(cos(declRad)) > 1e-6) {
      val cosHaSunrise = (cos(toRadians(SUNRISE_ZENITH_DEG)) / (cosLat * cos(declRad))) -
        tan(latRad) * tan(declRad)
      if (cosHaSunrise in -1.0..1.0) {
        val haSunriseDeg = toDegrees(acos(cosHaSunrise))
        val solarNoonMin = 720.0 - 4.0 * longitudeDeg - eqOfTimeMin + utcOffsetHours * 60.0
        val sunrise = wrapMinutes(solarNoonMin - haSunriseDeg * 4.0).roundToInt() % 1440
        val sunset = wrapMinutes(solarNoonMin + haSunriseDeg * 4.0).roundToInt() % 1440
        sunrise to sunset
      } else {
        null to null
      }
    } else {
      null to null
    }

    return SolarTimes(
      isDay = elevationDeg >= DAY_ELEVATION_THRESHOLD_DEG,
      elevationDeg = elevationDeg,
      sunriseMinutesLocal = sunriseMinutes,
      sunsetMinutesLocal = sunsetMinutes,
    )
  }

  fun formatMinutesOfDay(minutes: Int, use24Hour: Boolean): String {
    val normalized = ((minutes % 1440) + 1440) % 1440
    val hour24 = normalized / 60
    val minute = normalized % 60
    return if (use24Hour) {
      String.format(Locale.getDefault(), "%02d:%02d", hour24, minute)
    } else {
      val suffix = if (hour24 >= 12) "PM" else "AM"
      val hour12 = when {
        hour24 == 0 -> 12
        hour24 > 12 -> hour24 - 12
        else -> hour24
      }
      String.format(Locale.getDefault(), "%d:%02d %s", hour12, minute, suffix)
    }
  }

  private fun wrapDegrees(degrees: Double): Double {
    val mod = degrees % 360.0
    return if (mod < 0.0) mod + 360.0 else mod
  }

  private fun wrapMinutes(minutes: Double): Double {
    val mod = minutes % 1440.0
    return if (mod < 0.0) mod + 1440.0 else mod
  }

  private fun toRadians(degrees: Double): Double = degrees * PI / 180.0
  private fun toDegrees(radians: Double): Double = radians * 180.0 / PI
}

/**
 * Hysteresis + hold-time debouncer for ambient light sensors so passing under bridges,
 * trees, or streetlights never causes distracting cockpit theme flicker.
 */
class LightSensorHysteresis(
  val darkThresholdLux: Float = 35f,
  val lightThresholdLux: Float = 120f,
  val holdDurationMs: Long = 2_500L,
) {
  private var currentIsDark: Boolean? = null
  private var pendingIsDark: Boolean? = null
  private var pendingSinceMs: Long = 0L

  fun update(lux: Float, nowMs: Long): Boolean {
    val current = currentIsDark
    if (current == null) {
      val initialDark = lux < (darkThresholdLux + lightThresholdLux) / 2f
      currentIsDark = initialDark
      pendingIsDark = null
      return initialDark
    }

    val desiredDark = when {
      current && lux >= lightThresholdLux -> false
      !current && lux <= darkThresholdLux -> true
      else -> null
    }

    if (desiredDark == null) {
      pendingIsDark = null
      return current
    }

    if (pendingIsDark != desiredDark) {
      pendingIsDark = desiredDark
      pendingSinceMs = nowMs
      return current
    }

    if (nowMs - pendingSinceMs >= holdDurationMs) {
      currentIsDark = desiredDark
      pendingIsDark = null
      return desiredDark
    }

    return current
  }

  fun reset() {
    currentIsDark = null
    pendingIsDark = null
    pendingSinceMs = 0L
  }
}

data class AmbientLightState(
  val hasSensor: Boolean = false,
  val lux: Float? = null,
  val isDark: Boolean? = null,
)

data class ResolvedThemeState(
  val isDark: Boolean,
  val statusSummary: String,
)

object AutoThemeEvaluator {
  fun resolve(
    themeMode: ThemeMode,
    trigger: AutoThemeTrigger,
    isSystemDark: Boolean,
    ambientLight: AmbientLightState,
    latitude: Double?,
    longitude: Double?,
    weatherIsDay: Boolean?,
    use24HourClock: Boolean,
    nowMs: Long = System.currentTimeMillis(),
    timeZone: TimeZone = TimeZone.getDefault(),
  ): ResolvedThemeState {
    return when (themeMode) {
      ThemeMode.DARK -> ResolvedThemeState(isDark = true, statusSummary = "Manual Dark Cockpit")
      ThemeMode.LIGHT -> ResolvedThemeState(isDark = false, statusSummary = "Manual Daylight Mode")
      ThemeMode.AUTO -> when (trigger) {
        AutoThemeTrigger.SUNRISE_SUNSET -> resolveSunriseSunset(
          latitude = latitude,
          longitude = longitude,
          weatherIsDay = weatherIsDay,
          use24HourClock = use24HourClock,
          nowMs = nowMs,
          timeZone = timeZone,
        )

        AutoThemeTrigger.SYSTEM_HEADLIGHTS -> ResolvedThemeState(
          isDark = isSystemDark,
          statusSummary = "${if (isSystemDark) "Night" else "Daylight"} • Following system / headlights",
        )

        AutoThemeTrigger.LIGHT_SENSOR -> {
          val sensorDark = ambientLight.isDark
          val lux = ambientLight.lux
          when {
            !ambientLight.hasSensor -> {
              val fallback = resolveSunriseSunset(
                latitude = latitude,
                longitude = longitude,
                weatherIsDay = weatherIsDay,
                use24HourClock = use24HourClock,
                nowMs = nowMs,
                timeZone = timeZone,
              )
              val label = if (fallback.isDark) "Night" else "Daylight"
              ResolvedThemeState(
                isDark = fallback.isDark,
                statusSummary = "$label • No light sensor detected (using Sunrise/Sunset)",
              )
            }

            sensorDark != null && lux != null -> ResolvedThemeState(
              isDark = sensorDark,
              statusSummary = "${if (sensorDark) "Night" else "Daylight"} • Light sensor: ${lux.roundToInt()} lx",
            )

            else -> {
              val fallback = resolveSunriseSunset(
                latitude = latitude,
                longitude = longitude,
                weatherIsDay = weatherIsDay,
                use24HourClock = use24HourClock,
                nowMs = nowMs,
                timeZone = timeZone,
              )
              ResolvedThemeState(
                isDark = fallback.isDark,
                statusSummary = "Waiting for light sensor reading...",
              )
            }
          }
        }
      }
    }
  }

  private fun resolveSunriseSunset(
    latitude: Double?,
    longitude: Double?,
    weatherIsDay: Boolean?,
    use24HourClock: Boolean,
    nowMs: Long,
    timeZone: TimeZone,
  ): ResolvedThemeState {
    if (latitude != null && longitude != null) {
      val solar = SolarCalculator.evaluate(
        latitudeDeg = latitude,
        longitudeDeg = longitude,
        epochMillis = nowMs,
        timeZone = timeZone,
      )
      val label = if (solar.isDay) "Daylight" else "Night"
      val detail = if (solar.sunriseMinutesLocal != null && solar.sunsetMinutesLocal != null) {
        val sr = SolarCalculator.formatMinutesOfDay(solar.sunriseMinutesLocal, use24HourClock)
        val ss = SolarCalculator.formatMinutesOfDay(solar.sunsetMinutesLocal, use24HourClock)
        "Sunrise $sr • Sunset $ss"
      } else {
        "Sun ${solar.elevationDeg.roundToInt()}°"
      }
      return ResolvedThemeState(
        isDark = !solar.isDay,
        statusSummary = "$label • $detail",
      )
    }

    if (weatherIsDay != null) {
      val label = if (weatherIsDay) "Daylight" else "Night"
      return ResolvedThemeState(
        isDark = !weatherIsDay,
        statusSummary = "$label • Using weather daytime info (waiting for GPS)",
      )
    }

    val calendar = Calendar.getInstance(timeZone).apply { timeInMillis = nowMs }
    val isDay = calendar.get(Calendar.HOUR_OF_DAY) in 7..18
    val label = if (isDay) "Daylight" else "Night"
    return ResolvedThemeState(
      isDark = !isDay,
      statusSummary = "$label • Schedule fallback 7 AM – 7 PM (waiting for GPS)",
    )
  }
}
