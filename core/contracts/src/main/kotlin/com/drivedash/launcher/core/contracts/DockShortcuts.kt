package com.drivedash.launcher.core.contracts

/**
 * Icon style options for user-defined dock shortcut buttons.
 * [APP_ICON] displays the target app's real launcher icon; other styles render
 * a crisp tinted cockpit vector icon for visual uniformity.
 */
enum class DockButtonIcon(val label: String) {
  APP_ICON("App Icon"),
  MUSIC("Music"),
  RADIO("Radio"),
  PHONE("Phone"),
  CAR("Car"),
  CAMERA("Camera"),
  CHAT("Messages"),
  PODCAST("Podcast"),
  STAR("Favorite"),
  BOLT("Quick"),
}

/**
 * Customizable size presets for the left automotive dock and its buttons.
 */
enum class DockButtonSize(
  val label: String,
  val dockWidthDp: Int,
  val buttonWidthDp: Int,
  val buttonHeightDp: Int,
  val iconWithLabelDp: Int,
  val iconOnlyDp: Int,
) {
  COMPACT("Small", dockWidthDp = 88, buttonWidthDp = 68, buttonHeightDp = 60, iconWithLabelDp = 26, iconOnlyDp = 34),
  MEDIUM("Medium", dockWidthDp = 104, buttonWidthDp = 84, buttonHeightDp = 74, iconWithLabelDp = 32, iconOnlyDp = 42),
  LARGE("Large", dockWidthDp = 122, buttonWidthDp = 100, buttonHeightDp = 88, iconWithLabelDp = 38, iconOnlyDp = 50),
  XLARGE("XL", dockWidthDp = 140, buttonWidthDp = 116, buttonHeightDp = 102, iconWithLabelDp = 44, iconOnlyDp = 58),
}

/**
 * Customizable text size presets for dock button labels.
 */
enum class DockLabelSize(
  val label: String,
  val fontSizeSp: Float,
) {
  SMALL("Small", 11f),
  MEDIUM("Medium", 13f),
  LARGE("Large", 15f),
  XLARGE("XL", 17f),
}

/**
 * Pure sizing calculations ensuring icons and text never clip for any combination
 * of [DockButtonSize], [DockLabelSize], and icon-only mode.
 */
object DockSizing {
  fun effectiveButtonHeightDp(
    buttonSize: DockButtonSize,
    showLabels: Boolean,
    labelSize: DockLabelSize,
  ): Int {
    if (!showLabels) return buttonSize.buttonHeightDp
    val requiredForContent = buttonSize.iconWithLabelDp + labelSize.fontSizeSp.toInt() + 24
    return maxOf(buttonSize.buttonHeightDp, requiredForContent)
  }

  fun effectiveIconSizeDp(
    buttonSize: DockButtonSize,
    showLabels: Boolean,
  ): Int = if (showLabels) buttonSize.iconWithLabelDp else buttonSize.iconOnlyDp
}

/**
 * A user-configured dock button pointing to any installed Android app or package name.
 */
data class CustomDockButton(
  val id: String,
  val packageName: String,
  val customLabel: String,
  val iconStyle: DockButtonIcon = DockButtonIcon.APP_ICON,
)
