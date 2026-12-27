package com.drivedash.launcher.feature.mp3

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.drivedash.launcher.core.contracts.DashboardContext
import com.drivedash.launcher.core.contracts.DockExtension
import com.drivedash.launcher.core.contracts.LocalMediaPlayerContract
import com.drivedash.launcher.core.contracts.ModuleCategory
import com.drivedash.launcher.core.contracts.RepeatMode
import com.drivedash.launcher.core.designsystem.CockpitPillButton
import com.drivedash.launcher.core.designsystem.DriveDashTheme
import com.drivedash.launcher.core.designsystem.StatusChip
import kotlinx.coroutines.launch

class Mp3PlayerDockExtension(
  private val mediaPlayer: LocalMediaPlayerContract,
) : DockExtension {
  override val id: String = "ext_mp3"
  override val title: String = "MP3 Player"
  override val subtitle: String = "Local & USB music library with shuffle, repeat & folders"
  override val category: ModuleCategory = ModuleCategory.MEDIA
  override val isStub: Boolean = false

  @Composable
  override fun IconContent(modifier: Modifier) {
    Icon(
      imageVector = Icons.Rounded.LibraryMusic,
      contentDescription = title,
      modifier = modifier,
    )
  }

  @Composable
  override fun PanelContent(context: DashboardContext, onClose: () -> Unit, modifier: Modifier) {
    val colors = DriveDashTheme.colors
    val scope = rememberCoroutineScope()
    val state by mediaPlayer.playbackState.collectAsState()
    val allTracks by mediaPlayer.library.collectAsState()
    val visibleTracks = MediaQueueEngine.filterByFolder(allTracks, state.selectedFolder)
    val currentTrack = state.currentTrack

    LaunchedEffect(Unit) {
      if (state.hasAudioPermission && allTracks.isEmpty()) {
        mediaPlayer.rescanFolders(emptyList())
      }
    }

    val shape = RoundedCornerShape(24.dp)
    Column(
      modifier = modifier
        .fillMaxSize()
        .clip(shape)
        .background(
          brush = Brush.verticalGradient(colors = listOf(colors.cardSurface, colors.cardSurfaceBottom)),
          shape = shape,
        )
        .border(
          width = 1.dp,
          brush = Brush.verticalGradient(colors = listOf(colors.borderHighlight, colors.border)),
          shape = shape,
        )
        .padding(20.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      // Header
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.LibraryMusic,
            contentDescription = null,
            tint = colors.primary,
            modifier = Modifier.size(30.dp),
          )
          Column {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Text(
                text = "MP3 Audio Player",
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                color = colors.textPrimary,
              )
              StatusChip(
                text = if (state.isPlaying) "PLAYING" else "READY",
                color = if (state.isPlaying) colors.success else colors.primary,
              )
            }
            Text(
              text = "${allTracks.size} track(s) indexed from local & USB storage",
              style = MaterialTheme.typography.bodySmall,
              color = colors.textMuted,
            )
          }
        }
        CockpitPillButton(text = "Close", selected = false, onClick = onClose)
      }

      Row(
        modifier = Modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        // Left pane: Now Playing & large driver transport controls
        Column(
          modifier = Modifier
            .weight(0.95f)
            .fillMaxHeight()
            .clip(RoundedCornerShape(18.dp))
            .background(colors.elevatedSurface.copy(alpha = 0.72f))
            .border(1.dp, colors.borderHighlight.copy(alpha = 0.4f), RoundedCornerShape(18.dp))
            .padding(18.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.SpaceBetween,
        ) {
          Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Box(
              modifier = Modifier
                .size(86.dp)
                .clip(CircleShape)
                .background(
                  brush = Brush.radialGradient(
                    colors = listOf(colors.primary.copy(alpha = 0.35f), colors.primaryContainer),
                  ),
                )
                .border(2.dp, colors.primary.copy(alpha = 0.6f), CircleShape),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Rounded.MusicNote,
                contentDescription = null,
                tint = colors.primary,
                modifier = Modifier.size(44.dp),
              )
            }

            Text(
              text = currentTrack?.title ?: "No Track Selected",
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
              color = colors.textPrimary,
              textAlign = TextAlign.Center,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = currentTrack?.let { "${it.artist}  •  ${it.album}" } ?: "Tap a song on the right to start playback",
              style = MaterialTheme.typography.bodySmall,
              color = colors.textMuted,
              textAlign = TextAlign.Center,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }

          Column(modifier = Modifier.fillMaxWidth()) {
            val duration = (currentTrack?.durationMs ?: 0L).coerceAtLeast(1L)
            val sliderVal = (state.positionMs.toFloat() / duration.toFloat()).coerceIn(0f, 1f)
            Slider(
              value = sliderVal,
              onValueChange = { frac ->
                mediaPlayer.seekTo((frac * duration).toLong())
              },
              enabled = currentTrack != null,
              colors = SliderDefaults.colors(
                thumbColor = colors.primary,
                activeTrackColor = colors.primary,
                inactiveTrackColor = colors.border,
              ),
              modifier = Modifier.fillMaxWidth(),
            )
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(
                text = MediaQueueEngine.formatTrackTime(state.positionMs),
                style = MaterialTheme.typography.labelMedium,
                color = colors.textMuted,
              )
              Text(
                text = MediaQueueEngine.formatTrackTime(currentTrack?.durationMs ?: 0L),
                style = MaterialTheme.typography.labelMedium,
                color = colors.textMuted,
              )
            }
          }

          // Large driver-safe transport row
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            IconButton(
              onClick = { mediaPlayer.toggleShuffle() },
              modifier = Modifier.size(48.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.Shuffle,
                contentDescription = "Shuffle",
                tint = if (state.shuffleEnabled) colors.secondary else colors.textMuted,
              )
            }
            Box(
              modifier = Modifier
                .size(58.dp)
                .clip(CircleShape)
                .background(colors.cardSurfaceBottom)
                .border(1.dp, colors.border, CircleShape)
                .clickable { mediaPlayer.skipPrevious() },
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Rounded.SkipPrevious,
                contentDescription = "Previous",
                tint = colors.textPrimary,
                modifier = Modifier.size(32.dp),
              )
            }
            Box(
              modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(colors.primary)
                .clickable { mediaPlayer.togglePlayPause() },
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDescription = if (state.isPlaying) "Pause" else "Play",
                tint = if (colors.isDark) Color(0xFF04131E) else Color.White,
                modifier = Modifier.size(40.dp),
              )
            }
            Box(
              modifier = Modifier
                .size(58.dp)
                .clip(CircleShape)
                .background(colors.cardSurfaceBottom)
                .border(1.dp, colors.border, CircleShape)
                .clickable { mediaPlayer.skipNext() },
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Rounded.SkipNext,
                contentDescription = "Next",
                tint = colors.textPrimary,
                modifier = Modifier.size(32.dp),
              )
            }
            IconButton(
              onClick = { mediaPlayer.cycleRepeatMode() },
              modifier = Modifier.size(48.dp),
            ) {
              Icon(
                imageVector = if (state.repeatMode == RepeatMode.ONE) {
                  Icons.Rounded.RepeatOne
                } else {
                  Icons.Rounded.Repeat
                },
                contentDescription = "Repeat mode",
                tint = if (state.repeatMode != RepeatMode.OFF) colors.secondary else colors.textMuted,
              )
            }
          }

          state.errorMessage?.let { err ->
            Text(
              text = err,
              style = MaterialTheme.typography.bodySmall,
              color = colors.warning,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }

        // Right pane: Folder filters + Track list
        Column(
          modifier = Modifier
            .weight(1.1f)
            .fillMaxHeight()
            .clip(RoundedCornerShape(18.dp))
            .background(colors.elevatedSurface.copy(alpha = 0.72f))
            .border(1.dp, colors.borderHighlight.copy(alpha = 0.4f), RoundedCornerShape(18.dp))
            .padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = "LIBRARY (${visibleTracks.size})",
              style = MaterialTheme.typography.labelLarge,
              color = colors.primary,
            )
            if (state.hasAudioPermission) {
              CockpitPillButton(
                text = if (state.isScanning) "Scanning…" else "Rescan",
                selected = false,
                onClick = { scope.launch { mediaPlayer.rescanFolders(emptyList()) } },
              )
            }
          }

          if (!state.hasAudioPermission) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
              Text(
                text = "Allow audio storage access so AHU Dash Launcher can scan MP3 files from internal storage and USB drives.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
              )
              CockpitPillButton(
                text = "Grant Audio Access",
                selected = true,
                onClick = context.actions.onRequestMediaAudioPermission,
                modifier = Modifier.fillMaxWidth(),
              )
            }
          } else {
            if (state.folders.isNotEmpty()) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                CockpitPillButton(
                  text = "All",
                  selected = state.selectedFolder == null,
                  onClick = { mediaPlayer.selectFolder(null) },
                )
                state.folders.forEach { folder ->
                  CockpitPillButton(
                    text = folder,
                    selected = state.selectedFolder == folder,
                    onClick = { mediaPlayer.selectFolder(folder) },
                  )
                }
              }
            }

            LazyColumn(
              modifier = Modifier.weight(1f),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              items(visibleTracks, key = { it.id }) { track ->
                val isCurrent = currentTrack?.id == track.id
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (isCurrent) colors.primaryContainer else colors.cardSurfaceBottom)
                    .border(
                      width = 1.dp,
                      color = if (isCurrent) colors.primary else colors.border.copy(alpha = 0.5f),
                      shape = RoundedCornerShape(14.dp),
                    )
                    .clickable { mediaPlayer.playTrack(track.id) }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  Icon(
                    imageVector = if (isCurrent && state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.MusicNote,
                    contentDescription = null,
                    tint = if (isCurrent) colors.primary else colors.textMuted,
                    modifier = Modifier.size(22.dp),
                  )
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = track.title,
                      style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                      color = if (isCurrent) colors.primary else colors.textPrimary,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                      text = "${track.artist} • ${track.folder}",
                      style = MaterialTheme.typography.bodySmall,
                      color = colors.textMuted,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                  Text(
                    text = MediaQueueEngine.formatTrackTime(track.durationMs),
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textMuted,
                  )
                }
              }

              if (visibleTracks.isEmpty() && !state.isScanning) {
                item {
                  Row(
                    modifier = Modifier
                      .fillMaxWidth()
                      .padding(16.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.Refresh,
                      contentDescription = null,
                      tint = colors.textMuted,
                      modifier = Modifier.size(18.dp),
                    )
                    Text(
                      text = "  Copy MP3 files to your device or USB drive and tap Rescan.",
                      style = MaterialTheme.typography.bodySmall,
                      color = colors.textMuted,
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
}
