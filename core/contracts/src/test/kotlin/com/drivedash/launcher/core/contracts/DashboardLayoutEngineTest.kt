package com.drivedash.launcher.core.contracts

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DashboardLayoutEngineTest {
  private class TestModule(
    override val id: String,
    override val defaultOrder: Int,
  ) : DashboardModule {
    override val title: String = id
    override val subtitle: String = id
    override val category: ModuleCategory = ModuleCategory.DRIVING
    override val preferredSlot: WidgetSlot = WidgetSlot.SECONDARY_GRID
    override val enabledByDefault: Boolean = true

    @Composable
    override fun Content(context: DashboardContext, modifier: Modifier) = Unit
  }

  @Test
  fun oddModuleCount_autoExpandsTrailingWidgetWhenAutoFillEnabled() {
    val rowsAuto = DashboardLayoutEngine.packSecondaryRows(
      moduleIds = listOf("trip", "weather", "gps"),
      sizes = emptyMap(),
      autoFillEmptySpace = true,
    )
    assertEquals(2, rowsAuto.size)
    assertEquals(listOf("trip", "weather"), rowsAuto[0].moduleIds)
    assertFalse(rowsAuto[0].autoExpanded)
    assertEquals(listOf("gps"), rowsAuto[1].moduleIds)
    assertTrue(rowsAuto[1].autoExpanded)

    val rowsManual = DashboardLayoutEngine.packSecondaryRows(
      moduleIds = listOf("trip", "weather", "gps"),
      sizes = emptyMap(),
      autoFillEmptySpace = false,
    )
    assertEquals(2, rowsManual.size)
    assertFalse(rowsManual[1].autoExpanded)
  }

  @Test
  fun wideAndLargeWidgets_flushPendingHalfWidthCardAndFillOwnRow() {
    val sizes = mapOf(
      "weather" to WidgetSizePreset.WIDE,
      "obd2" to WidgetSizePreset.LARGE,
    )
    val rows = DashboardLayoutEngine.packSecondaryRows(
      moduleIds = listOf("trip", "weather", "gps", "compass", "obd2"),
      sizes = sizes,
      autoFillEmptySpace = true,
    )
    assertEquals(4, rows.size)
    assertEquals(listOf("trip"), rows[0].moduleIds)
    assertTrue(rows[0].autoExpanded)
    assertEquals(listOf("weather"), rows[1].moduleIds)
    assertFalse(rows[1].autoExpanded)
    assertEquals(1.0f, rows[1].rowWeight, 0.001f)
    assertEquals(listOf("gps", "compass"), rows[2].moduleIds)
    assertEquals(listOf("obd2"), rows[3].moduleIds)
    assertEquals(1.45f, rows[3].rowWeight, 0.001f)
  }

  @Test
  fun tallWidget_increasesRowWeightForItsPair() {
    val rows = DashboardLayoutEngine.packSecondaryRows(
      moduleIds = listOf("trip", "weather"),
      sizes = mapOf("trip" to WidgetSizePreset.TALL),
      autoFillEmptySpace = true,
    )
    assertEquals(1, rows.size)
    assertEquals(1.45f, rows[0].rowWeight, 0.001f)
  }

  @Test
  fun applyModuleOrder_respectsCustomOrderAndAppendsNewModules() {
    val modules = listOf(
      TestModule("trip", 10),
      TestModule("weather", 20),
      TestModule("gps", 25),
      TestModule("compass", 30),
    )
    val ordered = DashboardLayoutEngine.applyModuleOrder(
      modules = modules,
      customOrder = listOf("compass", "trip"),
    )
    assertEquals(listOf("compass", "trip", "weather", "gps"), ordered.map { it.id })
  }

  @Test
  fun presets_cycleThroughAllOptions() {
    assertEquals(WidgetSizePreset.WIDE, WidgetSizePreset.COMPACT.next())
    assertEquals(WidgetSizePreset.TALL, WidgetSizePreset.WIDE.next())
    assertEquals(WidgetSizePreset.LARGE, WidgetSizePreset.TALL.next())
    assertEquals(WidgetSizePreset.COMPACT, WidgetSizePreset.LARGE.next())

    assertEquals(HeroWidthPreset.BALANCED, HeroWidthPreset.COMPACT.next())
    assertEquals(HeroWidthPreset.WIDE, HeroWidthPreset.BALANCED.next())
    assertEquals(HeroWidthPreset.COMPACT, HeroWidthPreset.WIDE.next())
  }
}
