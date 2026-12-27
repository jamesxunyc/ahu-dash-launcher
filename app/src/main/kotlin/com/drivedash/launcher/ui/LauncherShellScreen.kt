package com.drivedash.launcher.ui

import android.os.SystemClock
import android.text.format.DateFormat
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.BluetoothConnected
import androidx.compose.material.icons.rounded.BluetoothDisabled
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.drivedash.launcher.LauncherOverlay
import com.drivedash.launcher.LauncherUiState
import com.drivedash.launcher.core.contracts.AppLanguage
import com.drivedash.launcher.core.contracts.AutoThemeTrigger
import com.drivedash.launcher.core.contracts.CompassStyle
import com.drivedash.launcher.core.contracts.CustomDockButton
import com.drivedash.launcher.core.contracts.DashboardActions
import com.drivedash.launcher.core.contracts.DashboardContext
import com.drivedash.launcher.core.contracts.DashboardLayoutEngine
import com.drivedash.launcher.core.contracts.DashboardModule
import com.drivedash.launcher.core.contracts.DockButtonIcon
import com.drivedash.launcher.core.contracts.DockButtonSize
import com.drivedash.launcher.core.contracts.DockExtension
import com.drivedash.launcher.core.contracts.DockLabelSize
import com.drivedash.launcher.core.contracts.DockSizing
import com.drivedash.launcher.core.contracts.HeroWidthPreset
import com.drivedash.launcher.core.contracts.ModuleRegistry
import com.drivedash.launcher.core.contracts.TelemetryOrigin
import com.drivedash.launcher.core.contracts.ThemeMode
import com.drivedash.launcher.core.contracts.UnitConversions
import com.drivedash.launcher.core.contracts.UnitSystem
import com.drivedash.launcher.core.contracts.WidgetSizePreset
import com.drivedash.launcher.core.contracts.WidgetSlot
import com.drivedash.launcher.core.data.GpsClockSync
import com.drivedash.launcher.core.data.InstalledApp
import com.drivedash.launcher.core.data.SystemConnectivityState
import com.drivedash.launcher.core.data.SystemLinkState
import com.drivedash.launcher.core.designsystem.CockpitPillButton
import com.drivedash.launcher.core.designsystem.DriveDashTheme
import com.drivedash.launcher.core.designsystem.StatusChip
import com.drivedash.launcher.core.designsystem.tabular
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.delay

@Composable
fun LauncherShellScreen(
  uiState: LauncherUiState,
  moduleRegistry: ModuleRegistry,
  autoThemeStatus: String,
  dashboardActions: DashboardActions,
  onGoHome: () -> Unit,
  onToggleAppDrawer: () -> Unit,
  onToggleSettings: () -> Unit,
  onToggleEditLayout: () -> Unit,
  onStartEditLayout: () -> Unit,
  onOpenExtension: (String) -> Unit,
  onOpenAddDockButton: () -> Unit,
  onOpenEditDockButton: (String) -> Unit,
  onSaveCustomDockButton: (editingId: String?, packageName: String, customLabel: String, iconStyle: DockButtonIcon) -> Unit,
  onDeleteCustomDockButton: (String) -> Unit,
  onMoveCustomDockButton: (String, Int) -> Unit,
  onSetDockButtonSize: (DockButtonSize) -> Unit,
  onSetShowDockLabels: (Boolean) -> Unit,
  onSetDockLabelSize: (DockLabelSize) -> Unit,
  onLaunchApp: (String) -> Unit,
  onTogglePinnedApp: (String) -> Unit,
  onToggleDemoMode: () -> Unit,
  onToggleThemeMode: () -> Unit,
  onToggleUnitSystem: () -> Unit,
  onSetAppLanguage: (AppLanguage) -> Unit,
  onSetUnitSystem: (UnitSystem) -> Unit,
  onSetThemeMode: (ThemeMode) -> Unit,
  onSetAutoThemeTrigger: (AutoThemeTrigger) -> Unit,
  onSetKeepScreenOn: (Boolean) -> Unit,
  onSetUse24HourClock: (Boolean) -> Unit,
  onSetUseGpsTime: (Boolean) -> Unit,
  onSetFatigueThresholdMinutes: (Int) -> Unit,
  onSetCompassStyle: (CompassStyle) -> Unit,
  onSetDemoMode: (Boolean) -> Unit,
  onSetShowDemoButton: (Boolean) -> Unit,
  onSetAutoFillEmptySpaces: (Boolean) -> Unit,
  onSetHeroWidthPreset: (HeroWidthPreset) -> Unit,
  onCycleHeroWidth: () -> Unit,
  onCycleWidgetSize: (String) -> Unit,
  onMoveWidget: (String, Int) -> Unit,
  onResetWidgetLayout: () -> Unit,
  onSetModuleEnabled: (String, Boolean) -> Unit,
  onSetExtensionEnabled: (String, Boolean) -> Unit,
  onResetOdometer: () -> Unit,
  onRequestLocationPermission: () -> Unit,
) {
  val colors = DriveDashTheme.colors
  val enabledExtensions = remember(uiState.settings.enabledExtensionIds) {
    moduleRegistry.enabledExtensions(uiState.settings.enabledExtensionIds)
  }
  val installedAppsByPackage = remember(uiState.installedApps) {
    uiState.installedApps.associateBy { it.packageName }
  }
  val dashboardContext = remember(
    uiState.telemetry,
    uiState.settings.unitSystem,
    uiState.settings.compassStyle,
    dashboardActions,
  ) {
    DashboardContext(
      telemetry = uiState.telemetry,
      unitSystem = uiState.settings.unitSystem,
      actions = dashboardActions,
      compassStyle = uiState.settings.compassStyle,
    )
  }

  Row(
    modifier = Modifier
      .fillMaxSize()
      .background(colors.canvas)
      .drawBehind {
        // Ambient OLED automotive cockpit glow behind gauges
        drawCircle(
          brush = Brush.radialGradient(
            colors = listOf(colors.canvasGlow, Color.Transparent),
            center = Offset(size.width * 0.28f, size.height * 0.12f),
            radius = size.maxDimension * 0.65f,
          ),
          center = Offset(size.width * 0.28f, size.height * 0.12f),
          radius = size.maxDimension * 0.65f,
        )
        drawCircle(
          brush = Brush.radialGradient(
            colors = listOf(colors.primary.copy(alpha = if (colors.isDark) 0.06f else 0.05f), Color.Transparent),
            center = Offset(size.width * 0.85f, size.height * 0.88f),
            radius = size.maxDimension * 0.50f,
          ),
          center = Offset(size.width * 0.85f, size.height * 0.88f),
          radius = size.maxDimension * 0.50f,
        )
      },
  ) {
    // Driver-side left vertical automotive dock
    LeftCockpitDock(
      activeOverlay = uiState.activeOverlay,
      themeMode = uiState.settings.themeMode,
      demoModeEnabled = uiState.settings.demoModeEnabled,
      showDemoButton = uiState.settings.showDemoButton,
      dockButtonSize = uiState.settings.dockButtonSize,
      showDockLabels = uiState.settings.showDockLabels,
      dockLabelSize = uiState.settings.dockLabelSize,
      enabledExtensions = enabledExtensions,
      customDockButtons = uiState.settings.customDockButtons,
      installedAppsByPackage = installedAppsByPackage,
      onGoHome = onGoHome,
      onToggleAppDrawer = onToggleAppDrawer,
      onOpenExtension = onOpenExtension,
      onLaunchApp = onLaunchApp,
      onToggleDemoMode = onToggleDemoMode,
      onToggleThemeMode = onToggleThemeMode,
      onToggleSettings = onToggleSettings,
    )

    // Right main workspace: top status strip + dashboard canvas or overlay
    Column(
      modifier = Modifier
        .weight(1f)
        .fillMaxHeight()
        .padding(start = 12.dp, end = 14.dp, top = 10.dp, bottom = 12.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      TopStatusStrip(
        uiState = uiState,
        onToggleUnitSystem = onToggleUnitSystem,
        onToggleDemoMode = onToggleDemoMode,
        onToggleEditLayout = onToggleEditLayout,
        onResetWidgetLayout = onResetWidgetLayout,
        onRequestLocationPermission = onRequestLocationPermission,
      )

      AnimatedContent(
        targetState = uiState.activeOverlay,
        transitionSpec = {
          fadeIn(tween(180)) togetherWith fadeOut(tween(140))
        },
        modifier = Modifier
          .weight(1f)
          .fillMaxWidth(),
        label = "overlay_transition",
      ) { overlay ->
        when (overlay) {
          LauncherOverlay.None -> {
            val enabledModules = moduleRegistry.enabledModules(uiState.settings.enabledModuleIds)
            DashboardCanvas(
              modules = enabledModules,
              context = dashboardContext,
              isEditingLayout = uiState.isEditingLayout,
              autoFillEmptySpaces = uiState.settings.autoFillEmptySpaces,
              heroWidthPreset = uiState.settings.heroWidthPreset,
              widgetSizes = uiState.settings.widgetSizes,
              customModuleOrder = uiState.settings.moduleOrder,
              onCycleHeroWidth = onCycleHeroWidth,
              onCycleWidgetSize = onCycleWidgetSize,
              onMoveWidget = onMoveWidget,
            )
          }

          LauncherOverlay.AppDrawer -> {
            AppDrawerOverlay(
              apps = uiState.installedApps,
              pinnedPackages = uiState.settings.pinnedAppPackages,
              onLaunchApp = onLaunchApp,
              onTogglePinned = onTogglePinnedApp,
              onClose = onGoHome,
            )
          }

          LauncherOverlay.Settings -> {
            SettingsOverlay(
              uiState = uiState,
              moduleRegistry = moduleRegistry,
              autoThemeStatus = autoThemeStatus,
              onSetAppLanguage = onSetAppLanguage,
              onSetUnitSystem = onSetUnitSystem,
              onSetThemeMode = onSetThemeMode,
              onSetAutoThemeTrigger = onSetAutoThemeTrigger,
              onSetKeepScreenOn = onSetKeepScreenOn,
              onSetUse24HourClock = onSetUse24HourClock,
              onSetUseGpsTime = onSetUseGpsTime,
              onSetFatigueThresholdMinutes = onSetFatigueThresholdMinutes,
              onSetCompassStyle = onSetCompassStyle,
              onSetDemoMode = onSetDemoMode,
              onSetShowDemoButton = onSetShowDemoButton,
              onSetAutoFillEmptySpaces = onSetAutoFillEmptySpaces,
              onSetHeroWidthPreset = onSetHeroWidthPreset,
              onStartEditLayout = onStartEditLayout,
              onResetWidgetLayout = onResetWidgetLayout,
              onSetModuleEnabled = onSetModuleEnabled,
              onSetExtensionEnabled = onSetExtensionEnabled,
              onOpenAddDockButton = onOpenAddDockButton,
              onOpenEditDockButton = onOpenEditDockButton,
              onMoveCustomDockButton = onMoveCustomDockButton,
              onSetDockButtonSize = onSetDockButtonSize,
              onSetShowDockLabels = onSetShowDockLabels,
              onSetDockLabelSize = onSetDockLabelSize,
              onResetOdometer = onResetOdometer,
              onRequestLocationPermission = onRequestLocationPermission,
              onClose = onGoHome,
            )
          }

          is LauncherOverlay.DockButtonEditor -> {
            val buttons = uiState.settings.customDockButtons
            val editingId = overlay.editingButtonId
            val existingIndex = if (editingId != null) {
              buttons.indexOfFirst { it.id == editingId }
            } else {
              -1
            }
            val existingButton = if (existingIndex >= 0) buttons[existingIndex] else null
            DockButtonEditorOverlay(
              existingButton = existingButton,
              existingIndex = existingIndex,
              totalButtons = buttons.size,
              installedApps = uiState.installedApps,
              dockButtonSize = uiState.settings.dockButtonSize,
              showDockLabels = uiState.settings.showDockLabels,
              dockLabelSize = uiState.settings.dockLabelSize,
              onSave = onSaveCustomDockButton,
              onDelete = onDeleteCustomDockButton,
              onMove = onMoveCustomDockButton,
              onClose = onToggleSettings,
            )
          }

          is LauncherOverlay.ExtensionPanel -> {
            val extension = moduleRegistry.findExtension(overlay.extensionId)
            if (extension != null) {
              Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
              ) {
                extension.PanelContent(
                  context = dashboardContext,
                  onClose = onGoHome,
                  modifier = Modifier.fillMaxSize(),
                )
              }
            } else {
              LaunchedEffect(Unit) { onGoHome() }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun LeftCockpitDock(
  activeOverlay: LauncherOverlay,
  themeMode: ThemeMode,
  demoModeEnabled: Boolean,
  showDemoButton: Boolean,
  dockButtonSize: DockButtonSize,
  showDockLabels: Boolean,
  dockLabelSize: DockLabelSize,
  enabledExtensions: List<DockExtension>,
  customDockButtons: List<CustomDockButton>,
  installedAppsByPackage: Map<String, InstalledApp>,
  onGoHome: () -> Unit,
  onToggleAppDrawer: () -> Unit,
  onOpenExtension: (String) -> Unit,
  onLaunchApp: (String) -> Unit,
  onToggleDemoMode: () -> Unit,
  onToggleThemeMode: () -> Unit,
  onToggleSettings: () -> Unit,
) {
  val colors = DriveDashTheme.colors
  val strings = DriveDashTheme.strings
  val dockWidth = dockButtonSize.dockWidthDp.dp
  val buttonWidth = dockButtonSize.buttonWidthDp.dp
  val buttonHeight = DockSizing.effectiveButtonHeightDp(dockButtonSize, showDockLabels, dockLabelSize).dp
  val iconSize = DockSizing.effectiveIconSizeDp(dockButtonSize, showDockLabels).dp
  val labelFontSize = dockLabelSize.fontSizeSp.sp

  BoxWithConstraints(
    modifier = Modifier
      .width(dockWidth)
      .fillMaxHeight()
      .background(
        brush = Brush.verticalGradient(
          colors = if (colors.isDark) {
            listOf(colors.cardSurface.copy(alpha = 0.92f), colors.dockSurface)
          } else {
            listOf(colors.dockSurface, Color(0xFFC6D4E4))
          },
        ),
      )
      .border(1.dp, if (colors.isDark) colors.border.copy(alpha = 0.55f) else colors.border)
      .padding(vertical = 10.dp, horizontal = 8.dp),
  ) {
    val useFullScroll = maxHeight < (buttonHeight * 6.4f)

    val topSection: @Composable () -> Unit = {
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        DockIconButton(
          icon = Icons.Rounded.Home,
          label = strings.dockHome,
          selected = activeOverlay is LauncherOverlay.None,
          buttonWidth = buttonWidth,
          buttonHeight = buttonHeight,
          iconSize = iconSize,
          showLabel = showDockLabels,
          labelFontSize = labelFontSize,
          onClick = onGoHome,
        )
        DockIconButton(
          icon = Icons.Rounded.Apps,
          label = strings.dockApps,
          selected = activeOverlay is LauncherOverlay.AppDrawer,
          buttonWidth = buttonWidth,
          buttonHeight = buttonHeight,
          iconSize = iconSize,
          showLabel = showDockLabels,
          labelFontSize = labelFontSize,
          onClick = onToggleAppDrawer,
        )
      }
    }

    val middleItems: @Composable () -> Unit = {
      enabledExtensions.forEach { extension ->
        val isOpen = activeOverlay is LauncherOverlay.ExtensionPanel &&
          activeOverlay.extensionId == extension.id
        DockSlotContainer(
          selected = isOpen,
          accentColor = colors.primary,
          buttonWidth = buttonWidth,
          buttonHeight = buttonHeight,
          onClick = { onOpenExtension(extension.id) },
        ) {
          val tint = if (isOpen) colors.primary else colors.textSecondary
          CompositionLocalProvider(LocalContentColor provides tint) {
            Column(
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(3.dp),
              modifier = Modifier.padding(horizontal = 4.dp),
            ) {
              extension.IconContent(modifier = Modifier.size(iconSize))
              if (showDockLabels) {
                Text(
                  text = strings.extensionShortLabel(extension.id, extension.title.split(" ").first()),
                  style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = labelFontSize,
                    lineHeight = labelFontSize * 1.1f,
                  ),
                  color = tint,
                  maxLines = 1,
                  softWrap = false,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
          }
        }
      }

      customDockButtons.forEach { button ->
        val app = installedAppsByPackage[button.packageName]
        val customVector = dockIconVector(button.iconStyle)
        DockSlotContainer(
          selected = false,
          accentColor = colors.primary,
          buttonWidth = buttonWidth,
          buttonHeight = buttonHeight,
          onClick = { onLaunchApp(button.packageName) },
        ) {
          val tint = colors.textSecondary
          Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp),
            modifier = Modifier.padding(horizontal = 4.dp),
          ) {
            if (customVector != null) {
              Icon(
                imageVector = customVector,
                contentDescription = button.customLabel,
                tint = tint,
                modifier = Modifier.size(iconSize),
              )
            } else {
              AppIconImage(
                drawable = app?.icon,
                label = button.customLabel,
                modifier = Modifier.size(iconSize),
              )
            }
            if (showDockLabels) {
              Text(
                text = button.customLabel,
                style = MaterialTheme.typography.labelMedium.copy(
                  fontSize = labelFontSize,
                  lineHeight = labelFontSize * 1.1f,
                ),
                color = tint,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }
      }
    }

    val bottomSection: @Composable () -> Unit = {
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        if (showDemoButton) {
          DockIconButton(
            icon = Icons.Rounded.Speed,
            label = strings.dockDemo,
            selected = demoModeEnabled,
            accentColor = colors.warning,
            buttonWidth = buttonWidth,
            buttonHeight = buttonHeight,
            iconSize = iconSize,
            showLabel = showDockLabels,
            labelFontSize = labelFontSize,
            onClick = onToggleDemoMode,
          )
        }
        val (themeIcon, themeLabel, themeSelected) = when (themeMode) {
          ThemeMode.AUTO -> Triple(Icons.Rounded.BrightnessAuto, strings.dockAuto, true)
          ThemeMode.DARK -> Triple(Icons.Rounded.DarkMode, strings.dockNight, false)
          ThemeMode.LIGHT -> Triple(Icons.Rounded.LightMode, strings.dockDay, false)
        }
        DockIconButton(
          icon = themeIcon,
          label = themeLabel,
          selected = themeSelected,
          buttonWidth = buttonWidth,
          buttonHeight = buttonHeight,
          iconSize = iconSize,
          showLabel = showDockLabels,
          labelFontSize = labelFontSize,
          onClick = onToggleThemeMode,
        )
        DockIconButton(
          icon = Icons.Rounded.Settings,
          label = strings.dockSet,
          selected = activeOverlay is LauncherOverlay.Settings,
          buttonWidth = buttonWidth,
          buttonHeight = buttonHeight,
          iconSize = iconSize,
          showLabel = showDockLabels,
          labelFontSize = labelFontSize,
          onClick = onToggleSettings,
        )
      }
    }

    if (useFullScroll) {
      Column(
        modifier = Modifier
          .fillMaxSize()
          .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        topSection()
        HorizontalDivider(
          modifier = Modifier.padding(vertical = 4.dp, horizontal = 6.dp),
          color = if (colors.isDark) colors.borderHighlight.copy(alpha = 0.45f) else colors.border.copy(alpha = 0.9f),
        )
        middleItems()
        HorizontalDivider(
          modifier = Modifier.padding(vertical = 4.dp, horizontal = 6.dp),
          color = if (colors.isDark) colors.borderHighlight.copy(alpha = 0.45f) else colors.border.copy(alpha = 0.9f),
        )
        bottomSection()
      }
    } else {
      Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
      ) {
        topSection()
        HorizontalDivider(
          modifier = Modifier.padding(vertical = 6.dp, horizontal = 6.dp),
          color = if (colors.isDark) colors.borderHighlight.copy(alpha = 0.45f) else colors.border.copy(alpha = 0.9f),
        )
        Column(
          modifier = Modifier
            .weight(1f)
            .verticalScroll(rememberScrollState()),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          middleItems()
        }
        HorizontalDivider(
          modifier = Modifier.padding(vertical = 6.dp, horizontal = 6.dp),
          color = if (colors.isDark) colors.borderHighlight.copy(alpha = 0.45f) else colors.border.copy(alpha = 0.9f),
        )
        bottomSection()
      }
    }
  }
}

@Composable
private fun DockIconButton(
  icon: ImageVector,
  label: String,
  selected: Boolean,
  buttonWidth: androidx.compose.ui.unit.Dp,
  buttonHeight: androidx.compose.ui.unit.Dp,
  iconSize: androidx.compose.ui.unit.Dp,
  showLabel: Boolean,
  labelFontSize: androidx.compose.ui.unit.TextUnit,
  onClick: () -> Unit,
  accentColor: Color = DriveDashTheme.colors.primary,
) {
  val colors = DriveDashTheme.colors
  val tint = if (selected) accentColor else colors.textSecondary
  DockSlotContainer(
    selected = selected,
    accentColor = accentColor,
    buttonWidth = buttonWidth,
    buttonHeight = buttonHeight,
    onClick = onClick,
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(3.dp),
      modifier = Modifier.padding(horizontal = 4.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = label,
        tint = tint,
        modifier = Modifier.size(iconSize),
      )
      if (showLabel) {
        Text(
          text = label,
          style = MaterialTheme.typography.labelMedium.copy(
            fontSize = labelFontSize,
            lineHeight = labelFontSize * 1.1f,
          ),
          color = tint,
          maxLines = 1,
          softWrap = false,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DockSlotContainer(
  selected: Boolean,
  accentColor: Color,
  buttonWidth: androidx.compose.ui.unit.Dp,
  buttonHeight: androidx.compose.ui.unit.Dp,
  onClick: () -> Unit,
  onLongClick: (() -> Unit)? = null,
  content: @Composable () -> Unit,
) {
  val colors = DriveDashTheme.colors
  val shape = RoundedCornerShape(18.dp)
  val bgBrush = when {
    selected && colors.isDark -> Brush.verticalGradient(
      colors = listOf(
        lerp(colors.cardSurface, accentColor, 0.30f),
        lerp(colors.cardSurfaceBottom, accentColor, 0.18f),
      ),
    )
    selected -> Brush.verticalGradient(
      colors = listOf(
        lerp(Color.White, accentColor, 0.14f),
        lerp(Color.White, accentColor, 0.24f),
      ),
    )
    colors.isDark -> Brush.verticalGradient(
      colors = listOf(colors.elevatedSurface, colors.cardSurfaceBottom),
    )
    else -> Brush.verticalGradient(
      colors = listOf(Color(0xFFFFFFFF), Color(0xFFEDF2F8)),
    )
  }
  val borderBrush = when {
    selected -> Brush.verticalGradient(
      colors = listOf(accentColor, accentColor),
    )
    colors.isDark -> Brush.verticalGradient(
      colors = listOf(colors.borderHighlight.copy(alpha = 0.45f), colors.borderHighlight.copy(alpha = 0.28f)),
    )
    else -> Brush.verticalGradient(
      colors = listOf(Color(0xFF94A3B8), Color(0xFF64748B)),
    )
  }
  val borderWidth = when {
    selected && !colors.isDark -> 1.8.dp
    selected -> 1.5.dp
    colors.isDark -> 1.dp
    else -> 1.4.dp
  }
  val shadowElevation = when {
    colors.isDark -> 2.dp
    else -> 3.dp
  }

  val clickModifier = if (onLongClick != null) {
    Modifier.combinedClickable(
      onClick = onClick,
      onLongClick = onLongClick,
    )
  } else {
    Modifier.clickable(onClick = onClick)
  }

  Box(
    modifier = Modifier
      .size(width = buttonWidth, height = buttonHeight)
      .shadow(
        elevation = shadowElevation,
        shape = shape,
        ambientColor = Color(0xFF0F172A).copy(alpha = if (colors.isDark) 0.5f else 0.30f),
        spotColor = Color(0xFF0F172A).copy(alpha = if (colors.isDark) 0.55f else 0.36f),
      )
      .clip(shape)
      .background(bgBrush, shape)
      .border(borderWidth, borderBrush, shape)
      .then(clickModifier),
    contentAlignment = Alignment.Center,
  ) {
    if (selected && colors.isDark) {
      // Glowing left-edge active indicator pill in dark cockpit mode
      Box(
        modifier = Modifier
          .align(Alignment.CenterStart)
          .width(3.5.dp)
          .height(buttonHeight * 0.46f)
          .clip(RoundedCornerShape(topEnd = 4.dp, bottomEnd = 4.dp))
          .background(accentColor),
      )
    }
    content()
  }
}

@Composable
private fun TopStatusStrip(
  uiState: LauncherUiState,
  onToggleUnitSystem: () -> Unit,
  onToggleDemoMode: () -> Unit,
  onToggleEditLayout: () -> Unit,
  onResetWidgetLayout: () -> Unit,
  onRequestLocationPermission: () -> Unit,
) {
  val colors = DriveDashTheme.colors
  val strings = DriveDashTheme.strings
  val locale = DriveDashTheme.locale
  val useGpsTime = uiState.settings.useGpsTime
  val gpsBootOffsetMs = uiState.telemetry.gpsTimeBootOffsetMs
  var nowMillis by remember {
    mutableLongStateOf(
      GpsClockSync.resolveTimeMillis(
        useGpsTime = useGpsTime,
        gpsBootOffsetMs = gpsBootOffsetMs,
        elapsedRealtimeMs = SystemClock.elapsedRealtime(),
        systemTimeMs = System.currentTimeMillis(),
      ),
    )
  }
  LaunchedEffect(useGpsTime, gpsBootOffsetMs) {
    while (true) {
      nowMillis = GpsClockSync.resolveTimeMillis(
        useGpsTime = useGpsTime,
        gpsBootOffsetMs = gpsBootOffsetMs,
        elapsedRealtimeMs = SystemClock.elapsedRealtime(),
        systemTimeMs = System.currentTimeMillis(),
      )
      delay(1_000L)
    }
  }

  val timePattern = if (uiState.settings.use24HourClock) "HH:mm" else "h:mm a"
  val timeText = remember(nowMillis / 1000L, timePattern, locale) {
    SimpleDateFormat(timePattern, locale).format(Date(nowMillis))
  }
  val datePattern = remember(locale) {
    DateFormat.getBestDateTimePattern(locale, "EEEMMMd")
  }
  val dateText = remember(nowMillis / 60_000L, datePattern, locale) {
    SimpleDateFormat(datePattern, locale).format(Date(nowMillis))
  }

  val (gpsLabel, gpsColor) = when {
    uiState.telemetry.demoModeEnabled -> strings.statusSimulator to colors.warning
    !uiState.hasLocationPermission -> strings.statusGpsNeeded to colors.danger
    uiState.telemetry.speed.origin == TelemetryOrigin.LIVE_GPS -> strings.statusGpsLocked to colors.success
    else -> strings.statusSearchingGps to colors.textMuted
  }

  val shape = RoundedCornerShape(18.dp)
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .height(60.dp)
      .clip(shape)
      .background(
        brush = Brush.verticalGradient(
          colors = listOf(colors.cardSurface, colors.cardSurfaceBottom),
        ),
        shape = shape,
      )
      .border(
        width = 1.dp,
        brush = Brush.verticalGradient(
          colors = listOf(colors.borderHighlight, colors.border),
        ),
        shape = shape,
      )
      .padding(horizontal = 16.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Text(
        text = timeText,
        style = MaterialTheme.typography.headlineMedium.copy(
          fontSize = 26.sp,
          fontWeight = FontWeight.Bold,
        ).tabular(),
        color = colors.textPrimary,
        maxLines = 1,
        softWrap = false,
      )
      Box(
        modifier = Modifier
          .width(1.5.dp)
          .height(22.dp)
          .background(colors.borderHighlight.copy(alpha = 0.65f)),
      )
      Text(
        text = dateText,
        style = MaterialTheme.typography.titleMedium.copy(
          fontSize = 21.sp,
          fontWeight = FontWeight.SemiBold,
        ).tabular(),
        color = colors.textSecondary,
        maxLines = 1,
        softWrap = false,
      )
    }

    if (uiState.isEditingLayout) {
      Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        StatusChip(text = strings.statusEditLayout, color = colors.secondary)
        CockpitPillButton(
          text = strings.reset,
          selected = false,
          accentColor = colors.warning,
          onClick = onResetWidgetLayout,
        )
        CockpitPillButton(
          text = strings.done,
          selected = true,
          onClick = onToggleEditLayout,
        )
      }
    } else if (!uiState.hasLocationPermission && !uiState.telemetry.demoModeEnabled) {
      Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        CockpitPillButton(
          text = strings.statusGrantGps,
          selected = true,
          onClick = onRequestLocationPermission,
        )
        if (uiState.settings.showDemoButton) {
          CockpitPillButton(
            text = strings.statusTryDemo,
            selected = false,
            accentColor = colors.warning,
            onClick = onToggleDemoMode,
          )
        }
      }
    }

    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      if (uiState.activeOverlay is LauncherOverlay.None && !uiState.isEditingLayout) {
        Box(
          modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(colors.elevatedSurface)
            .border(
              1.dp,
              if (colors.isDark) colors.borderHighlight.copy(alpha = 0.5f) else colors.border,
              RoundedCornerShape(10.dp),
            )
            .clickable(onClick = onToggleEditLayout)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.DashboardCustomize,
              contentDescription = strings.statusEditLayout,
              tint = colors.textSecondary,
              modifier = Modifier.size(16.dp),
            )
            Text(
              text = strings.statusLayout,
              style = MaterialTheme.typography.labelMedium,
              color = colors.textSecondary,
            )
          }
        }
      }
      StatusChip(text = gpsLabel, color = gpsColor)
      ConnectivityStatusPill(state = uiState.connectivity)
      Box(
        modifier = Modifier
          .clip(RoundedCornerShape(10.dp))
          .background(colors.elevatedSurface)
          .border(
            1.dp,
            if (colors.isDark) colors.borderHighlight.copy(alpha = 0.5f) else colors.border,
            RoundedCornerShape(10.dp),
          )
          .clickable(onClick = onToggleUnitSystem)
          .padding(horizontal = 12.dp, vertical = 6.dp),
      ) {
        Text(
          text = UnitConversions.speedUnitLabel(uiState.settings.unitSystem),
          style = MaterialTheme.typography.labelLarge,
          color = colors.primary,
        )
      }
    }
  }
}

@Composable
private fun ConnectivityStatusPill(
  state: SystemConnectivityState,
  modifier: Modifier = Modifier,
) {
  val colors = DriveDashTheme.colors
  val (wifiIcon, wifiTint) = when (state.wifiState) {
    SystemLinkState.CONNECTED -> Icons.Rounded.Wifi to colors.success
    SystemLinkState.ON -> Icons.Rounded.Wifi to colors.primary
    SystemLinkState.OFF -> Icons.Rounded.WifiOff to colors.textMuted.copy(alpha = 0.65f)
  }
  val (btIcon, btTint) = when (state.bluetoothState) {
    SystemLinkState.CONNECTED -> Icons.Rounded.BluetoothConnected to colors.success
    SystemLinkState.ON -> Icons.Rounded.Bluetooth to colors.primary
    SystemLinkState.OFF -> Icons.Rounded.BluetoothDisabled to colors.textMuted.copy(alpha = 0.65f)
  }

  Row(
    modifier = modifier
      .clip(RoundedCornerShape(10.dp))
      .background(colors.elevatedSurface)
      .border(
        1.dp,
        if (colors.isDark) colors.borderHighlight.copy(alpha = 0.5f) else colors.border,
        RoundedCornerShape(10.dp),
      )
      .padding(horizontal = 9.dp, vertical = 6.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(7.dp),
  ) {
    Icon(
      imageVector = wifiIcon,
      contentDescription = "Wi-Fi ${state.wifiState.name}",
      tint = wifiTint,
      modifier = Modifier.size(17.dp),
    )
    Icon(
      imageVector = btIcon,
      contentDescription = "Bluetooth ${state.bluetoothState.name}",
      tint = btTint,
      modifier = Modifier.size(17.dp),
    )
  }
}

@Composable
private fun DashboardCanvas(
  modules: List<DashboardModule>,
  context: DashboardContext,
  isEditingLayout: Boolean,
  autoFillEmptySpaces: Boolean,
  heroWidthPreset: HeroWidthPreset,
  widgetSizes: Map<String, WidgetSizePreset>,
  customModuleOrder: List<String>,
  onCycleHeroWidth: () -> Unit,
  onCycleWidgetSize: (String) -> Unit,
  onMoveWidget: (String, Int) -> Unit,
) {
  val colors = DriveDashTheme.colors
  val strings = DriveDashTheme.strings
  if (modules.isEmpty()) {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .clip(RoundedCornerShape(22.dp))
        .background(colors.cardSurface)
        .border(1.dp, colors.border, RoundedCornerShape(22.dp)),
      contentAlignment = Alignment.Center,
    ) {
      Text(
        text = strings.emptyModulesMessage,
        style = MaterialTheme.typography.titleMedium,
        color = colors.textMuted,
      )
    }
    return
  }

  val heroModules = modules.filter { it.preferredSlot == WidgetSlot.HERO_PRIMARY }
  val gridModules = DashboardLayoutEngine.applyModuleOrder(
    modules = modules.filter { it.preferredSlot == WidgetSlot.SECONDARY_GRID },
    customOrder = customModuleOrder,
  )
  val gridById = gridModules.associateBy { it.id }
  val orderedIds = gridModules.map { it.id }

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    if (maxWidth >= 700.dp && heroModules.isNotEmpty() && gridModules.isNotEmpty()) {
      val heroFraction = heroWidthPreset.fraction
      val secondaryFraction = (1f - heroFraction).coerceAtLeast(0.4f)

      Row(
        modifier = Modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        // Primary driving gauge pane (resizable: 32% / 40% / 48%)
        Column(
          modifier = Modifier
            .weight(heroFraction)
            .fillMaxHeight(),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          heroModules.forEach { module ->
            EditableWidgetContainer(
              isEditing = isEditingLayout,
              modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
              controls = {
                HeroResizeBar(
                  widthLabel = heroWidthPreset.label,
                  onCycleWidth = onCycleHeroWidth,
                )
              },
            ) {
              module.Content(
                context = context,
                modifier = Modifier.fillMaxSize(),
              )
            }
          }
        }

        // Secondary telemetry cards grid with size presets & auto-fill packing
        val rows = DashboardLayoutEngine.packSecondaryRows(
          moduleIds = orderedIds,
          sizes = widgetSizes,
          autoFillEmptySpace = autoFillEmptySpaces,
        )
        val useScroll = rows.size > 3

        Column(
          modifier = if (useScroll) {
            Modifier
              .weight(secondaryFraction)
              .fillMaxHeight()
              .verticalScroll(rememberScrollState())
          } else {
            Modifier
              .weight(secondaryFraction)
              .fillMaxHeight()
          },
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          rows.forEach { row ->
            val rowModifier = if (useScroll) {
              Modifier
                .fillMaxWidth()
                .height((196f * row.rowWeight).dp)
            } else {
              Modifier
                .fillMaxWidth()
                .weight(row.rowWeight)
            }

            Row(
              modifier = rowModifier,
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              row.moduleIds.forEach { moduleId ->
                val module = gridById[moduleId] ?: return@forEach
                val sizePreset = widgetSizes[moduleId] ?: WidgetSizePreset.COMPACT
                val index = orderedIds.indexOf(moduleId)

                EditableWidgetContainer(
                  isEditing = isEditingLayout,
                  modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                  controls = {
                    SecondaryResizeBar(
                      sizeLabel = if (row.autoExpanded && sizePreset.colSpan == 1) {
                        "${strings.widgetSizeLabel(sizePreset)} • ${strings.fillSuffix}"
                      } else {
                        strings.widgetSizeLabel(sizePreset)
                      },
                      canMoveUp = index > 0,
                      canMoveDown = index < orderedIds.lastIndex,
                      onMoveUp = { onMoveWidget(moduleId, -1) },
                      onMoveDown = { onMoveWidget(moduleId, +1) },
                      onCycleSize = { onCycleWidgetSize(moduleId) },
                    )
                  },
                ) {
                  module.Content(
                    context = context,
                    modifier = Modifier.fillMaxSize(),
                  )
                }
              }

              // If auto-fill is disabled and a single half-width card is alone, preserve empty half slot.
              if (row.moduleIds.size == 1 && !row.autoExpanded) {
                val soloSize = widgetSizes[row.moduleIds.first()] ?: WidgetSizePreset.COMPACT
                if (soloSize.colSpan == 1) {
                  Spacer(modifier = Modifier.weight(1f))
                }
              }
            }
          }
        }
      }
    } else {
      // Compact/fallback or single-pane flow: fill cleanly without empty gaps
      val allOrdered = heroModules + gridModules
      Column(
        modifier = Modifier
          .fillMaxSize()
          .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        allOrdered.forEach { module ->
          val isHero = module.preferredSlot == WidgetSlot.HERO_PRIMARY
          val sizePreset = widgetSizes[module.id] ?: WidgetSizePreset.COMPACT
          val cardHeight = if (isHero) 320.dp else (196f * sizePreset.rowWeight).dp
          val index = orderedIds.indexOf(module.id)
          EditableWidgetContainer(
            isEditing = isEditingLayout,
            modifier = Modifier
              .fillMaxWidth()
              .height(cardHeight),
            controls = {
              if (isHero) {
                HeroResizeBar(
                  widthLabel = heroWidthPreset.label,
                  onCycleWidth = onCycleHeroWidth,
                )
              } else {
                SecondaryResizeBar(
                  sizeLabel = strings.widgetSizeLabel(sizePreset),
                  canMoveUp = index > 0,
                  canMoveDown = index < orderedIds.lastIndex,
                  onMoveUp = { onMoveWidget(module.id, -1) },
                  onMoveDown = { onMoveWidget(module.id, +1) },
                  onCycleSize = { onCycleWidgetSize(module.id) },
                )
              }
            },
          ) {
            module.Content(
              context = context,
              modifier = Modifier.fillMaxSize(),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun EditableWidgetContainer(
  isEditing: Boolean,
  modifier: Modifier = Modifier,
  controls: @Composable () -> Unit,
  content: @Composable () -> Unit,
) {
  val colors = DriveDashTheme.colors
  val shape = RoundedCornerShape(22.dp)
  Box(
    modifier = if (isEditing) {
      modifier.border(
        width = 2.dp,
        color = colors.secondary.copy(alpha = 0.85f),
        shape = shape,
      )
    } else {
      modifier
    },
  ) {
    content()
    if (isEditing) {
      Box(
        modifier = Modifier
          .align(Alignment.BottomCenter)
          .padding(bottom = 8.dp),
      ) {
        controls()
      }
    }
  }
}

@Composable
private fun HeroResizeBar(
  widthLabel: String,
  onCycleWidth: () -> Unit,
) {
    val colors = DriveDashTheme.colors
    val strings = DriveDashTheme.strings
    Row(
      modifier = Modifier
        .clip(RoundedCornerShape(50))
        .background(colors.canvas.copy(alpha = 0.92f))
        .border(1.dp, colors.secondary, RoundedCornerShape(50))
        .clickable(onClick = onCycleWidth)
        .padding(horizontal = 14.dp, vertical = 7.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Icon(
        imageVector = Icons.Rounded.AspectRatio,
        contentDescription = strings.widthLabel,
        tint = colors.secondary,
        modifier = Modifier.size(16.dp),
      )
      Text(
        text = "${strings.widthLabel}: $widthLabel",
      style = MaterialTheme.typography.labelMedium,
      color = colors.textPrimary,
    )
  }
}

@Composable
private fun SecondaryResizeBar(
  sizeLabel: String,
  canMoveUp: Boolean,
  canMoveDown: Boolean,
  onMoveUp: () -> Unit,
  onMoveDown: () -> Unit,
  onCycleSize: () -> Unit,
) {
  val colors = DriveDashTheme.colors
  Row(
    modifier = Modifier
      .clip(RoundedCornerShape(50))
      .background(colors.canvas.copy(alpha = 0.92f))
      .border(1.dp, colors.secondary, RoundedCornerShape(50))
      .padding(horizontal = 6.dp, vertical = 4.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(4.dp),
  ) {
    Box(
      modifier = Modifier
        .size(30.dp)
        .clip(RoundedCornerShape(50))
        .background(if (canMoveUp) colors.elevatedSurface else Color.Transparent)
        .clickable(enabled = canMoveUp, onClick = onMoveUp),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = Icons.Rounded.KeyboardArrowUp,
        contentDescription = "Move earlier",
        tint = if (canMoveUp) colors.textPrimary else colors.textMuted.copy(alpha = 0.4f),
        modifier = Modifier.size(18.dp),
      )
    }

    Row(
      modifier = Modifier
        .clip(RoundedCornerShape(50))
        .background(colors.secondary.copy(alpha = 0.18f))
        .clickable(onClick = onCycleSize)
        .padding(horizontal = 10.dp, vertical = 5.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Icon(
        imageVector = Icons.Rounded.AspectRatio,
        contentDescription = "Resize widget",
        tint = colors.secondary,
        modifier = Modifier.size(14.dp),
      )
      Text(
        text = sizeLabel,
        style = MaterialTheme.typography.labelMedium.copy(fontSize = 10.sp),
        color = colors.secondary,
      )
    }

    Box(
      modifier = Modifier
        .size(30.dp)
        .clip(RoundedCornerShape(50))
        .background(if (canMoveDown) colors.elevatedSurface else Color.Transparent)
        .clickable(enabled = canMoveDown, onClick = onMoveDown),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = Icons.Rounded.KeyboardArrowDown,
        contentDescription = "Move later",
        tint = if (canMoveDown) colors.textPrimary else colors.textMuted.copy(alpha = 0.4f),
        modifier = Modifier.size(18.dp),
      )
    }
  }
}
