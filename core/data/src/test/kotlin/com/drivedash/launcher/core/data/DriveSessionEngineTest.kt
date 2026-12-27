package com.drivedash.launcher.core.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DriveSessionEngineTest {
  @Test
  fun recordSample_splitsMovingAndIdleTimeAndClampsGaps() {
    val engine = DriveSessionEngine(initialThresholdMinutes = 120)
    engine.recordSample(speedMps = 12f, deltaTimeMs = 1_000L)
    engine.recordSample(speedMps = 0f, deltaTimeMs = 2_000L)
    engine.recordSample(speedMps = 10f, deltaTimeMs = 60_000L) // clamped to 10s

    val state = engine.currentState()
    assertEquals(11_000L, state.movingMs)
    assertEquals(2_000L, state.idleMs)
    assertEquals(13_000L, state.totalMs)
    assertTrue(state.isMoving)
    assertFalse(state.isRestRecommended)
  }

  @Test
  fun fatigueAlertAndThresholdCycle_workCorrectly() {
    val engine = DriveSessionEngine(initialThresholdMinutes = 1)
    repeat(6) {
      engine.recordSample(speedMps = 15f, deltaTimeMs = 10_000L)
    }
    assertTrue(engine.currentState().isRestRecommended)
    assertEquals(1f, engine.currentState().fatigueFraction, 0.001f)

    engine.setFatigueThresholdMinutes(120)
    assertFalse(engine.currentState().isRestRecommended)
    assertEquals(180, engine.cycleFatigueThreshold().fatigueThresholdMinutes)
    assertEquals(0, engine.cycleFatigueThreshold().fatigueThresholdMinutes)
    assertEquals(60, engine.cycleFatigueThreshold().fatigueThresholdMinutes)

    val reset = engine.reset()
    assertEquals(0L, reset.totalMs)
    assertEquals(60, reset.fatigueThresholdMinutes)
  }
}
