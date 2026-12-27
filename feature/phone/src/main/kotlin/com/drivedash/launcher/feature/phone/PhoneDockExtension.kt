package com.drivedash.launcher.feature.phone

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.drivedash.launcher.core.contracts.CallState
import com.drivedash.launcher.core.contracts.DashboardContext
import com.drivedash.launcher.core.contracts.DockExtension
import com.drivedash.launcher.core.contracts.HandsFreePhoneContract
import com.drivedash.launcher.core.contracts.ModuleCategory
import com.drivedash.launcher.core.designsystem.CockpitPillButton
import com.drivedash.launcher.core.designsystem.DriveDashTheme
import com.drivedash.launcher.core.designsystem.StatusChip
import com.drivedash.launcher.core.designsystem.tabular

class PhoneDockExtension(
  private val phoneController: HandsFreePhoneContract,
) : DockExtension {
  override val id: String = "ext_phone"
  override val title: String = "Phone"
  override val subtitle: String = "Bluetooth HFP hands-free dialer, favorites & recent calls"
  override val category: ModuleCategory = ModuleCategory.COMMUNICATION
  override val isStub: Boolean = false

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
    val colors = DriveDashTheme.colors
    val strings = DriveDashTheme.strings
    val state by phoneController.phoneState.collectAsState()
    var dialInput by remember { mutableStateOf("") }
    var showRecents by remember { mutableStateOf(false) }
    var addingFavorite by remember { mutableStateOf(false) }
    var favName by remember { mutableStateOf("") }
    var favNumber by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
      phoneController.refreshState()
    }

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
            imageVector = Icons.Rounded.Call,
            contentDescription = null,
            tint = if (state.isConnected) colors.success else colors.primary,
            modifier = Modifier.size(30.dp),
          )
          Column {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Text(
                text = strings.phonePanelTitle,
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                color = colors.textPrimary,
              )
              StatusChip(
                text = when {
                  state.callState == CallState.RINGING -> strings.phoneIncoming
                  state.callState == CallState.ACTIVE -> strings.phoneOnCall
                  state.isConnected -> strings.phoneBtConnected
                  else -> strings.phoneStandby
                },
                color = when {
                  state.callState == CallState.RINGING -> colors.warning
                  state.callState == CallState.ACTIVE || state.isConnected -> colors.success
                  else -> colors.textMuted
                },
              )
            }
            Text(
              text = state.deviceName?.let { "Bluetooth HFP: $it" }
                ?: state.statusMessage
                ?: strings.phonePairHint,
              style = MaterialTheme.typography.bodySmall,
              color = colors.textMuted,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
        CockpitPillButton(text = strings.close, selected = false, onClick = onClose)
      }

      Row(
        modifier = Modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        // Left pane: Dialer OR Active Call screen
        Column(
          modifier = Modifier
            .weight(0.95f)
            .fillMaxHeight()
            .clip(RoundedCornerShape(18.dp))
            .background(colors.elevatedSurface.copy(alpha = 0.72f))
            .border(1.dp, colors.borderHighlight.copy(alpha = 0.4f), RoundedCornerShape(18.dp))
            .padding(14.dp),
          verticalArrangement = Arrangement.SpaceBetween,
        ) {
          if (state.callState != CallState.IDLE) {
            Column(
              modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
              verticalArrangement = Arrangement.SpaceBetween,
              horizontalAlignment = Alignment.CenterHorizontally,
            ) {
              Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                StatusChip(
                  text = state.callState.name,
                  color = if (state.callState == CallState.RINGING) colors.warning else colors.success,
                )
                Text(
                  text = state.remoteDisplayName ?: state.remoteNumber ?: "Call",
                  style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                  color = colors.textPrimary,
                )
                Text(
                  text = PhoneLogic.formatCallDuration(state.callDurationSeconds),
                  style = MaterialTheme.typography.displayMedium.copy(fontSize = 42.sp).tabular(),
                  color = colors.primary,
                )
              }

              Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                CockpitPillButton(
                  text = if (state.isMuted) strings.muted else strings.mute,
                  selected = state.isMuted,
                  accentColor = colors.warning,
                  onClick = { phoneController.toggleMute() },
                  modifier = Modifier.weight(1f),
                )
                CockpitPillButton(
                  text = if (state.isSpeakerOn) strings.phoneSpeakerOn else strings.phoneSpeaker,
                  selected = state.isSpeakerOn,
                  onClick = { phoneController.toggleSpeaker() },
                  modifier = Modifier.weight(1f),
                )
              }

              Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                if (state.callState == CallState.RINGING) {
                  CockpitPillButton(
                    text = strings.phoneAnswer,
                    selected = true,
                    accentColor = colors.success,
                    onClick = { phoneController.answerCall() },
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
            // Large driver-safe keypad
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(colors.cardSurfaceBottom)
                .border(1.dp, colors.border, RoundedCornerShape(14.dp))
                .padding(horizontal = 14.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(
                text = dialInput.ifEmpty { strings.phoneEnterNumber },
                style = MaterialTheme.typography.titleMedium.copy(
                  fontSize = 22.sp,
                  fontWeight = FontWeight.Bold,
                ).tabular(),
                color = if (dialInput.isEmpty()) colors.textMuted else colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
              )
              if (dialInput.isNotEmpty()) {
                IconButton(onClick = { dialInput = dialInput.dropLast(1) }) {
                  Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Backspace,
                    contentDescription = "Backspace",
                    tint = colors.textSecondary,
                  )
                }
              }
            }

            val keys = listOf(
              listOf("1", "2", "3"),
              listOf("4", "5", "6"),
              listOf("7", "8", "9"),
              listOf("*", "0", "#"),
            )
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
              keys.forEach { row ->
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  row.forEach { digit ->
                    Box(
                      modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.cardSurfaceBottom)
                        .border(1.dp, colors.border.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
                        .clickable {
                          if (dialInput.length < 24) dialInput += digit
                        },
                      contentAlignment = Alignment.Center,
                    ) {
                      Text(
                        text = digit,
                        style = MaterialTheme.typography.titleMedium.copy(
                          fontSize = 20.sp,
                          fontWeight = FontWeight.Bold,
                        ),
                        color = colors.textPrimary,
                      )
                    }
                  }
                }
              }
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Box(
                modifier = Modifier
                  .weight(1f)
                  .height(50.dp)
                  .clip(RoundedCornerShape(14.dp))
                  .background(if (dialInput.isNotBlank()) colors.success else colors.elevatedSurface)
                  .clickable(enabled = dialInput.isNotBlank()) {
                    phoneController.dial(dialInput)
                  },
                contentAlignment = Alignment.Center,
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.Call,
                    contentDescription = "Call",
                    tint = if (dialInput.isNotBlank()) Color.White else colors.textMuted,
                    modifier = Modifier.size(22.dp),
                  )
                  Text(
                    text = strings.phoneCall,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = if (dialInput.isNotBlank()) Color.White else colors.textMuted,
                  )
                }
              }
              if (dialInput.isNotBlank()) {
                Box(
                  modifier = Modifier
                    .size(50.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(colors.danger.copy(alpha = 0.18f))
                    .border(1.dp, colors.danger.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
                    .clickable { dialInput = "" },
                  contentAlignment = Alignment.Center,
                ) {
                  Icon(
                    imageVector = Icons.Rounded.CallEnd,
                    contentDescription = "Clear",
                    tint = colors.danger,
                    modifier = Modifier.size(22.dp),
                  )
                }
              }
            }
          }
        }

        // Right pane: Favorites / Recents + Permission banner
        Column(
          modifier = Modifier
            .weight(1.05f)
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
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              CockpitPillButton(
                text = strings.phoneFavorites,
                selected = !showRecents,
                onClick = { showRecents = false },
              )
              CockpitPillButton(
                text = strings.phoneRecents,
                selected = showRecents,
                onClick = { showRecents = true },
              )
            }
            if (!showRecents) {
              CockpitPillButton(
                text = if (addingFavorite) strings.cancel else strings.phoneAdd,
                selected = addingFavorite,
                onClick = { addingFavorite = !addingFavorite },
              )
            }
          }

          if (!state.hasPhonePermissions) {
            CockpitPillButton(
              text = strings.phoneGrantPerms,
              selected = true,
              accentColor = colors.warning,
              onClick = context.actions.onRequestPhonePermissions,
              modifier = Modifier.fillMaxWidth(),
            )
          }

          if (!showRecents && addingFavorite) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
              OutlinedTextField(
                value = favName,
                onValueChange = { favName = it },
                label = { Text(strings.radioName) },
                singleLine = true,
                colors = textFieldColors,
                modifier = Modifier.weight(1f),
              )
              OutlinedTextField(
                value = favNumber,
                onValueChange = { favNumber = it },
                label = { Text(strings.phoneNumber) },
                singleLine = true,
                colors = textFieldColors,
                modifier = Modifier.weight(1.1f),
              )
              CockpitPillButton(
                text = strings.save,
                selected = true,
                accentColor = colors.success,
                onClick = {
                  if (favName.isNotBlank() && favNumber.isNotBlank()) {
                    phoneController.addFavorite(favName, favNumber)
                    favName = ""
                    favNumber = ""
                    addingFavorite = false
                  }
                },
              )
            }
          }

          LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            if (!showRecents) {
              items(state.favorites, key = { it.id }) { contact ->
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(colors.cardSurfaceBottom)
                    .border(1.dp, colors.border.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
                    .clickable { phoneController.dial(contact.number) }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.Call,
                    contentDescription = null,
                    tint = colors.success,
                    modifier = Modifier.size(22.dp),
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
                      style = MaterialTheme.typography.bodySmall,
                      color = colors.textMuted,
                    )
                  }
                  IconButton(
                    onClick = { phoneController.removeFavorite(contact.id) },
                    modifier = Modifier.size(34.dp),
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.Delete,
                      contentDescription = "Remove favorite",
                      tint = colors.textMuted,
                      modifier = Modifier.size(18.dp),
                    )
                  }
                }
              }
              if (state.favorites.isEmpty()) {
                item {
                  Text(
                    text = strings.phoneNoFavorites,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textMuted,
                    modifier = Modifier.padding(12.dp),
                  )
                }
              }
            } else {
              items(state.recentCalls, key = { it.id }) { call ->
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(colors.cardSurfaceBottom)
                    .border(1.dp, colors.border.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
                    .clickable { phoneController.dial(call.number) }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.Call,
                    contentDescription = null,
                    tint = if (call.typeLabel == "Missed") colors.danger else colors.primary,
                    modifier = Modifier.size(22.dp),
                  )
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = call.displayName,
                      style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                      color = colors.textPrimary,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                      text = "${call.typeLabel} • ${call.number}",
                      style = MaterialTheme.typography.bodySmall,
                      color = colors.textMuted,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                }
              }
              if (state.recentCalls.isEmpty()) {
                item {
                  Text(
                    text = if (state.hasPhonePermissions) {
                      strings.phoneNoRecents
                    } else {
                      strings.phoneNoRecentsPerm
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textMuted,
                    modifier = Modifier.padding(12.dp),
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
