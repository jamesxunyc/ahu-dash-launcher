package com.drivedash.launcher.feature.compass

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import com.drivedash.launcher.core.contracts.CompassUtils
import com.drivedash.launcher.core.contracts.DashboardContext
import com.drivedash.launcher.core.contracts.DashboardModule
import com.drivedash.launcher.core.contracts.ModuleCategory
import com.drivedash.launcher.core.contracts.UnitConversions
import com.drivedash.launcher.core.contracts.WidgetSlot
import com.drivedash.launcher.core.designsystem.CockpitCard
import com.drivedash.launcher.core.designsystem.DriveDashTheme
import com.drivedash.launcher.core.designsystem.MetricTile

class CompassAltitudeModule : DashboardModule {
  override val id: String = "compass_altitude"
  override val title: String = "Heading & Altitude"
  override val subtitle: String = "Compass bearing tape and elevation readout (no map)"
  override val category: ModuleCategory = ModuleCategory.DRIVING
  override val preferredSlot: WidgetSlot = WidgetSlot.SECONDARY_GRID
  override val defaultOrder: Int = 30
  override val enabledByDefault: Boolean = true

  @Composable
  override fun Content(context: DashboardContext, modifier: Modifier) {
    CompassAltitudeCard(context = context, modifier = modifier)
  }
}

@Composable
private fun CompassAltitudeCard(
  context: DashboardContext,
  modifier: Modifier = Modifier,
) {
  val colors = DriveDashTheme.colors
  val compass = context.telemetry.compass
  val unit = context.unitSystem
  val altUnit = UnitConversions.altitudeUnitLabel(unit)

  val badgeColor = when (compass.sourceLabel) {
    "GPS" -> colors.success
    "SENSOR" -> colors.primary
    "SIM" -> colors.warning
    else -> colors.textMuted
  }

  val targetBearing = CompassUtils.normalizeDegrees(compass.bearingDegrees)
  val smoothBearing by animateFloatAsState(
    targetValue = targetBearing,
    animationSpec = tween(durationMillis = 250),
    label = "compass_heading",
  )

  val textPaint = remember(colors.textPrimary, colors.textMuted) {
    android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
      textAlign = android.graphics.Paint.Align.CENTER
      typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
    }
  }

  CockpitCard(
    title = "Heading & Altitude",
    badgeText = compass.sourceLabel,
    badgeColor = badgeColor,
    headerIcon = Icons.Rounded.Explore,
    accentTint = colors.accentIndigo,
    modifier = modifier,
  ) {
    Column(
      modifier = Modifier.fillMaxSize(),
      verticalArrangement = Arrangement.SpaceBetween,
    ) {
      // Horizontal automotive compass tape with faded edges & glowing reticle
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(66.dp)
          .clip(RoundedCornerShape(14.dp))
          .background(colors.elevatedSurface)
          .border(1.dp, colors.borderHighlight.copy(alpha = 0.5f), RoundedCornerShape(14.dp)),
      ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
          val centerX = size.width / 2f
          val pxPerDegree = size.width / 120f
          val centerLineY = size.height * 0.36f
          val tickColor = colors.borderHighlight.copy(alpha = 0.7f)
          val cardinalColor = colors.primary.toArgb()
          val interCardinalColor = colors.textMuted.toArgb()
          val pointerColor = colors.secondary

          // Tick marks every 15 degrees within +/- 65° window
          val startDeg = ((smoothBearing - 65f) / 15f).toInt() * 15
          var deg = startDeg
          while (deg <= smoothBearing + 65f) {
            val offsetDeg = deg - smoothBearing
            val x = centerX + offsetDeg * pxPerDegree
            if (x in 12f..(size.width - 12f)) {
              val wrapped = CompassUtils.normalizeDegrees(deg.toFloat()).toInt() % 360
              val isCardinal = wrapped % 90 == 0
              val isInterCardinal = wrapped % 45 == 0
              val tickHeight = when {
                isCardinal -> 18f
                isInterCardinal -> 13f
                else -> 8f
              }
              drawLine(
                color = if (isCardinal) pointerColor else tickColor,
                start = Offset(x, 0f),
                end = Offset(x, tickHeight),
                strokeWidth = if (isCardinal) 4f else 2f,
                cap = StrokeCap.Round,
              )
              if (isInterCardinal) {
                val label = CompassUtils.cardinalDirection(wrapped.toFloat())
                textPaint.textSize = if (isCardinal) 31f else 23f
                textPaint.color = if (isCardinal) cardinalColor else interCardinalColor
                drawContext.canvas.nativeCanvas.drawText(label, x, centerLineY + 26f, textPaint)
              }
            }
            deg += 15
          }

          // Vertical center reticle line + glowing triangle
          drawLine(
            color = pointerColor.copy(alpha = 0.35f),
            start = Offset(centerX, 0f),
            end = Offset(centerX, size.height),
            strokeWidth = 3f,
          )
          val triangle = Path().apply {
            moveTo(centerX, size.height - 14f)
            lineTo(centerX - 10f, size.height)
            lineTo(centerX + 10f, size.height)
            close()
          }
          drawPath(path = triangle, color = pointerColor)
        }

        // Edge vignette fades
        Box(
          modifier = Modifier
            .fillMaxSize()
            .background(
              brush = Brush.horizontalGradient(
                0.0f to colors.elevatedSurface,
                0.16f to Color.Transparent,
                0.84f to Color.Transparent,
                1.0f to colors.elevatedSurface,
              ),
            ),
        )
      }

      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(top = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        MetricTile(
          label = "Heading",
          value = if (compass.hasHeading) CompassUtils.cardinalDirection(smoothBearing) else "--",
          unit = if (compass.hasHeading) CompassUtils.formatDegrees(smoothBearing) else null,
          valueColor = if (compass.hasHeading) colors.primary else colors.textMuted,
          modifier = Modifier.weight(1f),
        )
        MetricTile(
          label = "Altitude",
          value = compass.altitudeMeters?.let { UnitConversions.formatAltitude(it, unit) } ?: "--",
          unit = altUnit,
          valueColor = colors.accentIndigo,
          modifier = Modifier.weight(1f),
        )
      }
    }
  }
}
