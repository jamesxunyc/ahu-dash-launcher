package com.drivedash.launcher.feature.extensions

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.drivedash.launcher.core.contracts.DashboardContext
import com.drivedash.launcher.core.contracts.DockExtension
import com.drivedash.launcher.core.contracts.ModuleCategory
import com.drivedash.launcher.core.designsystem.CockpitPillButton
import com.drivedash.launcher.core.designsystem.DriveDashTheme
import com.drivedash.launcher.core.designsystem.MetricTile
import com.drivedash.launcher.core.designsystem.StatusChip

/**
 * Future Local MP3 / USB audio player dock extension stub.
 * Wire a concrete [LocalMediaPlayerContract] implementation into this panel when ready.
 */
class Mp3PlayerDockExtension : DockExtension {
  override val id: String = "ext_mp3"
  override val title: String = "MP3 Player"
  override val subtitle: String = "Local & USB music library (LocalMediaPlayerContract)"
  override val category: ModuleCategory = ModuleCategory.MEDIA
  override val isStub: Boolean = true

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
    FutureExtensionPanel(
      icon = Icons.Rounded.LibraryMusic,
      title = "MP3 Audio Player",
      contractName = "LocalMediaPlayerContract",
      description = "Ready to connect an AndroidX Media3 / ExoPlayer backend for local MP3 folders, USB drives, album art, and steering-wheel media controls.",
      previewMetrics = listOf(
        "SOURCE" to "Local / USB",
        "STATE" to "Ready",
        "AUDIO" to "Offline MP3",
      ),
      onClose = onClose,
      modifier = modifier,
    )
  }
}

/**
 * Future FM / AM / DAB radio tuner dock extension stub.
 * Wire a concrete [RadioTunerContract] implementation into this panel when ready.
 */
class RadioDockExtension : DockExtension {
  override val id: String = "ext_radio"
  override val title: String = "Radio"
  override val subtitle: String = "FM / AM / DAB head unit tuner (RadioTunerContract)"
  override val category: ModuleCategory = ModuleCategory.MEDIA
  override val isStub: Boolean = true

  @Composable
  override fun IconContent(modifier: Modifier) {
    Icon(
      imageVector = Icons.Rounded.Radio,
      contentDescription = title,
      modifier = modifier,
    )
  }

  @Composable
  override fun PanelContent(context: DashboardContext, onClose: () -> Unit, modifier: Modifier) {
    FutureExtensionPanel(
      icon = Icons.Rounded.Radio,
      title = "Radio Tuner",
      contractName = "RadioTunerContract",
      description = "Ready to integrate head unit FM/AM/DAB tuner hardware APIs with seek controls, RDS station metadata, and favorite preset slots.",
      previewMetrics = listOf(
        "BAND" to "FM / AM",
        "PRESETS" to "6 Slots",
        "RDS" to "Supported",
      ),
      onClose = onClose,
      modifier = modifier,
    )
  }
}

/**
 * Future Bluetooth HFP hands-free phone dock extension stub.
 * Wire a concrete [HandsFreePhoneContract] implementation into this panel when ready.
 */
class PhoneDockExtension : DockExtension {
  override val id: String = "ext_phone"
  override val title: String = "Phone"
  override val subtitle: String = "Bluetooth HFP hands-free calls (HandsFreePhoneContract)"
  override val category: ModuleCategory = ModuleCategory.COMMUNICATION
  override val isStub: Boolean = true

  @Composable
  override fun IconContent(modifier: Modifier) {
    Icon(
      imageVector = Icons.Rounded.Call,
      contentDescription = title,
      modifier = modifier,
    )
  }

  @Composable
  override fun PanelContent(context: DashboardContext, onClose: () -> Unit, modifier: Modifier) {
    FutureExtensionPanel(
      icon = Icons.Rounded.Call,
      title = "Hands-Free Phone",
      contractName = "HandsFreePhoneContract",
      description = "Ready to connect Bluetooth HFP call controls, large driver-safe dial pad, recent calls, and quick-dial favorites.",
      previewMetrics = listOf(
        "PROFILE" to "BT HFP",
        "STATUS" to "Standby",
        "SAFETY" to "Hands-Free",
      ),
      onClose = onClose,
      modifier = modifier,
    )
  }
}

@Composable
private fun FutureExtensionPanel(
  icon: ImageVector,
  title: String,
  contractName: String,
  description: String,
  previewMetrics: List<Pair<String, String>>,
  onClose: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = DriveDashTheme.colors
  Column(
    modifier = modifier
      .clip(RoundedCornerShape(24.dp))
      .background(
        brush = Brush.verticalGradient(
          colors = listOf(colors.cardSurface, colors.cardSurfaceBottom),
        ),
        shape = RoundedCornerShape(24.dp),
      )
      .border(
        width = 1.dp,
        brush = Brush.verticalGradient(
          colors = listOf(colors.borderHighlight, colors.border),
        ),
        shape = RoundedCornerShape(24.dp),
      )
      .padding(24.dp),
    verticalArrangement = Arrangement.spacedBy(18.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        Box(
          modifier = Modifier
            .size(56.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(colors.primaryContainer),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = icon,
            contentDescription = title,
            tint = colors.primary,
            modifier = Modifier.size(30.dp),
          )
        }
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
            color = colors.textPrimary,
          )
          StatusChip(text = "EXTENSION STUB", color = colors.secondary)
        }
      }
      CockpitPillButton(text = "Close", selected = false, onClick = onClose)
    }

    Text(
      text = description,
      style = MaterialTheme.typography.bodyMedium,
      color = colors.textSecondary,
    )

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      previewMetrics.forEach { (label, value) ->
        MetricTile(
          label = label,
          value = value,
          modifier = Modifier.weight(1f),
        )
      }
    }

    Spacer(modifier = Modifier.height(4.dp))

    Box(
      modifier = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(14.dp))
        .background(colors.elevatedSurface)
        .border(1.dp, colors.border.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
        .padding(14.dp),
    ) {
      Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
          text = "DEVELOPER CONTRACT",
          style = MaterialTheme.typography.labelMedium,
          color = colors.primary,
        )
        Text(
          text = "Implement com.drivedash.launcher.core.contracts.$contractName and register it in DriveDashContainer.",
          style = MaterialTheme.typography.bodySmall,
          color = colors.textSecondary,
        )
      }
    }
  }
}
