package com.drivedash.launcher

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.drivedash.launcher.core.contracts.AutoThemeTrigger
import com.drivedash.launcher.core.contracts.ThemeMode
import com.drivedash.launcher.core.data.AutoThemeEvaluator
import com.drivedash.launcher.core.data.GpsClockSync
import com.drivedash.launcher.core.designsystem.DriveDashTheme
import com.drivedash.launcher.ui.LauncherShellScreen
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
  private val viewModel: LauncherViewModel by viewModels {
    LauncherViewModel.factory((application as DriveDashApplication).container)
  }

  private val locationPermissionLauncher = registerForActivityResult(
    ActivityResultContracts.RequestMultiplePermissions(),
  ) {
    viewModel.onLocationPermissionResult()
  }

  private val bluetoothPermissionLauncher = registerForActivityResult(
    ActivityResultContracts.RequestMultiplePermissions(),
  ) {
    viewModel.onBluetoothPermissionResult()
  }

  private val mediaAudioPermissionLauncher = registerForActivityResult(
    ActivityResultContracts.RequestPermission(),
  ) {
    viewModel.onMediaAudioPermissionResult()
  }

  private val phonePermissionLauncher = registerForActivityResult(
    ActivityResultContracts.RequestMultiplePermissions(),
  ) {
    viewModel.onPhonePermissionResult()
  }

  private val packageChangeReceiver = object : BroadcastReceiver() {
    override fun onReceive(context: Context?, intent: Intent?) {
      viewModel.refreshApps()
    }
  }

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    configureImmersiveBars()

    setContent {
      val uiState by viewModel.uiState.collectAsStateWithLifecycle()
      val systemIsDark = isSystemInDarkTheme()
      val gpsBootOffsetMs = uiState.telemetry.gpsTimeBootOffsetMs
      var autoThemeTickMs by remember {
        mutableLongStateOf(
          GpsClockSync.resolveTimeMillis(
            useGpsTime = uiState.settings.useGpsTime,
            gpsBootOffsetMs = gpsBootOffsetMs,
            elapsedRealtimeMs = SystemClock.elapsedRealtime(),
            systemTimeMs = System.currentTimeMillis(),
          ),
        )
      }

      LaunchedEffect(
        uiState.settings.themeMode,
        uiState.settings.autoThemeTrigger,
        uiState.settings.useGpsTime,
        gpsBootOffsetMs,
      ) {
        val useLightSensor = uiState.settings.themeMode == ThemeMode.AUTO &&
          uiState.settings.autoThemeTrigger == AutoThemeTrigger.LIGHT_SENSOR
        viewModel.setLightSensorEnabled(useLightSensor)

        if (uiState.settings.themeMode == ThemeMode.AUTO &&
          uiState.settings.autoThemeTrigger == AutoThemeTrigger.SUNRISE_SUNSET
        ) {
          while (true) {
            autoThemeTickMs = GpsClockSync.resolveTimeMillis(
              useGpsTime = uiState.settings.useGpsTime,
              gpsBootOffsetMs = gpsBootOffsetMs,
              elapsedRealtimeMs = SystemClock.elapsedRealtime(),
              systemTimeMs = System.currentTimeMillis(),
            )
            delay(60_000L)
          }
        }
      }

      val liveLat = if (!uiState.telemetry.demoModeEnabled) uiState.telemetry.latitude else null
      val liveLon = if (!uiState.telemetry.demoModeEnabled) uiState.telemetry.longitude else null
      val savedCoords = uiState.lastKnownCoords
      val resolvedLat = liveLat ?: savedCoords?.first
      val resolvedLon = liveLon ?: savedCoords?.second
      val weather = uiState.telemetry.weather
      val weatherIsDay = if (!weather.isSimulated && weather.temperatureCelsius != null) {
        weather.isDay
      } else {
        null
      }

      val resolvedTheme = remember(
        uiState.settings.themeMode,
        uiState.settings.autoThemeTrigger,
        systemIsDark,
        uiState.ambientLight,
        resolvedLat,
        resolvedLon,
        weatherIsDay,
        uiState.settings.use24HourClock,
        autoThemeTickMs / 60_000L,
      ) {
        AutoThemeEvaluator.resolve(
          themeMode = uiState.settings.themeMode,
          trigger = uiState.settings.autoThemeTrigger,
          isSystemDark = systemIsDark,
          ambientLight = uiState.ambientLight,
          latitude = resolvedLat,
          longitude = resolvedLon,
          weatherIsDay = weatherIsDay,
          use24HourClock = uiState.settings.use24HourClock,
          nowMs = autoThemeTickMs,
        )
      }

      LaunchedEffect(uiState.settings.keepScreenOn) {
        if (uiState.settings.keepScreenOn) {
          window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
          window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
      }

      // As a home launcher, Back closes open overlays / edit mode and stays on the dashboard.
      BackHandler(enabled = true) {
        if (uiState.isEditingLayout) {
          viewModel.setEditLayout(false)
        } else if (uiState.activeOverlay !is LauncherOverlay.None) {
          viewModel.goHome()
        }
      }

      val requestPermissions = {
        locationPermissionLauncher.launch(
          arrayOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION,
          ),
        )
      }
      val requestBluetoothPermissions = {
        val perms = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
          arrayOf(
            Manifest.permission.BLUETOOTH_CONNECT,
            Manifest.permission.BLUETOOTH_SCAN,
          )
        } else {
          arrayOf(
            Manifest.permission.BLUETOOTH,
            Manifest.permission.BLUETOOTH_ADMIN,
          )
        }
        bluetoothPermissionLauncher.launch(perms)
      }
      val requestMediaAudioPermission = {
        val perm = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
          Manifest.permission.READ_MEDIA_AUDIO
        } else {
          Manifest.permission.READ_EXTERNAL_STORAGE
        }
        mediaAudioPermissionLauncher.launch(perm)
      }
      val requestPhonePermissions = {
        val perms = buildList {
          add(Manifest.permission.CALL_PHONE)
          add(Manifest.permission.READ_PHONE_STATE)
          add(Manifest.permission.ANSWER_PHONE_CALLS)
          add(Manifest.permission.READ_CALL_LOG)
          if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            add(Manifest.permission.BLUETOOTH_CONNECT)
          }
        }.toTypedArray()
        phonePermissionLauncher.launch(perms)
      }

      DriveDashTheme(
        themeMode = uiState.settings.themeMode,
        resolvedIsDark = resolvedTheme.isDark,
        appLanguage = uiState.settings.appLanguage,
      ) {
        LauncherShellScreen(
          uiState = uiState,
          moduleRegistry = viewModel.moduleRegistry,
          autoThemeStatus = resolvedTheme.statusSummary,
          dashboardActions = viewModel.dashboardActions.copy(
            onRequestLocationPermission = requestPermissions,
            onRequestBluetoothPermission = requestBluetoothPermissions,
            onRequestMediaAudioPermission = requestMediaAudioPermission,
            onRequestPhonePermissions = requestPhonePermissions,
          ),
          onGoHome = viewModel::goHome,
          onToggleAppDrawer = viewModel::toggleAppDrawer,
          onToggleSettings = viewModel::toggleSettings,
          onToggleEditLayout = viewModel::toggleEditLayout,
          onStartEditLayout = viewModel::startEditLayout,
          onOpenExtension = viewModel::openExtension,
          onOpenAddDockButton = viewModel::openAddDockButton,
          onOpenEditDockButton = viewModel::openEditDockButton,
          onSaveCustomDockButton = viewModel::saveCustomDockButton,
          onDeleteCustomDockButton = viewModel::deleteCustomDockButton,
          onMoveCustomDockButton = viewModel::moveCustomDockButton,
          onSetDockButtonSize = viewModel::setDockButtonSize,
          onSetShowDockLabels = viewModel::setShowDockLabels,
          onSetDockLabelSize = viewModel::setDockLabelSize,
          onLaunchApp = { packageName ->
            if (!viewModel.launchApp(packageName)) {
              Toast.makeText(this@MainActivity, "App not installed: $packageName", Toast.LENGTH_SHORT).show()
            }
          },
          onTogglePinnedApp = viewModel::togglePinnedApp,
          onToggleDemoMode = viewModel::toggleDemoMode,
          onToggleThemeMode = viewModel::toggleThemeMode,
          onToggleUnitSystem = viewModel::toggleUnitSystem,
          onSetAppLanguage = viewModel::setAppLanguage,
          onSetUnitSystem = viewModel::setUnitSystem,
          onSetThemeMode = viewModel::setThemeMode,
          onSetAutoThemeTrigger = viewModel::setAutoThemeTrigger,
          onSetKeepScreenOn = viewModel::setKeepScreenOn,
          onSetUse24HourClock = viewModel::setUse24HourClock,
          onSetUseGpsTime = viewModel::setUseGpsTime,
          onSetFatigueThresholdMinutes = viewModel::setFatigueThresholdMinutes,
          onSetCompassStyle = viewModel::setCompassStyle,
          onSetDemoMode = viewModel::setDemoMode,
          onSetShowDemoButton = viewModel::setShowDemoButton,
          onSetAutoFillEmptySpaces = viewModel::setAutoFillEmptySpaces,
          onSetHeroWidthPreset = viewModel::setHeroWidthPreset,
          onCycleHeroWidth = viewModel::cycleHeroWidth,
          onCycleWidgetSize = viewModel::cycleWidgetSize,
          onMoveWidget = viewModel::moveWidget,
          onResetWidgetLayout = viewModel::resetWidgetLayout,
          onSetModuleEnabled = viewModel::setModuleEnabled,
          onSetExtensionEnabled = viewModel::setExtensionEnabled,
          onResetOdometer = viewModel::resetOdometer,
          onRequestLocationPermission = requestPermissions,
        )
      }
    }
  }

  override fun onStart() {
    super.onStart()
    val filter = IntentFilter().apply {
      addAction(Intent.ACTION_PACKAGE_ADDED)
      addAction(Intent.ACTION_PACKAGE_REMOVED)
      addAction(Intent.ACTION_PACKAGE_CHANGED)
      addDataScheme("package")
    }
    ContextCompat.registerReceiver(
      this,
      packageChangeReceiver,
      filter,
      ContextCompat.RECEIVER_EXPORTED,
    )
    viewModel.onStart()
  }

  override fun onStop() {
    runCatching { unregisterReceiver(packageChangeReceiver) }
    viewModel.onStop()
    super.onStop()
  }

  override fun onWindowFocusChanged(hasFocus: Boolean) {
    super.onWindowFocusChanged(hasFocus)
    if (hasFocus) {
      configureImmersiveBars()
    }
  }

  private fun configureImmersiveBars() {
    val controller = WindowCompat.getInsetsController(window, window.decorView)
    controller.systemBarsBehavior =
      WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
    controller.hide(WindowInsetsCompat.Type.systemBars())
  }
}
