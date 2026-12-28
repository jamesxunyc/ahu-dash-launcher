package com.drivedash.launcher.feature.compass

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import com.drivedash.launcher.core.contracts.CompassStyle
import com.drivedash.launcher.core.contracts.CompassUtils
import com.drivedash.launcher.core.contracts.DashboardContext
import com.drivedash.launcher.core.contracts.DashboardModule
import com.drivedash.launcher.core.contracts.ModuleCategory
import com.drivedash.launcher.core.contracts.UnitConversions
import com.drivedash.launcher.core.contracts.WidgetSlot
import com.drivedash.launcher.core.designsystem.CockpitCard
import com.drivedash.launcher.core.designsystem.DriveDashTheme
import com.drivedash.launcher.core.designsystem.MetricTile
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin

class CompassAltitudeModule : DashboardModule {
  override val id: String = "compass_altitude"
  override val title: String = "Heading & Altitude"
  override val subtitle: String = "Heading tape or traditional round compass with elevation (no map)"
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
  val strings = DriveDashTheme.strings
  val compass = context.telemetry.compass
  val unit = context.unitSystem
  val altUnit = UnitConversions.altitudeUnitLabel(unit)

  val badgeColor = when (compass.sourceLabel) {
    "GPS" -> colors.success
    "SENSOR" -> colors.primary
    "SIM" -> colors.warning
    else -> colors.textMuted
  }
  val badgeLabel = when (compass.sourceLabel) {
    "SIM" -> strings.sim
    else -> compass.sourceLabel
  }

  val targetBearing = CompassUtils.normalizeDegrees(compass.bearingDegrees)
  var continuousTarget by remember { mutableFloatStateOf(targetBearing) }
  SideEffect {
    val updated = CompassUtils.accumulateShortestAngle(continuousTarget, targetBearing)
    if (updated != continuousTarget) {
      continuousTarget = updated
    }
  }
  val smoothBearing by animateFloatAsState(
    targetValue = continuousTarget,
    animationSpec = tween(durationMillis = 250),
    label = "compass_heading",
  )
  val displayBearing = CompassUtils.normalizeDegrees(smoothBearing)

  CockpitCard(
    title = strings.compassTitle,
    badgeText = badgeLabel,
    badgeColor = badgeColor,
    headerIcon = Icons.Rounded.Explore,
    accentTint = colors.accentIndigo,
    modifier = modifier,
  ) {
    when (context.compassStyle) {
      CompassStyle.TAPE -> {
        Column(
          modifier = Modifier.fillMaxSize(),
          verticalArrangement = Arrangement.SpaceBetween,
        ) {
          HorizontalCompassTape(
            smoothBearing = smoothBearing,
            modifier = Modifier
              .fillMaxWidth()
              .height(66.dp),
          )
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(top = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            HeadingMetricTile(
              hasHeading = compass.hasHeading,
              displayBearing = displayBearing,
              modifier = Modifier.weight(1f),
            )
            AltitudeMetricTile(
              altitudeMeters = compass.altitudeMeters,
              unit = unit,
              altUnit = altUnit,
              modifier = Modifier.weight(1f),
            )
          }
        }
      }

      CompassStyle.ROUND -> {
        RoundCompassContent(
          smoothBearing = smoothBearing,
          displayBearing = displayBearing,
          hasHeading = compass.hasHeading,
          altitudeMeters = compass.altitudeMeters,
          unit = unit,
          altUnit = altUnit,
          modifier = Modifier.fillMaxSize(),
        )
      }
    }
  }
}

@Composable
private fun HeadingMetricTile(
  hasHeading: Boolean,
  displayBearing: Float,
  modifier: Modifier = Modifier,
) {
  val colors = DriveDashTheme.colors
  val strings = DriveDashTheme.strings
  MetricTile(
    label = strings.compassHeading,
    value = if (hasHeading) CompassUtils.cardinalDirection(displayBearing) else "--",
    unit = if (hasHeading) CompassUtils.formatDegrees(displayBearing) else null,
    valueColor = if (hasHeading) colors.primary else colors.textMuted,
    modifier = modifier,
  )
}

@Composable
private fun AltitudeMetricTile(
  altitudeMeters: Double?,
  unit: com.drivedash.launcher.core.contracts.UnitSystem,
  altUnit: String,
  modifier: Modifier = Modifier,
) {
  val colors = DriveDashTheme.colors
  val strings = DriveDashTheme.strings
  MetricTile(
    label = strings.compassAltitude,
    value = altitudeMeters?.let { UnitConversions.formatAltitude(it, unit) } ?: "--",
    unit = altUnit,
    valueColor = colors.accentIndigo,
    modifier = modifier,
  )
}

@Composable
private fun HorizontalCompassTape(
  smoothBearing: Float,
  modifier: Modifier = Modifier,
) {
  val colors = DriveDashTheme.colors
  val textPaint = remember(colors.textPrimary, colors.textMuted) {
    android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
      textAlign = android.graphics.Paint.Align.CENTER
      typeface = android.graphics.Typeface.create(
        android.graphics.Typeface.DEFAULT,
        android.graphics.Typeface.BOLD,
      )
    }
  }

  Box(
    modifier = modifier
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

      // Tick marks every 15 degrees within +/- 65° window (floor handles negative continuous angles)
      val startDeg = floor((smoothBearing - 65f) / 15f).toInt() * 15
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
}

@Composable
private fun RoundCompassContent(
  smoothBearing: Float,
  displayBearing: Float,
  hasHeading: Boolean,
  altitudeMeters: Double?,
  unit: com.drivedash.launcher.core.contracts.UnitSystem,
  altUnit: String,
  modifier: Modifier = Modifier,
) {
  BoxWithConstraints(modifier = modifier) {
    val useSideBySide = maxWidth >= maxHeight * 1.15f && maxWidth >= 230.dp
    if (useSideBySide) {
      val dialSize = minOf(maxHeight, maxWidth * 0.52f)
      Row(
        modifier = Modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        RoundCompassDial(
          bearingDegrees = smoothBearing,
          hasHeading = hasHeading,
          modifier = Modifier.size(dialSize),
        )
        Column(
          modifier = Modifier.weight(1f),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          HeadingMetricTile(
            hasHeading = hasHeading,
            displayBearing = displayBearing,
            modifier = Modifier.fillMaxWidth(),
          )
          AltitudeMetricTile(
            altitudeMeters = altitudeMeters,
            unit = unit,
            altUnit = altUnit,
            modifier = Modifier.fillMaxWidth(),
          )
        }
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
            .padding(bottom = 8.dp),
          contentAlignment = Alignment.Center,
        ) {
          val dialSize = minOf(maxWidth, maxHeight)
          RoundCompassDial(
            bearingDegrees = smoothBearing,
            hasHeading = hasHeading,
            modifier = Modifier.size(dialSize),
          )
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          HeadingMetricTile(
            hasHeading = hasHeading,
            displayBearing = displayBearing,
            modifier = Modifier.weight(1f),
          )
          AltitudeMetricTile(
            altitudeMeters = altitudeMeters,
            unit = unit,
            altUnit = altUnit,
            modifier = Modifier.weight(1f),
          )
        }
      }
    }
  }
}

@Composable
private fun RoundCompassDial(
  bearingDegrees: Float,
  hasHeading: Boolean,
  modifier: Modifier = Modifier,
) {
  val colors = DriveDashTheme.colors
  val cardinalPaint = remember {
    android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
      textAlign = android.graphics.Paint.Align.CENTER
      typeface = android.graphics.Typeface.create(
        android.graphics.Typeface.DEFAULT,
        android.graphics.Typeface.BOLD,
      )
    }
  }
  val interCardinalPaint = remember {
    android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
      textAlign = android.graphics.Paint.Align.CENTER
      typeface = android.graphics.Typeface.create(
        android.graphics.Typeface.DEFAULT,
        android.graphics.Typeface.NORMAL,
      )
    }
  }

  val dialCenterColor = if (colors.isDark) colors.elevatedSurface else Color.White
  val dialEdgeColor = if (colors.isDark) colors.cardSurfaceBottom else Color(0xFFE2E8F0)
  val bezelTop = colors.borderHighlight
  val bezelBottom = colors.border
  val northColor = colors.danger
  val headingColor = colors.primary
  val headingDarkColor = lerp(colors.primary, Color.Black, 0.25f)
  val southLightColor = if (colors.isDark) Color(0xFFE2E8F0) else Color(0xFF94A3B8)
  val southDarkColor = if (colors.isDark) Color(0xFF64748B) else Color(0xFF475569)
  val primaryLabelColor = colors.textPrimary.toArgb()
  val mutedLabelColor = colors.textMuted.toArgb()
  val northLabelColor = northColor.toArgb()
  val tickColorMajor = colors.textSecondary
  val tickColorMinor = colors.borderHighlight.copy(alpha = if (colors.isDark) 0.7f else 0.9f)
  val starColor = colors.textMuted.copy(alpha = if (colors.isDark) 0.14f else 0.12f)
  val needleAlpha = if (hasHeading) 1f else 0.45f

  Canvas(modifier = modifier) {
    val diameter = minOf(size.width, size.height)
    if (diameter <= 0f) return@Canvas
    val center = Offset(size.width / 2f, size.height / 2f)
    val radius = diameter / 2f
    val bezelWidth = (radius * 0.08f).coerceIn(3f, 9f)
    val faceRadius = radius - bezelWidth * 0.5f

    // Dial background with subtle radial sheen
    drawCircle(
      brush = Brush.radialGradient(
        colors = listOf(dialCenterColor, dialEdgeColor),
        center = Offset(center.x, center.y - faceRadius * 0.18f),
        radius = faceRadius * 1.15f,
      ),
      radius = faceRadius,
      center = center,
    )

    // Outer metallic bezel ring
    drawCircle(
      brush = Brush.verticalGradient(
        colors = listOf(bezelTop, bezelBottom),
        startY = center.y - radius,
        endY = center.y + radius,
      ),
      radius = faceRadius,
      center = center,
      style = Stroke(width = bezelWidth),
    )

    // Subtle recessed inner ring
    val innerRingRadius = radius * 0.86f
    drawCircle(
      color = colors.borderHighlight.copy(alpha = if (colors.isDark) 0.35f else 0.55f),
      radius = innerRingRadius,
      center = center,
      style = Stroke(width = (radius * 0.014f).coerceAtLeast(1f)),
    )

    // Rotating compass rose: ticks and 4-point star rotate opposite the vehicle heading (-bearing)
    rotate(degrees = CompassUtils.headingUpDialRotation(bearingDegrees), pivot = center) {
      val tickStep = if (radius >= 75f) 5 else 15
      var deg = 0
      while (deg < 360) {
        val rad = ((deg - 90f) * PI / 180.0)
        val cosA = cos(rad).toFloat()
        val sinA = sin(rad).toFloat()
        val isCardinal = deg % 90 == 0
        val isInterCardinal = deg % 45 == 0
        val isMedium = deg % 15 == 0
        val outerR = innerRingRadius
        val innerR = when {
          isCardinal -> outerR - radius * 0.12f
          isInterCardinal -> outerR - radius * 0.085f
          isMedium -> outerR - radius * 0.06f
          else -> outerR - radius * 0.036f
        }
        val tickColor = when {
          deg == 0 -> northColor
          isCardinal -> tickColorMajor
          else -> tickColorMinor
        }
        val strokeW = when {
          isCardinal -> (radius * 0.03f).coerceIn(2f, 4.5f)
          isInterCardinal -> (radius * 0.02f).coerceIn(1.5f, 3f)
          isMedium -> (radius * 0.015f).coerceIn(1.2f, 2.2f)
          else -> (radius * 0.01f).coerceIn(0.9f, 1.6f)
        }
        drawLine(
          color = tickColor,
          start = Offset(center.x + cosA * innerR, center.y + sinA * innerR),
          end = Offset(center.x + cosA * outerR, center.y + sinA * outerR),
          strokeWidth = strokeW,
          cap = StrokeCap.Round,
        )
        deg += tickStep
      }

      // Subtle decorative 4-point compass star in the dial center
      val starOuter = radius * 0.42f
      val starInner = radius * 0.10f
      val starPath = Path().apply {
        moveTo(center.x, center.y - starOuter)
        lineTo(center.x + starInner, center.y - starInner)
        lineTo(center.x + starOuter, center.y)
        lineTo(center.x + starInner, center.y + starInner)
        lineTo(center.x, center.y + starOuter)
        lineTo(center.x - starInner, center.y + starInner)
        lineTo(center.x - starOuter, center.y)
        lineTo(center.x - starInner, center.y - starInner)
        close()
      }
      drawPath(path = starPath, color = starColor)
    }

    // Orbiting cardinal labels (kept upright so every direction stays easy to read)
    val labelRadius = radius * 0.62f
    cardinalPaint.textSize = (radius * 0.21f).coerceIn(14f, 38f)
    val cardinalBaselineOffset = -(cardinalPaint.descent() + cardinalPaint.ascent()) / 2f
    val cardinals = arrayOf(
      "N" to 0f,
      "E" to 90f,
      "S" to 180f,
      "W" to 270f,
    )
    for ((label, angleDeg) in cardinals) {
      val rotatedDeg = angleDeg - bearingDegrees
      val rad = ((rotatedDeg - 90f) * PI / 180.0)
      val x = center.x + cos(rad).toFloat() * labelRadius
      val y = center.y + sin(rad).toFloat() * labelRadius + cardinalBaselineOffset
      cardinalPaint.color = if (label == "N") northLabelColor else primaryLabelColor
      drawContext.canvas.nativeCanvas.drawText(label, x, y, cardinalPaint)
    }

    if (radius >= 95f) {
      val interRadius = radius * 0.63f
      interCardinalPaint.textSize = (radius * 0.115f).coerceIn(10f, 20f)
      interCardinalPaint.color = mutedLabelColor
      val interBaselineOffset = -(interCardinalPaint.descent() + interCardinalPaint.ascent()) / 2f
      val interCardinals = arrayOf(
        "NE" to 45f,
        "SE" to 135f,
        "SW" to 225f,
        "NW" to 315f,
      )
      for ((label, angleDeg) in interCardinals) {
        val rotatedDeg = angleDeg - bearingDegrees
        val rad = ((rotatedDeg - 90f) * PI / 180.0)
        val x = center.x + cos(rad).toFloat() * interRadius
        val y = center.y + sin(rad).toFloat() * interRadius + interBaselineOffset
        drawContext.canvas.nativeCanvas.drawText(label, x, y, interCardinalPaint)
      }
    }

    // Fixed heading-up indicator pointing straight UP (12 o'clock)
    val pipBaseY = center.y - radius + bezelWidth * 0.1f
    val pipHeight = (bezelWidth * 1.45f).coerceIn(6f, 14f)
    val pipHalfW = pipHeight * 0.55f
    val bezelPip = Path().apply {
      moveTo(center.x, pipBaseY + pipHeight)
      lineTo(center.x - pipHalfW, pipBaseY)
      lineTo(center.x + pipHalfW, pipBaseY)
      close()
    }
    drawPath(path = bezelPip, color = headingColor.copy(alpha = needleAlpha))

    // Fixed upward-pointing center forward pointer (kept inside label ring so it never overlaps text)
    val tipLen = radius * 0.44f
    val tailLen = radius * 0.34f
    val halfWidth = radius * 0.115f

    val frontLeft = Path().apply {
      moveTo(center.x, center.y - tipLen)
      lineTo(center.x - halfWidth, center.y)
      lineTo(center.x, center.y)
      close()
    }
    val frontRight = Path().apply {
      moveTo(center.x, center.y - tipLen)
      lineTo(center.x + halfWidth, center.y)
      lineTo(center.x, center.y)
      close()
    }
    drawPath(path = frontLeft, color = headingColor.copy(alpha = needleAlpha))
    drawPath(path = frontRight, color = headingDarkColor.copy(alpha = needleAlpha))

    val rearLeft = Path().apply {
      moveTo(center.x, center.y + tailLen)
      lineTo(center.x - halfWidth, center.y)
      lineTo(center.x, center.y)
      close()
    }
    val rearRight = Path().apply {
      moveTo(center.x, center.y + tailLen)
      lineTo(center.x + halfWidth, center.y)
      lineTo(center.x, center.y)
      close()
    }
    drawPath(path = rearLeft, color = southLightColor.copy(alpha = needleAlpha))
    drawPath(path = rearRight, color = southDarkColor.copy(alpha = needleAlpha))

    // Center metallic pivot cap
    val capOuterR = (radius * 0.105f).coerceIn(5.5f, 14f)
    val capInnerR = capOuterR * 0.55f
    drawCircle(
      color = if (colors.isDark) Color(0xFF334155) else Color(0xFFCBD5E1),
      radius = capOuterR,
      center = center,
    )
    drawCircle(
      color = colors.borderHighlight,
      radius = capOuterR,
      center = center,
      style = Stroke(width = (radius * 0.015f).coerceAtLeast(1.2f)),
    )
    drawCircle(
      color = if (colors.isDark) Color(0xFFE2E8F0) else Color(0xFF475569),
      radius = capInnerR,
      center = center,
    )
  }
}
