package com.drivedash.launcher.core.contracts

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DockSizingTest {
  @Test
  fun buttonSizes_strictlyIncreaseAndExpandIconsInIconOnlyMode() {
    val sizes = DockButtonSize.entries
    for (i in 0 until sizes.lastIndex) {
      assertTrue(sizes[i + 1].dockWidthDp > sizes[i].dockWidthDp)
      assertTrue(sizes[i + 1].buttonWidthDp > sizes[i].buttonWidthDp)
      assertTrue(sizes[i + 1].buttonHeightDp > sizes[i].buttonHeightDp)
      assertTrue(sizes[i + 1].iconWithLabelDp > sizes[i].iconWithLabelDp)
      assertTrue(sizes[i + 1].iconOnlyDp > sizes[i].iconOnlyDp)
    }
    sizes.forEach { preset ->
      assertTrue(preset.iconOnlyDp > preset.iconWithLabelDp)
      assertEquals(preset.iconWithLabelDp, DockSizing.effectiveIconSizeDp(preset, showLabels = true))
      assertEquals(preset.iconOnlyDp, DockSizing.effectiveIconSizeDp(preset, showLabels = false))
    }
  }

  @Test
  fun labelSizes_strictlyIncrease() {
    val labels = DockLabelSize.entries
    assertEquals(11f, labels.first().fontSizeSp, 0.001f)
    assertEquals(17f, labels.last().fontSizeSp, 0.001f)
    for (i in 0 until labels.lastIndex) {
      assertTrue(labels[i + 1].fontSizeSp > labels[i].fontSizeSp)
    }
  }

  @Test
  fun effectiveButtonHeight_preventsClippingWhenSmallButtonUsesXlText() {
    val compactWithXlText = DockSizing.effectiveButtonHeightDp(
      buttonSize = DockButtonSize.COMPACT,
      showLabels = true,
      labelSize = DockLabelSize.XLARGE,
    )
    assertTrue(compactWithXlText >= DockButtonSize.COMPACT.iconWithLabelDp + 17 + 24)

    val compactIconOnly = DockSizing.effectiveButtonHeightDp(
      buttonSize = DockButtonSize.COMPACT,
      showLabels = false,
      labelSize = DockLabelSize.XLARGE,
    )
    assertEquals(DockButtonSize.COMPACT.buttonHeightDp, compactIconOnly)
  }
}
