package com.drivedash.launcher.feature.gps

import android.os.SystemClock
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.GpsNotFixed
import androidx.compose.material.icons.rounded.GpsOff
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.drivedash.launcher.core.contracts.DashboardContext
import com.drivedash.launcher.core.contracts.DashboardModule
import com.drivedash.launcher.core.contracts.GpsFixState
import com.drivedash.launcher.core.contracts.ModuleCategory
import com.drivedash.launcher.core.contracts.UnitConversions
import com.drivedash.launcher.core.contracts.WidgetSlot
import com.drivedash.launcher.core.designsystem.CockpitCard
import com.drivedash.launcher.core.designsystem.CockpitPillButton
import com.drivedash.launcher.core.designsystem.DriveDashTheme
import com.drivedash.launcher.core.designsystem.MetricTile
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

class GpsStatusModule : DashboardModule {
  override val id: String = "gps_status"
  override val title: String = "GPS Status"
  override val subtitle: String = "Satellite lock, signal strength, accuracy & fix diagnostics"
  override val category: ModuleCategory = ModuleCategory.DRIVING
  override val preferredSlot: WidgetSlot = WidgetSlot.SECONDARY_GRID
  override val defaultOrder: Int = 25
  override val enabledByDefault: Boolean = true

  @Composable
  override fun Content(context: DashboardContext, modifier: Modifier) {
    GpsStatusCard(context = context, modifier = modifier)
  }
}

@Composable
private fun GpsStatusCard(
  context: DashboardContext,
  modifier: Modifier = Modifier,
) {
  val colors = DriveDashTheme.colors
  val gps = context.telemetry.gpsStatus
  val unit = context.unitSystem
  val bootOffset = context.telemetry.gpsTimeBootOffsetMs
  val isDemo = context.telemetry.demoModeEnabled
  var nowMillis by remember {
    mutableLongStateOf(
      if (bootOffset != null && !isDemo) SystemClock.elapsedRealtime() + bootOffset else System.currentTimeMillis(),
    )
  }

  LaunchedEffect(bootOffset, isDemo) {
    while (true) {
      nowMillis = if (bootOffset != null && !isDemo) {
        SystemClock.elapsedRealtime() + bootOffset
      } else {
        System.currentTimeMillis()
      }
      delay(1_000L)
    }
  }

  val accuracyMeters = gps.accuracyMeters
  val satsUsed = gps.satellitesUsed
  val satsInView = gps.satellitesInView
  val lastFixMs = gps.lastFixTimestampMs
  val lat = gps.latitude
  val lon = gps.longitude

  val (badgeText, badgeColor, headerIcon) = when (gps.fixState) {
    GpsFixState.LOCKED -> Triple("LOCKED", colors.success, Icons.Rounded.GpsFixed)
    GpsFixState.SIMULATED -> Triple("SIM", colors.warning, Icons.Rounded.GpsFixed)
    GpsFixState.SEARCHING -> Triple("SEARCHING", colors.primary, Icons.Rounded.GpsNotFixed)
    GpsFixState.DISABLED -> Triple("GPS OFF", colors.danger, Icons.Rounded.GpsOff)
    GpsFixState.NO_PERMISSION -> Triple("NO PERMISSION", colors.danger, Icons.Rounded.GpsOff)
  }

  val signalBars = when (gps.fixState) {
    GpsFixState.NO_PERMISSION, GpsFixState.DISABLED -> 0
    GpsFixState.SEARCHING -> if ((satsInView ?: 0) >= 4) 2 else 1
    GpsFixState.LOCKED, GpsFixState.SIMULATED -> when {
      accuracyMeters == null -> 3
      accuracyMeters <= 6f -> 5
      accuracyMeters <= 12f -> 4
      accuracyMeters <= 22f -> 3
      accuracyMeters <= 35f -> 2
      else -> 1
    }
  }

  val signalQualityLabel = when (gps.fixState) {
    GpsFixState.NO_PERMISSION -> "Permission Needed"
    GpsFixState.DISABLED -> "Provider Disabled"
    GpsFixState.SEARCHING -> "Acquiring Fix…"
    GpsFixState.LOCKED, GpsFixState.SIMULATED -> when (signalBars) {
      5 -> "Excellent Signal"
      4 -> "Strong Signal"
      3 -> "Good Signal"
      2 -> "Fair Signal"
      else -> "Weak Signal"
    }
  }

  val signalColor = when (signalBars) {
    5, 4 -> if (gps.fixState == GpsFixState.SIMULATED) colors.warning else colors.success
    3 -> colors.primary
    2 -> colors.warning
    else -> colors.danger
  }

  val satValue = when {
    satsUsed != null && satsInView != null -> "$satsUsed/$satsInView"
    satsInView != null -> "0/$satsInView"
    else -> "--"
  }

  val accuracyValue = if (accuracyMeters != null) {
    val converted = UnitConversions.metersToDisplayAltitude(accuracyMeters.toDouble(), unit)
    if (unit == com.drivedash.launcher.core.contracts.UnitSystem.IMPERIAL) {
      "±${converted.roundToInt()}"
    } else {
      String.format(Locale.US, "±%.1f", accuracyMeters)
    }
  } else {
    "--"
  }
  val accuracyUnit = UnitConversions.altitudeUnitLabel(unit)

  val fixAgeText = if (lastFixMs != null) {
    val ageSec = ((nowMillis - lastFixMs) / 1000L).coerceAtLeast(0L)
    when {
      ageSec < 3L -> "Live"
      ageSec < 60L -> "${ageSec}s"
      else -> "${ageSec / 60L}m"
    }
  } else {
    "--"
  }

  CockpitCard(
    title = "GPS Status",
    badgeText = badgeText,
    badgeColor = badgeColor,
    headerIcon = headerIcon,
    accentTint = badgeColor,
    modifier = modifier,
  ) {
    Column(
      modifier = Modifier.fillMaxSize(),
      verticalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
          modifier = Modifier.weight(1f),
        ) {
          SignalStrengthBars(
            activeBars = signalBars,
            activeColor = signalColor,
            inactiveColor = colors.elevatedSurface,
          )
          Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
              text = signalQualityLabel,
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
              color = colors.textPrimary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = if (satsInView != null) {
                "${satsUsed ?: 0} used of $satsInView satellites in view"
              } else if (gps.fixState == GpsFixState.NO_PERMISSION) {
                "Grant location for speed, trip & signal"
              } else {
                "Listening on ${gps.providerName} provider"
              },
              style = MaterialTheme.typography.bodySmall,
              color = colors.textMuted,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }

        if (gps.fixState == GpsFixState.NO_PERMISSION) {
          Spacer(modifier = Modifier.width(8.dp))
          CockpitPillButton(
            text = "Grant",
            selected = true,
            onClick = context.actions.onRequestLocationPermission,
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        MetricTile(
          label = "Satellites",
          value = satValue,
          valueColor = if (satsUsed != null && satsUsed >= 4) signalColor else colors.textPrimary,
          modifier = Modifier.weight(1f),
        )
        MetricTile(
          label = "Accuracy",
          value = accuracyValue,
          unit = if (accuracyMeters != null) accuracyUnit else null,
          modifier = Modifier.weight(1f),
        )
        MetricTile(
          label = "Fix Age",
          value = fixAgeText,
          valueColor = if (fixAgeText == "Live") signalColor else colors.textPrimary,
          modifier = Modifier.weight(0.9f),
        )
        MetricTile(
          label = "Source",
          value = gps.providerName,
          modifier = Modifier.weight(0.95f),
        )
      }

      if (lat != null && lon != null) {
        val latDir = if (lat >= 0) "N" else "S"
        val lonDir = if (lon >= 0) "E" else "W"
        val coords = String.format(
          Locale.US,
          "%.4f° %s  •  %.4f° %s",
          abs(lat),
          latDir,
          abs(lon),
          lonDir,
        )
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(colors.elevatedSurface.copy(alpha = 0.65f))
            .border(1.dp, colors.border.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 5.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "RAW FIX",
            style = MaterialTheme.typography.labelMedium.copy(fontSize = 9.sp),
            color = colors.textMuted,
          )
          Text(
            text = coords,
            style = MaterialTheme.typography.bodySmall.copy(
              fontFamily = FontFamily.Monospace,
              fontSize = 11.sp,
            ),
            color = colors.textSecondary,
            maxLines = 1,
          )
        }
      }
    }
  }
}

@Composable
private fun SignalStrengthBars(
  activeBars: Int,
  activeColor: Color,
  inactiveColor: Color,
  modifier: Modifier = Modifier,
) {
  val totalBars = 5
  val level by animateFloatAsState(
    targetValue = activeBars.toFloat(),
    animationSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = 0.85f),
    label = "gps_signal_bars",
  )

  Canvas(
    modifier = modifier
      .width(46.dp)
      .height(38.dp),
  ) {
    val gap = 4.dp.toPx()
    val barWidth = (size.width - gap * (totalBars - 1)) / totalBars
    for (i in 0 until totalBars) {
      val heightFraction = 0.32f + (i / (totalBars - 1f)) * 0.68f
      val barHeight = size.height * heightFraction
      val left = i * (barWidth + gap)
      val top = size.height - barHeight
      val isActive = i < level.roundToInt()
      drawRoundRect(
        color = if (isActive) activeColor else inactiveColor,
        topLeft = Offset(left, top),
        size = Size(barWidth, barHeight),
        cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
      )
    }
  }
}
