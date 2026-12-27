package com.drivedash.launcher.core.data

import com.drivedash.launcher.core.contracts.TripSlot
import org.junit.Assert.assertEquals
import org.junit.Test

class TripTrackerEngineTest {
  @Test
  fun accumulatesTripA_tripB_andOdometerSimultaneously() {
    val engine = TripTrackerEngine()
    val state = engine.recordSample(
      speedMps = 20f,
      deltaDistanceMeters = 200.0,
      deltaTimeMs = 10_000L,
      accuracyMeters = 5f,
    )

    assertEquals(200.0, state.tripA.distanceMeters, 0.001)
    assertEquals(200.0, state.tripB.distanceMeters, 0.001)
    assertEquals(200.0, state.odometerMeters, 0.001)
    assertEquals(10_000L, state.tripA.elapsedMovingMs)
    assertEquals(20f, state.tripA.maxSpeedMps, 0.001f)
    assertEquals(20f, state.tripA.averageSpeedMps, 0.01f)
  }

  @Test
  fun filtersOutStationaryJitterAndPoorAccuracyAndUnrealisticSpikes() {
    val engine = TripTrackerEngine()

    // Stationary jitter below MIN_MOVING_SPEED_MPS (0.8 m/s)
    engine.recordSample(speedMps = 0.4f, deltaDistanceMeters = 3.0, deltaTimeMs = 1_000L, accuracyMeters = 4f)
    // Poor GPS accuracy > 35m
    engine.recordSample(speedMps = 15f, deltaDistanceMeters = 15.0, deltaTimeMs = 1_000L, accuracyMeters = 80f)
    // Unrealistic speed spike > 120 m/s
    engine.recordSample(speedMps = 150f, deltaDistanceMeters = 150.0, deltaTimeMs = 1_000L, accuracyMeters = 5f)
    // Teleport distance jump (500m in 1s implied 500 m/s > 120 m/s)
    engine.recordSample(speedMps = 20f, deltaDistanceMeters = 500.0, deltaTimeMs = 1_000L, accuracyMeters = 5f)

    val state = engine.currentState()
    assertEquals(0.0, state.tripA.distanceMeters, 0.001)
    assertEquals(0.0, state.odometerMeters, 0.001)
    assertEquals(0L, state.tripA.elapsedMovingMs)
  }

  @Test
  fun resetActiveTrip_clearsOnlySelectedSlotAndPreservesOdometer() {
    val engine = TripTrackerEngine()
    engine.recordSample(speedMps = 15f, deltaDistanceMeters = 150.0, deltaTimeMs = 10_000L, accuracyMeters = 5f)

    engine.selectSlot(TripSlot.TRIP_A)
    engine.resetActiveTrip()
    var state = engine.currentState()
    assertEquals(0.0, state.tripA.distanceMeters, 0.001)
    assertEquals(150.0, state.tripB.distanceMeters, 0.001)
    assertEquals(150.0, state.odometerMeters, 0.001)

    engine.selectSlot(TripSlot.TRIP_B)
    engine.resetActiveTrip()
    state = engine.currentState()
    assertEquals(0.0, state.tripB.distanceMeters, 0.001)
    assertEquals(150.0, state.odometerMeters, 0.001)

    engine.resetOdometer()
    assertEquals(0.0, engine.currentState().odometerMeters, 0.001)
  }
}
