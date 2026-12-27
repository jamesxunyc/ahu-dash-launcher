package com.drivedash.launcher.ui

import android.graphics.drawable.Drawable
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import com.drivedash.launcher.core.designsystem.DriveDashTheme

@Composable
fun AppIconImage(
  drawable: Drawable?,
  label: String,
  modifier: Modifier = Modifier,
) {
  val bitmap = remember(drawable) {
    runCatching { drawable?.toBitmap(width = 128, height = 128)?.asImageBitmap() }.getOrNull()
  }
  if (bitmap != null) {
    Image(
      bitmap = bitmap,
      contentDescription = label,
      contentScale = ContentScale.Fit,
      modifier = modifier,
    )
  } else {
    val colors = DriveDashTheme.colors
    Box(
      modifier = modifier
        .clip(RoundedCornerShape(14.dp))
        .background(colors.primaryContainer),
      contentAlignment = Alignment.Center,
    ) {
      Text(
        text = label.take(1).uppercase(),
        style = MaterialTheme.typography.titleMedium,
        color = colors.primary,
      )
    }
  }
}
