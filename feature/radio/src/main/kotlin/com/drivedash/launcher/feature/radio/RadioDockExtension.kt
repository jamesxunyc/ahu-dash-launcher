package com.drivedash.launcher.feature.radio

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.drivedash.launcher.core.contracts.DashboardContext
import com.drivedash.launcher.core.contracts.DockExtension
import com.drivedash.launcher.core.contracts.ModuleCategory
import com.drivedash.launcher.core.contracts.RadioBand
import com.drivedash.launcher.core.contracts.RadioTunerContract
import com.drivedash.launcher.core.designsystem.CockpitPillButton
import com.drivedash.launcher.core.designsystem.DriveDashTheme
import com.drivedash.launcher.core.designsystem.StatusChip
import com.drivedash.launcher.core.designsystem.tabular

class RadioDockExtension(
  private val radioTuner: RadioTunerContract,
) : DockExtension {
  override val id: String = "ext_radio"
  override val title: String = "Radio"
  override val subtitle: String = "FM / AM / DAB tuner presets + live internet radio streams"
  override val category: ModuleCategory = ModuleCategory.MEDIA
  override val isStub: Boolean = false

  @Composable
  override fun IconContent(modifier: Modifier) {
    Icon(
      imageVector = Icons.Rounded.Radio,
      contentDescription = title,
      modifier = modifier,
    )
  }

  @OptIn(ExperimentalFoundationApi::class)
  @Composable
  override fun PanelContent(context: DashboardContext, onClose: () -> Unit, modifier: Modifier) {
    val colors = DriveDashTheme.colors
    val strings = DriveDashTheme.strings
    val state by radioTuner.radioState.collectAsState()
    var addingStream by remember { mutableStateOf(false) }
    var newName by remember { mutableStateOf("") }
    var newUrl by remember { mutableStateOf("") }

    val shape = RoundedCornerShape(24.dp)
    val textFieldColors = OutlinedTextFieldDefaults.colors(
      focusedBorderColor = colors.primary,
      unfocusedBorderColor = colors.borderHighlight.copy(alpha = 0.6f),
      focusedTextColor = colors.textPrimary,
      unfocusedTextColor = colors.textPrimary,
      focusedLabelColor = colors.primary,
      unfocusedLabelColor = colors.textMuted,
      cursorColor = colors.primary,
    )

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
      // Header + band pills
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
            imageVector = Icons.Rounded.Radio,
            contentDescription = null,
            tint = colors.secondary,
            modifier = Modifier.size(30.dp),
          )
          Text(
            text = strings.radioPanelTitle,
            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
            color = colors.textPrimary,
          )
          if (state.band == RadioBand.STREAM && state.isPlayingStream) {
            StatusChip(text = strings.live, color = colors.success)
          } else if (state.band == RadioBand.STREAM && state.isBuffering) {
            StatusChip(text = strings.radioBuffering, color = colors.warning)
          }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          RadioBand.entries.forEach { band ->
            CockpitPillButton(
              text = band.name,
              selected = state.band == band,
              accentColor = colors.secondary,
              onClick = { radioTuner.setBand(band) },
            )
          }
          CockpitPillButton(text = strings.close, selected = false, onClick = onClose)
        }
      }

      if (state.band != RadioBand.STREAM) {
        // FM / AM / DAB hardware/MCU tuner view
        Column(
          modifier = Modifier
            .weight(1f)
            .fillMaxWidth(),
          verticalArrangement = Arrangement.SpaceBetween,
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(20.dp))
              .background(colors.elevatedSurface.copy(alpha = 0.78f))
              .border(1.dp, colors.borderHighlight.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
              .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Row(
              verticalAlignment = Alignment.Bottom,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Text(
                text = RadioFrequencyLogic.formatFrequency(state.band, state.frequencyKhz),
                style = MaterialTheme.typography.displayLarge.copy(
                  fontSize = 68.sp,
                  fontWeight = FontWeight.Bold,
                ).tabular(),
                color = colors.textPrimary,
              )
              Text(
                text = RadioFrequencyLogic.unitLabel(state.band),
                style = MaterialTheme.typography.headlineMedium,
                color = colors.secondary,
                modifier = Modifier.padding(bottom = 12.dp),
              )
            }

            // Horizontal frequency scale dial
            val spec = RadioFrequencyLogic.specFor(state.band)
            val fraction = ((state.frequencyKhz - spec.minKhz).toFloat() / (spec.maxKhz - spec.minKhz).coerceAtLeast(1)).coerceIn(0f, 1f)
            Canvas(
              modifier = Modifier
                .fillMaxWidth()
                .height(42.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(colors.cardSurfaceBottom),
            ) {
              val tickCount = 40
              for (i in 0..tickCount) {
                val x = size.width * (i.toFloat() / tickCount)
                val isMajor = i % 5 == 0
                val h = if (isMajor) size.height * 0.55f else size.height * 0.3f
                drawLine(
                  color = if (isMajor) colors.textMuted else colors.border,
                  start = Offset(x, size.height - h),
                  end = Offset(x, size.height),
                  strokeWidth = if (isMajor) 3f else 1.5f,
                  cap = StrokeCap.Round,
                )
              }
              val needleX = size.width * fraction
              drawLine(
                color = colors.secondary,
                start = Offset(needleX, 0f),
                end = Offset(needleX, size.height),
                strokeWidth = 6f,
                cap = StrokeCap.Round,
              )
            }

            Text(
              text = state.rdsText,
              style = MaterialTheme.typography.bodySmall,
              color = colors.textMuted,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              CockpitPillButton(
                text = strings.radioSeek,
                selected = false,
                onClick = { radioTuner.seekDown() },
                modifier = Modifier.weight(1f),
              )
              CockpitPillButton(
                text = strings.radioStepDown,
                selected = false,
                onClick = { radioTuner.stepDown() },
                modifier = Modifier.weight(1f),
              )
              CockpitPillButton(
                text = if (state.isMuted) strings.muted else strings.mute,
                selected = state.isMuted,
                accentColor = colors.danger,
                onClick = { radioTuner.toggleMute() },
                modifier = Modifier.weight(1f),
              )
              CockpitPillButton(
                text = strings.radioStepUp,
                selected = false,
                onClick = { radioTuner.stepUp() },
                modifier = Modifier.weight(1f),
              )
              CockpitPillButton(
                text = strings.radioSeek,
                selected = false,
                onClick = { radioTuner.seekUp() },
                modifier = Modifier.weight(1f),
              )
            }
          }

          // 6 Presets (tap to tune, long-press to save current frequency)
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            val presets = state.presetsKhz.take(6)
            presets.forEachIndexed { index, freqKhz ->
              val isActive = freqKhz == state.frequencyKhz
              Column(
                modifier = Modifier
                  .weight(1f)
                  .clip(RoundedCornerShape(16.dp))
                  .background(if (isActive) colors.primaryContainer else colors.elevatedSurface)
                  .border(
                    width = if (isActive) 1.5.dp else 1.dp,
                    color = if (isActive) colors.secondary else colors.border,
                    shape = RoundedCornerShape(16.dp),
                  )
                  .combinedClickable(
                    onClick = { radioTuner.selectPreset(index) },
                    onLongClick = { radioTuner.savePreset(index) },
                  )
                  .padding(vertical = 12.dp, horizontal = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp),
              ) {
                Text(
                  text = "P${index + 1}",
                  style = MaterialTheme.typography.labelMedium,
                  color = colors.textMuted,
                )
                Text(
                  text = RadioFrequencyLogic.formatFrequency(state.band, freqKhz),
                  style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold).tabular(),
                  color = if (isActive) colors.secondary else colors.textPrimary,
                )
              }
            }
          }
        }
      } else {
        // Live Internet Radio Stream view
        Row(
          modifier = Modifier.fillMaxSize(),
          horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
          Column(
            modifier = Modifier
              .weight(0.85f)
              .fillMaxHeight()
              .clip(RoundedCornerShape(18.dp))
              .background(colors.elevatedSurface.copy(alpha = 0.72f))
              .border(1.dp, colors.borderHighlight.copy(alpha = 0.4f), RoundedCornerShape(18.dp))
              .padding(18.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            Column(
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              if (state.isBuffering) {
                CircularProgressIndicator(color = colors.secondary, modifier = Modifier.size(36.dp))
              } else {
                Icon(
                  imageVector = Icons.Rounded.Radio,
                  contentDescription = null,
                  tint = if (state.isPlayingStream) colors.success else colors.secondary,
                  modifier = Modifier.size(48.dp),
                )
              }
              Text(
                text = state.stationName.ifBlank { strings.radioInternetRadio },
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                color = colors.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text = state.errorMessage ?: state.rdsText,
                style = MaterialTheme.typography.bodySmall,
                color = if (state.errorMessage != null) colors.warning else colors.textMuted,
              )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
              CockpitPillButton(
                text = if (state.isPlayingStream || state.isBuffering) strings.stop else strings.play,
                selected = state.isPlayingStream,
                accentColor = if (state.isPlayingStream) colors.danger else colors.success,
                onClick = {
                  if (state.isPlayingStream || state.isBuffering) {
                    radioTuner.stopStream()
                  } else {
                    val target = state.activeStreamId ?: state.streamStations.firstOrNull()?.id
                    if (target != null) radioTuner.playStream(target)
                  }
                },
                modifier = Modifier.weight(1f),
              )
              CockpitPillButton(
                text = if (state.isMuted) strings.unmute else strings.mute,
                selected = state.isMuted,
                accentColor = colors.warning,
                onClick = { radioTuner.toggleMute() },
                modifier = Modifier.weight(1f),
              )
            }
          }

          Column(
            modifier = Modifier
              .weight(1.15f)
              .fillMaxHeight()
              .clip(RoundedCornerShape(18.dp))
              .background(colors.elevatedSurface.copy(alpha = 0.72f))
              .border(1.dp, colors.borderHighlight.copy(alpha = 0.4f), RoundedCornerShape(18.dp))
              .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = "${strings.radioStations} (${state.streamStations.size})",
                style = MaterialTheme.typography.labelLarge,
                color = colors.secondary,
              )
              CockpitPillButton(
                text = if (addingStream) strings.cancel else strings.radioAddStream,
                selected = addingStream,
                onClick = { addingStream = !addingStream },
              )
            }

            if (addingStream) {
              Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                  value = newName,
                  onValueChange = { newName = it },
                  label = { Text(strings.radioName) },
                  singleLine = true,
                  colors = textFieldColors,
                  modifier = Modifier.weight(0.9f),
                )
                OutlinedTextField(
                  value = newUrl,
                  onValueChange = { newUrl = it },
                  label = { Text(strings.radioStreamUrl) },
                  singleLine = true,
                  colors = textFieldColors,
                  modifier = Modifier.weight(1.3f),
                )
                CockpitPillButton(
                  text = strings.save,
                  selected = true,
                  accentColor = colors.success,
                  onClick = {
                    if (newName.isNotBlank() && newUrl.isNotBlank()) {
                      radioTuner.addCustomStream(newName, newUrl)
                      newName = ""
                      newUrl = ""
                      addingStream = false
                    }
                  },
                )
              }
            }

            LazyColumn(
              modifier = Modifier.weight(1f),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              items(state.streamStations, key = { it.id }) { station ->
                val isActive = state.activeStreamId == station.id && (state.isPlayingStream || state.isBuffering)
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (isActive) colors.primaryContainer else colors.cardSurfaceBottom)
                    .border(
                      width = 1.dp,
                      color = if (isActive) colors.success else colors.border.copy(alpha = 0.5f),
                      shape = RoundedCornerShape(14.dp),
                    )
                    .clickable {
                      if (isActive) radioTuner.stopStream() else radioTuner.playStream(station.id)
                    }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  Icon(
                    imageVector = if (isActive) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    tint = if (isActive) colors.success else colors.secondary,
                    modifier = Modifier.size(24.dp),
                  )
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = station.name,
                      style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                      color = colors.textPrimary,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                      text = station.genre.ifBlank { station.streamUrl },
                      style = MaterialTheme.typography.bodySmall,
                      color = colors.textMuted,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                  IconButton(
                    onClick = { radioTuner.removeCustomStream(station.id) },
                    modifier = Modifier.size(36.dp),
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.Delete,
                      contentDescription = "Remove station",
                      tint = colors.textMuted,
                      modifier = Modifier.size(18.dp),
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
