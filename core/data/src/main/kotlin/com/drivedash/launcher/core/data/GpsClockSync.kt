package com.drivedash.launcher.core.data

import kotlin.math.abs

/**
 * Pure helper for deriving accurate launcher date/time from hardware GPS satellite fixes
 * using Android's monotonic uptime clock ([android.os.SystemClock.elapsedRealtime]) so the
 * clock continues ticking smoothly between GPS fixes or inside tunnels.
 */
object GpsClockSync {
  /** 2020-01-01T00:00:00Z sanity floor to reject cold-start 0 / 1970 / rollover epochs. */
  const val MIN_VALID_GPS_EPOCH_MS = 1_577_836_800_000L

  fun computeBootOffsetMs(gpsUtcTimeMs: Long, fixElapsedRealtimeMs: Long): Long? {
    if (gpsUtcTimeMs < MIN_VALID_GPS_EPOCH_MS || fixElapsedRealtimeMs < 0L) return null
    return gpsUtcTimeMs - fixElapsedRealtimeMs
  }

  fun resolveTimeMillis(
    useGpsTime: Boolean,
    gpsBootOffsetMs: Long?,
    elapsedRealtimeMs: Long,
    systemTimeMs: Long,
  ): Long {
    return if (useGpsTime && gpsBootOffsetMs != null) {
      elapsedRealtimeMs + gpsBootOffsetMs
    } else {
      systemTimeMs
    }
  }

  fun formatSyncStatus(
    useGpsTime: Boolean,
    gpsBootOffsetMs: Long?,
    elapsedRealtimeMs: Long,
    systemTimeMs: Long,
  ): String {
    if (!useGpsTime) {
      return "Use GPS satellite clock instead of the head unit's system clock"
    }
    if (gpsBootOffsetMs == null) {
      return "Enabled • Waiting for GPS fix (using system clock)"
    }
    val driftSec = ((elapsedRealtimeMs + gpsBootOffsetMs) - systemTimeMs) / 1000L
    if (abs(driftSec) < 5L) {
      return "Synced to GPS satellites (matches system clock)"
    }
    return "Synced to GPS satellites (offset ${formatSignedDuration(driftSec)} vs system)"
  }

  private fun formatSignedDuration(secondsSigned: Long): String {
    val sign = if (secondsSigned >= 0L) "+" else "-"
    val total = abs(secondsSigned)
    val days = total / 86_400L
    val hours = (total % 86_400L) / 3_600L
    val minutes = (total % 3_600L) / 60L
    val seconds = total % 60L
    return when {
      days >= 1L -> "$sign${days}d"
      hours >= 1L -> "$sign${hours}h ${minutes.toString().padStart(2, '0')}m"
      minutes >= 1L -> "$sign${minutes}m ${seconds.toString().padStart(2, '0')}s"
      else -> "$sign${seconds}s"
    }
  }
}
