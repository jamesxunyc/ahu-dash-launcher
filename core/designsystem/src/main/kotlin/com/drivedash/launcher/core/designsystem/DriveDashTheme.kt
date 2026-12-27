package com.drivedash.launcher.core.designsystem

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.drivedash.launcher.core.contracts.AppLanguage
import com.drivedash.launcher.core.contracts.ThemeMode
import java.util.Locale

@Immutable
data class DriveDashColorPalette(
  val canvas: Color,
  val canvasGlow: Color,
  val dockSurface: Color,
  val cardSurface: Color,
  val cardSurfaceBottom: Color,
  val elevatedSurface: Color,
  val border: Color,
  val borderHighlight: Color,
  val primary: Color,
  val primaryContainer: Color,
  val accentIndigo: Color,
  val secondary: Color,
  val success: Color,
  val warning: Color,
  val danger: Color,
  val textPrimary: Color,
  val textSecondary: Color,
  val textMuted: Color,
  val isDark: Boolean,
)

val DarkCockpitColors = DriveDashColorPalette(
  canvas = Color(0xFF06090F),
  canvasGlow = Color(0xFF0E1A2B),
  dockSurface = Color(0xFF0A0F17),
  cardSurface = Color(0xFF141E2B),
  cardSurfaceBottom = Color(0xFF0D141E),
  elevatedSurface = Color(0xFF1B2738),
  border = Color(0xFF1D2A3B),
  borderHighlight = Color(0xFF324763),
  primary = Color(0xFF38BDF8),
  primaryContainer = Color(0xFF10324A),
  accentIndigo = Color(0xFF818CF8),
  secondary = Color(0xFFF59E0B),
  success = Color(0xFF10B981),
  warning = Color(0xFFF59E0B),
  danger = Color(0xFFF43F5E),
  textPrimary = Color(0xFFF8FAFC),
  textSecondary = Color(0xFFCBD5E1),
  textMuted = Color(0xFF8FA3BA),
  isDark = true,
)

val LightCockpitColors = DriveDashColorPalette(
  canvas = Color(0xFFE8EEF6),
  canvasGlow = Color(0xFFD4E4F7),
  dockSurface = Color(0xFFD2DDEB),
  cardSurface = Color(0xFFFFFFFF),
  cardSurfaceBottom = Color(0xFFF4F7FB),
  elevatedSurface = Color(0xFFE9EFF8),
  border = Color(0xFF9FB0C4),
  borderHighlight = Color(0xFFB8C7D9),
  primary = Color(0xFF0284C7),
  primaryContainer = Color(0xFFD6EEF9),
  accentIndigo = Color(0xFF6366F1),
  secondary = Color(0xFFD97706),
  success = Color(0xFF059669),
  warning = Color(0xFFD97706),
  danger = Color(0xFFE11D48),
  textPrimary = Color(0xFF0F172A),
  textSecondary = Color(0xFF334155),
  textMuted = Color(0xFF475569),
  isDark = false,
)

val LocalDriveDashColors = staticCompositionLocalOf { DarkCockpitColors }

object DriveDashTheme {
  val colors: DriveDashColorPalette
    @Composable get() = LocalDriveDashColors.current
  val strings: AppStrings
    @Composable get() = LocalAppStrings.current
  val locale: Locale
    @Composable get() = LocalAppLocale.current
}

private val DriveDashTypography = Typography(
  displayLarge = TextStyle(
    fontSize = 84.sp,
    fontWeight = FontWeight.Bold,
    letterSpacing = (-2.2).sp,
    fontFeatureSettings = "tnum",
  ),
  displayMedium = TextStyle(
    fontSize = 48.sp,
    fontWeight = FontWeight.Bold,
    letterSpacing = (-1).sp,
    fontFeatureSettings = "tnum",
  ),
  headlineMedium = TextStyle(
    fontSize = 26.sp,
    fontWeight = FontWeight.SemiBold,
    fontFeatureSettings = "tnum",
  ),
  titleMedium = TextStyle(
    fontSize = 18.sp,
    fontWeight = FontWeight.SemiBold,
    letterSpacing = 0.2.sp,
  ),
  labelLarge = TextStyle(
    fontSize = 13.sp,
    fontWeight = FontWeight.SemiBold,
    letterSpacing = 1.0.sp,
  ),
  labelMedium = TextStyle(
    fontSize = 11.sp,
    fontWeight = FontWeight.SemiBold,
    letterSpacing = 0.9.sp,
  ),
  bodyMedium = TextStyle(
    fontSize = 15.sp,
    fontWeight = FontWeight.Normal,
  ),
  bodySmall = TextStyle(
    fontSize = 13.sp,
    fontWeight = FontWeight.Normal,
  ),
)

@Composable
fun DriveDashTheme(
  themeMode: ThemeMode,
  resolvedIsDark: Boolean? = null,
  appLanguage: AppLanguage = AppLanguage.SYSTEM,
  content: @Composable () -> Unit,
) {
  val configLocales = LocalConfiguration.current.locales
  val systemLocale = if (configLocales.isEmpty) Locale.getDefault() else configLocales[0]
  val resolvedLocale = appLanguage.toLocale(systemLocale)
  val strings = stringsFor(appLanguage, systemLocale)

  val useDark = resolvedIsDark ?: when (themeMode) {
    ThemeMode.DARK -> true
    ThemeMode.LIGHT -> false
    ThemeMode.AUTO -> isSystemInDarkTheme()
  }
  val target = if (useDark) DarkCockpitColors else LightCockpitColors
  val animSpec = tween<Color>(durationMillis = 260)

  val canvas by animateColorAsState(target.canvas, animSpec, label = "canvas")
  val canvasGlow by animateColorAsState(target.canvasGlow, animSpec, label = "canvasGlow")
  val dockSurface by animateColorAsState(target.dockSurface, animSpec, label = "dockSurface")
  val cardSurface by animateColorAsState(target.cardSurface, animSpec, label = "cardSurface")
  val cardSurfaceBottom by animateColorAsState(target.cardSurfaceBottom, animSpec, label = "cardSurfaceBottom")
  val elevatedSurface by animateColorAsState(target.elevatedSurface, animSpec, label = "elevatedSurface")
  val border by animateColorAsState(target.border, animSpec, label = "border")
  val borderHighlight by animateColorAsState(target.borderHighlight, animSpec, label = "borderHighlight")
  val primary by animateColorAsState(target.primary, animSpec, label = "primary")
  val primaryContainer by animateColorAsState(target.primaryContainer, animSpec, label = "primaryContainer")
  val textPrimary by animateColorAsState(target.textPrimary, animSpec, label = "textPrimary")
  val textSecondary by animateColorAsState(target.textSecondary, animSpec, label = "textSecondary")
  val textMuted by animateColorAsState(target.textMuted, animSpec, label = "textMuted")

  val palette = target.copy(
    canvas = canvas,
    canvasGlow = canvasGlow,
    dockSurface = dockSurface,
    cardSurface = cardSurface,
    cardSurfaceBottom = cardSurfaceBottom,
    elevatedSurface = elevatedSurface,
    border = border,
    borderHighlight = borderHighlight,
    primary = primary,
    primaryContainer = primaryContainer,
    textPrimary = textPrimary,
    textSecondary = textSecondary,
    textMuted = textMuted,
  )

  val colorScheme = if (target.isDark) {
    darkColorScheme(
      primary = palette.primary,
      onPrimary = Color(0xFF04131E),
      primaryContainer = palette.primaryContainer,
      secondary = palette.secondary,
      background = palette.canvas,
      surface = palette.cardSurface,
      surfaceVariant = palette.elevatedSurface,
      onBackground = palette.textPrimary,
      onSurface = palette.textPrimary,
      onSurfaceVariant = palette.textMuted,
      outline = palette.border,
      error = palette.danger,
    )
  } else {
    lightColorScheme(
      primary = palette.primary,
      onPrimary = Color.White,
      primaryContainer = palette.primaryContainer,
      secondary = palette.secondary,
      background = palette.canvas,
      surface = palette.cardSurface,
      surfaceVariant = palette.elevatedSurface,
      onBackground = palette.textPrimary,
      onSurface = palette.textPrimary,
      onSurfaceVariant = palette.textMuted,
      outline = palette.border,
      error = palette.danger,
    )
  }

  CompositionLocalProvider(
    LocalDriveDashColors provides palette,
    LocalAppStrings provides strings,
    LocalAppLocale provides resolvedLocale,
  ) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = DriveDashTypography,
      content = content,
    )
  }
}

fun TextStyle.tabular(): TextStyle = copy(fontFeatureSettings = "tnum")
