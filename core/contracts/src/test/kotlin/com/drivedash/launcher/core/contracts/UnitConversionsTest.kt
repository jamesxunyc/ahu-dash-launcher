package com.drivedash.launcher.core.contracts

import org.junit.Assert.assertEquals
import org.junit.Test

class UnitConversionsTest {
  @Test
  fun speedConversions_areAccurate() {
    assertEquals(60f, UnitConversions.metersPerSecondToDisplaySpeed(26.8224f, UnitSystem.IMPERIAL), 0.1f)
    assertEquals(100f, UnitConversions.metersPerSecondToDisplaySpeed(27.7778f, UnitSystem.METRIC), 0.1f)
    assertEquals("MPH", UnitConversions.speedUnitLabel(UnitSystem.IMPERIAL))
    assertEquals("KM/H", UnitConversions.speedUnitLabel(UnitSystem.METRIC))
  }

  @Test
  fun distanceTemperatureAndAltitudeConversions_areAccurate() {
    assertEquals(1.0, UnitConversions.metersToDisplayDistance(1609.344, UnitSystem.IMPERIAL), 0.001)
    assertEquals(1.0, UnitConversions.metersToDisplayDistance(1000.0, UnitSystem.METRIC), 0.001)
    assertEquals(32.0, UnitConversions.celsiusToDisplayTemp(0.0, UnitSystem.IMPERIAL), 0.001)
    assertEquals(68.0, UnitConversions.celsiusToDisplayTemp(20.0, UnitSystem.IMPERIAL), 0.001)
    assertEquals(20.0, UnitConversions.celsiusToDisplayTemp(20.0, UnitSystem.METRIC), 0.001)
    assertEquals(3280.84, UnitConversions.metersToDisplayAltitude(1000.0, UnitSystem.IMPERIAL), 0.1)
    assertEquals(1000.0, UnitConversions.metersToDisplayAltitude(1000.0, UnitSystem.METRIC), 0.001)
  }

  @Test
  fun compassCardinalDirection_handlesWrapAroundAndNegatives() {
    assertEquals("N", CompassUtils.cardinalDirection(0f))
    assertEquals("N", CompassUtils.cardinalDirection(359f))
    assertEquals("NE", CompassUtils.cardinalDirection(45f))
    assertEquals("E", CompassUtils.cardinalDirection(90f))
    assertEquals("SE", CompassUtils.cardinalDirection(135f))
    assertEquals("S", CompassUtils.cardinalDirection(180f))
    assertEquals("SW", CompassUtils.cardinalDirection(225f))
    assertEquals("W", CompassUtils.cardinalDirection(270f))
    assertEquals("NW", CompassUtils.cardinalDirection(315f))
    assertEquals("W", CompassUtils.cardinalDirection(-90f))
    assertEquals("NE", CompassUtils.cardinalDirection(405f))
  }

  @Test
  fun compassShortestAngle_handlesWrapAroundAndContinuousTurns() {
    assertEquals(20f, CompassUtils.shortestAngleDelta(350f, 10f), 0.001f)
    assertEquals(-20f, CompassUtils.shortestAngleDelta(10f, 350f), 0.001f)
    assertEquals(0f, CompassUtils.shortestAngleDelta(0f, 0f), 0.001f)
    assertEquals(20f, CompassUtils.shortestAngleDelta(-10f, 10f), 0.001f)
    assertEquals(-10f, CompassUtils.shortestAngleDelta(725f, 355f), 0.001f)
    assertEquals(715f, CompassUtils.accumulateShortestAngle(725f, 355f), 0.001f)
    assertEquals(370f, CompassUtils.accumulateShortestAngle(350f, 10f), 0.001f)
  }

  @Test
  fun formatDuration_formatsHoursMinutesSeconds() {
    assertEquals("00:00:00", UnitConversions.formatDuration(0L))
    assertEquals("01:02:03", UnitConversions.formatDuration(3_723_000L))
    assertEquals("00:00:00", UnitConversions.formatDuration(-500L))
  }
}
