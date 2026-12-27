package com.drivedash.launcher.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Podcasts
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import com.drivedash.launcher.core.contracts.CustomDockButton
import com.drivedash.launcher.core.contracts.DockButtonIcon
import com.drivedash.launcher.core.contracts.DockButtonSize
import com.drivedash.launcher.core.contracts.DockLabelSize
import com.drivedash.launcher.core.contracts.DockSizing
import com.drivedash.launcher.core.data.InstalledApp
import com.drivedash.launcher.core.designsystem.CockpitPillButton
import com.drivedash.launcher.core.designsystem.DriveDashTheme
import com.drivedash.launcher.core.designsystem.StatusChip

/**
 * Maps a [DockButtonIcon] style to a Material vector icon, or `null` when
 * [DockButtonIcon.APP_ICON] should display the target app's real launcher icon.
 */
fun dockIconVector(iconStyle: DockButtonIcon): ImageVector? = when (iconStyle) {
  DockButtonIcon.APP_ICON -> null
  DockButtonIcon.MUSIC -> Icons.Rounded.MusicNote
  DockButtonIcon.RADIO -> Icons.Rounded.Radio
  DockButtonIcon.PHONE -> Icons.Rounded.Call
  DockButtonIcon.CAR -> Icons.Rounded.DirectionsCar
  DockButtonIcon.CAMERA -> Icons.Rounded.PhotoCamera
  DockButtonIcon.CHAT -> Icons.Rounded.ChatBubble
  DockButtonIcon.PODCAST -> Icons.Rounded.Podcasts
  DockButtonIcon.STAR -> Icons.Rounded.Star
  DockButtonIcon.BOLT -> Icons.Rounded.Bolt
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DockButtonEditorOverlay(
  existingButton: CustomDockButton?,
  existingIndex: Int,
  totalButtons: Int,
  installedApps: List<InstalledApp>,
  dockButtonSize: DockButtonSize,
  showDockLabels: Boolean,
  dockLabelSize: DockLabelSize,
  onSave: (editingId: String?, packageName: String, customLabel: String, iconStyle: DockButtonIcon) -> Unit,
  onDelete: (buttonId: String) -> Unit,
  onMove: (buttonId: String, delta: Int) -> Unit,
  onClose: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = DriveDashTheme.colors
  val strings = DriveDashTheme.strings
  val isEditing = existingButton != null

  var searchQuery by remember { mutableStateOf("") }
  var selectedPackage by remember(existingButton) {
    mutableStateOf(existingButton?.packageName ?: "")
  }
  var customLabel by remember(existingButton) {
    mutableStateOf(existingButton?.customLabel ?: "")
  }
  var labelManuallyEdited by remember(existingButton) {
    mutableStateOf(existingButton != null)
  }
  var iconStyle by remember(existingButton) {
    mutableStateOf(existingButton?.iconStyle ?: DockButtonIcon.APP_ICON)
  }

  val filteredApps = remember(installedApps, searchQuery) {
    val q = searchQuery.trim().lowercase()
    if (q.isEmpty()) {
      installedApps
    } else {
      installedApps.filter {
        it.label.lowercase().contains(q) || it.packageName.lowercase().contains(q)
      }
    }
  }
  val selectedApp = remember(installedApps, selectedPackage) {
    installedApps.firstOrNull { it.packageName == selectedPackage.trim() }
  }
  val previewLabel = customLabel.trim()
    .ifEmpty { selectedApp?.label ?: selectedPackage.substringAfterLast('.').ifEmpty { "App" } }
  val canSave = selectedPackage.trim().isNotEmpty()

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
    // Header
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Column {
        Text(
          text = if (isEditing) strings.dockEditorEditTitle else strings.dockEditorAddTitle,
          style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
          color = colors.textPrimary,
        )
        Text(
          text = strings.dockEditorSubtitle,
          style = MaterialTheme.typography.bodySmall,
          color = colors.textMuted,
        )
      }
      Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        CockpitPillButton(text = strings.cancel, selected = false, onClick = onClose)
        CockpitPillButton(
          text = if (isEditing) strings.dockEditorSaveChanges else strings.dockEditorAddToDock,
          selected = canSave,
          accentColor = if (canSave) colors.success else colors.textMuted,
          onClick = {
            if (canSave) {
              onSave(existingButton?.id, selectedPackage.trim(), previewLabel, iconStyle)
            }
          },
        )
      }
    }

    Row(
      modifier = Modifier.fillMaxSize(),
      horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      // Left Pane: Choose Target App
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
        Text(
          text = strings.dockEditorStep1,
          style = MaterialTheme.typography.labelLarge,
          color = colors.primary,
        )

        OutlinedTextField(
          value = searchQuery,
          onValueChange = { searchQuery = it },
          label = { Text(strings.dockEditorSearchHint) },
          leadingIcon = {
            Icon(
              imageVector = Icons.Rounded.Search,
              contentDescription = null,
              tint = colors.textMuted,
            )
          },
          singleLine = true,
          colors = textFieldColors,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth(),
        )

        LazyColumn(
          modifier = Modifier
            .weight(1f)
            .fillMaxWidth(),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          items(filteredApps, key = { it.packageName }) { app ->
            val isSelected = selectedPackage.trim() == app.packageName
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(
                  if (isSelected) colors.primaryContainer else colors.cardSurfaceBottom.copy(alpha = 0.8f),
                )
                .border(
                  width = 1.dp,
                  color = if (isSelected) colors.primary else colors.border.copy(alpha = 0.5f),
                  shape = RoundedCornerShape(14.dp),
                )
                .clickable {
                  selectedPackage = app.packageName
                  if (!labelManuallyEdited || customLabel.isBlank()) {
                    customLabel = app.label.take(12)
                  }
                }
                .padding(horizontal = 12.dp, vertical = 9.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              AppIconImage(
                drawable = app.icon,
                label = app.label,
                modifier = Modifier.size(38.dp),
              )
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = app.label,
                  style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                  color = colors.textPrimary,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Text(
                  text = app.packageName,
                  style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                  color = colors.textMuted,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
              if (isSelected) {
                Icon(
                  imageVector = Icons.Rounded.Check,
                  contentDescription = "Selected",
                  tint = colors.primary,
                  modifier = Modifier.size(20.dp),
                )
              }
            }
          }

          if (filteredApps.isEmpty()) {
            item {
              Text(
                text = strings.dockEditorNoMatching,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textMuted,
                modifier = Modifier.padding(12.dp),
              )
            }
          }
        }

        OutlinedTextField(
          value = selectedPackage,
          onValueChange = { selectedPackage = it },
          label = { Text(strings.dockEditorCustomPkgLabel) },
          placeholder = { Text("com.example.myapp") },
          singleLine = true,
          colors = textFieldColors,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth(),
        )
      }

      // Right Pane: Customize Preview, Label, Icon & Manage Order
      Column(
        modifier = Modifier
          .weight(0.95f)
          .fillMaxHeight()
          .verticalScroll(rememberScrollState())
          .clip(RoundedCornerShape(18.dp))
          .background(colors.elevatedSurface.copy(alpha = 0.72f))
          .border(1.dp, colors.borderHighlight.copy(alpha = 0.4f), RoundedCornerShape(18.dp))
          .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Text(
          text = strings.dockEditorStep2,
          style = MaterialTheme.typography.labelLarge,
          color = colors.primary,
        )

        // Live dock tile preview matching exact user dock button & text settings
        val previewWidth = dockButtonSize.buttonWidthDp.dp
        val previewHeight = DockSizing.effectiveButtonHeightDp(dockButtonSize, showDockLabels, dockLabelSize).dp
        val previewIconSize = DockSizing.effectiveIconSizeDp(dockButtonSize, showDockLabels).dp
        val previewFontSp = dockLabelSize.fontSizeSp.sp

        Row(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(colors.dockSurface)
            .border(1.dp, colors.border.copy(alpha = 0.7f), RoundedCornerShape(16.dp))
            .padding(14.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          val previewBg = if (colors.isDark) {
            Brush.verticalGradient(
              colors = listOf(
                lerp(colors.cardSurface, colors.primary, 0.30f),
                lerp(colors.cardSurfaceBottom, colors.primary, 0.18f),
              ),
            )
          } else {
            Brush.verticalGradient(
              colors = listOf(
                lerp(Color.White, colors.primary, 0.14f),
                lerp(Color.White, colors.primary, 0.24f),
              ),
            )
          }
          Box(
            modifier = Modifier
              .size(width = previewWidth, height = previewHeight)
              .shadow(
                elevation = if (colors.isDark) 2.dp else 3.dp,
                shape = RoundedCornerShape(18.dp),
                ambientColor = Color(0xFF0F172A).copy(alpha = if (colors.isDark) 0.5f else 0.30f),
                spotColor = Color(0xFF0F172A).copy(alpha = if (colors.isDark) 0.55f else 0.36f),
              )
              .clip(RoundedCornerShape(18.dp))
              .background(brush = previewBg, shape = RoundedCornerShape(18.dp))
              .border(
                width = if (colors.isDark) 1.5.dp else 1.8.dp,
                color = colors.primary,
                shape = RoundedCornerShape(18.dp),
              ),
            contentAlignment = Alignment.Center,
          ) {
            val vector = dockIconVector(iconStyle)
            Column(
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(3.dp),
              modifier = Modifier.padding(horizontal = 4.dp),
            ) {
              if (vector != null) {
                Icon(
                  imageVector = vector,
                  contentDescription = previewLabel,
                  tint = colors.primary,
                  modifier = Modifier.size(previewIconSize),
                )
              } else {
                AppIconImage(
                  drawable = selectedApp?.icon,
                  label = previewLabel,
                  modifier = Modifier.size(previewIconSize),
                )
              }
              if (showDockLabels) {
                Text(
                  text = previewLabel,
                  style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = previewFontSp,
                    lineHeight = previewFontSp * 1.1f,
                  ),
                  color = colors.primary,
                  maxLines = 1,
                  softWrap = false,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
          }

          Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            StatusChip(text = strings.dockEditorPreviewBadge, color = colors.primary)
            Text(
              text = if (selectedPackage.isBlank()) strings.dockEditorSelectAppPrompt else selectedPackage.trim(),
              style = MaterialTheme.typography.bodySmall,
              color = colors.textSecondary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = strings.dockEditorTip,
              style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
              color = colors.textMuted,
            )
          }
        }

        OutlinedTextField(
          value = customLabel,
          onValueChange = {
            customLabel = it.take(14)
            labelManuallyEdited = true
          },
          label = { Text(strings.dockEditorButtonLabel) },
          placeholder = { Text(strings.dockEditorLabelPlaceholder) },
          singleLine = true,
          colors = textFieldColors,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth(),
        )

        Text(
          text = strings.dockEditorIconStyle,
          style = MaterialTheme.typography.bodyMedium,
          color = colors.textSecondary,
        )

        FlowRow(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          DockButtonIcon.entries.forEach { option ->
            val selected = iconStyle == option
            val icon = dockIconVector(option)
            Row(
              modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(if (selected) colors.primary.copy(alpha = 0.2f) else colors.cardSurfaceBottom)
                .border(
                  width = 1.dp,
                  color = if (selected) colors.primary else colors.border.copy(alpha = 0.6f),
                  shape = RoundedCornerShape(12.dp),
                )
                .clickable { iconStyle = option }
                .padding(horizontal = 10.dp, vertical = 8.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              if (icon != null) {
                Icon(
                  imageVector = icon,
                  contentDescription = strings.dockButtonIconLabel(option),
                  tint = if (selected) colors.primary else colors.textSecondary,
                  modifier = Modifier.size(18.dp),
                )
              } else {
                AppIconImage(
                  drawable = selectedApp?.icon,
                  label = previewLabel,
                  modifier = Modifier.size(18.dp),
                )
              }
              Text(
                text = strings.dockButtonIconLabel(option),
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) colors.primary else colors.textSecondary,
              )
            }
          }
        }

        if (existingButton != null) {
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = strings.dockEditorPositionRemoval,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textSecondary,
          )
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            CockpitPillButton(
              text = strings.dockEditorMoveUp,
              selected = false,
              onClick = {
                if (existingIndex > 0) onMove(existingButton.id, -1)
              },
              modifier = Modifier.weight(1f),
            )
            CockpitPillButton(
              text = strings.dockEditorMoveDown,
              selected = false,
              onClick = {
                if (existingIndex < totalButtons - 1) onMove(existingButton.id, +1)
              },
              modifier = Modifier.weight(1f),
            )
          }
          CockpitPillButton(
            text = strings.dockEditorRemoveButton,
            selected = true,
            accentColor = colors.danger,
            onClick = { onDelete(existingButton.id) },
            modifier = Modifier.fillMaxWidth(),
          )
        }
      }
    }
  }
}
