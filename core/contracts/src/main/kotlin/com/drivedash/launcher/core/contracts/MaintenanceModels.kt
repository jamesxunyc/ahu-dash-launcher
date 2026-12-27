package com.drivedash.launcher.core.contracts

import kotlinx.coroutines.flow.StateFlow

enum class MaintenanceKind {
  OIL_CHANGE,
  TIRE_ROTATION,
  AIR_FILTER,
  BRAKE_CHECK,
  CUSTOM,
}

data class MaintenanceItem(
  val id: String,
  val kind: MaintenanceKind,
  val customName: String = "",
  val intervalMeters: Double,
  val lastServiceOdometerMeters: Double = 0.0,
) {
  fun distanceSinceService(currentOdometerMeters: Double): Double =
    (currentOdometerMeters - lastServiceOdometerMeters).coerceAtLeast(0.0)

  fun remainingMeters(currentOdometerMeters: Double): Double =
    intervalMeters - distanceSinceService(currentOdometerMeters)

  fun progressFraction(currentOdometerMeters: Double): Float {
    if (intervalMeters <= 0.0) return 1f
    return (distanceSinceService(currentOdometerMeters) / intervalMeters).toFloat().coerceIn(0f, 1.5f)
  }

  fun isOverdue(currentOdometerMeters: Double): Boolean =
    intervalMeters > 0.0 && remainingMeters(currentOdometerMeters) <= 0.0

  fun isDueSoon(currentOdometerMeters: Double): Boolean {
    if (isOverdue(currentOdometerMeters)) return false
    return progressFraction(currentOdometerMeters) >= 0.8f
  }
}

interface MaintenanceTrackerContract {
  val items: StateFlow<List<MaintenanceItem>>

  fun markServiced(id: String, currentOdometerMeters: Double)
  fun updateInterval(id: String, intervalMeters: Double)
  fun addItem(
    kind: MaintenanceKind,
    customName: String,
    intervalMeters: Double,
    currentOdometerMeters: Double,
  )
  fun removeItem(id: String)
}
