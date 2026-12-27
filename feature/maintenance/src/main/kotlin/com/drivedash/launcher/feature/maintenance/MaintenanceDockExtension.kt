package com.drivedash.launcher.feature.maintenance

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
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
import com.drivedash.launcher.core.contracts.DashboardContext
import com.drivedash.launcher.core.contracts.DockExtension
import com.drivedash.launcher.core.contracts.MaintenanceKind
import com.drivedash.launcher.core.contracts.MaintenanceTrackerContract
import com.drivedash.launcher.core.contracts.ModuleCategory
import com.drivedash.launcher.core.contracts.UnitConversions
import com.drivedash.launcher.core.contracts.UnitSystem
import com.drivedash.launcher.core.designsystem.CockpitPillButton
import com.drivedash.launcher.core.designsystem.CockpitProgressBar
import com.drivedash.launcher.core.designsystem.DriveDashTheme
import com.drivedash.launcher.core.designsystem.StatusChip
import com.drivedash.launcher.core.designsystem.tabular
import kotlin.math.abs

class MaintenanceDockExtension(
  private val tracker: MaintenanceTrackerContract,
) : DockExtension {
  override val id: String = EXTENSION_ID
  override val title: String = "Maintenance"
  override val subtitle: String = "Manage vehicle service reminders and intervals"
  override val category: ModuleCategory = ModuleCategory.VEHICLE_OBD2
  override val enabledByDefault: Boolean = false

  @Composable
  override fun IconContent(modifier: Modifier) {
    Icon(
      imageVector = Icons.Rounded.Build,
      contentDescription = title,
      modifier = modifier,
    )
  }

  @Composable
  override fun PanelContent(context: DashboardContext, onClose: () -> Unit, modifier: Modifier) {
    val colors = DriveDashTheme.colors
    val strings = DriveDashTheme.strings
    val items by tracker.items.collectAsState()
    val odometerMeters = context.telemetry.trip.odometerMeters
    val unit = context.unitSystem
    val distUnit = UnitConversions.distanceUnitLabel(unit)
    val intervalStepMeters = if (unit == UnitSystem.IMPERIAL) 1_609.344 * 500.0 else 1_000_000.0

    var adding by remember { mutableStateOf(false) }
    var newName by remember { mutableStateOf("") }
    var newIntervalStr by remember(unit) {
      mutableStateOf(if (unit == UnitSystem.IMPERIAL) "5000" else "8000")
    }

    val shape = RoundedCornerShape(24.dp)
    val textFieldColors = OutlinedTextFieldDefaults.colors(
      focusedBorderColor = colors.primary,
      unfocusedBorderColor = colors.borderHighlight.copy(alpha = 0.6f),
      focusedTextColor = colors.textPrimary,
      unfocusedTextColor = colors.textPrimary,
      focusedLabelColor = colors.primary,
      unfocusedLabelColor = colors.textMuted,
      cursorColor = colors.primary,
    )

    Column(
      modifier = modifier
        .fillMaxSize()
        .clip(shape)
        .background(
          brush = Brush.verticalGradient(colors = listOf(colors.cardSurface, colors.cardSurfaceBottom)),
          shape = shape,
        )
        .border(
          width = 1.dp,
          brush = Brush.verticalGradient(colors = listOf(colors.borderHighlight, colors.border)),
          shape = shape,
        )
        .padding(20.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.Build,
            contentDescription = null,
            tint = colors.primary,
            modifier = Modifier.size(30.dp),
          )
          Column {
            Text(
              text = strings.maintPanelTitle,
              style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
              color = colors.textPrimary,
            )
            Text(
              text = "${strings.tripOdometer}: ${UnitConversions.formatDistance(odometerMeters, unit)} $distUnit",
              style = MaterialTheme.typography.bodySmall.tabular(),
              color = colors.textMuted,
            )
          }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          CockpitPillButton(
            text = if (adding) strings.cancel else strings.maintAddReminder,
            selected = adding,
            accentColor = colors.success,
            onClick = { adding = !adding },
          )
          CockpitPillButton(text = strings.close, selected = false, onClick = onClose)
        }
      }

      if (adding) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(colors.elevatedSurface)
            .border(1.dp, colors.borderHighlight.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
            .padding(12.dp),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          OutlinedTextField(
            value = newName,
            onValueChange = { newName = it },
            label = { Text(strings.maintServiceName) },
            singleLine = true,
            colors = textFieldColors,
            modifier = Modifier.weight(1.3f),
          )
          OutlinedTextField(
            value = newIntervalStr,
            onValueChange = { v -> newIntervalStr = v.filter { it.isDigit() } },
            label = { Text("${strings.maintEvery} ($distUnit)") },
            singleLine = true,
            colors = textFieldColors,
            modifier = Modifier.weight(0.9f),
          )
          CockpitPillButton(
            text = strings.save,
            selected = true,
            accentColor = colors.success,
            onClick = {
              val value = newIntervalStr.toDoubleOrNull() ?: return@CockpitPillButton
              if (value <= 0.0 || newName.isBlank()) return@CockpitPillButton
              val meters = if (unit == UnitSystem.IMPERIAL) value * 1_609.344 else value * 1_000.0
              tracker.addItem(
                kind = MaintenanceKind.CUSTOM,
                customName = newName.trim(),
                intervalMeters = meters,
                currentOdometerMeters = odometerMeters,
              )
              newName = ""
              adding = false
            },
          )
        }
      }

      LazyColumn(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        items(items, key = { it.id }) { item ->
          val label = maintenanceDisplayName(item, strings)
          val remaining = item.remainingMeters(odometerMeters)
          val overdue = item.isOverdue(odometerMeters)
          val dueSoon = item.isDueSoon(odometerMeters)
          val barColor = when {
            overdue -> colors.danger
            dueSoon -> colors.warning
            else -> colors.success
          }
          val statusLabel = when {
            overdue -> strings.maintOverdue
            dueSoon -> strings.maintDueSoon
            else -> strings.maintOk
          }

          Column(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(16.dp))
              .background(colors.elevatedSurface.copy(alpha = 0.78f))
              .border(1.dp, colors.borderHighlight.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
              .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f),
              ) {
                Text(
                  text = label,
                  style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                  color = colors.textPrimary,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                StatusChip(text = statusLabel, color = barColor)
              }
              Text(
                text = "${UnitConversions.formatDistance(abs(remaining), unit)} $distUnit ${
                  if (overdue) strings.maintOverdueSuffix else strings.maintLeftSuffix
                }",
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold).tabular(),
                color = barColor,
              )
            }

            CockpitProgressBar(
              progress = item.progressFraction(odometerMeters).coerceIn(0f, 1f),
              color = barColor,
              modifier = Modifier.fillMaxWidth(),
            )

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Text(
                  text = "${strings.maintInterval}: ${UnitConversions.formatDistance(item.intervalMeters, unit)} $distUnit",
                  style = MaterialTheme.typography.bodySmall.tabular(),
                  color = colors.textMuted,
                )
                CockpitPillButton(
                  text = "−",
                  selected = false,
                  onClick = { tracker.updateInterval(item.id, item.intervalMeters - intervalStepMeters) },
                )
                CockpitPillButton(
                  text = "+",
                  selected = false,
                  onClick = { tracker.updateInterval(item.id, item.intervalMeters + intervalStepMeters) },
                )
              }
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                CockpitPillButton(
                  text = strings.maintLogService,
                  selected = true,
                  accentColor = colors.success,
                  onClick = { tracker.markServiced(item.id, odometerMeters) },
                )
                IconButton(
                  onClick = { tracker.removeItem(item.id) },
                  modifier = Modifier.size(38.dp),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.Delete,
                    contentDescription = "Delete",
                    tint = colors.textMuted,
                    modifier = Modifier.size(20.dp),
                  )
                }
              }
            }
          }
        }
      }
    }
  }

  companion object {
    const val EXTENSION_ID = "ext_maintenance"
  }
}
