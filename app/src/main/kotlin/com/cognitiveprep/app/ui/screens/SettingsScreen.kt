package com.cognitiveprep.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cognitiveprep.app.model.AppLanguage
import com.cognitiveprep.app.model.ExamTrack
import com.cognitiveprep.app.model.Subject
import com.cognitiveprep.app.ui.MainUiState
import com.cognitiveprep.app.ui.components.LanguageSelectorPill
import com.cognitiveprep.app.ui.theme.CognitiveTeal
import com.cognitiveprep.app.ui.theme.EditorialSerif
import com.cognitiveprep.app.ui.theme.GrowthGold
import com.cognitiveprep.app.ui.theme.LocalIsDarkTheme
import com.cognitiveprep.app.ui.theme.MidnightNavy
import com.cognitiveprep.app.ui.theme.gradientPair
import com.cognitiveprep.app.ui.theme.tealTextColor
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
  state: MainUiState,
  onDarkModeToggle: (Boolean) -> Unit,
  onSoundEffectsToggle: (Boolean) -> Unit,
  onLanguageChange: (AppLanguage) -> Unit,
  onSubjectChange: (Subject) -> Unit,
  onExamChange: (ExamTrack) -> Unit,
  onDailyGoalChange: (Int) -> Unit,
  onIntervalChange: (Int) -> Unit,
  onNotificationsToggle: (Boolean) -> Unit,
  onBack: (() -> Unit)? = null,
) {
  val s = state.settings
  val isDark = LocalIsDarkTheme.current
  val isHindi = s.language == AppLanguage.HINDI
  val sample = state.dailyBatch.firstOrNull() ?: state.allConcepts.firstOrNull()
  var sliderGoal by remember(s.dailyGoal) { mutableFloatStateOf(s.dailyGoal.toFloat()) }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    item {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (onBack != null) {
          Surface(
            modifier = Modifier
              .heightIn(min = 44.dp)
              .clip(RoundedCornerShape(50))
              .clickable(role = Role.Button, onClick = onBack),
            color = MaterialTheme.colorScheme.primaryContainer,
            shape = RoundedCornerShape(50),
          ) {
            Box(
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = if (isHindi) "← ताज़ा ख़बरों पर लौटें" else "← Back to Live News",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
              )
            }
          }
        }
        Text(
          text = if (isHindi) "सेटिंग्स" else "Settings",
          fontFamily = EditorialSerif,
          fontSize = 23.sp,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
          text = if (isHindi) "अपनी थीम, गति और पिक्चर अलर्ट कस्टमाइज़ करें"
          else "Personalize your vibe, pace & daily picture alerts",
          fontSize = 12.sp,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }

    // Appearance & Language (Full-width LanguageSelectorPill with zero cramping!)
    item {
      CleanCard(title = if (isHindi) "थीम और भाषा" else "Look & Language") {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(
              if (isHindi) "डार्क फोकस मोड" else "Dark Focus Mode",
              fontSize = 14.sp,
              fontWeight = FontWeight.SemiBold,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
              if (isHindi) "रात में पढ़ने के लिए नेवी थीम" else "Midnight navy theme for night reading",
              fontSize = 11.5.sp,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Switch(
            checked = s.darkMode,
            onCheckedChange = onDarkModeToggle,
            thumbContent = if (s.darkMode) { { Text("✓", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = MidnightNavy) } } else null,
            colors = SwitchDefaults.colors(
              checkedThumbColor = Color.White,
              checkedTrackColor = CognitiveTeal,
              uncheckedThumbColor = if (isDark) Color(0xFFCBD5E1) else MaterialTheme.colorScheme.outline,
              uncheckedTrackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
              uncheckedBorderColor = if (isDark) Color(0xFF64748B) else MaterialTheme.colorScheme.outline,
            ),
          )
        }
        if (s.activeSubject != Subject.NEWS) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
              Text(
                if (isHindi) "अध्ययन ध्वनि प्रभाव" else "Study Sound Effects",
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Text(
                if (isHindi) "कार्ड फ्लिप और सही उत्तर पर हल्की धुन" else "Gentle chimes on flips & correct answers",
                fontSize = 11.5.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Switch(
              checked = s.soundEffectsEnabled,
              onCheckedChange = onSoundEffectsToggle,
              thumbContent = if (s.soundEffectsEnabled) { { Text("✓", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = MidnightNavy) } } else null,
              colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = CognitiveTeal,
                uncheckedThumbColor = if (isDark) Color(0xFFCBD5E1) else MaterialTheme.colorScheme.outline,
                uncheckedTrackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                uncheckedBorderColor = if (isDark) Color(0xFF64748B) else MaterialTheme.colorScheme.outline,
              ),
            )
          }
        }
        Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
          Text(
            if (isHindi) "भाषा" else "Language",
            fontSize = 13.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
          )
          LanguageSelectorPill(
            selected = s.language,
            onSelect = onLanguageChange,
            modifier = Modifier.fillMaxWidth(),
          )
        }
        Text(
          if (isHindi) "मुख्य फ़ीड और लक्ष्य परीक्षा चुनें" else "Feed Mode & Target Exam (PYQ-Based)",
          fontSize = 13.5.sp,
          fontWeight = FontWeight.SemiBold,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Surface(
          modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(role = Role.RadioButton) { onSubjectChange(Subject.NEWS) },
          color = if (s.activeSubject == Subject.NEWS) (if (isDark) CognitiveTeal else MidnightNavy) else MaterialTheme.colorScheme.surfaceVariant,
          shape = RoundedCornerShape(12.dp),
        ) {
          Box(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp), contentAlignment = Alignment.Center) {
            Text(
              text = if (isHindi) "🔴 ताज़ा ख़बरें (Live News • बिना क्विज़)" else "🔴 Live News Briefs (Photos & Sources)",
              color = when {
                s.activeSubject == Subject.NEWS && isDark -> MidnightNavy
                s.activeSubject == Subject.NEWS -> CognitiveTeal
                else -> MaterialTheme.colorScheme.onSurface
              },
              fontSize = 12.sp,
              fontWeight = FontWeight.Bold,
            )
          }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          ExamTrack.entries.forEach { exam ->
            val selected = s.activeSubject != Subject.NEWS && s.activeExam == exam
            Surface(
              modifier = Modifier
                .weight(1f)
                .heightIn(min = 52.dp)
                .clip(RoundedCornerShape(12.dp))
                .clickable(role = Role.RadioButton) {
                  onExamChange(exam)
                  onSubjectChange(Subject.CURRENT_AFFAIRS)
                },
              color = if (selected) (if (isDark) CognitiveTeal else MidnightNavy) else MaterialTheme.colorScheme.surfaceVariant,
              shape = RoundedCornerShape(12.dp),
            ) {
              Box(
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center,
              ) {
                Text(
                  text = exam.shortTag,
                  color = when {
                    selected && isDark -> MidnightNavy
                    selected -> CognitiveTeal
                    else -> MaterialTheme.colorScheme.onSurface
                  },
                  fontSize = 11.5.sp,
                  fontWeight = FontWeight.Bold,
                  maxLines = 1,
                )
              }
            }
          }
        }
        Text(
          text = when {
            s.activeSubject == Subject.NEWS && isHindi -> "बिना किसी क्विज़ के ताज़ा ख़बरें व मुख्य बिंदु"
            s.activeSubject == Subject.NEWS -> "Real news photos & key highlights • Zero quizzes"
            isHindi -> s.activeExam.pyqFocusHi
            else -> s.activeExam.pyqFocusEn
          },
          fontSize = 11.5.sp,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }

    // Daily Target with 3..20 range for Exam CA, clean 50-story summary for News
    item {
      val goalInt = sliderGoal.roundToInt()
      val quizQuestions = (goalInt * 2).coerceIn(6, 15)
      val isNews = s.activeSubject == Subject.NEWS
      CleanCard(title = if (isNews) (if (isHindi) "समाचार फीड" else "News Feed") else (if (isHindi) "दैनिक लक्ष्य" else "Daily Goal")) {
        if (isNews) {
          Text(
            text = if (isHindi) "रोज़ 50 ताज़ा ख़बरें" else "Up to 50 live stories daily",
            fontSize = 14.sp,
            fontWeight = FontWeight.ExtraBold,
            color = tealTextColor(isDark),
          )
        } else {
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(if (isHindi) "प्रति दिन नए कार्ड" else "Cards per day", fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface)
            Text(
              text = if (isHindi) "$goalInt / दिन" else "$goalInt / day",
              fontSize = 14.sp,
              fontWeight = FontWeight.ExtraBold,
              color = tealTextColor(isDark),
            )
          }
          Slider(
            value = sliderGoal,
            onValueChange = { sliderGoal = it },
            onValueChangeFinished = {
              val rounded = sliderGoal.roundToInt()
              if (rounded != s.dailyGoal) onDailyGoalChange(rounded)
            },
            valueRange = 3f..20f,
            steps = 16,
            colors = SliderDefaults.colors(
              thumbColor = GrowthGold,
              activeTrackColor = CognitiveTeal,
              inactiveTrackColor = if (isDark) Color(0xFF28456E) else MaterialTheme.colorScheme.surfaceContainerHighest,
              activeTickColor = MidnightNavy.copy(alpha = 0.45f),
              inactiveTickColor = if (isDark) Color(0xFF476996) else MaterialTheme.colorScheme.outline,
            ),
          )
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(if (isHindi) "3 (हल्का)" else "3 (Light)", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(if (isHindi) "20 (अधिकतम)" else "20 (Max)", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
          }
        }
        Text(
          text = when {
            isNews && isHindi -> "असली तस्वीरों, मुख्य बिंदुओं और ऑडियो बुलेटिन के साथ ताज़ा समाचार • बिना किसी क्विज़ के"
            isNews -> "Fresh news stories in your daily digest • Zero quizzes"
            isHindi -> "हर 4 दिन में $quizQuestions-प्रश्नों वाली स्मार्ट रिवीज़न क्विज़!"
            else -> "Every 4 days: $quizQuestions-question smart mastery quiz!"
          },
          fontSize = 11.5.sp,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }

    // Periodic Image Notification Studio Preview (no admin sync status card)
    item {
      CleanCard(title = if (isHindi) "नियमित इमेज नोटिफिकेशन" else "Periodic Image Notifications") {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(
              if (isHindi) "पिक्चर अलर्ट चालू रखें" else "Enable Picture Alerts",
              fontSize = 14.sp,
              fontWeight = FontWeight.SemiBold,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
              if (isHindi) "रात को शांत • सुबह 8:00 – रात 9:00" else "Quiet at night • Active 8:00 AM – 9:00 PM",
              fontSize = 11.5.sp,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Switch(
            checked = s.notificationsEnabled,
            onCheckedChange = onNotificationsToggle,
            thumbContent = if (s.notificationsEnabled) { { Text("✓", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = MidnightNavy) } } else null,
            colors = SwitchDefaults.colors(
              checkedThumbColor = Color.White,
              checkedTrackColor = if (isDark) CognitiveTeal else MidnightNavy,
              uncheckedThumbColor = if (isDark) Color(0xFFCBD5E1) else MaterialTheme.colorScheme.outline,
              uncheckedTrackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
              uncheckedBorderColor = if (isDark) Color(0xFF64748B) else MaterialTheme.colorScheme.outline,
            ),
          )
        }
        Row(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier.fillMaxWidth().alpha(if (s.notificationsEnabled) 1f else 0.45f),
        ) {
          listOf(2, 3, 4).forEach { hrs ->
            val selected = s.notificationIntervalHours == hrs
            Surface(
              modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(12.dp))
                .clickable(enabled = s.notificationsEnabled, role = Role.RadioButton) { onIntervalChange(hrs) },
              color = if (selected) CognitiveTeal else MaterialTheme.colorScheme.surfaceVariant,
              shape = RoundedCornerShape(12.dp),
            ) {
              Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp)) {
                Text(
                  text = if (isHindi) "हर ${hrs}घं" else "Every ${hrs}h",
                  color = if (selected) MidnightNavy else MaterialTheme.colorScheme.onSurface,
                  fontSize = 12.sp,
                  fontWeight = FontWeight.Bold,
                  textAlign = TextAlign.Center,
                )
              }
            }
          }
        }

        // Non-interactive poster sample preview (avoids false link affordances)
        if (sample != null) {
          val (g1, g2) = sample.subjectEnum.gradientPair()
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(16.dp))
              .background(Brush.linearGradient(listOf(g1, g2)))
              .padding(14.dp),
          ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Text(
                  text = "${sample.examEnum?.shortTag ?: sample.subjectEnum.tag(isHindi)} • ${sample.dateLabel.ifBlank { if (isHindi) sample.difficultyEnum.labelHi else sample.difficultyEnum.labelEn.uppercase() }}",
                  color = Color.White,
                  fontSize = 10.sp,
                  fontWeight = FontWeight.Bold,
                )
                Text(
                  text = if (isHindi) "नमूना पोस्टर" else "POSTER PREVIEW",
                  color = GrowthGold,
                  fontSize = 10.sp,
                  fontWeight = FontWeight.Bold,
                )
              }
              Text(
                text = if (isHindi) sample.termHi else sample.termEn,
                color = GrowthGold,
                fontSize = 15.sp,
                fontWeight = FontWeight.ExtraBold,
              )
              Text(
                text = if (isHindi) sample.takeawayHi else sample.takeawayEn,
                color = Color.White.copy(alpha = 0.92f),
                fontSize = 11.5.sp,
              )
              Text(
                text = when {
                  s.activeSubject == Subject.NEWS && isHindi -> "ताज़ा समाचार अलर्ट नोटिफिकेशन पैनल में सीधे दिखेंगे"
                  isHindi -> "नोटिफिकेशन में 'समझ गया' और 'अगला कार्ड' बटन दिखेंगे"
                  else -> "Interactive buttons appear inside the phone notification shade"
                },
                color = Color.White.copy(alpha = 0.68f),
                fontSize = 10.sp,
              )
            }
          }
        }
      }
    }

    item { Spacer(modifier = Modifier.height(16.dp)) }
  }
}

@Composable
private fun CleanCard(
  title: String,
  content: @Composable () -> Unit,
) {
  ElevatedCard(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(24.dp),
    colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
    elevation = CardDefaults.elevatedCardElevation(defaultElevation = 1.dp),
  ) {
    Column(
      modifier = Modifier.padding(18.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
      content()
    }
  }
}
