package com.drivedash.launcher.core.contracts

data class LauncherSettings(
  val unitSystem: UnitSystem = UnitSystem.IMPERIAL,
  val themeMode: ThemeMode = ThemeMode.AUTO,
  val autoThemeTrigger: AutoThemeTrigger = AutoThemeTrigger.SUNRISE_SUNSET,
  val keepScreenOn: Boolean = true,
  val demoModeEnabled: Boolean = false,
  val showDemoButton: Boolean = true,
  val use24HourClock: Boolean = false,
  val useGpsTime: Boolean = false,
  val compassStyle: CompassStyle = CompassStyle.ROUND,
  val autoFillEmptySpaces: Boolean = true,
  val heroWidthPreset: HeroWidthPreset = HeroWidthPreset.BALANCED,
  val widgetSizes: Map<String, WidgetSizePreset> = emptyMap(),
  val moduleOrder: List<String> = emptyList(),
  val customDockButtons: List<CustomDockButton> = emptyList(),
  val dockButtonSize: DockButtonSize = DockButtonSize.MEDIUM,
  val showDockLabels: Boolean = true,
  val dockLabelSize: DockLabelSize = DockLabelSize.MEDIUM,
  val pinnedAppPackages: List<String> = emptyList(),
  val enabledModuleIds: Set<String> = emptySet(),
  val enabledExtensionIds: Set<String> = emptySet(),
)
