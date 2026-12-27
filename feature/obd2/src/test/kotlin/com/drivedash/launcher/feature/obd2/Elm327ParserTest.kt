package com.drivedash.launcher.feature.obd2

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Elm327ParserTest {
  @Test
  fun parsesStandardMode01Pids() {
    assertEquals(1500, Elm327Parser.parseRpm("41 0C 17 70\r>"))
    assertEquals(100, Elm327Parser.parseVehicleSpeedKmh("410D64>"))
    assertEquals(90.0, Elm327Parser.parseCoolantTempC("41 05 82>")!!, 0.01)
    assertEquals(50.19f, Elm327Parser.parseThrottlePercent("41 11 80>")!!, 0.1f)
    assertEquals(74.9f, Elm327Parser.parseFuelLevelPercent("41 2F BF>")!!, 0.2f)
    assertEquals(20.0f, Elm327Parser.parseEngineLoadPercent("41 04 33>")!!, 0.2f)
    assertEquals(14.1f, Elm327Parser.parseBatteryVoltage("14.1V\r>")!!, 0.01f)
  }

  @Test
  fun returnsNullOnErrorsAndNoData() {
    assertNull(Elm327Parser.parseRpm("NO DATA>"))
    assertNull(Elm327Parser.parseCoolantTempC("UNABLE TO CONNECT>"))
    assertNull(Elm327Parser.parseBatteryVoltage("ERROR>"))
    assertNull(Elm327Parser.parseBatteryVoltage("99.9V>"))
  }

  @Test
  fun parsesDtcsAndSkipsZeroPadding() {
    val dtcs = Elm327Parser.parseDtcs("43 03 00 C0 45 00 00>")
    assertEquals(listOf("P0300", "U0045"), dtcs)
    assertTrue(Elm327Parser.parseDtcs("NO DATA>").isEmpty())
    assertTrue(Elm327Parser.parseDtcs("43 00 00 00 00>").isEmpty())
  }

  @Test
  fun detectsLikelyObd2DeviceNames() {
    assertTrue(Elm327Parser.isLikelyObd2DeviceName("OBDII"))
    assertTrue(Elm327Parser.isLikelyObd2DeviceName("Vgate iCar Pro ELM327"))
    assertFalse(Elm327Parser.isLikelyObd2DeviceName("Pixel 9 Pro"))
  }
}
