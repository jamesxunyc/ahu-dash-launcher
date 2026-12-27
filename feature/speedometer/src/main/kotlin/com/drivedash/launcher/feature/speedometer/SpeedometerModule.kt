package com.drivedash.launcher.feature.speedometer

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import com.drivedash.launcher.core.contracts.DashboardContext
import com.drivedash.launcher.core.contracts.DashboardModule
import com.drivedash.launcher.core.contracts.ModuleCategory
import com.drivedash.launcher.core.contracts.TelemetryOrigin
import com.drivedash.launcher.core.contracts.UnitConversions
import com.drivedash.launcher.core.contracts.UnitSystem
import com.drivedash.launcher.core.contracts.WidgetSlot
import com.drivedash.launcher.core.designsystem.CockpitCard
import com.drivedash.launcher.core.designsystem.DriveDashTheme
import com.drivedash.launcher.core.designsystem.MetricTile
import com.drivedash.launcher.core.designsystem.StatusChip
import com.drivedash.launcher.core.designsystem.tabular
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

class SpeedometerModule : DashboardModule {
  override val id: String = "speedometer"
  override val title: String = "Speedometer"
  override val subtitle: String = "Live GPS digital gauge with average and peak speed"
  override val category: ModuleCategory = ModuleCategory.DRIVING
  override val preferredSlot: WidgetSlot = WidgetSlot.HERO_PRIMARY
  override val defaultOrder: Int = 0
  override val enabledByDefault: Boolean = true

  @Composable
  override fun Content(context: DashboardContext, modifier: Modifier) {
    SpeedometerCard(context = context, modifier = modifier)
  }
}

@Composable
private fun SpeedometerCard(
  context: DashboardContext,
  modifier: Modifier = Modifier,
) {
  val colors = DriveDashTheme.colors
  val strings = DriveDashTheme.strings
  val speedData = context.telemetry.speed
  val unit = context.unitSystem

  val rawDisplaySpeed = UnitConversions.metersPerSecondToDisplaySpeed(
    speedData.speedMps.coerceAtLeast(0f),
    unit,
  )
  val maxGauge = UnitConversions.maxGaugeSpeed(unit)
  val animatedSpeed by animateFloatAsState(
    targetValue = rawDisplaySpeed.coerceIn(0f, maxGauge),
    animationSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = 0.85f),
    label = "speed_arc",
  )

  val speedColor = when {
    unit == UnitSystem.IMPERIAL && animatedSpeed >= 85f -> colors.danger
    unit == UnitSystem.METRIC && animatedSpeed >= 135f -> colors.danger
    unit == UnitSystem.IMPERIAL && animatedSpeed >= 65f -> colors.warning
    unit == UnitSystem.METRIC && animatedSpeed >= 105f -> colors.warning
    else -> colors.primary
  }

  val (badgeText, badgeColor) = when (speedData.origin) {
    TelemetryOrigin.LIVE_GPS -> "GPS" to colors.success
    TelemetryOrigin.SIMULATED -> strings.sim to colors.warning
    TelemetryOrigin.NONE -> strings.wait to colors.textMuted
  }

  val unitLabel = UnitConversions.speedUnitLabel(unit)
  val avgSpeedText = UnitConversions.formatSpeed(context.telemetry.trip.activeTrip.averageSpeedMps, unit)
  val maxSpeedText = UnitConversions.formatSpeed(speedData.maxSpeedMps, unit)
  val accuracy = speedData.accuracyMeters
  val accuracyLabel = when {
    speedData.origin == TelemetryOrigin.SIMULATED -> strings.speedoDemo
    accuracy != null -> "±${accuracy.roundToInt()} m"
    else -> "--"
  }

  val scalePaint = remember(colors.textMuted) {
    android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
      textAlign = android.graphics.Paint.Align.CENTER
      typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
    }
  }

  CockpitCard(
    title = strings.speedoTitle,
    badgeText = badgeText,
    badgeColor = badgeColor,
    headerIcon = Icons.Rounded.Speed,
    accentTint = speedColor,
    modifier = modifier,
  ) {
    Column(
      modifier = Modifier.fillMaxSize(),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.SpaceBetween,
    ) {
      BoxWithConstraints(
        modifier = Modifier
          .fillMaxWidth()
          .weight(1f),
        contentAlignment = Alignment.Center,
      ) {
        val gaugeSize = min(maxWidth, maxHeight).coerceAtLeast(180.dp)
        val fraction = (animatedSpeed / maxGauge).coerceIn(0f, 1f)
        val trackColor = colors.elevatedSurface
        val innerRingColor = colors.borderHighlight.copy(alpha = if (colors.isDark) 0.35f else 0.65f)
        val tickMajorColor = colors.textSecondary.copy(alpha = 0.78f)
        val tickMinorColor = colors.borderHighlight.copy(alpha = 0.45f)
        val labelArgb = colors.textMuted.toArgb()
        val arcBrush = Brush.sweepGradient(
          colors = listOf(
            colors.primary,
            colors.accentIndigo,
            colors.warning,
            colors.danger,
            colors.primary,
          ),
        )

        Canvas(modifier = Modifier.size(gaugeSize)) {
          val strokeWidth = size.minDimension * 0.075f
          val pad = strokeWidth * 0.9f
          val arcDiameter = size.minDimension - pad * 2f
          val topLeft = Offset((size.width - arcDiameter) / 2f, (size.height - arcDiameter) / 2f)
          val arcSize = Size(arcDiameter, arcDiameter)
          val startAngle = 150f
          val sweepTotal = 240f
          val center = Offset(size.width / 2f, size.height / 2f)
          val arcRadius = arcDiameter / 2f

          // Subtle inner halo disc
          drawCircle(
            brush = Brush.radialGradient(
              colors = listOf(
                speedColor.copy(alpha = if (colors.isDark) 0.14f else 0.08f),
                Color.Transparent,
              ),
              center = center,
              radius = arcRadius * 0.92f,
            ),
            radius = arcRadius * 0.92f,
            center = center,
          )

          // Concentric metallic hairline ring
          drawCircle(
            color = innerRingColor,
            radius = arcRadius - strokeWidth * 1.15f,
            center = center,
            style = Stroke(width = 1.5f),
          )

          // Background track arc
          drawArc(
            color = trackColor,
            startAngle = startAngle,
            sweepAngle = sweepTotal,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
          )

          // Active glowing speed arc with multi-stop gradient
          if (fraction > 0.005f) {
            val activeSweep = sweepTotal * fraction
            drawArc(
              color = speedColor.copy(alpha = 0.24f),
              startAngle = startAngle,
              sweepAngle = activeSweep,
              useCenter = false,
              topLeft = topLeft,
              size = arcSize,
              style = Stroke(width = strokeWidth * 1.55f, cap = StrokeCap.Round),
            )
            drawArc(
              brush = arcBrush,
              startAngle = startAngle,
              sweepAngle = activeSweep,
              useCenter = false,
              topLeft = topLeft,
              size = arcSize,
              style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
            )

            // Glowing tip orb at the current speed position
            val tipRad = Math.toRadians((startAngle + activeSweep).toDouble())
            val tipCenter = Offset(
              center.x + (cos(tipRad) * arcRadius).toFloat(),
              center.y + (sin(tipRad) * arcRadius).toFloat(),
            )
            drawCircle(
              color = speedColor.copy(alpha = 0.38f),
              radius = strokeWidth * 0.95f,
              center = tipCenter,
            )
            drawCircle(
              color = Color.White,
              radius = strokeWidth * 0.34f,
              center = tipCenter,
            )
          }

          // Tick marks & numeric scale labels
          val outerRadius = arcRadius - strokeWidth * 0.72f
          val majorCount = 7
          val totalTicks = majorCount * 2
          scalePaint.textSize = (size.minDimension * 0.048f).coerceIn(16f, 26f)
          scalePaint.color = labelArgb

          for (i in 0..totalTicks) {
            val angleDeg = startAngle + (sweepTotal * i / totalTicks)
            val rad = Math.toRadians(angleDeg.toDouble())
            val isMajor = i % 2 == 0
            val innerLen = if (isMajor) size.minDimension * 0.05f else size.minDimension * 0.026f
            val innerRadius = outerRadius - innerLen
            drawLine(
              color = if (isMajor) tickMajorColor else tickMinorColor,
              start = Offset(
                center.x + (cos(rad) * outerRadius).toFloat(),
                center.y + (sin(rad) * outerRadius).toFloat(),
              ),
              end = Offset(
                center.x + (cos(rad) * innerRadius).toFloat(),
                center.y + (sin(rad) * innerRadius).toFloat(),
              ),
              strokeWidth = if (isMajor) 3.5f else 2f,
              cap = StrokeCap.Round,
            )

            if (isMajor && size.minDimension >= 280f) {
              val valueLabel = ((maxGauge * i / totalTicks).roundToInt() / 10 * 10).toString()
              val textRadius = innerRadius - size.minDimension * 0.068f
              val tx = center.x + (cos(rad) * textRadius).toFloat()
              val ty = center.y + (sin(rad) * textRadius).toFloat() + scalePaint.textSize * 0.35f
              drawContext.canvas.nativeCanvas.drawText(valueLabel, tx, ty, scalePaint)
            }
          }
        }

        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.Center,
          modifier = Modifier.padding(top = 12.dp),
        ) {
          val speedFontSize = (gaugeSize.value * 0.31f).coerceIn(54f, 108f).sp
          Text(
            text = if (speedData.hasFix) animatedSpeed.roundToInt().toString() else "--",
            style = MaterialTheme.typography.displayLarge.copy(
              fontSize = speedFontSize,
              fontWeight = FontWeight.Bold,
              lineHeight = speedFontSize * 1.0f,
            ).tabular(),
            color = if (speedData.hasFix) colors.textPrimary else colors.textMuted,
            maxLines = 1,
          )
          Text(
            text = unitLabel,
            style = MaterialTheme.typography.titleMedium.copy(
              letterSpacing = 2.6.sp,
              fontWeight = FontWeight.Bold,
            ),
            color = speedColor,
          )
          Spacer(modifier = Modifier.height(6.dp))
          StatusChip(
            text = when (speedData.origin) {
              TelemetryOrigin.SIMULATED -> strings.speedoSimActive
              TelemetryOrigin.LIVE_GPS -> strings.speedoLiveGps
              TelemetryOrigin.NONE -> strings.speedoNoGpsFix
            },
            color = badgeColor,
          )
        }
      }

      Spacer(modifier = Modifier.height(8.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        MetricTile(
          label = strings.speedoAvgSpeed,
          value = avgSpeedText,
          unit = unitLabel,
          modifier = Modifier.weight(1f),
        )
        MetricTile(
          label = strings.speedoMaxSpeed,
          value = maxSpeedText,
          unit = unitLabel,
          valueColor = speedColor,
          modifier = Modifier.weight(1f),
        )
        MetricTile(
          label = strings.speedoAccuracy,
          value = accuracyLabel,
          modifier = Modifier.weight(1f),
        )
      }
    }
  }
}
