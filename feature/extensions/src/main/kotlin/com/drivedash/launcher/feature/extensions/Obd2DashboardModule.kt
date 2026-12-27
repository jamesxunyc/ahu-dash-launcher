package com.drivedash.launcher.feature.extensions

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.drivedash.launcher.core.contracts.DashboardContext
import com.drivedash.launcher.core.contracts.DashboardModule
import com.drivedash.launcher.core.contracts.ModuleCategory
import com.drivedash.launcher.core.contracts.Obd2ConnectionState
import com.drivedash.launcher.core.contracts.UnitConversions
import com.drivedash.launcher.core.contracts.WidgetSlot
import com.drivedash.launcher.core.designsystem.CockpitCard
import com.drivedash.launcher.core.designsystem.DriveDashTheme
import com.drivedash.launcher.core.designsystem.MetricTile
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Extensible OBD2 diagnostic card wired directly to [TelemetrySnapshot.obd2].
 * Shows simulated live engine metrics with sleek progress bars in Demo Mode,
 * and transitions automatically when a real Bluetooth ELM327 implementation is attached.
 */
class Obd2DashboardModule : DashboardModule {
  override val id: String = "obd2_diagnostics"
  override val title: String = "Bluetooth OBD2"
  override val subtitle: String = "Live RPM, coolant temp, battery & throttle (ELM327 ready)"
  override val category: ModuleCategory = ModuleCategory.VEHICLE_OBD2
  override val preferredSlot: WidgetSlot = WidgetSlot.SECONDARY_GRID
  override val defaultOrder: Int = 40
  override val enabledByDefault: Boolean = true
  override val isStub: Boolean = true

  @Composable
  override fun Content(context: DashboardContext, modifier: Modifier) {
    val colors = DriveDashTheme.colors
    val obd2 = context.telemetry.obd2
    val unit = context.unitSystem
    val tempUnit = UnitConversions.temperatureUnitLabel(unit)

    val (badgeText, badgeColor) = when (obd2.connectionState) {
      Obd2ConnectionState.CONNECTED -> "LIVE" to colors.success
      Obd2ConnectionState.SIMULATED -> "SIM" to colors.warning
      Obd2ConnectionState.CONNECTING -> "PAIRING" to colors.primary
      Obd2ConnectionState.READY_STUB -> "ELM327 READY" to colors.textMuted
      Obd2ConnectionState.DISCONNECTED -> "OFFLINE" to colors.danger
    }

    val rpm = obd2.rpm
    val coolantC = obd2.coolantTempCelsius
    val batteryV = obd2.batteryVoltage
    val throttlePct = obd2.throttlePercent

    val rpmText = rpm?.let { String.format(Locale.US, "%,d", it) } ?: "--"
    val coolantText = coolantC?.let { UnitConversions.formatTemperature(it, unit) } ?: "--"
    val batteryText = batteryV?.let { String.format(Locale.US, "%.1f", it) } ?: "--"
    val throttleText = throttlePct?.let { "${it.roundToInt()}" } ?: "--"

    CockpitCard(
      title = "OBD2 Diagnostics",
      badgeText = badgeText,
      badgeColor = badgeColor,
      headerIcon = Icons.Rounded.Memory,
      accentTint = badgeColor,
      modifier = modifier,
    ) {
      Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          MetricTile(
            label = "Engine RPM",
            value = rpmText,
            unit = "rpm",
            valueColor = if (rpm != null) colors.primary else colors.textMuted,
            progress = rpm?.let { it / 7000f },
            progressColor = if ((rpm ?: 0) > 5200) colors.danger else colors.primary,
            modifier = Modifier.weight(1f),
          )
          MetricTile(
            label = "Coolant",
            value = coolantText,
            unit = tempUnit,
            valueColor = if (coolantC != null) colors.textPrimary else colors.textMuted,
            progress = coolantC?.let { ((it - 40.0) / 80.0).toFloat() },
            progressColor = if ((coolantC ?: 0.0) > 105.0) colors.danger else colors.success,
            modifier = Modifier.weight(1f),
          )
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          MetricTile(
            label = "Battery",
            value = batteryText,
            unit = "V",
            valueColor = if (batteryV != null) colors.success else colors.textMuted,
            progress = batteryV?.let { (it - 11.0f) / 4.0f },
            progressColor = if ((batteryV ?: 14f) < 12.2f) colors.warning else colors.success,
            modifier = Modifier.weight(1f),
          )
          MetricTile(
            label = "Throttle",
            value = throttleText,
            unit = "%",
            valueColor = if (throttlePct != null) colors.secondary else colors.textMuted,
            progress = throttlePct?.let { it / 100f },
            progressColor = colors.secondary,
            modifier = Modifier.weight(1f),
          )
        }
        Text(
          text = if (obd2.connectionState == Obd2ConnectionState.SIMULATED) {
            "Simulated ELM327 stream — plug in Obd2AdapterContract for real data"
          } else {
            "Ready for Bluetooth ELM327 reader via Obd2AdapterContract"
          },
          style = MaterialTheme.typography.bodySmall,
          color = colors.textMuted,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}
