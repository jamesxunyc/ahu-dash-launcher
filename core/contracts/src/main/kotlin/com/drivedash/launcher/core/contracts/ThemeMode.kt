package com.drivedash.launcher.core.contracts

enum class ThemeMode(val label: String) {
  AUTO("Auto"),
  DARK("Dark"),
  LIGHT("Daylight"),
}

enum class AutoThemeTrigger(
  val label: String,
  val description: String,
) {
  SUNRISE_SUNSET(
    label = "Sunrise / Sunset",
    description = "Offline GPS solar calculation (falls back to 7 AM – 7 PM without GPS)",
  ),
  SYSTEM_HEADLIGHTS(
    label = "System / Headlights",
    description = "Follows Android night mode & head unit headlight signal",
  ),
  LIGHT_SENSOR(
    label = "Light Sensor",
    description = "Uses ambient light sensor with anti-flicker smoothing",
  ),
}
