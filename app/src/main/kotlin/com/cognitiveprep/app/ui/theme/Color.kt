package com.cognitiveprep.app.ui.theme

import androidx.compose.ui.graphics.Color
import com.cognitiveprep.app.model.ExamTrack
import com.cognitiveprep.app.model.Subject

// Authentic CognitivePrep FB Page Brand Tokens
val MidnightNavy = Color(0xFF0B1B34)
val MidnightNavyDeep = Color(0xFF070E1C)
val NavySurfaceDark = Color(0xFF0E1D36)
val NavyElevatedDark = Color(0xFF132B4F)
val NavyBorderDark = Color(0xFF1E3A5F)

val CognitiveTeal = Color(0xFF4EB5C0)
val CognitiveTealDeep = Color(0xFF2A8B98)
val CognitiveTealAccessibleLight = Color(0xFF1A6E7A) // >= 5.0:1 on #FFFFFF and #E0F4F6
val CognitiveTealSoft = Color(0xFFE0F4F6)

val GrowthGold = Color(0xFFE0AF48)
val GrowthGoldWarm = Color(0xFFF59E0B)
val GrowthGoldAccessibleLight = Color(0xFF92400E) // >= 6.3:1 on #FFFFFF and #FEF3C7
val GrowthGoldSoft = Color(0xFFFEF3C7)

// Light Study Mode text
val InkDark = Color(0xFF0F172A)
val InkMutedLight = Color(0xFF52607A)

// Dark Mode text
val InkLight = Color(0xFFF8FAFC)
val InkMutedDark = Color(0xFF9FB0C7)

// Semantic Status (WCAG AA compliant in both Light and Dark surfaces)
val ErrorCrimson = Color(0xFFB91C1C) // >= 5.3:1 on #FEE2E2 and #FFFFFF
val ErrorCrimsonDarkText = Color(0xFFFCA5A5) // >= 7.7:1 on #3A181A and #13284A
val ErrorCrimsonBgLight = Color(0xFFFEE2E2)
val ErrorCrimsonBgDark = Color(0xFF3A181A)

// Subject Color Coding (WCAG AA checked against surface tints)
val PolityAccent = Color(0xFF1D4ED8)
val PolityAccentDark = Color(0xFF60A5FA)
val PolityBgLight = Color(0xFFEFF6FF)
val PolityBgDark = Color(0xFF13284A)

val GeoAccent = Color(0xFF156A74)
val GeoAccentDark = Color(0xFF4EB5C0)
val GeoBgLight = Color(0xFFE0F4F6)
val GeoBgDark = Color(0xFF0D2E36)

val SocAccent = Color(0xFF6D28D9)
val SocAccentDark = Color(0xFFA78BFA)
val SocBgLight = Color(0xFFF3E8FF)
val SocBgDark = Color(0xFF261746)

val CurrentAffairsAccent = Color(0xFFB43403)
val CurrentAffairsAccentDark = Color(0xFFFB923C)
val CurrentAffairsBgLight = Color(0xFFFFF7ED)
val CurrentAffairsBgDark = Color(0xFF331B0E)

val NewsAccent = Color(0xFF0F766E)
val NewsAccentDark = Color(0xFF2DD4BF)
val NewsBgLight = Color(0xFFCCFBF1)
val NewsBgDark = Color(0xFF0E2F33)

fun tealTextColor(isDark: Boolean): Color = if (isDark) CognitiveTeal else CognitiveTealAccessibleLight
fun goldTextColor(isDark: Boolean): Color = if (isDark) GrowthGold else GrowthGoldAccessibleLight
fun errorTextColor(isDark: Boolean): Color = if (isDark) ErrorCrimsonDarkText else ErrorCrimson

fun Subject.accentColor(isDark: Boolean = false): Color = when (this) {
  Subject.NEWS -> if (isDark) NewsAccentDark else NewsAccent
  Subject.CURRENT_AFFAIRS -> if (isDark) CurrentAffairsAccentDark else CurrentAffairsAccent
  Subject.POLITICAL_SCIENCE -> if (isDark) PolityAccentDark else PolityAccent
  Subject.GEOGRAPHY -> if (isDark) GeoAccentDark else GeoAccent
  Subject.SOCIOLOGY -> if (isDark) SocAccentDark else SocAccent
}

fun Subject.tintColor(isDark: Boolean = false): Color = when (this) {
  Subject.NEWS -> if (isDark) NewsBgDark else NewsBgLight
  Subject.CURRENT_AFFAIRS -> if (isDark) CurrentAffairsBgDark else CurrentAffairsBgLight
  Subject.POLITICAL_SCIENCE -> if (isDark) PolityBgDark else PolityBgLight
  Subject.GEOGRAPHY -> if (isDark) GeoBgDark else GeoBgLight
  Subject.SOCIOLOGY -> if (isDark) SocBgDark else SocBgLight
}

fun Subject.gradientPair(): Pair<Color, Color> = when (this) {
  Subject.NEWS -> Pair(Color(0xFF0B1B34), Color(0xFF0F766E))
  Subject.CURRENT_AFFAIRS -> Pair(Color(0xFF0B1B34), Color(0xFF9A3412))
  Subject.POLITICAL_SCIENCE -> Pair(Color(0xFF0B1B34), Color(0xFF143A8F))
  Subject.GEOGRAPHY -> Pair(Color(0xFF09162E), Color(0xFF155E67))
  Subject.SOCIOLOGY -> Pair(Color(0xFF0B1B34), Color(0xFF4C1D95))
}

fun ExamTrack.accentColor(isDark: Boolean = false): Color = when (this) {
  ExamTrack.UPSC -> if (isDark) PolityAccentDark else PolityAccent
  ExamTrack.SSC -> if (isDark) GrowthGold else GrowthGoldAccessibleLight
  ExamTrack.RAILWAYS -> if (isDark) GeoAccentDark else GeoAccent
  ExamTrack.BANKING -> if (isDark) CurrentAffairsAccentDark else CurrentAffairsAccent
}
