package com.drivedash.launcher

import android.content.Context
import com.drivedash.launcher.core.contracts.ModuleRegistry
import com.drivedash.launcher.core.data.DefaultTelemetryBus
import com.drivedash.launcher.core.data.InstalledAppsRepository
import com.drivedash.launcher.core.data.SettingsRepository
import com.drivedash.launcher.core.data.WeatherRepository
import com.drivedash.launcher.feature.compass.CompassAltitudeModule
import com.drivedash.launcher.feature.extensions.Mp3PlayerDockExtension
import com.drivedash.launcher.feature.extensions.Obd2DashboardModule
import com.drivedash.launcher.feature.extensions.PhoneDockExtension
import com.drivedash.launcher.feature.extensions.RadioDockExtension
import com.drivedash.launcher.feature.gps.GpsStatusModule
import com.drivedash.launcher.feature.speedometer.SpeedometerModule
import com.drivedash.launcher.feature.trip.TripTrackerModule
import com.drivedash.launcher.feature.weather.WeatherModule
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/**
 * Lightweight dependency container wiring core repositories, telemetry bus, and
 * registered dashboard/dock plug-in modules.
 */
class DriveDashContainer(context: Context) {
  private val appContext = context.applicationContext
  val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

  val moduleRegistry = ModuleRegistry().apply {
    // Core driving & environment modules (strictly non-navigation)
    registerModule(SpeedometerModule())
    registerModule(TripTrackerModule())
    registerModule(WeatherModule())
    registerModule(GpsStatusModule())
    registerModule(CompassAltitudeModule())

    // Extensible future vehicle diagnostics card (ELM327 OBD2 ready)
    registerModule(Obd2DashboardModule())

    // Extensible dock plug-ins (future MP3, Radio, and Bluetooth HFP Phone)
    registerExtension(Mp3PlayerDockExtension())
    registerExtension(RadioDockExtension())
    registerExtension(PhoneDockExtension())
  }

  val settingsRepository = SettingsRepository(appContext).apply {
    seedDefaultsIfUnset(
      defaultModuleIds = moduleRegistry.defaultEnabledModuleIds(),
      defaultExtensionIds = moduleRegistry.defaultEnabledExtensionIds(),
    )
  }

  val weatherRepository = WeatherRepository(
    settingsRepository = settingsRepository,
    scope = appScope,
  )

  val telemetryBus = DefaultTelemetryBus(
    context = appContext,
    settingsRepository = settingsRepository,
    weatherRepository = weatherRepository,
    scope = appScope,
  )

  val installedAppsRepository = InstalledAppsRepository(
    context = appContext,
    scope = appScope,
  ).apply {
    refresh()
  }
}
