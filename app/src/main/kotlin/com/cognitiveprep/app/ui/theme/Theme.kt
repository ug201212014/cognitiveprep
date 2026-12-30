package com.cognitiveprep.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

val LocalIsDarkTheme = staticCompositionLocalOf { false }

private val LightPalette = lightColorScheme(
  primary = MidnightNavy,
  onPrimary = Color.White,
  primaryContainer = CognitiveTealSoft,
  onPrimaryContainer = MidnightNavy,
  secondary = CognitiveTealDeep,
  onSecondary = Color.White,
  secondaryContainer = Color(0xFFD6EEF1),
  onSecondaryContainer = MidnightNavy,
  tertiary = GrowthGoldWarm,
  onTertiary = MidnightNavy,
  tertiaryContainer = GrowthGoldSoft,
  onTertiaryContainer = Color(0xFF3E2600),
  background = Color(0xFFF4F6FA),
  onBackground = InkDark,
  surface = Color(0xFFF4F6FA),
  onSurface = InkDark,
  surfaceVariant = Color(0xFFE7ECF4),
  onSurfaceVariant = InkMutedLight,
  surfaceContainerLowest = Color(0xFFFFFFFF),
  surfaceContainerLow = Color(0xFFFAFBFD),
  surfaceContainer = Color(0xFFEEF2F8),
  surfaceContainerHigh = Color(0xFFE5EAF3),
  surfaceContainerHighest = Color(0xFFDCE2EE),
  outline = Color(0xFFCBD5E1),
  outlineVariant = Color(0xFFE2E8F0),
  error = ErrorCrimson,
  errorContainer = ErrorCrimsonBgLight,
)

// Fixed Dark Mode elevation: card container (surfaceContainerLowest) sits clearly elevated above background
private val DarkPalette = darkColorScheme(
  primary = CognitiveTeal,
  onPrimary = MidnightNavyDeep,
  primaryContainer = Color(0xFF123640),
  onPrimaryContainer = Color(0xFFC5F2F6),
  secondary = GrowthGold,
  onSecondary = MidnightNavyDeep,
  secondaryContainer = Color(0xFF2B2414),
  onSecondaryContainer = Color(0xFFFDE68A),
  tertiary = GrowthGold,
  onTertiary = MidnightNavyDeep,
  tertiaryContainer = Color(0xFF3A2E14),
  onTertiaryContainer = Color(0xFFFDE68A),
  background = MidnightNavyDeep,
  onBackground = InkLight,
  surface = MidnightNavyDeep,
  onSurface = InkLight,
  surfaceVariant = NavyElevatedDark,
  onSurfaceVariant = InkMutedDark,
  surfaceContainerLowest = NavySurfaceDark,
  surfaceContainerLow = Color(0xFF112340),
  surfaceContainer = Color(0xFF13284A),
  surfaceContainerHigh = Color(0xFF1A3257),
  surfaceContainerHighest = Color(0xFF213C66),
  outline = NavyBorderDark,
  outlineVariant = Color(0xFF1F385C),
  error = Color(0xFFFCA5A5),
  errorContainer = ErrorCrimsonBgDark,
)

private val CognitivePrepShapes = Shapes(
  extraSmall = RoundedCornerShape(8.dp),
  small = RoundedCornerShape(12.dp),
  medium = RoundedCornerShape(16.dp),
  large = RoundedCornerShape(24.dp),
  extraLarge = RoundedCornerShape(28.dp),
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
      shapes = CognitivePrepShapes,
      content = content,
    )
  }
}
