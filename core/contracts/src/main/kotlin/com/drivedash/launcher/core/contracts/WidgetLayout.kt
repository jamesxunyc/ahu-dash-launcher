package com.drivedash.launcher.core.contracts

import kotlin.math.max

/**
 * Size presets for secondary grid dashboard widgets.
 */
enum class WidgetSizePreset(
  val label: String,
  val colSpan: Int,
  val rowWeight: Float,
) {
  COMPACT(label = "Half", colSpan = 1, rowWeight = 1.0f),
  WIDE(label = "Wide", colSpan = 2, rowWeight = 1.0f),
  TALL(label = "Tall", colSpan = 1, rowWeight = 1.45f),
  LARGE(label = "Large", colSpan = 2, rowWeight = 1.45f);

  fun next(): WidgetSizePreset {
    val values = entries
    return values[(ordinal + 1) % values.size]
  }
}

/**
 * Width presets for the primary hero gauge pane on wide landscape screens.
 */
enum class HeroWidthPreset(
  val label: String,
  val fraction: Float,
) {
  COMPACT(label = "32%", fraction = 0.32f),
  BALANCED(label = "40%", fraction = 0.40f),
  WIDE(label = "48%", fraction = 0.48f);

  fun next(): HeroWidthPreset {
    val values = entries
    return values[(ordinal + 1) % values.size]
  }
}

data class DashboardRow(
  val moduleIds: List<String>,
  val rowWeight: Float,
  val autoExpanded: Boolean,
)

/**
 * Pure Kotlin layout packer that respects custom widget ordering and size presets
 * while optionally stretching lone widgets to eliminate empty grid slots.
 */
object DashboardLayoutEngine {
  fun applyModuleOrder(
    modules: List<DashboardModule>,
    customOrder: List<String>,
  ): List<DashboardModule> {
    if (customOrder.isEmpty()) {
      return modules.sortedBy { it.defaultOrder }
    }
    val orderIndex = customOrder.withIndex().associate { (idx, id) -> id to idx }
    return modules.sortedWith(
      compareBy<DashboardModule> { orderIndex[it.id] ?: Int.MAX_VALUE }
        .thenBy { it.defaultOrder },
    )
  }

  fun packSecondaryRows(
    moduleIds: List<String>,
    sizes: Map<String, WidgetSizePreset>,
    autoFillEmptySpace: Boolean = true,
  ): List<DashboardRow> {
    val rows = mutableListOf<DashboardRow>()
    var pendingId: String? = null
    var pendingSize: WidgetSizePreset? = null

    for (id in moduleIds) {
      val size = sizes[id] ?: WidgetSizePreset.COMPACT
      if (size.colSpan >= 2) {
        if (pendingId != null && pendingSize != null) {
          rows.add(
            DashboardRow(
              moduleIds = listOf(pendingId),
              rowWeight = pendingSize.rowWeight,
              autoExpanded = autoFillEmptySpace,
            ),
          )
          pendingId = null
          pendingSize = null
        }
        rows.add(
          DashboardRow(
            moduleIds = listOf(id),
            rowWeight = size.rowWeight,
            autoExpanded = false,
          ),
        )
      } else {
        if (pendingId == null || pendingSize == null) {
          pendingId = id
          pendingSize = size
        } else {
          rows.add(
            DashboardRow(
              moduleIds = listOf(pendingId, id),
              rowWeight = max(pendingSize.rowWeight, size.rowWeight),
              autoExpanded = false,
            ),
          )
          pendingId = null
          pendingSize = null
        }
      }
    }

    if (pendingId != null && pendingSize != null) {
      rows.add(
        DashboardRow(
          moduleIds = listOf(pendingId),
          rowWeight = pendingSize.rowWeight,
          autoExpanded = autoFillEmptySpace,
        ),
      )
    }

    return rows
  }
}
