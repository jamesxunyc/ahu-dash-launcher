package com.drivedash.launcher.feature.phone

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.drivedash.launcher.core.contracts.CallState
import com.drivedash.launcher.core.contracts.DashboardContext
import com.drivedash.launcher.core.contracts.DashboardModule
import com.drivedash.launcher.core.contracts.HandsFreePhoneContract
import com.drivedash.launcher.core.contracts.ModuleCategory
import com.drivedash.launcher.core.contracts.WidgetSlot
import com.drivedash.launcher.core.designsystem.CockpitCard
import com.drivedash.launcher.core.designsystem.CockpitPillButton
import com.drivedash.launcher.core.designsystem.DriveDashTheme
import com.drivedash.launcher.core.designsystem.tabular

/**
 * Compact dashboard quick-dial card showing live Bluetooth call controls when a call is active
 * or up to 4 one-tap Favorite contact buttons when idle.
 */
class PhoneQuickDialModule(
  private val phoneController: HandsFreePhoneContract,
  private val extensionId: String = "ext_phone",
) : DashboardModule {
  override val id: String = "phone_quick_dial"
  override val title: String = "Phone"
  override val subtitle: String = "One-tap favorite contacts & active Bluetooth call controls"
  override val category: ModuleCategory = ModuleCategory.COMMUNICATION
  override val preferredSlot: WidgetSlot = WidgetSlot.SECONDARY_GRID
  override val defaultOrder: Int = 38
  override val enabledByDefault: Boolean = false

  @Composable
  override fun Content(context: DashboardContext, modifier: Modifier) {
    val colors = DriveDashTheme.colors
    val strings = DriveDashTheme.strings
    val state by phoneController.phoneState.collectAsState()

    val (badgeText, badgeColor) = when {
      state.callState == CallState.RINGING -> strings.phoneIncoming to colors.warning
      state.callState == CallState.ACTIVE -> strings.phoneOnCall to colors.success
      state.isConnected -> strings.phoneBtConnected to colors.success
      else -> strings.phoneStandby to colors.textMuted
    }

    CockpitCard(
      title = strings.phoneQuickDialTitle,
      badgeText = badgeText,
      badgeColor = badgeColor,
      headerIcon = Icons.Rounded.Call,
      accentTint = badgeColor,
      headerTrailing = {
        CockpitPillButton(
          text = strings.phoneDialer,
          selected = false,
          onClick = { context.actions.onOpenExtension(extensionId) },
        )
      },
      modifier = modifier,
    ) {
      if (state.callState != CallState.IDLE) {
        Column(
          modifier = Modifier.fillMaxSize(),
          verticalArrangement = Arrangement.SpaceBetween,
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
              text = state.remoteDisplayName ?: state.remoteNumber ?: strings.phoneCall,
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
              color = colors.textPrimary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = PhoneLogic.formatCallDuration(state.callDurationSeconds),
              style = MaterialTheme.typography.headlineMedium.copy(fontSize = 28.sp).tabular(),
              color = colors.primary,
            )
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            if (state.callState == CallState.RINGING) {
              CockpitPillButton(
                text = strings.phoneAnswer,
                selected = true,
                accentColor = colors.success,
                onClick = { phoneController.answerCall() },
                modifier = Modifier.weight(1f),
              )
            } else {
              CockpitPillButton(
                text = if (state.isMuted) strings.muted else strings.mute,
                selected = state.isMuted,
                accentColor = colors.warning,
                onClick = { phoneController.toggleMute() },
                modifier = Modifier.weight(1f),
              )
            }
            CockpitPillButton(
              text = strings.phoneHangUp,
              selected = true,
              accentColor = colors.danger,
              onClick = { phoneController.hangUp() },
              modifier = Modifier.weight(1f),
            )
          }
        }
      } else {
        val favorites = state.favorites.take(4)
        if (favorites.isEmpty()) {
          Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            Text(
              text = strings.phoneQuickDialEmpty,
              style = MaterialTheme.typography.bodySmall,
              color = colors.textMuted,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            CockpitPillButton(
              text = strings.phoneAddFavorites,
              selected = true,
              accentColor = colors.success,
              onClick = { context.actions.onOpenExtension(extensionId) },
              modifier = Modifier.padding(top = 10.dp),
            )
          }
        } else {
          Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            val rows = favorites.chunked(2)
            rows.forEach { rowItems ->
              Row(
                modifier = Modifier
                  .weight(1f)
                  .fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                rowItems.forEach { contact ->
                  Row(
                    modifier = Modifier
                      .weight(1f)
                      .fillMaxHeight()
                      .clip(RoundedCornerShape(14.dp))
                      .background(colors.elevatedSurface.copy(alpha = if (colors.isDark) 0.85f else 0.96f))
                      .border(1.dp, colors.border.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
                      .clickable { phoneController.dial(contact.number) }
                      .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.Call,
                      contentDescription = null,
                      tint = colors.success,
                      modifier = Modifier.size(18.dp),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                      Text(
                        text = contact.name,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                      Text(
                        text = contact.number,
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                        color = colors.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                    }
                  }
                }
                if (rowItems.size == 1) {
                  Column(modifier = Modifier.weight(1f)) {}
                }
              }
            }
          }
        }
      }
    }
  }
}
