package com.drivedash.launcher

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.drivedash.launcher.core.contracts.AppLanguage
import com.drivedash.launcher.core.contracts.AutoThemeTrigger
import com.drivedash.launcher.core.contracts.CompassStyle
import com.drivedash.launcher.core.contracts.CustomDockButton
import com.drivedash.launcher.core.contracts.DashboardActions
import com.drivedash.launcher.core.contracts.DashboardLayoutEngine
import com.drivedash.launcher.core.contracts.DockButtonIcon
import com.drivedash.launcher.core.contracts.DockButtonSize
import com.drivedash.launcher.core.contracts.DockLabelSize
import com.drivedash.launcher.core.contracts.HeroWidthPreset
import com.drivedash.launcher.core.contracts.LauncherSettings
import com.drivedash.launcher.core.contracts.TelemetrySnapshot
import com.drivedash.launcher.core.contracts.ThemeMode
import com.drivedash.launcher.core.contracts.TripSlot
import com.drivedash.launcher.core.contracts.UnitSystem
import com.drivedash.launcher.core.contracts.WidgetSizePreset
import com.drivedash.launcher.core.contracts.WidgetSlot
import com.drivedash.launcher.core.data.AmbientLightState
import com.drivedash.launcher.core.data.InstalledApp
import com.drivedash.launcher.core.data.SystemConnectivityState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

sealed interface LauncherOverlay {
  data object None : LauncherOverlay
  data object AppDrawer : LauncherOverlay
  data object Settings : LauncherOverlay
  data class ExtensionPanel(val extensionId: String) : LauncherOverlay
  data class DockButtonEditor(val editingButtonId: String? = null) : LauncherOverlay
}

data class LauncherUiState(
  val telemetry: TelemetrySnapshot = TelemetrySnapshot(),
  val settings: LauncherSettings = LauncherSettings(),
  val installedApps: List<InstalledApp> = emptyList(),
  val activeOverlay: LauncherOverlay = LauncherOverlay.None,
  val hasLocationPermission: Boolean = false,
  val isEditingLayout: Boolean = false,
  val ambientLight: AmbientLightState = AmbientLightState(),
  val connectivity: SystemConnectivityState = SystemConnectivityState(),
  val lastKnownCoords: Pair<Double, Double>? = null,
)

class LauncherViewModel(
  private val container: DriveDashContainer,
) : ViewModel() {
  private val activeOverlay = MutableStateFlow<LauncherOverlay>(LauncherOverlay.None)
  private val locationGranted = MutableStateFlow(container.telemetryBus.hasLocationPermission())
  private val editingLayout = MutableStateFlow(false)

  val moduleRegistry = container.moduleRegistry

  val uiState: StateFlow<LauncherUiState> = combine(
    combine(
      container.telemetryBus.snapshot,
      container.settingsRepository.settings,
      container.installedAppsRepository.apps,
    ) { telemetry, settings, apps -> Triple(telemetry, settings, apps) },
    combine(
      activeOverlay,
      locationGranted,
      editingLayout,
      container.ambientLightMonitor.state,
      container.connectivityMonitor.state,
    ) { overlay, hasLocation, isEditing, ambientLight, connectivity ->
      Triple(Pair(overlay, hasLocation), Pair(isEditing, ambientLight), connectivity)
    },
  ) { (telemetry, settings, apps), (overlayLoc, editLight, connectivity) ->
    val (overlay, hasLocation) = overlayLoc
    val (isEditing, ambientLight) = editLight
    LauncherUiState(
      telemetry = telemetry,
      settings = settings,
      installedApps = apps,
      activeOverlay = overlay,
      hasLocationPermission = hasLocation,
      isEditingLayout = isEditing,
      ambientLight = ambientLight,
      connectivity = connectivity,
      lastKnownCoords = container.settingsRepository.loadLastCoordinates(),
    )
  }.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5_000L),
    initialValue = LauncherUiState(
      telemetry = container.telemetryBus.snapshot.value,
      settings = container.settingsRepository.settings.value,
      installedApps = container.installedAppsRepository.apps.value,
      activeOverlay = activeOverlay.value,
      hasLocationPermission = locationGranted.value,
      isEditingLayout = editingLayout.value,
      ambientLight = container.ambientLightMonitor.state.value,
      connectivity = container.connectivityMonitor.state.value,
      lastKnownCoords = container.settingsRepository.loadLastCoordinates(),
    ),
  )

  val dashboardActions = DashboardActions(
    onSelectTripSlot = { slot: TripSlot -> container.telemetryBus.selectTripSlot(slot) },
    onResetActiveTrip = { container.telemetryBus.resetActiveTrip() },
    onRefreshWeather = { container.telemetryBus.refreshWeather() },
    onToggleDemoMode = { enabled -> setDemoMode(enabled) },
    onOpenExtension = { extensionId -> openExtension(extensionId) },
    onResetDriveSession = { container.telemetryBus.resetDriveSession() },
    onCycleFatigueThreshold = { container.telemetryBus.cycleFatigueThreshold() },
    onCalibrateInclinometer = { container.telemetryBus.calibrateInclinometer() },
    onResetPeakG = { container.telemetryBus.resetPeakG() },
  )

  fun onStart() {
    locationGranted.value = container.telemetryBus.hasLocationPermission()
    container.telemetryBus.start()
    container.ambientLightMonitor.onActivityStart()
    container.connectivityMonitor.start()
    container.obd2Adapter.start()
    container.phoneController.start()
    container.localMediaPlayer.refreshPermissionAndScan()
    container.installedAppsRepository.refresh()
  }

  fun onStop() {
    container.ambientLightMonitor.onActivityStop()
    container.connectivityMonitor.stop()
    container.telemetryBus.stop()
  }

  override fun onCleared() {
    container.obd2Adapter.stop()
    container.localMediaPlayer.release()
    container.radioTuner.release()
    container.phoneController.release()
    super.onCleared()
  }

  fun refreshApps() {
    container.installedAppsRepository.refresh()
  }

  fun onLocationPermissionResult() {
    locationGranted.value = container.telemetryBus.hasLocationPermission()
    container.telemetryBus.onLocationPermissionChanged()
  }

  fun onBluetoothPermissionResult() {
    container.obd2Adapter.onPermissionChanged()
    container.phoneController.refreshState()
    container.connectivityMonitor.refresh()
  }

  fun onMediaAudioPermissionResult() {
    container.localMediaPlayer.refreshPermissionAndScan()
  }

  fun onPhonePermissionResult() {
    container.phoneController.refreshState()
  }

  fun goHome() {
    activeOverlay.value = LauncherOverlay.None
    editingLayout.value = false
  }

  fun toggleAppDrawer() {
    editingLayout.value = false
    activeOverlay.value = if (activeOverlay.value is LauncherOverlay.AppDrawer) {
      LauncherOverlay.None
    } else {
      container.installedAppsRepository.refresh()
      LauncherOverlay.AppDrawer
    }
  }

  fun toggleSettings() {
    editingLayout.value = false
    activeOverlay.value = if (activeOverlay.value is LauncherOverlay.Settings) {
      LauncherOverlay.None
    } else {
      LauncherOverlay.Settings
    }
  }

  fun toggleEditLayout() {
    activeOverlay.value = LauncherOverlay.None
    editingLayout.value = !editingLayout.value
  }

  fun startEditLayout() {
    activeOverlay.value = LauncherOverlay.None
    editingLayout.value = true
  }

  fun setEditLayout(editing: Boolean) {
    editingLayout.value = editing
  }

  fun openExtension(extensionId: String) {
    editingLayout.value = false
    activeOverlay.value = if (
      activeOverlay.value is LauncherOverlay.ExtensionPanel &&
      (activeOverlay.value as LauncherOverlay.ExtensionPanel).extensionId == extensionId
    ) {
      LauncherOverlay.None
    } else {
      LauncherOverlay.ExtensionPanel(extensionId)
    }
  }

  fun launchApp(packageName: String): Boolean {
    val launched = container.installedAppsRepository.launchApp(packageName)
    if (launched) {
      activeOverlay.value = LauncherOverlay.None
      editingLayout.value = false
    }
    return launched
  }

  fun togglePinnedApp(packageName: String) {
    val label = container.installedAppsRepository.apps.value
      .firstOrNull { it.packageName == packageName }
      ?.label
      ?: packageName.substringAfterLast('.')
    container.settingsRepository.togglePinnedApp(packageName, label)
  }

  fun openAddDockButton() {
    editingLayout.value = false
    container.installedAppsRepository.refresh()
    activeOverlay.value = LauncherOverlay.DockButtonEditor(editingButtonId = null)
  }

  fun openEditDockButton(buttonId: String) {
    editingLayout.value = false
    container.installedAppsRepository.refresh()
    activeOverlay.value = LauncherOverlay.DockButtonEditor(editingButtonId = buttonId)
  }

  fun saveCustomDockButton(
    editingButtonId: String?,
    packageName: String,
    customLabel: String,
    iconStyle: DockButtonIcon,
  ) {
    if (packageName.isBlank()) return
    if (editingButtonId == null) {
      container.settingsRepository.addCustomDockButton(
        packageName = packageName,
        customLabel = customLabel,
        iconStyle = iconStyle,
      )
    } else {
      container.settingsRepository.updateCustomDockButton(
        CustomDockButton(
          id = editingButtonId,
          packageName = packageName,
          customLabel = customLabel,
          iconStyle = iconStyle,
        ),
      )
    }
    activeOverlay.value = LauncherOverlay.Settings
  }

  fun deleteCustomDockButton(buttonId: String) {
    container.settingsRepository.removeCustomDockButton(buttonId)
    val overlay = activeOverlay.value
    if (overlay is LauncherOverlay.DockButtonEditor && overlay.editingButtonId == buttonId) {
      activeOverlay.value = LauncherOverlay.Settings
    }
  }

  fun moveCustomDockButton(buttonId: String, delta: Int) {
    container.settingsRepository.moveCustomDockButton(buttonId, delta)
  }

  fun setDockButtonSize(size: DockButtonSize) {
    container.settingsRepository.setDockButtonSize(size)
  }

  fun setShowDockLabels(show: Boolean) {
    container.settingsRepository.setShowDockLabels(show)
  }

  fun setDockLabelSize(size: DockLabelSize) {
    container.settingsRepository.setDockLabelSize(size)
  }

  fun setAppLanguage(language: AppLanguage) {
    container.settingsRepository.setAppLanguage(language)
  }

  fun setUnitSystem(unitSystem: UnitSystem) {
    container.settingsRepository.setUnitSystem(unitSystem)
  }

  fun toggleUnitSystem() {
    container.settingsRepository.toggleUnitSystem()
  }

  fun setThemeMode(themeMode: ThemeMode) {
    container.settingsRepository.setThemeMode(themeMode)
  }

  fun setAutoThemeTrigger(trigger: AutoThemeTrigger) {
    container.settingsRepository.setAutoThemeTrigger(trigger)
  }

  fun setLightSensorEnabled(enabled: Boolean) {
    container.ambientLightMonitor.setEnabled(enabled)
  }

  fun toggleThemeMode() {
    container.settingsRepository.toggleThemeMode()
  }

  fun setKeepScreenOn(enabled: Boolean) {
    container.settingsRepository.setKeepScreenOn(enabled)
  }

  fun setUse24HourClock(enabled: Boolean) {
    container.settingsRepository.setUse24HourClock(enabled)
  }

  fun setUseGpsTime(enabled: Boolean) {
    container.settingsRepository.setUseGpsTime(enabled)
  }

  fun setFatigueThresholdMinutes(minutes: Int) {
    container.telemetryBus.setFatigueThresholdMinutes(minutes)
  }

  fun setCompassStyle(style: CompassStyle) {
    container.settingsRepository.setCompassStyle(style)
  }

  fun setDemoMode(enabled: Boolean) {
    container.settingsRepository.setDemoMode(enabled)
    container.telemetryBus.setDemoMode(enabled)
  }

  fun toggleDemoMode() {
    setDemoMode(!container.settingsRepository.settings.value.demoModeEnabled)
  }

  fun setShowDemoButton(enabled: Boolean) {
    container.settingsRepository.setShowDemoButton(enabled)
  }

  fun setAutoFillEmptySpaces(enabled: Boolean) {
    container.settingsRepository.setAutoFillEmptySpaces(enabled)
  }

  fun setHeroWidthPreset(preset: HeroWidthPreset) {
    container.settingsRepository.setHeroWidthPreset(preset)
  }

  fun cycleHeroWidth() {
    val next = container.settingsRepository.settings.value.heroWidthPreset.next()
    container.settingsRepository.setHeroWidthPreset(next)
  }

  fun cycleWidgetSize(moduleId: String) {
    container.settingsRepository.cycleWidgetSize(moduleId)
  }

  fun setWidgetSize(moduleId: String, size: WidgetSizePreset) {
    container.settingsRepository.setWidgetSize(moduleId, size)
  }

  fun moveWidget(moduleId: String, delta: Int) {
    val settings = container.settingsRepository.settings.value
    val enabledSecondary = DashboardLayoutEngine.applyModuleOrder(
      modules = moduleRegistry.enabledModules(settings.enabledModuleIds)
        .filter { it.preferredSlot == WidgetSlot.SECONDARY_GRID },
      customOrder = settings.moduleOrder,
    )
    val orderedIds = enabledSecondary.map { it.id }
    container.settingsRepository.moveModuleOrder(moduleId, delta, orderedIds)
  }

  fun resetWidgetLayout() {
    container.settingsRepository.resetWidgetLayout()
  }

  fun setModuleEnabled(moduleId: String, enabled: Boolean) {
    container.settingsRepository.setModuleEnabled(moduleId, enabled)
  }

  fun setExtensionEnabled(extensionId: String, enabled: Boolean) {
    container.settingsRepository.setExtensionEnabled(extensionId, enabled)
    val overlay = activeOverlay.value
    if (!enabled && overlay is LauncherOverlay.ExtensionPanel && overlay.extensionId == extensionId) {
      activeOverlay.value = LauncherOverlay.None
    }
  }

  fun resetOdometer() {
    container.telemetryBus.resetOdometer()
  }

  companion object {
    fun factory(container: DriveDashContainer): ViewModelProvider.Factory =
      object : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
          return LauncherViewModel(container) as T
        }
      }
  }
}
