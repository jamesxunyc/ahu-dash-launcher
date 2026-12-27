package com.drivedash.launcher.feature.trip

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.drivedash.launcher.core.contracts.DashboardContext
import com.drivedash.launcher.core.contracts.DashboardModule
import com.drivedash.launcher.core.contracts.ModuleCategory
import com.drivedash.launcher.core.contracts.UnitConversions
import com.drivedash.launcher.core.contracts.WidgetSlot
import com.drivedash.launcher.core.designsystem.CockpitCard
import com.drivedash.launcher.core.designsystem.CockpitPillButton
import com.drivedash.launcher.core.designsystem.CockpitProgressBar
import com.drivedash.launcher.core.designsystem.DriveDashTheme
import com.drivedash.launcher.core.designsystem.MetricTile
import com.drivedash.launcher.core.designsystem.StatusChip
import com.drivedash.launcher.core.designsystem.tabular
import kotlinx.coroutines.delay

/**
 * Tracks continuous driving session time split into Moving vs Idle/Stopped,
 * with a configurable rest-break fatigue reminder.
 */
class DriveSessionModule : DashboardModule {
  override val id: String = "drive_session"
  override val title: String = "Drive Session"
  override val subtitle: String = "Moving vs idle split timer and rest-break fatigue alert"
  override val category: ModuleCategory = ModuleCategory.DRIVING
  override val preferredSlot: WidgetSlot = WidgetSlot.SECONDARY_GRID
  override val defaultOrder: Int = 15
  override val enabledByDefault: Boolean = true

  @Composable
  override fun Content(context: DashboardContext, modifier: Modifier) {
    val colors = DriveDashTheme.colors
    val strings = DriveDashTheme.strings
    val session = context.telemetry.driveSession

    var confirmReset by remember { mutableStateOf(false) }
    LaunchedEffect(confirmReset) {
      if (confirmReset) {
        delay(4_000L)
        confirmReset = false
      }
    }

    val (badgeText, badgeColor, headerIcon) = when {
      session.isRestRecommended -> Triple(strings.driveSessionTakeBreak, colors.danger, Icons.Rounded.Warning)
      session.isMoving -> Triple(strings.driveSessionDriving, colors.success, Icons.Rounded.Timer)
      else -> Triple(strings.driveSessionIdle, colors.secondary, Icons.Rounded.Timer)
    }

    val thresholdLabel = when (session.fatigueThresholdMinutes) {
      0 -> strings.off
      60 -> "1h"
      90 -> "1.5h"
      120 -> "2h"
      180 -> "3h"
      else -> "${session.fatigueThresholdMinutes}m"
    }

    val progressColor = when {
      session.isRestRecommended -> colors.danger
      session.fatigueFraction >= 0.75f -> colors.warning
      else -> colors.success
    }

    CockpitCard(
      title = strings.driveSessionTitle,
      badgeText = badgeText,
      badgeColor = badgeColor,
      headerIcon = headerIcon,
      accentTint = badgeColor,
      headerTrailing = {
        CockpitPillButton(
          text = if (confirmReset) strings.confirmQuestion else strings.reset,
          selected = confirmReset,
          accentColor = colors.danger,
          onClick = {
            if (confirmReset) {
              context.actions.onResetDriveSession()
              confirmReset = false
            } else {
              confirmReset = true
            }
          },
        )
      },
      modifier = modifier,
    ) {
      Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = UnitConversions.formatDuration(session.totalMs),
              style = MaterialTheme.typography.displayMedium.copy(
                fontSize = 36.sp,
                fontWeight = FontWeight.Bold,
              ).tabular(),
              color = if (session.isRestRecommended) colors.danger else colors.textPrimary,
              maxLines = 1,
            )
            StatusChip(
              text = "${strings.driveSessionBreakAlert}: $thresholdLabel",
              color = if (session.isRestRecommended) colors.danger else colors.primary,
              modifier = Modifier
                .clip(RoundedCornerShape(50))
                .clickable { context.actions.onCycleFatigueThreshold() },
            )
          }

          if (session.isRestRecommended) {
            Text(
              text = strings.driveSessionRestRecommended,
              style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
              color = colors.danger,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }

          if (session.fatigueThresholdMinutes > 0) {
            CockpitProgressBar(
              progress = session.fatigueFraction,
              color = progressColor,
              modifier = Modifier.fillMaxWidth(),
            )
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          MetricTile(
            label = strings.driveSessionMoving,
            value = UnitConversions.formatDuration(session.movingMs),
            valueColor = colors.success,
            modifier = Modifier.weight(1.2f),
          )
          MetricTile(
            label = strings.driveSessionIdle,
            value = UnitConversions.formatDuration(session.idleMs),
            valueColor = colors.secondary,
            modifier = Modifier.weight(1.2f),
          )
          MetricTile(
            label = strings.driveSessionActivePct,
            value = "${session.movingPercent}%",
            valueColor = colors.primary,
            modifier = Modifier.weight(0.8f),
          )
        }
      }
    }
  }
}
