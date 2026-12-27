package com.drivedash.launcher.feature.maintenance

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.drivedash.launcher.core.contracts.DashboardContext
import com.drivedash.launcher.core.contracts.DashboardModule
import com.drivedash.launcher.core.contracts.MaintenanceItem
import com.drivedash.launcher.core.contracts.MaintenanceTrackerContract
import com.drivedash.launcher.core.contracts.ModuleCategory
import com.drivedash.launcher.core.contracts.UnitConversions
import com.drivedash.launcher.core.contracts.WidgetSlot
import com.drivedash.launcher.core.designsystem.CockpitCard
import com.drivedash.launcher.core.designsystem.CockpitPillButton
import com.drivedash.launcher.core.designsystem.CockpitProgressBar
import com.drivedash.launcher.core.designsystem.DriveDashTheme
import com.drivedash.launcher.core.designsystem.tabular
import kotlin.math.abs

/**
 * Offline vehicle maintenance reminder dashboard card linked to the launcher odometer.
 */
class MaintenanceModule(
  private val tracker: MaintenanceTrackerContract,
  private val extensionId: String = MaintenanceDockExtension.EXTENSION_ID,
) : DashboardModule {
  override val id: String = "maintenance_reminders"
  override val title: String = "Maintenance"
  override val subtitle: String = "Offline odometer countdowns for oil, tires & service"
  override val category: ModuleCategory = ModuleCategory.VEHICLE_OBD2
  override val preferredSlot: WidgetSlot = WidgetSlot.SECONDARY_GRID
  override val defaultOrder: Int = 45
  override val enabledByDefault: Boolean = false

  @Composable
  override fun Content(context: DashboardContext, modifier: Modifier) {
    val colors = DriveDashTheme.colors
    val strings = DriveDashTheme.strings
    val items by tracker.items.collectAsState()
    val odometerMeters = context.telemetry.trip.odometerMeters
    val unit = context.unitSystem
    val distUnit = UnitConversions.distanceUnitLabel(unit)

    val sorted = items.sortedByDescending { it.progressFraction(odometerMeters) }
    val hasOverdue = sorted.any { it.isOverdue(odometerMeters) }
    val hasDueSoon = sorted.any { it.isDueSoon(odometerMeters) }

    val (badgeText, badgeColor) = when {
      hasOverdue -> strings.maintOverdue to colors.danger
      hasDueSoon -> strings.maintDueSoon to colors.warning
      else -> strings.maintOk to colors.success
    }

    CockpitCard(
      title = strings.maintTitle,
      badgeText = badgeText,
      badgeColor = badgeColor,
      headerIcon = Icons.Rounded.Build,
      accentTint = badgeColor,
      headerTrailing = {
        CockpitPillButton(
          text = strings.obd2Manage,
          selected = false,
          onClick = { context.actions.onOpenExtension(extensionId) },
        )
      },
      modifier = modifier,
    ) {
      if (sorted.isEmpty()) {
        Column(
          modifier = Modifier.fillMaxSize(),
          verticalArrangement = Arrangement.Center,
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          Text(
            text = strings.maintAllGood,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textMuted,
          )
        }
      } else {
        Column(
          modifier = Modifier.fillMaxSize(),
          verticalArrangement = Arrangement.SpaceBetween,
        ) {
          sorted.take(3).forEach { item ->
            val label = maintenanceDisplayName(item, strings)
            val remaining = item.remainingMeters(odometerMeters)
            val overdue = item.isOverdue(odometerMeters)
            val dueSoon = item.isDueSoon(odometerMeters)
            val barColor = when {
              overdue -> colors.danger
              dueSoon -> colors.warning
              else -> colors.success
            }
            val remainingText = "${UnitConversions.formatDistance(abs(remaining), unit)} $distUnit ${
              if (overdue) strings.maintOverdueSuffix else strings.maintLeftSuffix
            }"

            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = label,
                  style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                  color = colors.textPrimary,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                  modifier = Modifier.weight(1f),
                )
                Text(
                  text = remainingText,
                  style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium).tabular(),
                  color = barColor,
                  maxLines = 1,
                )
              }
              CockpitProgressBar(
                progress = item.progressFraction(odometerMeters).coerceIn(0f, 1f),
                color = barColor,
                modifier = Modifier.fillMaxWidth(),
              )
            }
          }
        }
      }
    }
  }
}

internal fun maintenanceDisplayName(
  item: MaintenanceItem,
  strings: com.drivedash.launcher.core.designsystem.AppStrings,
): String = item.customName.ifBlank { strings.maintenanceKindLabel(item.kind) }
