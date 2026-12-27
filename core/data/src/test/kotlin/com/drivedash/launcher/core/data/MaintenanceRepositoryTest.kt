package com.drivedash.launcher.core.data

import com.drivedash.launcher.core.contracts.MaintenanceItem
import com.drivedash.launcher.core.contracts.MaintenanceKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MaintenanceRepositoryTest {
  @Test
  fun maintenanceItem_calculatesRemainingDueSoonAndOverdue() {
    val oil = MaintenanceItem(
      id = "oil",
      kind = MaintenanceKind.OIL_CHANGE,
      intervalMeters = 10_000.0,
      lastServiceOdometerMeters = 5_000.0,
    )
    assertEquals(8_000.0, oil.remainingMeters(7_000.0), 0.01)
    assertFalse(oil.isDueSoon(7_000.0))
    assertFalse(oil.isOverdue(7_000.0))

    assertTrue(oil.isDueSoon(13_500.0))
    assertFalse(oil.isOverdue(13_500.0))

    assertTrue(oil.isOverdue(15_500.0))
    assertEquals(-500.0, oil.remainingMeters(15_500.0), 0.01)
  }

  @Test
  fun codec_roundTripsItemsSafely() {
    val original = listOf(
      MaintenanceItem("1", MaintenanceKind.OIL_CHANGE, "", 8_046_720.0, 12_345.0),
      MaintenanceItem("2", MaintenanceKind.CUSTOM, "Spark Plugs", 48_280_320.0, 0.0),
    )
    val encoded = MaintenanceCodec.encode(original)
    val decoded = MaintenanceCodec.decode(encoded)
    assertEquals(original, decoded)
  }
}
