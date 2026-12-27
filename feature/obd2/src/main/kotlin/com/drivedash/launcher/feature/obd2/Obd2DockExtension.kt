package com.drivedash.launcher.feature.obd2

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import com.drivedash.launcher.core.contracts.ModuleCategory
import com.drivedash.launcher.core.contracts.Obd2AdapterContract
import com.drivedash.launcher.core.contracts.Obd2ConnectionState
import com.drivedash.launcher.core.contracts.UnitConversions
import com.drivedash.launcher.core.designsystem.CockpitPillButton
import com.drivedash.launcher.core.designsystem.DriveDashTheme
import com.drivedash.launcher.core.designsystem.MetricTile
import com.drivedash.launcher.core.designsystem.StatusChip
import java.util.Locale
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Full Bluetooth ELM327 adapter manager, live 7-PID readout, and Mode 03/04 DTC scanner.
 */
class Obd2DockExtension(
  private val obd2Adapter: Obd2AdapterContract,
) : DockExtension {
  override val id: String = EXTENSION_ID
  override val title: String = "OBD2"
  override val subtitle: String = "Bluetooth ELM327 adapter pairing, live PIDs & fault codes"
  override val category: ModuleCategory = ModuleCategory.VEHICLE_OBD2
  override val isStub: Boolean = false
  override val enabledByDefault: Boolean = false

  @Composable
  override fun IconContent(modifier: Modifier) {
    Icon(
      imageVector = Icons.Rounded.Memory,
      contentDescription = title,
      modifier = modifier,
    )
  }

  @Composable
  override fun PanelContent(context: DashboardContext, onClose: () -> Unit, modifier: Modifier) {
    val colors = DriveDashTheme.colors
    val scope = rememberCoroutineScope()
    val hasPermission by obd2Adapter.hasBluetoothPermission.collectAsState()
    val pairedDevices by obd2Adapter.pairedDevices.collectAsState()
    val connectedAddress by obd2Adapter.connectedAddress.collectAsState()
    val liveAdapterTelemetry by obd2Adapter.telemetry.collectAsState()
    val obd2 = if (context.telemetry.demoModeEnabled && liveAdapterTelemetry.connectionState != Obd2ConnectionState.CONNECTED) {
      context.telemetry.obd2
    } else {
      liveAdapterTelemetry
    }

    var dtcFeedback by remember { mutableStateOf<String?>(null) }
    var confirmClear by remember { mutableStateOf(false) }

    LaunchedEffect(hasPermission) {
      if (hasPermission) {
        obd2Adapter.refreshPairedDevices()
      }
    }
    LaunchedEffect(confirmClear) {
      if (confirmClear) {
        delay(4_000L)
        confirmClear = false
      }
    }

    val shape = RoundedCornerShape(24.dp)
    val unit = context.unitSystem
    val tempUnit = UnitConversions.temperatureUnitLabel(unit)
    val speedUnit = UnitConversions.speedUnitLabel(unit)
    val (badgeText, badgeColor) = when (obd2.connectionState) {
      Obd2ConnectionState.CONNECTED -> "CONNECTED" to colors.success
      Obd2ConnectionState.SIMULATED -> "SIMULATED" to colors.warning
      Obd2ConnectionState.CONNECTING -> "CONNECTING" to colors.primary
      else -> "DISCONNECTED" to colors.textMuted
    }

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
            imageVector = Icons.Rounded.Memory,
            contentDescription = null,
            tint = badgeColor,
            modifier = Modifier.size(30.dp),
          )
          Column {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Text(
                text = "Bluetooth ELM327 OBD2",
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                color = colors.textPrimary,
              )
              StatusChip(text = badgeText, color = badgeColor)
            }
            Text(
              text = obd2.statusMessage ?: "Pair your ELM327 adapter in Android Bluetooth settings, then tap Connect",
              style = MaterialTheme.typography.bodySmall,
              color = colors.textMuted,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
        CockpitPillButton(text = "Close", selected = false, onClick = onClose)
      }

      Row(
        modifier = Modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        // Left pane: Paired Bluetooth devices
        Column(
          modifier = Modifier
            .weight(0.95f)
            .fillMaxHeight()
            .clip(RoundedCornerShape(18.dp))
            .background(colors.elevatedSurface.copy(alpha = 0.72f))
            .border(1.dp, colors.borderHighlight.copy(alpha = 0.4f), RoundedCornerShape(18.dp))
            .padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "PAIRED ADAPTERS",
              style = MaterialTheme.typography.labelLarge,
              color = colors.primary,
            )
            if (hasPermission) {
              CockpitPillButton(
                text = "Refresh",
                selected = false,
                onClick = { scope.launch { obd2Adapter.refreshPairedDevices() } },
              )
            }
          }

          if (!hasPermission) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
              Text(
                text = "Bluetooth permission is required to list paired ELM327 adapters and open an SPP diagnostics stream.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
              )
              CockpitPillButton(
                text = "Grant Bluetooth Access",
                selected = true,
                onClick = context.actions.onRequestBluetoothPermission,
                modifier = Modifier.fillMaxWidth(),
              )
            }
          } else if (pairedDevices.isEmpty()) {
            Text(
              text = "No paired Bluetooth devices found. Pair your ELM327 reader in Android Settings first.",
              style = MaterialTheme.typography.bodySmall,
              color = colors.textMuted,
            )
          } else {
            LazyColumn(
              modifier = Modifier.weight(1f),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              items(pairedDevices, key = { it.address }) { device ->
                val isConnected = connectedAddress == device.address
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (isConnected) colors.primaryContainer else colors.cardSurfaceBottom)
                    .border(
                      width = 1.dp,
                      color = if (isConnected) colors.success else colors.border.copy(alpha = 0.6f),
                      shape = RoundedCornerShape(14.dp),
                    )
                    .clickable {
                      scope.launch {
                        if (isConnected) obd2Adapter.disconnect() else obd2Adapter.connect(device.address)
                      }
                    }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.Bluetooth,
                    contentDescription = null,
                    tint = if (device.isLikelyObd2 || isConnected) colors.primary else colors.textMuted,
                    modifier = Modifier.size(22.dp),
                  )
                  Column(modifier = Modifier.weight(1f)) {
                    Row(
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                      Text(
                        text = device.name,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                      if (device.isLikelyObd2) {
                        StatusChip(text = "OBD2", color = colors.success)
                      }
                    }
                    Text(
                      text = device.address,
                      style = MaterialTheme.typography.bodySmall,
                      color = colors.textMuted,
                    )
                  }
                  StatusChip(
                    text = if (isConnected) "DISCONNECT" else "CONNECT",
                    color = if (isConnected) colors.danger else colors.primary,
                  )
                }
              }
            }
          }
        }

        // Right pane: Live PIDs + DTC Fault Scanner
        Column(
          modifier = Modifier
            .weight(1.1f)
            .fillMaxHeight()
            .verticalScroll(rememberScrollState())
            .clip(RoundedCornerShape(18.dp))
            .background(colors.elevatedSurface.copy(alpha = 0.72f))
            .border(1.dp, colors.borderHighlight.copy(alpha = 0.4f), RoundedCornerShape(18.dp))
            .padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Text(
            text = "LIVE ENGINE PIDS",
            style = MaterialTheme.typography.labelLarge,
            color = colors.primary,
          )
          val rpm = obd2.rpm
          val coolantC = obd2.coolantTempCelsius
          val batteryV = obd2.batteryVoltage
          val throttlePct = obd2.throttlePercent
          val fuelPct = obd2.fuelLevelPercent
          val loadPct = obd2.engineLoadPercent
          val obdSpeedMps = obd2.vehicleSpeedMps

          Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            MetricTile(
              label = "RPM",
              value = rpm?.let { String.format(Locale.US, "%,d", it) } ?: "--",
              unit = "rpm",
              valueColor = if (rpm != null) colors.primary else colors.textMuted,
              progress = rpm?.let { it / 7000f },
              progressColor = if ((rpm ?: 0) > 5200) colors.danger else colors.primary,
              modifier = Modifier.weight(1f),
            )
            MetricTile(
              label = "OBD Speed",
              value = obdSpeedMps?.let { UnitConversions.formatSpeed(it, unit) } ?: "--",
              unit = speedUnit,
              modifier = Modifier.weight(1f),
            )
            MetricTile(
              label = "Coolant",
              value = coolantC?.let { UnitConversions.formatTemperature(it, unit) } ?: "--",
              unit = tempUnit,
              progress = coolantC?.let { ((it - 40.0) / 80.0).toFloat() },
              progressColor = if ((coolantC ?: 0.0) > 105.0) colors.danger else colors.success,
              modifier = Modifier.weight(1f),
            )
          }

          Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            MetricTile(
              label = "Battery",
              value = batteryV?.let { String.format(Locale.US, "%.1f", it) } ?: "--",
              unit = "V",
              progress = batteryV?.let { (it - 11.0f) / 4.0f },
              progressColor = colors.success,
              modifier = Modifier.weight(1f),
            )
            MetricTile(
              label = "Throttle",
              value = throttlePct?.let { "${it.roundToInt()}" } ?: "--",
              unit = "%",
              progress = throttlePct?.let { it / 100f },
              progressColor = colors.secondary,
              modifier = Modifier.weight(1f),
            )
            MetricTile(
              label = "Fuel / Load",
              value = fuelPct?.let { "${it.roundToInt()}%" } ?: (loadPct?.let { "${it.roundToInt()}%" } ?: "--"),
              progress = (fuelPct ?: loadPct)?.let { it / 100f },
              progressColor = colors.accentIndigo,
              modifier = Modifier.weight(1f),
            )
          }

          Spacer(modifier = Modifier.size(4.dp))
          Text(
            text = "DIAGNOSTIC TROUBLE CODES (MODE 03 / 04)",
            style = MaterialTheme.typography.labelLarge,
            color = colors.primary,
          )
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            CockpitPillButton(
              text = "Scan DTCs",
              selected = true,
              onClick = {
                scope.launch {
                  val res = obd2Adapter.readDtcs()
                  dtcFeedback = res.fold(
                    onSuccess = { codes ->
                      if (codes.isEmpty()) "No active fault codes." else "Found: ${codes.joinToString(", ")}"
                    },
                    onFailure = { it.message ?: "Scan failed" },
                  )
                }
              },
              modifier = Modifier.weight(1f),
            )
            CockpitPillButton(
              text = if (confirmClear) "Tap to Confirm Clear" else "Clear DTCs",
              selected = confirmClear,
              accentColor = colors.danger,
              onClick = {
                if (confirmClear) {
                  confirmClear = false
                  scope.launch {
                    val res = obd2Adapter.clearDtcs()
                    dtcFeedback = res.fold(
                      onSuccess = { "Fault codes cleared (Mode 04)." },
                      onFailure = { it.message ?: "Clear failed" },
                    )
                  }
                } else {
                  confirmClear = true
                }
              },
              modifier = Modifier.weight(1f),
            )
          }

          val displayMsg = dtcFeedback ?: if (obd2.dtcs.isNotEmpty()) {
            "Active codes: ${obd2.dtcs.joinToString(", ")}"
          } else {
            "Connect your ELM327 reader to scan or clear check-engine fault codes."
          }
          Text(
            text = displayMsg,
            style = MaterialTheme.typography.bodySmall,
            color = if (obd2.dtcs.isNotEmpty()) colors.danger else colors.textSecondary,
          )
        }
      }
    }
  }

  companion object {
    const val EXTENSION_ID = "ext_obd2"
  }
}
