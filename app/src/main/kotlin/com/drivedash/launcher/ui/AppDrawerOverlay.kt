package com.drivedash.launcher.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.drivedash.launcher.core.data.InstalledApp
import com.drivedash.launcher.core.designsystem.CockpitPillButton
import com.drivedash.launcher.core.designsystem.DriveDashTheme

@Composable
fun AppDrawerOverlay(
  apps: List<InstalledApp>,
  pinnedPackages: List<String>,
  onLaunchApp: (String) -> Unit,
  onTogglePinned: (String) -> Unit,
  onClose: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = DriveDashTheme.colors
  val strings = DriveDashTheme.strings
  var pinMode by remember { mutableStateOf(false) }

  val shape = RoundedCornerShape(24.dp)
  Column(
    modifier = modifier
      .fillMaxSize()
      .clip(shape)
      .background(
        brush = Brush.verticalGradient(
          colors = listOf(colors.cardSurface, colors.cardSurfaceBottom),
        ),
        shape = shape,
      )
      .border(
        width = 1.dp,
        brush = Brush.verticalGradient(
          colors = listOf(colors.borderHighlight, colors.border),
        ),
        shape = shape,
      )
      .padding(20.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Column {
        Text(
          text = strings.appsTitle,
          style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
          color = colors.textPrimary,
        )
        Text(
          text = if (pinMode) {
            strings.appsPinHint
          } else {
            "${apps.size} ${strings.appsCountSuffix}"
          },
          style = MaterialTheme.typography.bodySmall,
          color = if (pinMode) colors.secondary else colors.textMuted,
        )
      }
      Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        CockpitPillButton(
          text = if (pinMode) strings.appsDonePinning else strings.appsPinToDock,
          selected = pinMode,
          accentColor = colors.secondary,
          onClick = { pinMode = !pinMode },
        )
        CockpitPillButton(
          text = strings.close,
          selected = false,
          onClick = onClose,
        )
      }
    }

    if (apps.isEmpty()) {
      Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = strings.appsNoneFound,
          style = MaterialTheme.typography.titleMedium,
          color = colors.textMuted,
        )
      }
    } else {
      LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 128.dp),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(4.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        items(apps, key = { it.packageName }) { app ->
          val isPinned = app.packageName in pinnedPackages
          Box(
            modifier = Modifier
              .clip(RoundedCornerShape(18.dp))
              .background(colors.elevatedSurface)
              .border(
                width = 1.dp,
                color = if (isPinned && pinMode) colors.secondary else colors.border.copy(alpha = 0.6f),
                shape = RoundedCornerShape(18.dp),
              )
              .clickable {
                if (pinMode) onTogglePinned(app.packageName) else onLaunchApp(app.packageName)
              }
              .padding(vertical = 14.dp, horizontal = 8.dp),
          ) {
            if (isPinned) {
              Icon(
                imageVector = Icons.Rounded.PushPin,
                contentDescription = "Pinned",
                tint = colors.secondary,
                modifier = Modifier
                  .size(16.dp)
                  .align(Alignment.TopEnd),
              )
            }
            Column(
              modifier = Modifier.fillMaxWidth(),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              AppIconImage(
                drawable = app.icon,
                label = app.label,
                modifier = Modifier.size(56.dp),
              )
              Text(
                text = app.label,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                color = colors.textPrimary,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }
      }
    }
  }
}
