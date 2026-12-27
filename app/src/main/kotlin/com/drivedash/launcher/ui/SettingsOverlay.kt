package com.drivedash.launcher.ui

import android.os.SystemClock
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.drivedash.launcher.LauncherUiState
import com.drivedash.launcher.core.contracts.AppLanguage
import com.drivedash.launcher.core.contracts.AutoThemeTrigger
import com.drivedash.launcher.core.contracts.CompassStyle
import com.drivedash.launcher.core.contracts.DockButtonSize
import com.drivedash.launcher.core.contracts.DockLabelSize
import com.drivedash.launcher.core.contracts.HeroWidthPreset
import com.drivedash.launcher.core.contracts.ModuleRegistry
import com.drivedash.launcher.core.contracts.ThemeMode
import com.drivedash.launcher.core.contracts.UnitSystem
import com.drivedash.launcher.core.data.GpsClockSync
import com.drivedash.launcher.core.designsystem.CockpitPillButton
import com.drivedash.launcher.core.designsystem.DriveDashTheme
import com.drivedash.launcher.core.designsystem.StatusChip
import kotlinx.coroutines.delay

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsOverlay(
  uiState: LauncherUiState,
  moduleRegistry: ModuleRegistry,
  autoThemeStatus: String,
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
  onStartEditLayout: () -> Unit,
  onResetWidgetLayout: () -> Unit,
  onSetModuleEnabled: (String, Boolean) -> Unit,
  onSetExtensionEnabled: (String, Boolean) -> Unit,
  onOpenAddDockButton: () -> Unit,
  onOpenEditDockButton: (String) -> Unit,
  onMoveCustomDockButton: (String, Int) -> Unit,
  onSetDockButtonSize: (DockButtonSize) -> Unit,
  onSetShowDockLabels: (Boolean) -> Unit,
  onSetDockLabelSize: (DockLabelSize) -> Unit,
  onResetOdometer: () -> Unit,
  onRequestLocationPermission: () -> Unit,
  onClose: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = DriveDashTheme.colors
  val strings = DriveDashTheme.strings
  val settings = uiState.settings
  var confirmOdometerReset by remember { mutableStateOf(false) }

  LaunchedEffect(confirmOdometerReset) {
    if (confirmOdometerReset) {
      delay(4_000L)
      confirmOdometerReset = false
    }
  }

  val shape = RoundedCornerShape(24.dp)
  Column(
    modifier = modifier
      .fillMaxSize()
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
      .padding(20.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Column {
        Text(
          text = strings.settingsTitle,
          style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
          color = colors.textPrimary,
        )
        Text(
          text = strings.settingsSubtitle,
          style = MaterialTheme.typography.bodySmall,
          color = colors.textMuted,
        )
      }
      CockpitPillButton(text = strings.close, selected = false, onClick = onClose)
    }

    Row(
      modifier = Modifier.fillMaxSize(),
      horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      // Left column: Units, Display & Telemetry
      Column(
        modifier = Modifier
          .weight(1f)
          .fillMaxHeight()
          .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        SettingsSectionCard(title = strings.settingsSectionUnitsDisplay) {
          Text(
            text = strings.settingsLanguage,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textSecondary,
          )
          FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            AppLanguage.entries.forEach { lang ->
              CockpitPillButton(
                text = strings.languageOptionLabel(lang),
                selected = settings.appLanguage == lang,
                onClick = { onSetAppLanguage(lang) },
              )
            }
          }

          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = strings.settingsMeasurementSystem,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textSecondary,
          )
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            CockpitPillButton(
              text = strings.settingsImperial,
              selected = settings.unitSystem == UnitSystem.IMPERIAL,
              onClick = { onSetUnitSystem(UnitSystem.IMPERIAL) },
              modifier = Modifier.weight(1f),
            )
            CockpitPillButton(
              text = strings.settingsMetric,
              selected = settings.unitSystem == UnitSystem.METRIC,
              onClick = { onSetUnitSystem(UnitSystem.METRIC) },
              modifier = Modifier.weight(1f),
            )
          }

          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = strings.settingsCockpitTheme,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textSecondary,
          )
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            ThemeMode.entries.forEach { mode ->
              CockpitPillButton(
                text = strings.themeModeLabel(mode),
                selected = settings.themeMode == mode,
                onClick = { onSetThemeMode(mode) },
                modifier = Modifier.weight(1f),
              )
            }
          }

          if (settings.themeMode == ThemeMode.AUTO) {
            Spacer(modifier = Modifier.height(2.dp))
            Text(
              text = strings.settingsAutoThemeTrigger,
              style = MaterialTheme.typography.bodyMedium,
              color = colors.textSecondary,
            )
            Column(
              modifier = Modifier.fillMaxWidth(),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              AutoThemeTrigger.entries.forEach { trigger ->
                val isSelected = settings.autoThemeTrigger == trigger
                val showNoSensorBadge = trigger == AutoThemeTrigger.LIGHT_SENSOR && !uiState.ambientLight.hasSensor
                val optionShape = RoundedCornerShape(14.dp)
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .clip(optionShape)
                    .background(
                      if (isSelected) colors.primary.copy(alpha = if (colors.isDark) 0.16f else 0.12f)
                      else colors.cardSurfaceBottom.copy(alpha = 0.85f),
                    )
                    .border(
                      width = if (isSelected) 1.5.dp else 1.dp,
                      color = if (isSelected) colors.primary else colors.border.copy(alpha = 0.55f),
                      shape = optionShape,
                    )
                    .clickable { onSetAutoThemeTrigger(trigger) }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Column(
                    modifier = Modifier
                      .weight(1f)
                      .padding(end = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                  ) {
                    Row(
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                      Text(
                        text = strings.autoThemeTriggerLabel(trigger),
                        style = MaterialTheme.typography.bodyMedium.copy(
                          fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                        ),
                        color = if (isSelected) colors.primary else colors.textPrimary,
                      )
                      if (showNoSensorBadge) {
                        StatusChip(text = strings.noSensorBadge, color = colors.warning)
                      }
                    }
                    Text(
                      text = strings.autoThemeTriggerDescription(trigger),
                      style = MaterialTheme.typography.bodySmall,
                      color = colors.textMuted,
                    )
                  }
                  if (isSelected) {
                    StatusChip(text = strings.active, color = colors.primary)
                  }
                }
              }
            }
            Text(
              text = autoThemeStatus,
              style = MaterialTheme.typography.bodySmall,
              color = colors.textMuted,
            )
          }

          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = strings.settingsCompassStyle,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textSecondary,
          )
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            CompassStyle.entries.forEach { style ->
              CockpitPillButton(
                text = strings.compassStyleLabel(style),
                selected = settings.compassStyle == style,
                onClick = { onSetCompassStyle(style) },
                modifier = Modifier.weight(1f),
              )
            }
          }

          SettingsToggleRow(
            title = strings.settings24hClock,
            subtitle = strings.settings24hClockSub,
            checked = settings.use24HourClock,
            onCheckedChange = onSetUse24HourClock,
          )
          val gpsBootOffsetMs = uiState.telemetry.gpsTimeBootOffsetMs
          SettingsToggleRow(
            title = strings.settingsGpsTime,
            subtitle = GpsClockSync.formatSyncStatus(
              useGpsTime = settings.useGpsTime,
              gpsBootOffsetMs = gpsBootOffsetMs,
              elapsedRealtimeMs = SystemClock.elapsedRealtime(),
              systemTimeMs = System.currentTimeMillis(),
            ),
            badge = if (settings.useGpsTime && gpsBootOffsetMs != null) "SYNCED" else null,
            checked = settings.useGpsTime,
            onCheckedChange = onSetUseGpsTime,
          )
          SettingsToggleRow(
            title = strings.settingsKeepScreenOn,
            subtitle = strings.settingsKeepScreenOnSub,
            checked = settings.keepScreenOn,
            onCheckedChange = onSetKeepScreenOn,
          )
        }

        SettingsSectionCard(title = strings.settingsSectionTelemetry) {
          SettingsToggleRow(
            title = strings.settingsDemoMode,
            subtitle = strings.settingsDemoModeSub,
            checked = settings.demoModeEnabled,
            onCheckedChange = onSetDemoMode,
          )
          SettingsToggleRow(
            title = strings.settingsShowDemoButton,
            subtitle = strings.settingsShowDemoButtonSub,
            checked = settings.showDemoButton,
            onCheckedChange = onSetShowDemoButton,
          )

          Spacer(modifier = Modifier.height(2.dp))
          Text(
            text = "${strings.driveSessionTitle} — ${strings.driveSessionBreakAlert}",
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textSecondary,
          )
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            val options = listOf(
              60 to "1h",
              90 to "1.5h",
              120 to "2h",
              180 to "3h",
              0 to strings.off,
            )
            options.forEach { (minutes, label) ->
              CockpitPillButton(
                text = label,
                selected = settings.fatigueThresholdMinutes == minutes,
                onClick = { onSetFatigueThresholdMinutes(minutes) },
                modifier = Modifier.weight(1f),
              )
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = strings.settingsGpsPermission,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textPrimary,
              )
              Text(
                text = if (uiState.hasLocationPermission) {
                  strings.settingsGpsGrantedSub
                } else {
                  strings.settingsGpsNotGrantedSub
                },
                style = MaterialTheme.typography.bodySmall,
                color = colors.textMuted,
              )
            }
            if (uiState.hasLocationPermission) {
              StatusChip(text = strings.statusGranted, color = colors.success)
            } else {
              CockpitPillButton(
                text = strings.statusGrantGps,
                selected = true,
                onClick = onRequestLocationPermission,
              )
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = strings.settingsTotalOdometer,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textPrimary,
              )
              Text(
                text = strings.settingsTotalOdometerSub,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textMuted,
              )
            }
            CockpitPillButton(
              text = if (confirmOdometerReset) strings.tapToConfirm else strings.settingsResetOdo,
              selected = confirmOdometerReset,
              accentColor = colors.danger,
              onClick = {
                if (confirmOdometerReset) {
                  onResetOdometer()
                  confirmOdometerReset = false
                } else {
                  confirmOdometerReset = true
                }
              },
            )
          }
        }
      }

      // Right column: Layout Sizing + Extensible Plugins & Modules
      Column(
        modifier = Modifier
          .weight(1f)
          .fillMaxHeight()
          .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        SettingsSectionCard(title = strings.settingsSectionLayout) {
          SettingsToggleRow(
            title = strings.settingsAutoFill,
            subtitle = strings.settingsAutoFillSub,
            checked = settings.autoFillEmptySpaces,
            onCheckedChange = onSetAutoFillEmptySpaces,
          )

          Text(
            text = strings.settingsSpeedoWidth,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textSecondary,
          )
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            HeroWidthPreset.entries.forEach { preset ->
              CockpitPillButton(
                text = preset.label,
                selected = settings.heroWidthPreset == preset,
                onClick = { onSetHeroWidthPreset(preset) },
                modifier = Modifier.weight(1f),
              )
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            CockpitPillButton(
              text = strings.settingsResizeReorder,
              selected = true,
              onClick = onStartEditLayout,
              modifier = Modifier.weight(1.4f),
            )
            CockpitPillButton(
              text = strings.reset,
              selected = false,
              accentColor = colors.warning,
              onClick = onResetWidgetLayout,
              modifier = Modifier.weight(0.7f),
            )
          }
        }

        SettingsSectionCard(title = strings.settingsSectionModules) {
          moduleRegistry.allModules().forEach { module ->
            val enabled = module.id in settings.enabledModuleIds
            SettingsToggleRow(
              title = strings.moduleTitle(module.id, module.title),
              subtitle = strings.moduleSubtitle(module.id, module.subtitle),
              badge = if (module.isStub) strings.stubBadge else null,
              checked = enabled,
              onCheckedChange = { onSetModuleEnabled(module.id, it) },
            )
          }
        }

        SettingsSectionCard(title = strings.settingsSectionDockSizing) {
          Text(
            text = strings.settingsButtonSize,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textSecondary,
          )
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            DockButtonSize.entries.forEach { preset ->
              CockpitPillButton(
                text = strings.dockButtonSizeLabel(preset),
                selected = settings.dockButtonSize == preset,
                onClick = { onSetDockButtonSize(preset) },
                modifier = Modifier.weight(1f),
              )
            }
          }

          SettingsToggleRow(
            title = strings.settingsShowDockLabels,
            subtitle = strings.settingsShowDockLabelsSub,
            checked = settings.showDockLabels,
            onCheckedChange = onSetShowDockLabels,
          )

          if (settings.showDockLabels) {
            Text(
              text = "${strings.settingsButtonTextSize} (${settings.dockLabelSize.fontSizeSp.toInt()} sp)",
              style = MaterialTheme.typography.bodyMedium,
              color = colors.textSecondary,
            )
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              DockLabelSize.entries.forEach { preset ->
                CockpitPillButton(
                  text = strings.dockLabelSizeLabel(preset),
                  selected = settings.dockLabelSize == preset,
                  onClick = { onSetDockLabelSize(preset) },
                  modifier = Modifier.weight(1f),
                )
              }
            }
          }
        }

        SettingsSectionCard(title = strings.settingsSectionCustomDock) {
          val buttons = settings.customDockButtons
          if (buttons.isEmpty()) {
            Text(
              text = strings.settingsNoCustomDock,
              style = MaterialTheme.typography.bodySmall,
              color = colors.textMuted,
            )
          } else {
            buttons.forEachIndexed { index, button ->
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(12.dp))
                  .background(colors.cardSurfaceBottom.copy(alpha = 0.85f))
                  .border(1.dp, colors.border.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                  .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                val vector = dockIconVector(button.iconStyle)
                val app = uiState.installedApps.firstOrNull { it.packageName == button.packageName }
                if (vector != null) {
                  Icon(
                    imageVector = vector,
                    contentDescription = button.customLabel,
                    tint = colors.primary,
                    modifier = Modifier.size(22.dp),
                  )
                } else {
                  AppIconImage(
                    drawable = app?.icon,
                    label = button.customLabel,
                    modifier = Modifier.size(22.dp),
                  )
                }
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = button.customLabel,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Text(
                    text = button.packageName,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
                Box(
                  modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(colors.elevatedSurface)
                    .clickable(enabled = index > 0) { onMoveCustomDockButton(button.id, -1) },
                  contentAlignment = Alignment.Center,
                ) {
                  Icon(
                    imageVector = Icons.Rounded.KeyboardArrowUp,
                    contentDescription = "Move up",
                    tint = if (index > 0) colors.textPrimary else colors.textMuted.copy(alpha = 0.35f),
                    modifier = Modifier.size(18.dp),
                  )
                }
                Box(
                  modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(colors.elevatedSurface)
                    .clickable(enabled = index < buttons.lastIndex) { onMoveCustomDockButton(button.id, +1) },
                  contentAlignment = Alignment.Center,
                ) {
                  Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = "Move down",
                    tint = if (index < buttons.lastIndex) colors.textPrimary else colors.textMuted.copy(alpha = 0.35f),
                    modifier = Modifier.size(18.dp),
                  )
                }
                CockpitPillButton(
                  text = strings.edit,
                  selected = false,
                  onClick = { onOpenEditDockButton(button.id) },
                )
              }
            }
          }
          CockpitPillButton(
            text = strings.settingsAddCustomDockButton,
            selected = true,
            accentColor = colors.success,
            onClick = onOpenAddDockButton,
            modifier = Modifier.fillMaxWidth(),
          )
        }

        SettingsSectionCard(title = strings.settingsSectionExtensions) {
          moduleRegistry.allExtensions().forEach { extension ->
            val enabled = extension.id in settings.enabledExtensionIds
            SettingsToggleRow(
              title = strings.extensionTitle(extension.id, extension.title),
              subtitle = strings.extensionSubtitle(extension.id, extension.subtitle),
              badge = if (extension.isStub) strings.stubBadge else null,
              checked = enabled,
              onCheckedChange = { onSetExtensionEnabled(extension.id, it) },
            )
          }
        }
      }
    }
  }
}

@Composable
private fun SettingsSectionCard(
  title: String,
  content: @Composable () -> Unit,
) {
  val colors = DriveDashTheme.colors
  val shape = RoundedCornerShape(18.dp)
  Column(
    modifier = Modifier
      .fillMaxWidth()
      .clip(shape)
      .background(
        brush = Brush.verticalGradient(
          colors = listOf(colors.elevatedSurface.copy(alpha = 0.9f), colors.cardSurfaceBottom),
        ),
        shape = shape,
      )
      .border(1.dp, colors.borderHighlight.copy(alpha = 0.45f), shape)
      .padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Text(
      text = title.uppercase(),
      style = MaterialTheme.typography.labelLarge,
      color = colors.primary,
    )
    content()
  }
}

@Composable
private fun SettingsToggleRow(
  title: String,
  subtitle: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
  badge: String? = null,
) {
  val colors = DriveDashTheme.colors
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Column(
      modifier = Modifier
        .weight(1f)
        .padding(end = 10.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Text(
          text = title,
          style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
          color = colors.textPrimary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        if (badge != null) {
          StatusChip(text = badge, color = colors.secondary)
        }
      }
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = colors.textMuted,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
      )
    }
    Switch(
      checked = checked,
      onCheckedChange = onCheckedChange,
      colors = SwitchDefaults.colors(
        checkedThumbColor = colors.canvas,
        checkedTrackColor = colors.primary,
        uncheckedThumbColor = colors.textMuted,
        uncheckedTrackColor = colors.cardSurface,
      ),
    )
  }
}
