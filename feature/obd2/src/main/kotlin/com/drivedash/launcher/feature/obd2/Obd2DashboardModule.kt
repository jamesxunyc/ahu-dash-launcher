package com.drivedash.launcher.feature.obd2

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
import com.drivedash.launcher.core.designsystem.CockpitPillButton
import com.drivedash.launcher.core.designsystem.DriveDashTheme
import com.drivedash.launcher.core.designsystem.MetricTile
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Live Bluetooth ELM327 OBD2 diagnostics dashboard card.
 * Displays real PIDs when paired, simulated PIDs in Demo Mode, and provides a one-tap
 * button to open the full OBD2 adapter & DTC scanner panel.
 */
class Obd2DashboardModule(
  private val extensionId: String = Obd2DockExtension.EXTENSION_ID,
) : DashboardModule {
  override val id: String = "obd2_diagnostics"
  override val title: String = "Bluetooth OBD2"
  override val subtitle: String = "Live ELM327 RPM, coolant, battery, throttle & DTC codes"
  override val category: ModuleCategory = ModuleCategory.VEHICLE_OBD2
  override val preferredSlot: WidgetSlot = WidgetSlot.SECONDARY_GRID
  override val defaultOrder: Int = 40
  override val enabledByDefault: Boolean = false
  override val isStub: Boolean = false

  @Composable
  override fun Content(context: DashboardContext, modifier: Modifier) {
    val colors = DriveDashTheme.colors
    val strings = DriveDashTheme.strings
    val obd2 = context.telemetry.obd2
    val unit = context.unitSystem
    val tempUnit = UnitConversions.temperatureUnitLabel(unit)

    val (badgeText, badgeColor) = when (obd2.connectionState) {
      Obd2ConnectionState.CONNECTED -> strings.live to colors.success
      Obd2ConnectionState.SIMULATED -> strings.sim to colors.warning
      Obd2ConnectionState.CONNECTING -> strings.obd2Pairing to colors.primary
      Obd2ConnectionState.READY_STUB, Obd2ConnectionState.DISCONNECTED -> strings.offline to colors.textMuted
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
      title = strings.obd2CardTitle,
      badgeText = badgeText,
      badgeColor = badgeColor,
      headerIcon = Icons.Rounded.Memory,
      accentTint = badgeColor,
      headerTrailing = {
        CockpitPillButton(
          text = if (obd2.connectionState == Obd2ConnectionState.CONNECTED) strings.obd2Manage else strings.obd2Connect,
          selected = obd2.connectionState == Obd2ConnectionState.CONNECTED,
          accentColor = if (obd2.connectionState == Obd2ConnectionState.CONNECTED) colors.success else colors.primary,
          onClick = { context.actions.onOpenExtension(extensionId) },
        )
      },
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
            label = strings.obd2EngineRpm,
            value = rpmText,
            unit = "rpm",
            valueColor = if (rpm != null) colors.primary else colors.textMuted,
            progress = rpm?.let { it / 7000f },
            progressColor = if ((rpm ?: 0) > 5200) colors.danger else colors.primary,
            modifier = Modifier.weight(1f),
          )
          MetricTile(
            label = strings.obd2Coolant,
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
            label = strings.obd2Battery,
            value = batteryText,
            unit = "V",
            valueColor = if (batteryV != null) colors.success else colors.textMuted,
            progress = batteryV?.let { (it - 11.0f) / 4.0f },
            progressColor = if ((batteryV ?: 14f) < 12.2f) colors.warning else colors.success,
            modifier = Modifier.weight(1f),
          )
          MetricTile(
            label = strings.obd2Throttle,
            value = throttleText,
            unit = "%",
            valueColor = if (throttlePct != null) colors.secondary else colors.textMuted,
            progress = throttlePct?.let { it / 100f },
            progressColor = colors.secondary,
            modifier = Modifier.weight(1f),
          )
        }
        val statusText = when {
          obd2.dtcs.isNotEmpty() -> "DTC: ${obd2.dtcs.take(3).joinToString(", ")}"
          obd2.connectionState == Obd2ConnectionState.CONNECTED -> obd2.connectedDeviceName ?: strings.obd2Connected
          obd2.connectionState == Obd2ConnectionState.SIMULATED -> strings.obd2SimStream
          else -> obd2.statusMessage ?: strings.obd2TapConnectHint
        }
        Text(
          text = statusText,
          style = MaterialTheme.typography.bodySmall,
          color = if (obd2.dtcs.isNotEmpty()) colors.danger else colors.textMuted,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}
