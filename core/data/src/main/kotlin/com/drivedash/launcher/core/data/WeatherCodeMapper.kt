package com.drivedash.launcher.core.data

import com.drivedash.launcher.core.contracts.WeatherCondition

object WeatherCodeMapper {
  /**
   * Maps WMO weather interpretation codes returned by Open-Meteo to a [WeatherCondition]
   * and a short, glanceable driver-friendly label.
   */
  fun map(code: Int): Pair<WeatherCondition, String> = when (code) {
    0 -> WeatherCondition.CLEAR to "Clear"
    1 -> WeatherCondition.PARTLY_CLOUDY to "Mostly clear"
    2 -> WeatherCondition.PARTLY_CLOUDY to "Partly cloudy"
    3 -> WeatherCondition.CLOUDY to "Overcast"
    45, 48 -> WeatherCondition.FOG to "Foggy"
    51, 53, 55, 56, 57 -> WeatherCondition.DRIZZLE to "Drizzle"
    61, 63, 65, 66, 67, 80, 81, 82 -> WeatherCondition.RAIN to "Rain"
    71, 73, 75, 77, 85, 86 -> WeatherCondition.SNOW to "Snow"
    95, 96, 99 -> WeatherCondition.THUNDERSTORM to "Thunderstorm"
    else -> WeatherCondition.UNKNOWN to "Unknown"
  }
}
