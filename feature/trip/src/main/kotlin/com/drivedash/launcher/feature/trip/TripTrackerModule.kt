package com.drivedash.launcher.feature.trip

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Timeline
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.drivedash.launcher.core.contracts.DashboardContext
import com.drivedash.launcher.core.contracts.DashboardModule
import com.drivedash.launcher.core.contracts.ModuleCategory
import com.drivedash.launcher.core.contracts.TripSlot
import com.drivedash.launcher.core.contracts.UnitConversions
import com.drivedash.launcher.core.contracts.WidgetSlot
import com.drivedash.launcher.core.designsystem.CockpitCard
import com.drivedash.launcher.core.designsystem.CockpitPillButton
import com.drivedash.launcher.core.designsystem.DriveDashTheme
import com.drivedash.launcher.core.designsystem.MetricTile
import com.drivedash.launcher.core.designsystem.tabular
import kotlinx.coroutines.delay

class TripTrackerModule : DashboardModule {
  override val id: String = "trip_tracker"
  override val title: String = "Trip & Distance"
  override val subtitle: String = "Dual Trip A/B counters, drive time, and persistent odometer"
  override val category: ModuleCategory = ModuleCategory.DRIVING
  override val preferredSlot: WidgetSlot = WidgetSlot.SECONDARY_GRID
  override val defaultOrder: Int = 10
  override val enabledByDefault: Boolean = true

  @Composable
  override fun Content(context: DashboardContext, modifier: Modifier) {
    TripTrackerCard(context = context, modifier = modifier)
  }
}

@Composable
private fun TripTrackerCard(
  context: DashboardContext,
  modifier: Modifier = Modifier,
) {
  val colors = DriveDashTheme.colors
  val strings = DriveDashTheme.strings
  val trip = context.telemetry.trip
  val activeTrip = trip.activeTrip
  val unit = context.unitSystem
  val distanceUnit = UnitConversions.distanceUnitLabel(unit)
  val speedUnit = UnitConversions.speedUnitLabel(unit)

  // Two-tap reset confirmation to avoid accidental resets while driving.
  var confirmReset by remember { mutableStateOf(false) }
  LaunchedEffect(confirmReset) {
    if (confirmReset) {
      delay(4_000L)
      confirmReset = false
    }
  }

  CockpitCard(
    title = strings.tripTitle,
    badgeText = if (trip.activeSlot == TripSlot.TRIP_A) strings.tripA else strings.tripB,
    badgeColor = colors.primary,
    headerIcon = Icons.Rounded.Timeline,
    accentTint = colors.primary,
    headerTrailing = {
      CockpitPillButton(
        text = if (confirmReset) strings.confirmQuestion else strings.reset,
        selected = confirmReset,
        accentColor = colors.danger,
        onClick = {
          if (confirmReset) {
            context.actions.onResetActiveTrip()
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
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          verticalAlignment = Alignment.Bottom,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Text(
            text = UnitConversions.formatDistance(activeTrip.distanceMeters, unit),
            style = MaterialTheme.typography.displayMedium.copy(
              fontSize = 46.sp,
              fontWeight = FontWeight.Bold,
            ).tabular(),
            color = colors.textPrimary,
            maxLines = 1,
          )
          Text(
            text = distanceUnit,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = colors.primary,
            modifier = Modifier.padding(bottom = 8.dp),
          )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          CockpitPillButton(
            text = "A",
            selected = trip.activeSlot == TripSlot.TRIP_A,
            onClick = {
              confirmReset = false
              context.actions.onSelectTripSlot(TripSlot.TRIP_A)
            },
          )
          CockpitPillButton(
            text = "B",
            selected = trip.activeSlot == TripSlot.TRIP_B,
            onClick = {
              confirmReset = false
              context.actions.onSelectTripSlot(TripSlot.TRIP_B)
            },
          )
        }
      }

      Spacer(modifier = Modifier.weight(1f, fill = false))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        MetricTile(
          label = strings.tripDriveTime,
          value = UnitConversions.formatDuration(activeTrip.elapsedMovingMs),
          modifier = Modifier.weight(1.25f),
        )
        MetricTile(
          label = strings.tripAvg,
          value = UnitConversions.formatSpeed(activeTrip.averageSpeedMps, unit),
          unit = speedUnit,
          valueColor = colors.primary,
          modifier = Modifier.weight(0.95f),
        )
        MetricTile(
          label = strings.tripOdometer,
          value = UnitConversions.formatDistance(trip.odometerMeters, unit),
          unit = distanceUnit,
          modifier = Modifier.weight(1.1f),
        )
      }
    }
  }
}
