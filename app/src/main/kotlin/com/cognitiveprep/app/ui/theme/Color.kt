package com.cognitiveprep.app.ui.theme

import androidx.compose.ui.graphics.Color
import com.cognitiveprep.app.model.Subject

// Authentic CognitivePrep FB Page Brand Tokens
val MidnightNavy = Color(0xFF0B1B34)
val MidnightNavyDeep = Color(0xFF070E1C)
val NavySurfaceDark = Color(0xFF0E1D36)
val NavyElevatedDark = Color(0xFF132B4F)
val NavyBorderDark = Color(0xFF1E3A5F)

val CognitiveTeal = Color(0xFF4EB5C0)
val CognitiveTealDeep = Color(0xFF2A8B98)
val CognitiveTealSoft = Color(0xFFE0F4F6)

val GrowthGold = Color(0xFFE0AF48)
val GrowthGoldWarm = Color(0xFFF59E0B)
val GrowthGoldSoft = Color(0xFFFEF3C7)

// Light Study Mode (matching FB cheat-sheet cards)
val StudyCanvasLight = Color(0xFFF7F8FC)
val CardWhite = Color(0xFFFFFFFF)
val InkDark = Color(0xFF0F172A)
val InkMutedLight = Color(0xFF52607A)
val BorderLight = Color(0xFFE2E8F0)

// Dark Mode Text
val InkLight = Color(0xFFF8FAFC)
val InkMutedDark = Color(0xFF9FB0C7)

// Semantic Status
val VerifiedEmerald = Color(0xFF15803D)
val VerifiedEmeraldBgLight = Color(0xFFDCFCE7)
val VerifiedEmeraldBgDark = Color(0xFF143524)
val ErrorCrimson = Color(0xFFDC2626)
val ErrorCrimsonBgLight = Color(0xFFFEE2E2)
val ErrorCrimsonBgDark = Color(0xFF3A181A)

// Subject Color Coding (inspired by FB page subject cheat sheets)
val PolityAccent = Color(0xFF2563EB)
val PolityAccentDark = Color(0xFF60A5FA)
val PolityBgLight = Color(0xFFEFF6FF)
val PolityBgDark = Color(0xFF13284A)

val GeoAccent = Color(0xFF1E8A96)
val GeoAccentDark = Color(0xFF4EB5C0)
val GeoBgLight = Color(0xFFE0F4F6)
val GeoBgDark = Color(0xFF0D2E36)

val SocAccent = Color(0xFF6D28D9)
val SocAccentDark = Color(0xFFA78BFA)
val SocBgLight = Color(0xFFF3E8FF)
val SocBgDark = Color(0xFF261746)

fun Subject.accentColor(isDark: Boolean = false): Color = when (this) {
  Subject.POLITICAL_SCIENCE -> if (isDark) PolityAccentDark else PolityAccent
  Subject.GEOGRAPHY -> if (isDark) GeoAccentDark else GeoAccent
  Subject.SOCIOLOGY -> if (isDark) SocAccentDark else SocAccent
}

fun Subject.tintColor(isDark: Boolean = false): Color = when (this) {
  Subject.POLITICAL_SCIENCE -> if (isDark) PolityBgDark else PolityBgLight
  Subject.GEOGRAPHY -> if (isDark) GeoBgDark else GeoBgLight
  Subject.SOCIOLOGY -> if (isDark) SocBgDark else SocBgLight
}

fun Subject.gradientPair(): Pair<Color, Color> = when (this) {
  Subject.POLITICAL_SCIENCE -> Pair(Color(0xFF0B1B34), Color(0xFF1D4ED8))
  Subject.GEOGRAPHY -> Pair(Color(0xFF09162E), Color(0xFF2A8B98))
  Subject.SOCIOLOGY -> Pair(Color(0xFF0B1B34), Color(0xFF5B21B6))
}
