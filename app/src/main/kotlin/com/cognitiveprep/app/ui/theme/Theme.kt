package com.cognitiveprep.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

val LocalIsDarkTheme = staticCompositionLocalOf { false }

private val LightPalette = lightColorScheme(
  primary = MidnightNavy,
  onPrimary = Color.White,
  primaryContainer = CognitiveTealSoft,
  onPrimaryContainer = MidnightNavy,
  secondary = CognitiveTealDeep,
  onSecondary = Color.White,
  secondaryContainer = CognitiveTealSoft,
  onSecondaryContainer = MidnightNavy,
  tertiary = GrowthGoldWarm,
  tertiaryContainer = GrowthGoldSoft,
  background = StudyCanvasLight,
  onBackground = InkDark,
  surface = CardWhite,
  onSurface = InkDark,
  surfaceVariant = Color(0xFFF1F5F9),
  onSurfaceVariant = InkMutedLight,
  outline = BorderLight,
  error = ErrorCrimson,
  errorContainer = ErrorCrimsonBgLight,
)

private val DarkPalette = darkColorScheme(
  primary = CognitiveTeal,
  onPrimary = MidnightNavyDeep,
  primaryContainer = NavyElevatedDark,
  onPrimaryContainer = InkLight,
  secondary = GrowthGold,
  onSecondary = MidnightNavyDeep,
  secondaryContainer = NavyElevatedDark,
  onSecondaryContainer = GrowthGold,
  tertiary = GrowthGold,
  tertiaryContainer = Color(0xFF3A2E14),
  background = MidnightNavyDeep,
  onBackground = InkLight,
  surface = NavySurfaceDark,
  onSurface = InkLight,
  surfaceVariant = NavyElevatedDark,
  onSurfaceVariant = InkMutedDark,
  outline = NavyBorderDark,
  error = Color(0xFFFCA5A5),
  errorContainer = ErrorCrimsonBgDark,
)

@Composable
fun CognitivePrepTheme(
  darkTheme: Boolean = false,
  content: @Composable () -> Unit,
) {
  CompositionLocalProvider(LocalIsDarkTheme provides darkTheme) {
    MaterialTheme(
      colorScheme = if (darkTheme) DarkPalette else LightPalette,
      typography = Typography,
      content = content,
    )
  }
}
