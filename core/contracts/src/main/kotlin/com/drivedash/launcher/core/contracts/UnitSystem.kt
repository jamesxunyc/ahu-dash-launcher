package com.drivedash.launcher.core.contracts

import kotlin.math.roundToInt

enum class UnitSystem {
  IMPERIAL,
  METRIC,
}

object UnitConversions {
  private const val MPS_TO_MPH = 2.2369363f
  private const val MPS_TO_KMH = 3.6f
  private const val METERS_PER_MILE = 1609.344
  private const val METERS_PER_KM = 1000.0
  private const val FEET_PER_METER = 3.28084

  fun metersPerSecondToDisplaySpeed(mps: Float, unit: UnitSystem): Float = when (unit) {
    UnitSystem.IMPERIAL -> mps * MPS_TO_MPH
    UnitSystem.METRIC -> mps * MPS_TO_KMH
  }

  fun metersToDisplayDistance(meters: Double, unit: UnitSystem): Double = when (unit) {
    UnitSystem.IMPERIAL -> meters / METERS_PER_MILE
    UnitSystem.METRIC -> meters / METERS_PER_KM
  }

  fun celsiusToDisplayTemp(celsius: Double, unit: UnitSystem): Double = when (unit) {
    UnitSystem.IMPERIAL -> celsius * 9.0 / 5.0 + 32.0
    UnitSystem.METRIC -> celsius
  }

  fun metersToDisplayAltitude(meters: Double, unit: UnitSystem): Double = when (unit) {
    UnitSystem.IMPERIAL -> meters * FEET_PER_METER
    UnitSystem.METRIC -> meters
  }

  fun speedUnitLabel(unit: UnitSystem): String = when (unit) {
    UnitSystem.IMPERIAL -> "MPH"
    UnitSystem.METRIC -> "KM/H"
  }

  fun distanceUnitLabel(unit: UnitSystem): String = when (unit) {
    UnitSystem.IMPERIAL -> "mi"
    UnitSystem.METRIC -> "km"
  }

  fun temperatureUnitLabel(unit: UnitSystem): String = when (unit) {
    UnitSystem.IMPERIAL -> "°F"
    UnitSystem.METRIC -> "°C"
  }

  fun altitudeUnitLabel(unit: UnitSystem): String = when (unit) {
    UnitSystem.IMPERIAL -> "ft"
    UnitSystem.METRIC -> "m"
  }

  fun maxGaugeSpeed(unit: UnitSystem): Float = when (unit) {
    UnitSystem.IMPERIAL -> 140f
    UnitSystem.METRIC -> 220f
  }

  fun gaugeMajorStep(unit: UnitSystem): Int = when (unit) {
    UnitSystem.IMPERIAL -> 20
    UnitSystem.METRIC -> 20
  }

  fun formatSpeed(mps: Float, unit: UnitSystem): String {
    return metersPerSecondToDisplaySpeed(mps.coerceAtLeast(0f), unit).roundToInt().toString()
  }

  fun formatDistance(meters: Double, unit: UnitSystem): String {
    val value = metersToDisplayDistance(meters.coerceAtLeast(0.0), unit)
    return if (value >= 1000.0) {
      String.format(java.util.Locale.US, "%.0f", value)
    } else {
      String.format(java.util.Locale.US, "%.1f", value)
    }
  }

  fun formatTemperature(celsius: Double, unit: UnitSystem): String {
    return celsiusToDisplayTemp(celsius, unit).roundToInt().toString()
  }

  fun formatAltitude(meters: Double, unit: UnitSystem): String {
    val value = metersToDisplayAltitude(meters, unit).roundToInt()
    return String.format(java.util.Locale.US, "%,d", value)
  }

  fun formatDuration(elapsedMs: Long): String {
    val totalSeconds = (elapsedMs.coerceAtLeast(0L)) / 1000L
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return String.format(java.util.Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)
  }
}
