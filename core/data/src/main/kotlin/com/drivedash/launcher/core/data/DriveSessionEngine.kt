package com.drivedash.launcher.core.data

import com.drivedash.launcher.core.contracts.DriveSessionTelemetry

/**
 * Pure Kotlin, thread-safe drive session tracker that separates moving vs idle time
 * and raises a gentle rest-break alert once total session time exceeds the configured threshold.
 */
class DriveSessionEngine(initialThresholdMinutes: Int = 120) {
  private val lock = Any()
  private var state = DriveSessionTelemetry(fatigueThresholdMinutes = initialThresholdMinutes)

  fun currentState(): DriveSessionTelemetry = synchronized(lock) { state }

  fun recordSample(speedMps: Float, deltaTimeMs: Long): DriveSessionTelemetry = synchronized(lock) {
    if (speedMps.isNaN() || speedMps < 0f) return@synchronized state
    val safeDelta = deltaTimeMs.coerceIn(0L, MAX_SAMPLE_GAP_MS)
    val moving = speedMps >= TripTrackerEngine.MIN_MOVING_SPEED_MPS
    state = if (moving) {
      state.copy(movingMs = state.movingMs + safeDelta, isMoving = true)
    } else {
      state.copy(idleMs = state.idleMs + safeDelta, isMoving = false)
    }
    state
  }

  fun setFatigueThresholdMinutes(minutes: Int): DriveSessionTelemetry = synchronized(lock) {
    state = state.copy(fatigueThresholdMinutes = minutes.coerceAtLeast(0))
    state
  }

  fun cycleFatigueThreshold(): DriveSessionTelemetry = synchronized(lock) {
    val current = state.fatigueThresholdMinutes
    val idx = THRESHOLD_CYCLE.indexOf(current)
    val next = if (idx >= 0) THRESHOLD_CYCLE[(idx + 1) % THRESHOLD_CYCLE.size] else 120
    state = state.copy(fatigueThresholdMinutes = next)
    state
  }

  fun reset(): DriveSessionTelemetry = synchronized(lock) {
    state = DriveSessionTelemetry(fatigueThresholdMinutes = state.fatigueThresholdMinutes)
    state
  }

  companion object {
    private const val MAX_SAMPLE_GAP_MS = 10_000L
    val THRESHOLD_CYCLE = listOf(120, 180, 0, 60, 90)
  }
}
