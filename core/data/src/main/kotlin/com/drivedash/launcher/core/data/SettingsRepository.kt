package com.drivedash.launcher.core.data

import android.content.Context
import android.content.SharedPreferences
import com.drivedash.launcher.core.contracts.AppLanguage
import com.drivedash.launcher.core.contracts.AutoThemeTrigger
import com.drivedash.launcher.core.contracts.CompassStyle
import com.drivedash.launcher.core.contracts.CustomDockButton
import com.drivedash.launcher.core.contracts.DockButtonIcon
import com.drivedash.launcher.core.contracts.DockButtonSize
import com.drivedash.launcher.core.contracts.DockLabelSize
import com.drivedash.launcher.core.contracts.HeroWidthPreset
import com.drivedash.launcher.core.contracts.LauncherSettings
import java.util.UUID
import com.drivedash.launcher.core.contracts.ThemeMode
import com.drivedash.launcher.core.contracts.TripMetrics
import com.drivedash.launcher.core.contracts.TripSlot
import com.drivedash.launcher.core.contracts.TripTelemetry
import com.drivedash.launcher.core.contracts.UnitSystem
import com.drivedash.launcher.core.contracts.WeatherCondition
import com.drivedash.launcher.core.contracts.WeatherTelemetry
import com.drivedash.launcher.core.contracts.WidgetSizePreset
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * SharedPreferences-backed persistence for launcher settings, trip counters, and
 * cached weather so the head unit boots immediately with the driver's last state.
 */
class SettingsRepository(context: Context) {
  private val prefs: SharedPreferences =
    context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

  private val _settings = MutableStateFlow(loadSettings())
  val settings: StateFlow<LauncherSettings> = _settings.asStateFlow()

  fun seedDefaultsIfUnset(
    defaultModuleIds: Set<String>,
    defaultExtensionIds: Set<String>,
  ) {
    if (!prefs.contains(KEY_PLUGINS_INITIALIZED)) {
      prefs.edit()
        .putBoolean(KEY_PLUGINS_INITIALIZED, true)
        .putStringSet(KEY_ENABLED_MODULES, defaultModuleIds)
        .putStringSet(KEY_ENABLED_EXTENSIONS, defaultExtensionIds)
        .apply()
      _settings.value = loadSettings()
    } else {
      // Ensure newly added modules/extensions appear enabled on upgrades unless explicitly disabled.
      val known = prefs.getStringSet(KEY_KNOWN_PLUGINS, emptySet()).orEmpty()
      val newModules = defaultModuleIds.filter { it !in known }
      val newExtensions = defaultExtensionIds.filter { it !in known }
      if (newModules.isNotEmpty() || newExtensions.isNotEmpty()) {
        val currentModules = prefs.getStringSet(KEY_ENABLED_MODULES, defaultModuleIds).orEmpty().toMutableSet()
        val currentExtensions = prefs.getStringSet(KEY_ENABLED_EXTENSIONS, defaultExtensionIds).orEmpty().toMutableSet()
        currentModules.addAll(newModules)
        currentExtensions.addAll(newExtensions)
        val updatedKnown = known.toMutableSet().apply {
          addAll(defaultModuleIds)
          addAll(defaultExtensionIds)
        }
        prefs.edit()
          .putStringSet(KEY_ENABLED_MODULES, currentModules)
          .putStringSet(KEY_ENABLED_EXTENSIONS, currentExtensions)
          .putStringSet(KEY_KNOWN_PLUGINS, updatedKnown)
          .apply()
        _settings.value = loadSettings()
      }
    }
    if (!prefs.contains(KEY_KNOWN_PLUGINS)) {
      val known = defaultModuleIds + defaultExtensionIds
      prefs.edit().putStringSet(KEY_KNOWN_PLUGINS, known).apply()
    }
  }

  fun setAppLanguage(language: AppLanguage) {
    prefs.edit().putString(KEY_APP_LANGUAGE, language.name).apply()
    _settings.value = _settings.value.copy(appLanguage = language)
  }

  fun setUnitSystem(unitSystem: UnitSystem) {
    prefs.edit().putString(KEY_UNIT_SYSTEM, unitSystem.name).apply()
    _settings.value = _settings.value.copy(unitSystem = unitSystem)
  }

  fun toggleUnitSystem() {
    val next = if (_settings.value.unitSystem == UnitSystem.IMPERIAL) {
      UnitSystem.METRIC
    } else {
      UnitSystem.IMPERIAL
    }
    setUnitSystem(next)
  }

  fun setThemeMode(themeMode: ThemeMode) {
    prefs.edit().putString(KEY_THEME_MODE, themeMode.name).apply()
    _settings.value = _settings.value.copy(themeMode = themeMode)
  }

  fun setAutoThemeTrigger(trigger: AutoThemeTrigger) {
    prefs.edit().putString(KEY_AUTO_THEME_TRIGGER, trigger.name).apply()
    _settings.value = _settings.value.copy(autoThemeTrigger = trigger)
  }

  fun toggleThemeMode() {
    val next = when (_settings.value.themeMode) {
      ThemeMode.AUTO -> ThemeMode.LIGHT
      ThemeMode.LIGHT -> ThemeMode.DARK
      ThemeMode.DARK -> ThemeMode.AUTO
    }
    setThemeMode(next)
  }

  fun saveLastCoordinates(latitude: Double, longitude: Double) {
    prefs.edit()
      .putLong(KEY_LAST_LAT_BITS, java.lang.Double.doubleToRawLongBits(latitude))
      .putLong(KEY_LAST_LON_BITS, java.lang.Double.doubleToRawLongBits(longitude))
      .apply()
  }

  fun loadLastCoordinates(): Pair<Double, Double>? {
    if (!prefs.contains(KEY_LAST_LAT_BITS) || !prefs.contains(KEY_LAST_LON_BITS)) return null
    val lat = readDouble(KEY_LAST_LAT_BITS)
    val lon = readDouble(KEY_LAST_LON_BITS)
    return if (lat.isFinite() && lon.isFinite()) lat to lon else null
  }

  fun setKeepScreenOn(enabled: Boolean) {
    prefs.edit().putBoolean(KEY_KEEP_SCREEN_ON, enabled).apply()
    _settings.value = _settings.value.copy(keepScreenOn = enabled)
  }

  fun setDemoMode(enabled: Boolean) {
    prefs.edit().putBoolean(KEY_DEMO_MODE, enabled).apply()
    _settings.value = _settings.value.copy(demoModeEnabled = enabled)
  }

  fun setShowDemoButton(enabled: Boolean) {
    prefs.edit().putBoolean(KEY_SHOW_DEMO_BUTTON, enabled).apply()
    _settings.value = _settings.value.copy(showDemoButton = enabled)
  }

  fun setDockButtonSize(size: DockButtonSize) {
    prefs.edit().putString(KEY_DOCK_BUTTON_SIZE, size.name).apply()
    _settings.value = _settings.value.copy(dockButtonSize = size)
  }

  fun setShowDockLabels(show: Boolean) {
    prefs.edit().putBoolean(KEY_SHOW_DOCK_LABELS, show).apply()
    _settings.value = _settings.value.copy(showDockLabels = show)
  }

  fun setDockLabelSize(size: DockLabelSize) {
    prefs.edit().putString(KEY_DOCK_LABEL_SIZE, size.name).apply()
    _settings.value = _settings.value.copy(dockLabelSize = size)
  }

  fun setAutoFillEmptySpaces(enabled: Boolean) {
    prefs.edit().putBoolean(KEY_AUTO_FILL_SPACES, enabled).apply()
    _settings.value = _settings.value.copy(autoFillEmptySpaces = enabled)
  }

  fun setHeroWidthPreset(preset: HeroWidthPreset) {
    prefs.edit().putString(KEY_HERO_WIDTH, preset.name).apply()
    _settings.value = _settings.value.copy(heroWidthPreset = preset)
  }

  fun setWidgetSize(moduleId: String, size: WidgetSizePreset) {
    val updated = _settings.value.widgetSizes.toMutableMap()
    updated[moduleId] = size
    saveWidgetSizes(updated)
    _settings.value = _settings.value.copy(widgetSizes = updated)
  }

  fun cycleWidgetSize(moduleId: String) {
    val current = _settings.value.widgetSizes[moduleId] ?: WidgetSizePreset.COMPACT
    setWidgetSize(moduleId, current.next())
  }

  fun moveModuleOrder(moduleId: String, delta: Int, currentOrderedIds: List<String>) {
    val list = currentOrderedIds.toMutableList()
    val index = list.indexOf(moduleId)
    if (index < 0) return
    val targetIndex = (index + delta).coerceIn(0, list.lastIndex)
    if (targetIndex == index) return
    list.removeAt(index)
    list.add(targetIndex, moduleId)
    prefs.edit().putString(KEY_MODULE_ORDER, list.joinToString(",")).apply()
    _settings.value = _settings.value.copy(moduleOrder = list)
  }

  fun resetWidgetLayout() {
    prefs.edit()
      .remove(KEY_HERO_WIDTH)
      .remove(KEY_WIDGET_SIZES)
      .remove(KEY_MODULE_ORDER)
      .putBoolean(KEY_AUTO_FILL_SPACES, true)
      .apply()
    _settings.value = _settings.value.copy(
      autoFillEmptySpaces = true,
      heroWidthPreset = HeroWidthPreset.BALANCED,
      widgetSizes = emptyMap(),
      moduleOrder = emptyList(),
    )
  }

  private fun saveWidgetSizes(sizes: Map<String, WidgetSizePreset>) {
    val serialized = sizes.entries.joinToString(",") { (id, preset) -> "$id:${preset.name}" }
    prefs.edit().putString(KEY_WIDGET_SIZES, serialized).apply()
  }

  fun setUse24HourClock(enabled: Boolean) {
    prefs.edit().putBoolean(KEY_24H_CLOCK, enabled).apply()
    _settings.value = _settings.value.copy(use24HourClock = enabled)
  }

  fun setUseGpsTime(enabled: Boolean) {
    prefs.edit().putBoolean(KEY_USE_GPS_TIME, enabled).apply()
    _settings.value = _settings.value.copy(useGpsTime = enabled)
  }

  fun setCompassStyle(style: CompassStyle) {
    prefs.edit().putString(KEY_COMPASS_STYLE, style.name).apply()
    _settings.value = _settings.value.copy(compassStyle = style)
  }

  fun togglePinnedApp(packageName: String, defaultLabel: String = packageName.substringAfterLast('.')) {
    val current = _settings.value.customDockButtons
    if (current.any { it.packageName == packageName }) {
      val updated = current.filterNot { it.packageName == packageName }
      saveCustomDockButtons(updated)
    } else {
      addCustomDockButton(
        packageName = packageName,
        customLabel = defaultLabel,
        iconStyle = DockButtonIcon.APP_ICON,
      )
    }
  }

  fun addCustomDockButton(
    packageName: String,
    customLabel: String,
    iconStyle: DockButtonIcon = DockButtonIcon.APP_ICON,
  ): CustomDockButton {
    val trimmedPackage = packageName.trim()
    val cleanLabel = customLabel.trim().ifEmpty { trimmedPackage.substringAfterLast('.') }
    val newButton = CustomDockButton(
      id = UUID.randomUUID().toString(),
      packageName = trimmedPackage,
      customLabel = cleanLabel,
      iconStyle = iconStyle,
    )
    val updated = _settings.value.customDockButtons + newButton
    saveCustomDockButtons(updated)
    return newButton
  }

  fun updateCustomDockButton(button: CustomDockButton) {
    val trimmedPackage = button.packageName.trim()
    val cleanLabel = button.customLabel.trim().ifEmpty { trimmedPackage.substringAfterLast('.') }
    val normalized = button.copy(packageName = trimmedPackage, customLabel = cleanLabel)
    val updated = _settings.value.customDockButtons.map { existing ->
      if (existing.id == normalized.id) normalized else existing
    }
    saveCustomDockButtons(updated)
  }

  fun removeCustomDockButton(buttonId: String) {
    val updated = _settings.value.customDockButtons.filterNot { it.id == buttonId }
    saveCustomDockButtons(updated)
  }

  fun moveCustomDockButton(buttonId: String, delta: Int) {
    val list = _settings.value.customDockButtons.toMutableList()
    val index = list.indexOfFirst { it.id == buttonId }
    if (index < 0) return
    val targetIndex = (index + delta).coerceIn(0, list.lastIndex)
    if (targetIndex == index) return
    val item = list.removeAt(index)
    list.add(targetIndex, item)
    saveCustomDockButtons(list)
  }

  private fun saveCustomDockButtons(buttons: List<CustomDockButton>) {
    val encoded = CustomDockButtonCodec.encode(buttons)
    val packages = buttons.map { it.packageName }
    prefs.edit()
      .putString(KEY_CUSTOM_DOCK_BUTTONS, encoded)
      .putString(KEY_PINNED_APPS, packages.joinToString(","))
      .apply()
    _settings.value = _settings.value.copy(
      customDockButtons = buttons,
      pinnedAppPackages = packages,
    )
  }

  fun setModuleEnabled(moduleId: String, enabled: Boolean) {
    val updated = _settings.value.enabledModuleIds.toMutableSet()
    if (enabled) updated.add(moduleId) else updated.remove(moduleId)
    prefs.edit().putStringSet(KEY_ENABLED_MODULES, updated).apply()
    _settings.value = _settings.value.copy(enabledModuleIds = updated)
  }

  fun setExtensionEnabled(extensionId: String, enabled: Boolean) {
    val updated = _settings.value.enabledExtensionIds.toMutableSet()
    if (enabled) updated.add(extensionId) else updated.remove(extensionId)
    prefs.edit().putStringSet(KEY_ENABLED_EXTENSIONS, updated).apply()
    _settings.value = _settings.value.copy(enabledExtensionIds = updated)
  }

  fun saveLastObd2Address(address: String?) {
    if (address.isNullOrBlank()) {
      prefs.edit().remove(KEY_OBD2_LAST_ADDRESS).apply()
    } else {
      prefs.edit().putString(KEY_OBD2_LAST_ADDRESS, address).apply()
    }
  }

  fun loadLastObd2Address(): String? =
    prefs.getString(KEY_OBD2_LAST_ADDRESS, null)?.takeIf { it.isNotBlank() }

  fun setObd2AutoConnect(enabled: Boolean) {
    prefs.edit().putBoolean(KEY_OBD2_AUTO_CONNECT, enabled).apply()
  }

  fun loadObd2AutoConnect(): Boolean =
    prefs.getBoolean(KEY_OBD2_AUTO_CONNECT, true)

  fun saveFatigueThresholdMinutes(minutes: Int) {
    val safeMinutes = minutes.coerceAtLeast(0)
    prefs.edit().putInt(KEY_FATIGUE_THRESHOLD_MIN, safeMinutes).apply()
    _settings.value = _settings.value.copy(fatigueThresholdMinutes = safeMinutes)
  }

  fun loadFatigueThresholdMinutes(): Int =
    prefs.getInt(KEY_FATIGUE_THRESHOLD_MIN, 120)

  fun saveInclinometerZero(pitchDeg: Float, rollDeg: Float) {
    prefs.edit()
      .putFloat(KEY_INCLINOMETER_ZERO_PITCH, pitchDeg)
      .putFloat(KEY_INCLINOMETER_ZERO_ROLL, rollDeg)
      .apply()
  }

  fun loadInclinometerZeroPitch(): Float =
    prefs.getFloat(KEY_INCLINOMETER_ZERO_PITCH, 0f)

  fun loadInclinometerZeroRoll(): Float =
    prefs.getFloat(KEY_INCLINOMETER_ZERO_ROLL, 0f)

  fun saveTripTelemetry(trip: TripTelemetry) {
    prefs.edit()
      .putString(KEY_TRIP_SLOT, trip.activeSlot.name)
      .putLong(KEY_TRIP_A_DIST_BITS, java.lang.Double.doubleToRawLongBits(trip.tripA.distanceMeters))
      .putLong(KEY_TRIP_A_TIME, trip.tripA.elapsedMovingMs)
      .putFloat(KEY_TRIP_A_MAX, trip.tripA.maxSpeedMps)
      .putLong(KEY_TRIP_B_DIST_BITS, java.lang.Double.doubleToRawLongBits(trip.tripB.distanceMeters))
      .putLong(KEY_TRIP_B_TIME, trip.tripB.elapsedMovingMs)
      .putFloat(KEY_TRIP_B_MAX, trip.tripB.maxSpeedMps)
      .putLong(KEY_ODOMETER_BITS, java.lang.Double.doubleToRawLongBits(trip.odometerMeters))
      .apply()
  }

  fun loadTripTelemetry(): TripTelemetry {
    val slotName = prefs.getString(KEY_TRIP_SLOT, TripSlot.TRIP_A.name)
    val slot = runCatching { TripSlot.valueOf(slotName ?: TripSlot.TRIP_A.name) }
      .getOrDefault(TripSlot.TRIP_A)
    return TripTelemetry(
      activeSlot = slot,
      tripA = TripMetrics(
        distanceMeters = readDouble(KEY_TRIP_A_DIST_BITS),
        elapsedMovingMs = prefs.getLong(KEY_TRIP_A_TIME, 0L),
        maxSpeedMps = prefs.getFloat(KEY_TRIP_A_MAX, 0f),
      ),
      tripB = TripMetrics(
        distanceMeters = readDouble(KEY_TRIP_B_DIST_BITS),
        elapsedMovingMs = prefs.getLong(KEY_TRIP_B_TIME, 0L),
        maxSpeedMps = prefs.getFloat(KEY_TRIP_B_MAX, 0f),
      ),
      odometerMeters = readDouble(KEY_ODOMETER_BITS),
    )
  }

  fun saveCachedWeather(weather: WeatherTelemetry) {
    val temp = weather.temperatureCelsius ?: return
    val editor = prefs.edit()
      .putLong(KEY_WEATHER_TEMP_BITS, java.lang.Double.doubleToRawLongBits(temp))
      .putString(KEY_WEATHER_COND, weather.condition.name)
      .putString(KEY_WEATHER_LABEL, weather.conditionLabel)
      .putBoolean(KEY_WEATHER_IS_DAY, weather.isDay)
      .putLong(KEY_WEATHER_UPDATED, weather.updatedAtMs ?: System.currentTimeMillis())

    weather.feelsLikeCelsius?.let { feelsLike ->
      editor.putLong(KEY_WEATHER_FEELS_BITS, java.lang.Double.doubleToRawLongBits(feelsLike))
    }
    weather.windSpeedMps?.let { windSpeed ->
      editor.putFloat(KEY_WEATHER_WIND, windSpeed)
    }
    weather.humidityPercent?.let { humidity ->
      editor.putInt(KEY_WEATHER_HUMIDITY, humidity)
    }
    editor.apply()
  }

  fun loadCachedWeather(): WeatherTelemetry? {
    if (!prefs.contains(KEY_WEATHER_TEMP_BITS)) return null
    val conditionName = prefs.getString(KEY_WEATHER_COND, WeatherCondition.UNKNOWN.name)
    val condition = runCatching { WeatherCondition.valueOf(conditionName ?: "UNKNOWN") }
      .getOrDefault(WeatherCondition.UNKNOWN)
    return WeatherTelemetry(
      temperatureCelsius = readDouble(KEY_WEATHER_TEMP_BITS),
      feelsLikeCelsius = if (prefs.contains(KEY_WEATHER_FEELS_BITS)) readDouble(KEY_WEATHER_FEELS_BITS) else null,
      windSpeedMps = if (prefs.contains(KEY_WEATHER_WIND)) prefs.getFloat(KEY_WEATHER_WIND, 0f) else null,
      humidityPercent = if (prefs.contains(KEY_WEATHER_HUMIDITY)) prefs.getInt(KEY_WEATHER_HUMIDITY, 0) else null,
      condition = condition,
      conditionLabel = prefs.getString(KEY_WEATHER_LABEL, "Cached") ?: "Cached",
      isDay = prefs.getBoolean(KEY_WEATHER_IS_DAY, true),
      updatedAtMs = prefs.getLong(KEY_WEATHER_UPDATED, 0L).takeIf { it > 0L },
      isCached = true,
      isSimulated = false,
      isLoading = false,
      errorMessage = null,
    )
  }

  private fun readDouble(key: String, default: Double = 0.0): Double {
    return if (prefs.contains(key)) {
      java.lang.Double.longBitsToDouble(prefs.getLong(key, 0L))
    } else {
      default
    }
  }

  private fun loadSettings(): LauncherSettings {
    val appLanguageName = prefs.getString(KEY_APP_LANGUAGE, AppLanguage.SYSTEM.name)
    val unitName = prefs.getString(KEY_UNIT_SYSTEM, UnitSystem.IMPERIAL.name)
    val themeName = prefs.getString(KEY_THEME_MODE, ThemeMode.AUTO.name)
    val autoThemeTriggerName = prefs.getString(KEY_AUTO_THEME_TRIGGER, AutoThemeTrigger.SUNRISE_SUNSET.name)
    val heroWidthName = prefs.getString(KEY_HERO_WIDTH, HeroWidthPreset.BALANCED.name)
    val pinnedRaw = prefs.getString(KEY_PINNED_APPS, "").orEmpty()
    val pinned = if (pinnedRaw.isBlank()) emptyList() else pinnedRaw.split(",").filter { it.isNotBlank() }

    val orderRaw = prefs.getString(KEY_MODULE_ORDER, "").orEmpty()
    val order = if (orderRaw.isBlank()) emptyList() else orderRaw.split(",").filter { it.isNotBlank() }

    val sizesRaw = prefs.getString(KEY_WIDGET_SIZES, "").orEmpty()
    val sizes = if (sizesRaw.isBlank()) {
      emptyMap()
    } else {
      sizesRaw.split(",")
        .mapNotNull { entry ->
          val parts = entry.split(":")
          if (parts.size == 2) {
            val preset = runCatching { WidgetSizePreset.valueOf(parts[1]) }.getOrNull()
            if (preset != null) parts[0] to preset else null
          } else {
            null
          }
        }
        .toMap()
    }

    val customButtonsRaw = prefs.getString(KEY_CUSTOM_DOCK_BUTTONS, null)
    val customButtons = if (customButtonsRaw != null) {
      CustomDockButtonCodec.decode(customButtonsRaw)
    } else if (pinned.isNotEmpty()) {
      // Migrate legacy pinned app packages seamlessly into CustomDockButton entries.
      pinned.map { pkg ->
        CustomDockButton(
          id = "migrated_$pkg",
          packageName = pkg,
          customLabel = pkg.substringAfterLast('.').replaceFirstChar { it.uppercase() },
          iconStyle = DockButtonIcon.APP_ICON,
        )
      }
    } else {
      emptyList()
    }

    val compassStyleName = prefs.getString(KEY_COMPASS_STYLE, CompassStyle.ROUND.name)
    val dockButtonSizeName = prefs.getString(KEY_DOCK_BUTTON_SIZE, DockButtonSize.MEDIUM.name)
    val dockLabelSizeName = prefs.getString(KEY_DOCK_LABEL_SIZE, DockLabelSize.MEDIUM.name)

    return LauncherSettings(
      appLanguage = runCatching { AppLanguage.valueOf(appLanguageName ?: AppLanguage.SYSTEM.name) }
        .getOrDefault(AppLanguage.SYSTEM),
      unitSystem = runCatching { UnitSystem.valueOf(unitName ?: UnitSystem.IMPERIAL.name) }
        .getOrDefault(UnitSystem.IMPERIAL),
      themeMode = runCatching { ThemeMode.valueOf(themeName ?: ThemeMode.AUTO.name) }
        .getOrDefault(ThemeMode.AUTO),
      autoThemeTrigger = runCatching {
        AutoThemeTrigger.valueOf(autoThemeTriggerName ?: AutoThemeTrigger.SUNRISE_SUNSET.name)
      }.getOrDefault(AutoThemeTrigger.SUNRISE_SUNSET),
      keepScreenOn = prefs.getBoolean(KEY_KEEP_SCREEN_ON, true),
      demoModeEnabled = prefs.getBoolean(KEY_DEMO_MODE, false),
      showDemoButton = prefs.getBoolean(KEY_SHOW_DEMO_BUTTON, true),
      use24HourClock = prefs.getBoolean(KEY_24H_CLOCK, false),
      useGpsTime = prefs.getBoolean(KEY_USE_GPS_TIME, false),
      fatigueThresholdMinutes = prefs.getInt(KEY_FATIGUE_THRESHOLD_MIN, 120),
      compassStyle = runCatching { CompassStyle.valueOf(compassStyleName ?: CompassStyle.ROUND.name) }
        .getOrDefault(CompassStyle.ROUND),
      autoFillEmptySpaces = prefs.getBoolean(KEY_AUTO_FILL_SPACES, true),
      heroWidthPreset = runCatching { HeroWidthPreset.valueOf(heroWidthName ?: HeroWidthPreset.BALANCED.name) }
        .getOrDefault(HeroWidthPreset.BALANCED),
      widgetSizes = sizes,
      moduleOrder = order,
      customDockButtons = customButtons,
      dockButtonSize = runCatching { DockButtonSize.valueOf(dockButtonSizeName ?: DockButtonSize.MEDIUM.name) }
        .getOrDefault(DockButtonSize.MEDIUM),
      showDockLabels = prefs.getBoolean(KEY_SHOW_DOCK_LABELS, true),
      dockLabelSize = runCatching { DockLabelSize.valueOf(dockLabelSizeName ?: DockLabelSize.MEDIUM.name) }
        .getOrDefault(DockLabelSize.MEDIUM),
      pinnedAppPackages = customButtons.map { it.packageName },
      enabledModuleIds = prefs.getStringSet(KEY_ENABLED_MODULES, emptySet()).orEmpty().toSet(),
      enabledExtensionIds = prefs.getStringSet(KEY_ENABLED_EXTENSIONS, emptySet()).orEmpty().toSet(),
    )
  }

  companion object {
    private const val PREFS_NAME = "drivedash_prefs"
    private const val KEY_PLUGINS_INITIALIZED = "plugins_initialized"
    private const val KEY_KNOWN_PLUGINS = "known_plugins"
    private const val KEY_APP_LANGUAGE = "app_language"
    private const val KEY_UNIT_SYSTEM = "unit_system"
    private const val KEY_THEME_MODE = "theme_mode"
    private const val KEY_AUTO_THEME_TRIGGER = "auto_theme_trigger"
    private const val KEY_LAST_LAT_BITS = "last_lat_bits"
    private const val KEY_LAST_LON_BITS = "last_lon_bits"
    private const val KEY_KEEP_SCREEN_ON = "keep_screen_on"
    private const val KEY_DEMO_MODE = "demo_mode"
    private const val KEY_SHOW_DEMO_BUTTON = "show_demo_button"
    private const val KEY_AUTO_FILL_SPACES = "auto_fill_spaces"
    private const val KEY_HERO_WIDTH = "hero_width_preset"
    private const val KEY_WIDGET_SIZES = "widget_sizes"
    private const val KEY_MODULE_ORDER = "module_order"
    private const val KEY_24H_CLOCK = "clock_24h"
    private const val KEY_USE_GPS_TIME = "use_gps_time"
    private const val KEY_COMPASS_STYLE = "compass_style"
    private const val KEY_CUSTOM_DOCK_BUTTONS = "custom_dock_buttons"
    private const val KEY_DOCK_BUTTON_SIZE = "dock_button_size"
    private const val KEY_SHOW_DOCK_LABELS = "show_dock_labels"
    private const val KEY_DOCK_LABEL_SIZE = "dock_label_size"
    private const val KEY_PINNED_APPS = "pinned_apps"
    private const val KEY_OBD2_LAST_ADDRESS = "obd2_last_address"
    private const val KEY_OBD2_AUTO_CONNECT = "obd2_auto_connect"
    private const val KEY_FATIGUE_THRESHOLD_MIN = "fatigue_threshold_min"
    private const val KEY_INCLINOMETER_ZERO_PITCH = "inclinometer_zero_pitch"
    private const val KEY_INCLINOMETER_ZERO_ROLL = "inclinometer_zero_roll"
    private const val KEY_ENABLED_MODULES = "enabled_modules"
    private const val KEY_ENABLED_EXTENSIONS = "enabled_extensions"

    private const val KEY_TRIP_SLOT = "trip_slot"
    private const val KEY_TRIP_A_DIST_BITS = "trip_a_dist_bits"
    private const val KEY_TRIP_A_TIME = "trip_a_time"
    private const val KEY_TRIP_A_MAX = "trip_a_max"
    private const val KEY_TRIP_B_DIST_BITS = "trip_b_dist_bits"
    private const val KEY_TRIP_B_TIME = "trip_b_time"
    private const val KEY_TRIP_B_MAX = "trip_b_max"
    private const val KEY_ODOMETER_BITS = "odometer_bits"

    private const val KEY_WEATHER_TEMP_BITS = "weather_temp_bits"
    private const val KEY_WEATHER_FEELS_BITS = "weather_feels_bits"
    private const val KEY_WEATHER_WIND = "weather_wind"
    private const val KEY_WEATHER_HUMIDITY = "weather_humidity"
    private const val KEY_WEATHER_COND = "weather_cond"
    private const val KEY_WEATHER_LABEL = "weather_label"
    private const val KEY_WEATHER_IS_DAY = "weather_is_day"
    private const val KEY_WEATHER_UPDATED = "weather_updated"
  }
}
