package com.drivedash.launcher.core.data

import com.drivedash.launcher.core.contracts.WeatherCondition
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OpenMeteoParserTest {
  @Test
  fun weatherCodeMapper_mapsKnownWmoCodes() {
    assertEquals(WeatherCondition.CLEAR, WeatherCodeMapper.map(0).first)
    assertEquals(WeatherCondition.PARTLY_CLOUDY, WeatherCodeMapper.map(2).first)
    assertEquals(WeatherCondition.CLOUDY, WeatherCodeMapper.map(3).first)
    assertEquals(WeatherCondition.FOG, WeatherCodeMapper.map(45).first)
    assertEquals(WeatherCondition.DRIZZLE, WeatherCodeMapper.map(53).first)
    assertEquals(WeatherCondition.RAIN, WeatherCodeMapper.map(61).first)
    assertEquals(WeatherCondition.SNOW, WeatherCodeMapper.map(73).first)
    assertEquals(WeatherCondition.THUNDERSTORM, WeatherCodeMapper.map(95).first)
    assertEquals(WeatherCondition.UNKNOWN, WeatherCodeMapper.map(999).first)
  }

  @Test
  fun parseOpenMeteoJson_extractsCurrentFields() {
    val sampleJson = """
      {
        "current": {
          "temperature_2m": 21.5,
          "apparent_temperature": 20.1,
          "relative_humidity_2m": 54,
          "weather_code": 61,
          "wind_speed_10m": 4.2,
          "is_day": 0
        }
      }
    """.trimIndent()

    val parsed = OpenMeteoClient.parseOpenMeteoJson(sampleJson, fetchedAtMs = 123456L)
    assertEquals(21.5, parsed.temperatureCelsius!!, 0.001)
    assertEquals(20.1, parsed.feelsLikeCelsius!!, 0.001)
    assertEquals(54, parsed.humidityPercent)
    assertEquals(4.2f, parsed.windSpeedMps!!, 0.001f)
    assertEquals(WeatherCondition.RAIN, parsed.condition)
    assertEquals("Rain", parsed.conditionLabel)
    assertFalse(parsed.isDay)
    assertFalse(parsed.isCached)
    assertEquals(123456L, parsed.updatedAtMs)
  }

  @Test(expected = org.json.JSONException::class)
  fun parseOpenMeteoJson_throwsOnMalformedInput() {
    OpenMeteoClient.parseOpenMeteoJson("{}", fetchedAtMs = 0L)
  }

  @Test
  fun buildUrl_containsCurrentParametersAndNoRouting() {
    val url = OpenMeteoClient.buildUrl(40.7128, -74.0060)
    assertTrue(url.startsWith("https://api.open-meteo.com/v1/forecast?"))
    assertTrue(url.contains("latitude=40.7128"))
    assertTrue(url.contains("longitude=-74.0060"))
    assertTrue(url.contains("wind_speed_unit=ms"))
  }
}
