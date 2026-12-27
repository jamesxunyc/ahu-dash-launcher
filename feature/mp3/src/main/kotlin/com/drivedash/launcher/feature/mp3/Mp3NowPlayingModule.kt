package com.drivedash.launcher.feature.mp3

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.drivedash.launcher.core.contracts.DashboardContext
import com.drivedash.launcher.core.contracts.DashboardModule
import com.drivedash.launcher.core.contracts.LocalMediaPlayerContract
import com.drivedash.launcher.core.contracts.ModuleCategory
import com.drivedash.launcher.core.contracts.WidgetSlot
import com.drivedash.launcher.core.designsystem.CockpitCard
import com.drivedash.launcher.core.designsystem.CockpitPillButton
import com.drivedash.launcher.core.designsystem.CockpitProgressBar
import com.drivedash.launcher.core.designsystem.DriveDashTheme
import com.drivedash.launcher.core.designsystem.tabular

/**
 * Compact dashboard status card showing the currently playing local MP3 track,
 * playback progress bar, and quick Prev / Play-Pause / Next controls.
 */
class Mp3NowPlayingModule(
  private val mediaPlayer: LocalMediaPlayerContract,
  private val extensionId: String = "ext_mp3",
) : DashboardModule {
  override val id: String = "mp3_now_playing"
  override val title: String = "Music Player"
  override val subtitle: String = "Now-playing MP3 track status, progress & quick transport controls"
  override val category: ModuleCategory = ModuleCategory.MEDIA
  override val preferredSlot: WidgetSlot = WidgetSlot.SECONDARY_GRID
  override val defaultOrder: Int = 34
  override val enabledByDefault: Boolean = false
  override val isStub: Boolean = false

  @Composable
  override fun Content(context: DashboardContext, modifier: Modifier) {
    val colors = DriveDashTheme.colors
    val strings = DriveDashTheme.strings
    val state by mediaPlayer.playbackState.collectAsState()
    val currentTrack = state.currentTrack

    val (badgeText, badgeColor) = when {
      state.isPlaying -> strings.playing to colors.success
      currentTrack != null -> strings.paused to colors.primary
      else -> strings.idle to colors.textMuted
    }

    val durationMs = (currentTrack?.durationMs ?: 0L).coerceAtLeast(1L)
    val progress = if (currentTrack != null) {
      (state.positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
    } else {
      0f
    }

    CockpitCard(
      title = strings.mp3CardTitle,
      badgeText = badgeText,
      badgeColor = badgeColor,
      headerIcon = Icons.Rounded.LibraryMusic,
      accentTint = badgeColor,
      headerTrailing = {
        CockpitPillButton(
          text = strings.open,
          selected = false,
          onClick = { context.actions.onOpenExtension(extensionId) },
        )
      },
      modifier = modifier,
    ) {
      Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Text(
            text = currentTrack?.title ?: strings.mp3NoTrackPlaying,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = if (currentTrack != null) colors.textPrimary else colors.textMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = when {
              currentTrack != null -> listOf(currentTrack.artist, currentTrack.folder)
                .filter { it.isNotBlank() }
                .joinToString(" • ")
              state.errorMessage != null -> state.errorMessage!!
              else -> strings.mp3TapOpenHint
            },
            style = MaterialTheme.typography.bodySmall,
            color = colors.textMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
          CockpitProgressBar(
            progress = progress,
            color = badgeColor,
            modifier = Modifier.fillMaxWidth(),
          )
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = MediaQueueEngine.formatTrackTime(if (currentTrack != null) state.positionMs else 0L),
              style = MaterialTheme.typography.labelMedium.tabular(),
              color = colors.textMuted,
            )
            Text(
              text = MediaQueueEngine.formatTrackTime(currentTrack?.durationMs ?: 0L),
              style = MaterialTheme.typography.labelMedium.tabular(),
              color = colors.textMuted,
            )
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          QuickMediaButton(
            icon = Icons.Rounded.SkipPrevious,
            contentDescription = "Previous track",
            accent = false,
            onClick = { mediaPlayer.skipPrevious() },
            modifier = Modifier.weight(1f),
          )
          QuickMediaButton(
            icon = if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
            contentDescription = if (state.isPlaying) "Pause" else "Play",
            accent = true,
            onClick = { mediaPlayer.togglePlayPause() },
            modifier = Modifier.weight(1.3f),
          )
          QuickMediaButton(
            icon = Icons.Rounded.SkipNext,
            contentDescription = "Next track",
            accent = false,
            onClick = { mediaPlayer.skipNext() },
            modifier = Modifier.weight(1f),
          )
        }
      }
    }
  }
}

@Composable
private fun QuickMediaButton(
  icon: ImageVector,
  contentDescription: String,
  accent: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = DriveDashTheme.colors
  val shape = RoundedCornerShape(12.dp)
  val bg = if (accent) colors.primary else colors.elevatedSurface
  val tint = when {
    accent && colors.isDark -> Color(0xFF04131E)
    accent -> Color.White
    else -> colors.textPrimary
  }
  Box(
    modifier = modifier
      .height(42.dp)
      .clip(shape)
      .background(bg, shape)
      .border(
        width = 1.dp,
        color = if (accent) colors.primary else colors.border,
        shape = shape,
      )
      .clickable(onClick = onClick),
    contentAlignment = Alignment.Center,
  ) {
    Icon(
      imageVector = icon,
      contentDescription = contentDescription,
      tint = tint,
      modifier = Modifier.size(22.dp),
    )
  }
}
