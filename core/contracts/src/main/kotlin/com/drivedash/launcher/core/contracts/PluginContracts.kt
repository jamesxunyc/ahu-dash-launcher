package com.drivedash.launcher.core.contracts

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

enum class ModuleCategory {
  DRIVING,
  ENVIRONMENT,
  VEHICLE_OBD2,
  MEDIA,
  COMMUNICATION,
}

enum class WidgetSlot {
  HERO_PRIMARY,
  SECONDARY_GRID,
}

data class DashboardActions(
  val onSelectTripSlot: (TripSlot) -> Unit,
  val onResetActiveTrip: () -> Unit,
  val onRefreshWeather: () -> Unit,
  val onToggleDemoMode: (Boolean) -> Unit,
  val onOpenExtension: (String) -> Unit,
  val onRequestLocationPermission: () -> Unit = {},
  val onRequestBluetoothPermission: () -> Unit = {},
  val onRequestMediaAudioPermission: () -> Unit = {},
  val onRequestPhonePermissions: () -> Unit = {},
  val onResetDriveSession: () -> Unit = {},
  val onCycleFatigueThreshold: () -> Unit = {},
  val onCalibrateInclinometer: () -> Unit = {},
  val onResetPeakG: () -> Unit = {},
)

data class DashboardContext(
  val telemetry: TelemetrySnapshot,
  val unitSystem: UnitSystem,
  val actions: DashboardActions,
  val compassStyle: CompassStyle = CompassStyle.ROUND,
)

/**
 * Contract for any dashboard card plug-in displayed on the DriveDash Home screen.
 * Implement this interface in a feature module and register it in [ModuleRegistry].
 */
interface DashboardModule {
  val id: String
  val title: String
  val subtitle: String
  val category: ModuleCategory
  val preferredSlot: WidgetSlot
  val defaultOrder: Int
  val enabledByDefault: Boolean
  val isStub: Boolean get() = false

  @Composable
  fun Content(context: DashboardContext, modifier: Modifier)
}

/**
 * Contract for dock-launched automotive extensions such as MP3 Player, Radio Tuner,
 * or Bluetooth Hands-Free Phone.
 */
interface DockExtension {
  val id: String
  val title: String
  val subtitle: String
  val category: ModuleCategory
  val isStub: Boolean get() = false
  val enabledByDefault: Boolean get() = true

  @Composable
  fun IconContent(modifier: Modifier)

  @Composable
  fun PanelContent(
    context: DashboardContext,
    onClose: () -> Unit,
    modifier: Modifier,
  )
}

/**
 * Registry coordinating built-in and future plug-in dashboard modules and dock extensions.
 */
class ModuleRegistry {
  private val dashboardModules = LinkedHashMap<String, DashboardModule>()
  private val dockExtensions = LinkedHashMap<String, DockExtension>()

  fun registerModule(module: DashboardModule) {
    dashboardModules[module.id] = module
  }

  fun registerExtension(extension: DockExtension) {
    dockExtensions[extension.id] = extension
  }

  fun allModules(): List<DashboardModule> =
    dashboardModules.values.sortedBy { it.defaultOrder }

  fun allExtensions(): List<DockExtension> =
    dockExtensions.values.toList()

  fun enabledModules(enabledIds: Set<String>): List<DashboardModule> =
    allModules().filter { it.id in enabledIds }

  fun enabledExtensions(enabledIds: Set<String>): List<DockExtension> =
    allExtensions().filter { it.id in enabledIds }

  fun defaultEnabledModuleIds(): Set<String> =
    dashboardModules.values.filter { it.enabledByDefault }.mapTo(LinkedHashSet()) { it.id }

  fun defaultEnabledExtensionIds(): Set<String> =
    dockExtensions.values.filter { it.enabledByDefault }.mapTo(LinkedHashSet()) { it.id }

  fun findModule(id: String): DashboardModule? = dashboardModules[id]

  fun findExtension(id: String): DockExtension? = dockExtensions[id]
}
