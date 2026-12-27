package com.drivedash.launcher.core.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MotionDynamicsFilterTest {
  @Test
  fun filter_computesGravityTiltCalibratesZeroAndTracksPeakG() {
    val filter = MotionDynamicsFilter(alpha = 0.5f)
    // Flat rest along X gravity axis
    repeat(10) {
      filter.update(9.80665f, 0f, 0f)
    }
    assertEquals(0f, filter.currentState().pitchDegrees, 0.5f)
    assertEquals(0f, filter.currentState().rollDegrees, 0.5f)

    // Calibrate zero at a tilted dash mount angle
    repeat(10) {
      filter.update(9.5f, 0f, 2.4f)
    }
    filter.calibrateZero()
    assertEquals(0f, filter.currentState().pitchDegrees, 0.5f)
    assertEquals(0f, filter.currentState().rollDegrees, 0.5f)

    // Sudden lateral cornering spike registers G-force and updates peak
    val spike = filter.update(9.5f, 4.9f, 2.4f)
    assertTrue(spike.peakG > 0.1f)

    val cleared = filter.resetPeakG()
    assertEquals(0f, cleared.peakG, 0.001f)
  }
}
