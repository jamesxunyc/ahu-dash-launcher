package com.drivedash.launcher.core.data

import com.drivedash.launcher.core.contracts.TripMetrics
import com.drivedash.launcher.core.contracts.TripSlot
import com.drivedash.launcher.core.contracts.TripTelemetry
import kotlin.math.max

/**
 * Pure Kotlin, thread-safe trip computer engine.
 * Tracks Trip A and Trip B simultaneously alongside a persistent total odometer,
 * while filtering GPS jitter and unrealistic spikes.
 */
class TripTrackerEngine {
  private val lock = Any()
  private var state: TripTelemetry = TripTelemetry()

  fun currentState(): TripTelemetry = synchronized(lock) { state }

  fun restore(restored: TripTelemetry) {
    synchronized(lock) {
      state = restored
    }
  }

  fun selectSlot(slot: TripSlot): TripTelemetry = synchronized(lock) {
    state = state.copy(activeSlot = slot)
    state
  }

  fun resetActiveTrip(): TripTelemetry = synchronized(lock) {
    state = when (state.activeSlot) {
      TripSlot.TRIP_A -> state.copy(tripA = TripMetrics())
      TripSlot.TRIP_B -> state.copy(tripB = TripMetrics())
    }
    state
  }

  fun resetOdometer(): TripTelemetry = synchronized(lock) {
    state = state.copy(odometerMeters = 0.0)
    state
  }

  /**
   * Records a telemetry sample.
   * Returns updated [TripTelemetry] whether the sample was accumulated or filtered out.
   */
  fun recordSample(
    speedMps: Float,
    deltaDistanceMeters: Double,
    deltaTimeMs: Long,
    accuracyMeters: Float? = null,
  ): TripTelemetry = synchronized(lock) {
    if (accuracyMeters != null && accuracyMeters > MAX_ACCEPTABLE_ACCURACY_METERS) {
      return@synchronized state
    }
    if (speedMps < 0f || speedMps > MAX_REALISTIC_SPEED_MPS || speedMps.isNaN()) {
      return@synchronized state
    }
    if (deltaDistanceMeters < 0.0 || deltaDistanceMeters.isNaN()) {
      return@synchronized state
    }

    val safeDeltaTime = deltaTimeMs.coerceIn(0L, MAX_SAMPLE_GAP_MS)
    val isMoving = speedMps >= MIN_MOVING_SPEED_MPS

    if (!isMoving) {
      return@synchronized state
    }

    // Reject impossible teleport distance jumps relative to elapsed time.
    if (safeDeltaTime > 0L) {
      val impliedSpeed = deltaDistanceMeters / (safeDeltaTime / 1000.0)
      if (impliedSpeed > MAX_REALISTIC_SPEED_MPS) {
        return@synchronized state
      }
    }

    val updatedTripA = state.tripA.copy(
      distanceMeters = state.tripA.distanceMeters + deltaDistanceMeters,
      elapsedMovingMs = state.tripA.elapsedMovingMs + safeDeltaTime,
      maxSpeedMps = max(state.tripA.maxSpeedMps, speedMps),
    )
    val updatedTripB = state.tripB.copy(
      distanceMeters = state.tripB.distanceMeters + deltaDistanceMeters,
      elapsedMovingMs = state.tripB.elapsedMovingMs + safeDeltaTime,
      maxSpeedMps = max(state.tripB.maxSpeedMps, speedMps),
    )
    state = state.copy(
      tripA = updatedTripA,
      tripB = updatedTripB,
      odometerMeters = state.odometerMeters + deltaDistanceMeters,
    )
    state
  }

  companion object {
    const val MIN_MOVING_SPEED_MPS = 0.8f
    const val MAX_ACCEPTABLE_ACCURACY_METERS = 35f
    const val MAX_REALISTIC_SPEED_MPS = 120f
    const val MAX_SAMPLE_GAP_MS = 10_000L
  }
}
