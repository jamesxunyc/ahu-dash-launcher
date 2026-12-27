package com.drivedash.launcher.feature.inclinometer

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import com.drivedash.launcher.core.contracts.DashboardContext
import com.drivedash.launcher.core.contracts.DashboardModule
import com.drivedash.launcher.core.contracts.ModuleCategory
import com.drivedash.launcher.core.contracts.WidgetSlot
import com.drivedash.launcher.core.designsystem.CockpitCard
import com.drivedash.launcher.core.designsystem.CockpitPillButton
import com.drivedash.launcher.core.designsystem.DriveDashTheme
import com.drivedash.launcher.core.designsystem.MetricTile
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Offline vehicle dynamics widget featuring a switchable G-Force bull's-eye meter
 * (with peak G tracking) and a Pitch/Roll inclinometer horizon dial with zero calibration.
 */
class InclinometerGForceModule : DashboardModule {
  override val id: String = "inclinometer_gforce"
  override val title: String = "Inclinometer & G-Force"
  override val subtitle: String = "Pitch/roll tilt gauge and live lateral/longitudinal G-meter"
  override val category: ModuleCategory = ModuleCategory.DRIVING
  override val preferredSlot: WidgetSlot = WidgetSlot.SECONDARY_GRID
  override val defaultOrder: Int = 32
  override val enabledByDefault: Boolean = false

  @Composable
  override fun Content(context: DashboardContext, modifier: Modifier) {
    val colors = DriveDashTheme.colors
    val strings = DriveDashTheme.strings
    val motion = context.telemetry.motion
    var showTilt by remember { mutableStateOf(false) }

    val smoothLatG by animateFloatAsState(motion.lateralG, tween(160), label = "latG")
    val smoothLonG by animateFloatAsState(motion.longitudinalG, tween(160), label = "lonG")
    val smoothPitch by animateFloatAsState(motion.pitchDegrees, tween(180), label = "pitch")
    val smoothRoll by animateFloatAsState(motion.rollDegrees, tween(180), label = "roll")

    val (badgeText, badgeColor) = when {
      motion.isSimulated -> strings.sim to colors.warning
      motion.hasSensor -> strings.live to colors.success
      else -> strings.offline to colors.textMuted
    }

    CockpitCard(
      title = strings.motionTitle,
      badgeText = badgeText,
      badgeColor = badgeColor,
      headerIcon = Icons.Rounded.Speed,
      accentTint = colors.primary,
      headerTrailing = {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          CockpitPillButton(
            text = if (showTilt) strings.motionGForce else strings.motionTilt,
            selected = false,
            onClick = { showTilt = !showTilt },
          )
          CockpitPillButton(
            text = if (showTilt) strings.motionZero else strings.motionResetPeak,
            selected = false,
            accentColor = colors.secondary,
            onClick = {
              if (showTilt) {
                context.actions.onCalibrateInclinometer()
              } else {
                context.actions.onResetPeakG()
              }
            },
          )
        }
      },
      modifier = modifier,
    ) {
      if (!motion.hasSensor && !motion.isSimulated) {
        Column(
          modifier = Modifier.fillMaxSize(),
          verticalArrangement = Arrangement.Center,
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          Text(
            text = strings.motionNoSensor,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textMuted,
          )
        }
      } else {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
          val sideBySide = maxWidth >= maxHeight * 1.15f && maxWidth >= 230.dp
          val metricsContent: @Composable (Modifier) -> Unit = { m ->
            if (!showTilt) {
              val rowOrColModifier = m
              Column(
                modifier = rowOrColModifier,
                verticalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                MetricTile(
                  label = strings.motionLateral,
                  value = String.format(Locale.US, "%+.2f", smoothLatG),
                  unit = "g",
                  valueColor = if (abs(smoothLatG) > 0.45f) colors.warning else colors.primary,
                  modifier = Modifier.fillMaxWidth(),
                )
                MetricTile(
                  label = strings.motionLongitudinal,
                  value = String.format(Locale.US, "%+.2f", smoothLonG),
                  unit = "g",
                  valueColor = if (abs(smoothLonG) > 0.45f) colors.warning else colors.accentIndigo,
                  modifier = Modifier.fillMaxWidth(),
                )
                MetricTile(
                  label = strings.motionPeakG,
                  value = String.format(Locale.US, "%.2f", motion.peakG),
                  unit = "g",
                  valueColor = colors.secondary,
                  modifier = Modifier.fillMaxWidth(),
                )
              }
            } else {
              Column(
                modifier = m,
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                MetricTile(
                  label = strings.motionPitch,
                  value = "${smoothPitch.roundToInt()}°",
                  valueColor = if (abs(smoothPitch) > 15f) colors.warning else colors.primary,
                  modifier = Modifier.fillMaxWidth(),
                )
                MetricTile(
                  label = strings.motionRoll,
                  value = "${smoothRoll.roundToInt()}°",
                  valueColor = if (abs(smoothRoll) > 15f) colors.warning else colors.secondary,
                  modifier = Modifier.fillMaxWidth(),
                )
              }
            }
          }

          if (sideBySide) {
            val dialSize = minOf(maxHeight, maxWidth * 0.50f)
            Row(
              modifier = Modifier.fillMaxSize(),
              horizontalArrangement = Arrangement.spacedBy(12.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              if (!showTilt) {
                GForceDial(
                  lateralG = smoothLatG,
                  longitudinalG = smoothLonG,
                  modifier = Modifier.size(dialSize),
                )
              } else {
                TiltHorizonDial(
                  pitchDeg = smoothPitch,
                  rollDeg = smoothRoll,
                  modifier = Modifier.size(dialSize),
                )
              }
              metricsContent(Modifier.weight(1f))
            }
          } else {
            Column(
              modifier = Modifier.fillMaxSize(),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.SpaceBetween,
            ) {
              BoxWithConstraints(
                modifier = Modifier
                  .weight(1f)
                  .fillMaxWidth()
                  .padding(bottom = 6.dp),
                contentAlignment = Alignment.Center,
              ) {
                val dialSize = minOf(maxWidth, maxHeight)
                if (!showTilt) {
                  GForceDial(
                    lateralG = smoothLatG,
                    longitudinalG = smoothLonG,
                    modifier = Modifier.size(dialSize),
                  )
                } else {
                  TiltHorizonDial(
                    pitchDeg = smoothPitch,
                    rollDeg = smoothRoll,
                    modifier = Modifier.size(dialSize),
                  )
                }
              }
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                if (!showTilt) {
                  MetricTile(
                    label = strings.motionLateral,
                    value = String.format(Locale.US, "%+.2f", smoothLatG),
                    unit = "g",
                    valueColor = colors.primary,
                    modifier = Modifier.weight(1f),
                  )
                  MetricTile(
                    label = strings.motionLongitudinal,
                    value = String.format(Locale.US, "%+.2f", smoothLonG),
                    unit = "g",
                    valueColor = colors.accentIndigo,
                    modifier = Modifier.weight(1f),
                  )
                  MetricTile(
                    label = strings.motionPeakG,
                    value = String.format(Locale.US, "%.2f", motion.peakG),
                    unit = "g",
                    valueColor = colors.secondary,
                    modifier = Modifier.weight(1f),
                  )
                } else {
                  MetricTile(
                    label = strings.motionPitch,
                    value = "${smoothPitch.roundToInt()}°",
                    valueColor = colors.primary,
                    modifier = Modifier.weight(1f),
                  )
                  MetricTile(
                    label = strings.motionRoll,
                    value = "${smoothRoll.roundToInt()}°",
                    valueColor = colors.secondary,
                    modifier = Modifier.weight(1f),
                  )
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun GForceDial(
  lateralG: Float,
  longitudinalG: Float,
  modifier: Modifier = Modifier,
) {
  val colors = DriveDashTheme.colors
  val dotColor = if (abs(lateralG) > 0.5f || abs(longitudinalG) > 0.5f) colors.danger else colors.primary

  Canvas(modifier = modifier) {
    val diameter = minOf(size.width, size.height)
    if (diameter <= 0f) return@Canvas
    val center = Offset(size.width / 2f, size.height / 2f)
    val outerR = diameter / 2f - 4f

    drawCircle(color = colors.elevatedSurface, radius = outerR, center = center)
    drawCircle(color = colors.borderHighlight, radius = outerR, center = center, style = Stroke(width = 3f))
    drawCircle(color = colors.borderHighlight.copy(alpha = 0.55f), radius = outerR * 0.5f, center = center, style = Stroke(width = 2f))

    // Crosshairs
    drawLine(
      color = colors.borderHighlight.copy(alpha = 0.45f),
      start = Offset(center.x - outerR, center.y),
      end = Offset(center.x + outerR, center.y),
      strokeWidth = 2f,
    )
    drawLine(
      color = colors.borderHighlight.copy(alpha = 0.45f),
      start = Offset(center.x, center.y - outerR),
      end = Offset(center.x, center.y + outerR),
      strokeWidth = 2f,
    )

    // Live G vector + glowing dot (clamped at 1.0g full scale)
    val clampedX = lateralG.coerceIn(-1f, 1f)
    val clampedY = (-longitudinalG).coerceIn(-1f, 1f)
    val dot = Offset(center.x + clampedX * outerR * 0.88f, center.y + clampedY * outerR * 0.88f)
    drawLine(
      color = dotColor.copy(alpha = 0.65f),
      start = center,
      end = dot,
      strokeWidth = 4f,
      cap = StrokeCap.Round,
    )
    drawCircle(color = dotColor.copy(alpha = 0.28f), radius = (outerR * 0.20f).coerceIn(10f, 22f), center = dot)
    drawCircle(color = dotColor, radius = (outerR * 0.11f).coerceIn(6f, 12f), center = dot)
    drawCircle(color = Color.White, radius = (outerR * 0.045f).coerceIn(2.5f, 5f), center = dot)
  }
}

@Composable
private fun TiltHorizonDial(
  pitchDeg: Float,
  rollDeg: Float,
  modifier: Modifier = Modifier,
) {
  val colors = DriveDashTheme.colors
  val tiltColor = if (abs(pitchDeg) > 15f || abs(rollDeg) > 15f) colors.warning else colors.success

  Canvas(modifier = modifier) {
    val diameter = minOf(size.width, size.height)
    if (diameter <= 0f) return@Canvas
    val center = Offset(size.width / 2f, size.height / 2f)
    val outerR = diameter / 2f - 4f

    drawCircle(color = colors.elevatedSurface, radius = outerR, center = center)
    drawCircle(color = colors.borderHighlight, radius = outerR, center = center, style = Stroke(width = 3f))

    // Fixed reference ticks at horizon & ±20°
    drawLine(
      color = colors.textMuted.copy(alpha = 0.45f),
      start = Offset(center.x - outerR * 0.85f, center.y),
      end = Offset(center.x - outerR * 0.48f, center.y),
      strokeWidth = 3f,
      cap = StrokeCap.Round,
    )
    drawLine(
      color = colors.textMuted.copy(alpha = 0.45f),
      start = Offset(center.x + outerR * 0.48f, center.y),
      end = Offset(center.x + outerR * 0.85f, center.y),
      strokeWidth = 3f,
      cap = StrokeCap.Round,
    )

    // Rotating roll/pitch horizon bar
    rotate(degrees = rollDeg.coerceIn(-45f, 45f), pivot = center) {
      val pitchOffsetPx = (pitchDeg.coerceIn(-35f, 35f) / 35f) * outerR * 0.45f
      val barY = center.y + pitchOffsetPx
      drawLine(
        color = tiltColor,
        start = Offset(center.x - outerR * 0.72f, barY),
        end = Offset(center.x + outerR * 0.72f, barY),
        strokeWidth = 6f,
        cap = StrokeCap.Round,
      )
      drawCircle(color = tiltColor, radius = 6f, center = Offset(center.x, barY))
    }

    // Center level dot
    drawCircle(color = colors.primary, radius = 5f, center = center)
  }
}
