package com.drivedash.launcher

import android.content.Context
import com.drivedash.launcher.core.contracts.ModuleRegistry
import com.drivedash.launcher.core.data.AmbientLightMonitor
import com.drivedash.launcher.core.data.DefaultTelemetryBus
import com.drivedash.launcher.core.data.InstalledAppsRepository
import com.drivedash.launcher.core.data.SettingsRepository
import com.drivedash.launcher.core.data.WeatherRepository
import com.drivedash.launcher.feature.compass.CompassAltitudeModule
import com.drivedash.launcher.feature.gps.GpsStatusModule
import com.drivedash.launcher.feature.mp3.AndroidLocalMediaPlayer
import com.drivedash.launcher.feature.mp3.Mp3NowPlayingModule
import com.drivedash.launcher.feature.mp3.Mp3PlayerDockExtension
import com.drivedash.launcher.feature.obd2.BluetoothElm327Obd2Adapter
import com.drivedash.launcher.feature.obd2.Obd2DashboardModule
import com.drivedash.launcher.feature.obd2.Obd2DockExtension
import com.drivedash.launcher.feature.phone.AndroidHandsFreePhoneController
import com.drivedash.launcher.feature.phone.PhoneDockExtension
import com.drivedash.launcher.feature.radio.AutomotiveRadioTuner
import com.drivedash.launcher.feature.radio.RadioDockExtension
import com.drivedash.launcher.feature.radio.RadioNowPlayingModule
import com.drivedash.launcher.feature.speedometer.SpeedometerModule
import com.drivedash.launcher.feature.trip.TripTrackerModule
import com.drivedash.launcher.feature.weather.WeatherModule
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/**
 * Lightweight dependency container wiring core repositories, telemetry bus, hardware/media
 * controllers, and registered dashboard/dock plug-in modules.
 */
class DriveDashContainer(context: Context) {
  private val appContext = context.applicationContext
  val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

  val settingsRepository = SettingsRepository(appContext)
  val ambientLightMonitor = AmbientLightMonitor(appContext)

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

  val obd2Adapter = BluetoothElm327Obd2Adapter(
    context = appContext,
    settingsRepository = settingsRepository,
    scope = appScope,
    onTelemetryUpdate = { obd2 -> telemetryBus.publishExternalObd2(obd2) },
  )

  val localMediaPlayer = AndroidLocalMediaPlayer(
    context = appContext,
    scope = appScope,
  )

  val radioTuner = AutomotiveRadioTuner(
    context = appContext,
  )

  val phoneController = AndroidHandsFreePhoneController(
    context = appContext,
    scope = appScope,
  )

  val moduleRegistry = ModuleRegistry().apply {
    // Core driving & environment modules (strictly non-navigation)
    registerModule(SpeedometerModule())
    registerModule(TripTrackerModule())
    registerModule(WeatherModule())
    registerModule(GpsStatusModule())
    registerModule(CompassAltitudeModule())

    // Now-playing media dashboard cards
    registerModule(Mp3NowPlayingModule(localMediaPlayer))
    registerModule(RadioNowPlayingModule(radioTuner))

    // Live Bluetooth ELM327 OBD2 diagnostics dashboard card
    registerModule(Obd2DashboardModule())

    // Real dock plug-ins (MP3 Player, Radio Tuner, Hands-Free Phone, and optional OBD2 dock shortcut)
    registerExtension(Mp3PlayerDockExtension(localMediaPlayer))
    registerExtension(RadioDockExtension(radioTuner))
    registerExtension(PhoneDockExtension(phoneController))
    registerExtension(Obd2DockExtension(obd2Adapter))
  }.also { registry ->
    settingsRepository.seedDefaultsIfUnset(
      defaultModuleIds = registry.defaultEnabledModuleIds(),
      defaultExtensionIds = registry.defaultEnabledExtensionIds(),
    )
  }

  val installedAppsRepository = InstalledAppsRepository(
    context = appContext,
    scope = appScope,
  ).apply {
    refresh()
  }
}
