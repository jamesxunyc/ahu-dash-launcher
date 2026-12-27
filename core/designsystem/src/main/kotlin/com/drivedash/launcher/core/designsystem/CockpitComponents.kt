package com.drivedash.launcher.core.designsystem

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun CockpitCard(
  title: String,
  modifier: Modifier = Modifier,
  badgeText: String? = null,
  badgeColor: Color = DriveDashTheme.colors.primary,
  headerIcon: ImageVector? = null,
  accentTint: Color? = null,
  headerTrailing: (@Composable () -> Unit)? = null,
  content: @Composable ColumnScope.() -> Unit,
) {
  val colors = DriveDashTheme.colors
  val shape = RoundedCornerShape(22.dp)
  val topColor = if (accentTint != null) {
    lerp(colors.cardSurface, accentTint, if (colors.isDark) 0.14f else 0.08f)
  } else {
    colors.cardSurface
  }
  val bottomColor = colors.cardSurfaceBottom
  val rimHighlight = if (accentTint != null) {
    lerp(colors.borderHighlight, accentTint, 0.25f)
  } else {
    colors.borderHighlight
  }
  val accentColor = accentTint ?: badgeColor

  Box(
    modifier = modifier
      .clip(shape)
      .background(
        brush = Brush.verticalGradient(colors = listOf(topColor, bottomColor)),
        shape = shape,
      )
      .border(
        width = 1.dp,
        brush = Brush.verticalGradient(colors = listOf(rimHighlight, colors.border)),
        shape = shape,
      ),
  ) {
    // Subtle top specular hairline for premium instrument-cluster glass feel
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .height(1.dp)
        .align(Alignment.TopCenter)
        .background(
          brush = Brush.horizontalGradient(
            colors = listOf(
              Color.Transparent,
              accentColor.copy(alpha = if (colors.isDark) 0.45f else 0.30f),
              Color.Transparent,
            ),
          ),
        ),
    )

    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.weight(1f, fill = false),
        ) {
          if (headerIcon != null) {
            Box(
              modifier = Modifier
                .size(26.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(accentColor.copy(alpha = 0.15f))
                .border(1.dp, accentColor.copy(alpha = 0.35f), RoundedCornerShape(8.dp)),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = headerIcon,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(16.dp),
              )
            }
          } else {
            Box(
              modifier = Modifier
                .width(3.dp)
                .height(14.dp)
                .clip(RoundedCornerShape(50))
                .background(accentColor),
            )
          }
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = title.uppercase(),
            style = MaterialTheme.typography.labelLarge,
            color = colors.textMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          if (badgeText != null) {
            Spacer(modifier = Modifier.width(8.dp))
            StatusChip(text = badgeText, color = badgeColor)
          }
        }
        if (headerTrailing != null) {
          Spacer(modifier = Modifier.width(8.dp))
          headerTrailing()
        }
      }
      content()
    }
  }
}

@Composable
fun StatusChip(
  text: String,
  color: Color,
  modifier: Modifier = Modifier,
) {
  Box(
    modifier = modifier
      .clip(RoundedCornerShape(50))
      .background(
        brush = Brush.horizontalGradient(
          colors = listOf(color.copy(alpha = 0.22f), color.copy(alpha = 0.11f)),
        ),
      )
      .border(1.dp, color.copy(alpha = 0.48f), RoundedCornerShape(50))
      .padding(horizontal = 9.dp, vertical = 3.dp),
    contentAlignment = Alignment.Center,
  ) {
    Text(
      text = text.uppercase(),
      style = MaterialTheme.typography.labelMedium.copy(fontSize = 10.sp),
      color = color,
      maxLines = 1,
    )
  }
}

@Composable
fun CockpitPillButton(
  text: String,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  accentColor: Color = DriveDashTheme.colors.primary,
) {
  val colors = DriveDashTheme.colors
  val shape = RoundedCornerShape(14.dp)
  val bgBrush = when {
    selected && colors.isDark -> Brush.verticalGradient(
      colors = listOf(
        lerp(colors.cardSurface, accentColor, 0.28f),
        lerp(colors.cardSurfaceBottom, accentColor, 0.18f),
      ),
    )
    selected -> Brush.verticalGradient(
      colors = listOf(
        lerp(Color.White, accentColor, 0.12f),
        lerp(Color.White, accentColor, 0.22f),
      ),
    )
    colors.isDark -> Brush.verticalGradient(
      colors = listOf(colors.elevatedSurface, colors.cardSurfaceBottom),
    )
    else -> Brush.verticalGradient(
      colors = listOf(Color.White, Color(0xFFF1F5F9)),
    )
  }
  val borderColor = when {
    selected -> accentColor
    colors.isDark -> colors.borderHighlight.copy(alpha = 0.55f)
    else -> colors.border
  }
  val borderWidth = when {
    selected && !colors.isDark -> 1.4.dp
    colors.isDark -> 1.dp
    else -> 1.2.dp
  }
  val textColor = if (selected) accentColor else colors.textSecondary

  Box(
    modifier = modifier
      .defaultMinSize(minHeight = 46.dp, minWidth = 60.dp)
      .shadow(
        elevation = if (colors.isDark) 0.dp else 2.5.dp,
        shape = shape,
        ambientColor = Color(0xFF0F172A).copy(alpha = 0.24f),
        spotColor = Color(0xFF0F172A).copy(alpha = 0.28f),
      )
      .clip(shape)
      .background(bgBrush, shape)
      .border(borderWidth, borderColor, shape)
      .clickable(onClick = onClick)
      .padding(horizontal = 14.dp, vertical = 9.dp),
    contentAlignment = Alignment.Center,
  ) {
    Text(
      text = text,
      style = MaterialTheme.typography.labelLarge,
      color = textColor,
      maxLines = 1,
    )
  }
}

@Composable
fun MetricTile(
  label: String,
  value: String,
  modifier: Modifier = Modifier,
  unit: String? = null,
  valueColor: Color = DriveDashTheme.colors.textPrimary,
  progress: Float? = null,
  progressColor: Color = DriveDashTheme.colors.primary,
) {
  val colors = DriveDashTheme.colors
  val shape = RoundedCornerShape(14.dp)
  Column(
    modifier = modifier
      .clip(shape)
      .background(
        brush = Brush.verticalGradient(
          colors = listOf(
            colors.elevatedSurface.copy(alpha = if (colors.isDark) 0.82f else 0.95f),
            colors.cardSurfaceBottom.copy(alpha = if (colors.isDark) 0.92f else 0.9f),
          ),
        ),
        shape = shape,
      )
      .border(
        width = 1.dp,
        color = if (colors.isDark) colors.borderHighlight.copy(alpha = 0.4f) else colors.border.copy(alpha = 0.85f),
        shape = shape,
      )
      .padding(horizontal = 12.dp, vertical = 10.dp),
    verticalArrangement = Arrangement.spacedBy(3.dp),
  ) {
    Text(
      text = label.uppercase(),
      style = MaterialTheme.typography.labelMedium.copy(fontSize = 10.sp),
      color = colors.textMuted,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
    Row(
      verticalAlignment = Alignment.Bottom,
      horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Text(
        text = value,
        style = MaterialTheme.typography.titleMedium.copy(
          fontSize = 19.sp,
          fontWeight = FontWeight.Bold,
        ).tabular(),
        color = valueColor,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      if (!unit.isNullOrEmpty()) {
        Text(
          text = unit,
          style = MaterialTheme.typography.labelMedium,
          color = colors.textMuted,
          maxLines = 1,
          modifier = Modifier.padding(bottom = 2.dp),
        )
      }
    }
    if (progress != null) {
      CockpitProgressBar(
        progress = progress,
        color = progressColor,
        modifier = Modifier
          .fillMaxWidth()
          .padding(top = 3.dp),
      )
    }
  }
}

@Composable
fun CockpitProgressBar(
  progress: Float,
  color: Color,
  modifier: Modifier = Modifier,
) {
  val colors = DriveDashTheme.colors
  val animated by animateFloatAsState(
    targetValue = progress.coerceIn(0f, 1f),
    animationSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = 0.85f),
    label = "cockpit_bar",
  )
  Box(
    modifier = modifier
      .height(5.dp)
      .clip(RoundedCornerShape(50))
      .background(colors.canvas.copy(alpha = if (colors.isDark) 0.7f else 0.16f)),
  ) {
    Box(
      modifier = Modifier
        .fillMaxHeight()
        .fillMaxWidth(animated)
        .clip(RoundedCornerShape(50))
        .background(
          brush = Brush.horizontalGradient(
            colors = listOf(color.copy(alpha = 0.65f), color),
          ),
        ),
    )
  }
}
