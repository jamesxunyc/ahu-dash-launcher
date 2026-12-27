package com.drivedash.launcher

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Bundle
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.drivedash.launcher.core.designsystem.DriveDashTheme
import com.drivedash.launcher.ui.LauncherShellScreen

class MainActivity : ComponentActivity() {
  private val viewModel: LauncherViewModel by viewModels {
    LauncherViewModel.factory((application as DriveDashApplication).container)
  }

  private val locationPermissionLauncher = registerForActivityResult(
    ActivityResultContracts.RequestMultiplePermissions(),
  ) {
    viewModel.onLocationPermissionResult()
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

      DriveDashTheme(themeMode = uiState.settings.themeMode) {
        LauncherShellScreen(
          uiState = uiState,
          moduleRegistry = viewModel.moduleRegistry,
          dashboardActions = viewModel.dashboardActions.copy(
            onRequestLocationPermission = requestPermissions,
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
          onSetUnitSystem = viewModel::setUnitSystem,
          onSetThemeMode = viewModel::setThemeMode,
          onSetKeepScreenOn = viewModel::setKeepScreenOn,
          onSetUse24HourClock = viewModel::setUse24HourClock,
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
