package com.drivedash.launcher.feature.radio

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.drivedash.launcher.core.contracts.DashboardContext
import com.drivedash.launcher.core.contracts.DashboardModule
import com.drivedash.launcher.core.contracts.ModuleCategory
import com.drivedash.launcher.core.contracts.RadioBand
import com.drivedash.launcher.core.contracts.RadioTunerContract
import com.drivedash.launcher.core.contracts.WidgetSlot
import com.drivedash.launcher.core.designsystem.CockpitCard
import com.drivedash.launcher.core.designsystem.CockpitPillButton
import com.drivedash.launcher.core.designsystem.DriveDashTheme
import com.drivedash.launcher.core.designsystem.tabular

/**
 * Compact dashboard status card showing the current FM/AM/DAB frequency or active
 * internet radio stream along with quick tuning/mute controls.
 */
class RadioNowPlayingModule(
  private val radioTuner: RadioTunerContract,
  private val extensionId: String = "ext_radio",
) : DashboardModule {
  override val id: String = "radio_now_playing"
  override val title: String = "FM / Radio"
  override val subtitle: String = "Live FM/AM/DAB frequency or stream status & quick tuner controls"
  override val category: ModuleCategory = ModuleCategory.MEDIA
  override val preferredSlot: WidgetSlot = WidgetSlot.SECONDARY_GRID
  override val defaultOrder: Int = 36
  override val enabledByDefault: Boolean = false
  override val isStub: Boolean = false

  @Composable
  override fun Content(context: DashboardContext, modifier: Modifier) {
    val colors = DriveDashTheme.colors
    val strings = DriveDashTheme.strings
    val state by radioTuner.radioState.collectAsState()

    val (badgeText, badgeColor) = when {
      state.isMuted -> strings.muted.uppercase() to colors.danger
      state.band == RadioBand.STREAM && state.isPlayingStream -> strings.live to colors.success
      state.band == RadioBand.STREAM && state.isBuffering -> strings.radioBuffering to colors.warning
      else -> state.band.name to colors.secondary
    }

    CockpitCard(
      title = strings.radioCardTitle,
      badgeText = badgeText,
      badgeColor = badgeColor,
      headerIcon = Icons.Rounded.Radio,
      accentTint = colors.secondary,
      headerTrailing = {
        CockpitPillButton(
          text = strings.radioTuner,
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
        if (state.band != RadioBand.STREAM) {
          Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(
              verticalAlignment = Alignment.Bottom,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Text(
                text = RadioFrequencyLogic.formatFrequency(state.band, state.frequencyKhz),
                style = MaterialTheme.typography.displayMedium.copy(
                  fontSize = 40.sp,
                  fontWeight = FontWeight.Bold,
                ).tabular(),
                color = if (state.isMuted) colors.textMuted else colors.textPrimary,
                maxLines = 1,
              )
              Text(
                text = RadioFrequencyLogic.unitLabel(state.band),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = colors.secondary,
                modifier = Modifier.padding(bottom = 6.dp),
              )
            }
            Text(
              text = state.rdsText.ifBlank { "${state.band.name} ${strings.radioTuner}" },
              style = MaterialTheme.typography.bodySmall,
              color = colors.textMuted,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            CockpitPillButton(
              text = "−",
              selected = false,
              onClick = { radioTuner.stepDown() },
              modifier = Modifier.weight(1f),
            )
            CockpitPillButton(
              text = if (state.isMuted) strings.unmute else strings.mute,
              selected = state.isMuted,
              accentColor = colors.danger,
              onClick = { radioTuner.toggleMute() },
              modifier = Modifier.weight(1.3f),
            )
            CockpitPillButton(
              text = "+",
              selected = false,
              onClick = { radioTuner.stepUp() },
              modifier = Modifier.weight(1f),
            )
          }
        } else {
          Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
              text = state.stationName.ifBlank { strings.radioInternetRadio },
              style = MaterialTheme.typography.headlineMedium.copy(
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
              ),
              color = if (state.isMuted) colors.textMuted else colors.textPrimary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = state.errorMessage ?: state.rdsText.ifBlank { strings.radioLiveStream },
              style = MaterialTheme.typography.bodySmall,
              color = if (state.errorMessage != null) colors.warning else colors.textMuted,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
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
              modifier = Modifier.weight(1.2f),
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
      }
    }
  }
}
