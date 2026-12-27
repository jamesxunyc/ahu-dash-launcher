package com.drivedash.launcher.feature.radio

import com.drivedash.launcher.core.contracts.RadioBand
import com.drivedash.launcher.core.contracts.RadioStreamStation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RadioFrequencyLogicTest {
  @Test
  fun stepFrequency_wrapsAcrossBandBounds() {
    assertEquals(98_700, RadioFrequencyLogic.stepFrequency(RadioBand.FM, 98_500, 1))
    assertEquals(87_500, RadioFrequencyLogic.stepFrequency(RadioBand.FM, 108_000, 1))
    assertEquals(108_000, RadioFrequencyLogic.stepFrequency(RadioBand.FM, 87_500, -1))
    assertEquals(1_020, RadioFrequencyLogic.stepFrequency(RadioBand.AM, 1_010, 1))
  }

  @Test
  fun formatsFrequencyAndUnitLabels() {
    assertEquals("98.5", RadioFrequencyLogic.formatFrequency(RadioBand.FM, 98_500))
    assertEquals("MHz", RadioFrequencyLogic.unitLabel(RadioBand.FM))
    assertEquals("1010", RadioFrequencyLogic.formatFrequency(RadioBand.AM, 1_010))
    assertEquals("kHz", RadioFrequencyLogic.unitLabel(RadioBand.AM))
    assertEquals("STREAM", RadioFrequencyLogic.formatFrequency(RadioBand.STREAM, 0))
  }

  @Test
  fun streamCodecRoundTripsStations() {
    val stations = listOf(
      RadioStreamStation("s1", "Test FM", "https://example.com/stream.mp3", "Rock"),
      RadioStreamStation("s2", "Chill", "https://example.com/chill.mp3", "Ambient"),
    )
    val encoded = RadioFrequencyLogic.encodeStreams(stations)
    val decoded = RadioFrequencyLogic.decodeStreams(encoded)
    assertEquals(stations, decoded)
    assertTrue(RadioFrequencyLogic.decodeStreams("bad-json").isEmpty())
  }
}
