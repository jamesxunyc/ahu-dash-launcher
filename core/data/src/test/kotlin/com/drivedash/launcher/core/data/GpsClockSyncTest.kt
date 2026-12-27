package com.drivedash.launcher.core.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GpsClockSyncTest {
  @Test
  fun computeBootOffsetMs_acceptsValidGpsAndRejectsColdStartEpochs() {
    assertNull(GpsClockSync.computeBootOffsetMs(0L, 10_000L))
    assertNull(GpsClockSync.computeBootOffsetMs(946_684_800_000L, 10_000L)) // 2000-01-01
    assertNull(GpsClockSync.computeBootOffsetMs(1_767_225_600_000L, -1L))

    val validUtcMs = 1_767_225_600_000L // 2026-01-01T00:00:00Z
    val fixElapsedMs = 50_000L
    val offset = GpsClockSync.computeBootOffsetMs(validUtcMs, fixElapsedMs)
    assertEquals(validUtcMs - fixElapsedMs, offset)
  }

  @Test
  fun resolveTimeMillis_ticksContinuouslyWithElapsedRealtimeWhenSynced() {
    val gpsUtcAtFix = 1_767_225_600_000L
    val elapsedAtFix = 120_000L
    val offset = GpsClockSync.computeBootOffsetMs(gpsUtcAtFix, elapsedAtFix)!!
    val wrongSystemClock = 1_262_304_000_000L // 2010-01-01

    // 45 seconds after fix, GPS time advances by 45s even though system clock is wrong.
    val resolved = GpsClockSync.resolveTimeMillis(
      useGpsTime = true,
      gpsBootOffsetMs = offset,
      elapsedRealtimeMs = elapsedAtFix + 45_000L,
      systemTimeMs = wrongSystemClock,
    )
    assertEquals(gpsUtcAtFix + 45_000L, resolved)

    // Disabled falls back to system clock.
    assertEquals(
      wrongSystemClock,
      GpsClockSync.resolveTimeMillis(
        useGpsTime = false,
        gpsBootOffsetMs = offset,
        elapsedRealtimeMs = elapsedAtFix + 45_000L,
        systemTimeMs = wrongSystemClock,
      ),
    )

    // Missing GPS fix falls back to system clock.
    assertEquals(
      wrongSystemClock,
      GpsClockSync.resolveTimeMillis(
        useGpsTime = true,
        gpsBootOffsetMs = null,
        elapsedRealtimeMs = elapsedAtFix + 45_000L,
        systemTimeMs = wrongSystemClock,
      ),
    )
  }

  @Test
  fun formatSyncStatus_coversDisabledWaitingInSyncAndDrifted() {
    val nowUtc = 1_767_225_600_000L
    val elapsed = 100_000L
    val offset = nowUtc - elapsed

    assertTrue(GpsClockSync.formatSyncStatus(false, offset, elapsed, nowUtc).contains("GPS satellite clock"))
    assertTrue(GpsClockSync.formatSyncStatus(true, null, elapsed, nowUtc).contains("Waiting for GPS fix"))
    assertTrue(GpsClockSync.formatSyncStatus(true, offset, elapsed, nowUtc + 2_000L).contains("matches system clock"))
    assertTrue(GpsClockSync.formatSyncStatus(true, offset, elapsed, nowUtc - 252_000L).contains("+4m 12s"))
    assertTrue(GpsClockSync.formatSyncStatus(true, offset, elapsed, nowUtc + 7_500_000L).contains("-2h 05m"))
    assertTrue(GpsClockSync.formatSyncStatus(true, offset, elapsed, nowUtc - 259_200_000L).contains("+3d"))
  }
}
