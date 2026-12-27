package com.drivedash.launcher.core.data

import com.drivedash.launcher.core.contracts.AutoThemeTrigger
import com.drivedash.launcher.core.contracts.ThemeMode
import java.util.Calendar
import java.util.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AutoThemeEvaluatorTest {
  private fun epochForLocal(
    year: Int,
    monthZeroBased: Int,
    day: Int,
    hour: Int,
    minute: Int,
    tz: TimeZone,
  ): Long {
    return Calendar.getInstance(tz).apply {
      set(Calendar.YEAR, year)
      set(Calendar.MONTH, monthZeroBased)
      set(Calendar.DAY_OF_MONTH, day)
      set(Calendar.HOUR_OF_DAY, hour)
      set(Calendar.MINUTE, minute)
      set(Calendar.SECOND, 0)
      set(Calendar.MILLISECOND, 0)
    }.timeInMillis
  }

  @Test
  fun solarCalculator_nycSummerAndWinter_reportsDayAndNightCorrectly() {
    val nycTz = TimeZone.getTimeZone("America/New_York")
    val summerNoon = epochForLocal(2026, Calendar.JUNE, 21, 12, 30, nycTz)
    val summerMidnight = epochForLocal(2026, Calendar.JUNE, 21, 0, 30, nycTz)
    val winterNoon = epochForLocal(2026, Calendar.DECEMBER, 21, 12, 30, nycTz)
    val winterLateEvening = epochForLocal(2026, Calendar.DECEMBER, 21, 18, 30, nycTz)

    val summerNoonSolar = SolarCalculator.evaluate(40.7128, -74.0060, summerNoon, nycTz)
    val summerMidnightSolar = SolarCalculator.evaluate(40.7128, -74.0060, summerMidnight, nycTz)
    val winterNoonSolar = SolarCalculator.evaluate(40.7128, -74.0060, winterNoon, nycTz)
    val winterEveningSolar = SolarCalculator.evaluate(40.7128, -74.0060, winterLateEvening, nycTz)

    assertTrue(summerNoonSolar.isDay)
    assertFalse(summerMidnightSolar.isDay)
    assertTrue(winterNoonSolar.isDay)
    assertFalse(winterEveningSolar.isDay)

    assertNotNull(summerNoonSolar.sunriseMinutesLocal)
    assertNotNull(summerNoonSolar.sunsetMinutesLocal)
    // Summer NYC sunrise roughly 5:00-6:00 AM, sunset roughly 8:00-9:00 PM EDT
    assertTrue(summerNoonSolar.sunriseMinutesLocal!! in 290..360)
    assertTrue(summerNoonSolar.sunsetMinutesLocal!! in 1200..1260)

    // Winter NYC sunrise roughly 7:00-7:30 AM, sunset roughly 4:15-5:00 PM EST
    assertTrue(winterNoonSolar.sunriseMinutesLocal!! in 410..460)
    assertTrue(winterNoonSolar.sunsetMinutesLocal!! in 970..1030)
  }

  @Test
  fun lightSensorHysteresis_preventsFlickerAndRespectsHoldDuration() {
    val hysteresis = LightSensorHysteresis(
      darkThresholdLux = 35f,
      lightThresholdLux = 120f,
      holdDurationMs = 2_500L,
    )

    // Initial dark reading applies immediately.
    assertTrue(hysteresis.update(lux = 15f, nowMs = 0L))
    // Deadband reading keeps dark.
    assertTrue(hysteresis.update(lux = 80f, nowMs = 1_000L))
    // Brief bright spike starts timer but does not flip yet.
    assertTrue(hysteresis.update(lux = 200f, nowMs = 2_000L))
    assertTrue(hysteresis.update(lux = 210f, nowMs = 4_000L))
    // Dipping below threshold cancels pending transition.
    assertTrue(hysteresis.update(lux = 90f, nowMs = 4_200L))
    assertTrue(hysteresis.update(lux = 200f, nowMs = 5_000L))
    assertTrue(hysteresis.update(lux = 200f, nowMs = 7_000L))
    // Sustained bright reading past hold duration switches to daylight.
    assertFalse(hysteresis.update(lux = 200f, nowMs = 7_600L))
    // Going back dark also requires hold duration.
    assertFalse(hysteresis.update(lux = 10f, nowMs = 8_000L))
    assertTrue(hysteresis.update(lux = 10f, nowMs = 10_600L))
  }

  @Test
  fun evaluator_handlesAllModesAndFallbacks() {
    val utc = TimeZone.getTimeZone("UTC")
    val midday = epochForLocal(2026, Calendar.MARCH, 15, 12, 0, utc)
    val lateNight = epochForLocal(2026, Calendar.MARCH, 15, 23, 0, utc)

    // Manual modes override triggers.
    assertTrue(
      AutoThemeEvaluator.resolve(
        themeMode = ThemeMode.DARK,
        trigger = AutoThemeTrigger.SYSTEM_HEADLIGHTS,
        isSystemDark = false,
        ambientLight = AmbientLightState(hasSensor = true, lux = 500f, isDark = false),
        latitude = null,
        longitude = null,
        weatherIsDay = true,
        use24HourClock = false,
        nowMs = midday,
        timeZone = utc,
      ).isDark,
    )
    assertFalse(
      AutoThemeEvaluator.resolve(
        themeMode = ThemeMode.LIGHT,
        trigger = AutoThemeTrigger.SYSTEM_HEADLIGHTS,
        isSystemDark = true,
        ambientLight = AmbientLightState(hasSensor = true, lux = 5f, isDark = true),
        latitude = null,
        longitude = null,
        weatherIsDay = false,
        use24HourClock = false,
        nowMs = lateNight,
        timeZone = utc,
      ).isDark,
    )

    // System / Headlights mode follows Android dark theme.
    assertTrue(
      AutoThemeEvaluator.resolve(
        themeMode = ThemeMode.AUTO,
        trigger = AutoThemeTrigger.SYSTEM_HEADLIGHTS,
        isSystemDark = true,
        ambientLight = AmbientLightState(),
        latitude = null,
        longitude = null,
        weatherIsDay = true,
        use24HourClock = false,
        nowMs = midday,
        timeZone = utc,
      ).isDark,
    )
    assertFalse(
      AutoThemeEvaluator.resolve(
        themeMode = ThemeMode.AUTO,
        trigger = AutoThemeTrigger.SYSTEM_HEADLIGHTS,
        isSystemDark = false,
        ambientLight = AmbientLightState(),
        latitude = null,
        longitude = null,
        weatherIsDay = false,
        use24HourClock = false,
        nowMs = lateNight,
        timeZone = utc,
      ).isDark,
    )

    // Sunrise/Sunset fallback to 7 AM - 7 PM when GPS and weather are absent.
    assertFalse(
      AutoThemeEvaluator.resolve(
        themeMode = ThemeMode.AUTO,
        trigger = AutoThemeTrigger.SUNRISE_SUNSET,
        isSystemDark = true,
        ambientLight = AmbientLightState(),
        latitude = null,
        longitude = null,
        weatherIsDay = null,
        use24HourClock = false,
        nowMs = midday,
        timeZone = utc,
      ).isDark,
    )
    assertTrue(
      AutoThemeEvaluator.resolve(
        themeMode = ThemeMode.AUTO,
        trigger = AutoThemeTrigger.SUNRISE_SUNSET,
        isSystemDark = false,
        ambientLight = AmbientLightState(),
        latitude = null,
        longitude = null,
        weatherIsDay = null,
        use24HourClock = false,
        nowMs = lateNight,
        timeZone = utc,
      ).isDark,
    )

    // Light sensor active reading.
    val sensorResult = AutoThemeEvaluator.resolve(
      themeMode = ThemeMode.AUTO,
      trigger = AutoThemeTrigger.LIGHT_SENSOR,
      isSystemDark = false,
      ambientLight = AmbientLightState(hasSensor = true, lux = 18.4f, isDark = true),
      latitude = null,
      longitude = null,
      weatherIsDay = true,
      use24HourClock = false,
      nowMs = midday,
      timeZone = utc,
    )
    assertTrue(sensorResult.isDark)
    assertTrue(sensorResult.statusSummary.contains("18 lx"))

    // Light sensor missing hardware falls back to Sunrise/Sunset with note.
    val noSensorResult = AutoThemeEvaluator.resolve(
      themeMode = ThemeMode.AUTO,
      trigger = AutoThemeTrigger.LIGHT_SENSOR,
      isSystemDark = false,
      ambientLight = AmbientLightState(hasSensor = false),
      latitude = null,
      longitude = null,
      weatherIsDay = null,
      use24HourClock = false,
      nowMs = lateNight,
      timeZone = utc,
    )
    assertEquals(true, noSensorResult.isDark)
    assertTrue(noSensorResult.statusSummary.contains("No light sensor"))
  }
}
