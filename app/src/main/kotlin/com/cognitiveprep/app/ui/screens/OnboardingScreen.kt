package com.cognitiveprep.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cognitiveprep.app.R
import com.cognitiveprep.app.model.AppLanguage
import com.cognitiveprep.app.model.Difficulty
import com.cognitiveprep.app.model.Subject
import com.cognitiveprep.app.ui.MainUiState
import com.cognitiveprep.app.ui.components.CognitivePrepWordmark
import com.cognitiveprep.app.ui.theme.CognitiveTeal
import com.cognitiveprep.app.ui.theme.GrowthGold
import com.cognitiveprep.app.ui.theme.MidnightNavy
import com.cognitiveprep.app.ui.theme.MidnightNavyDeep
import com.cognitiveprep.app.ui.theme.NavyBorderDark
import com.cognitiveprep.app.ui.theme.NavySurfaceDark
import kotlin.math.roundToInt

@Composable
fun OnboardingScreen(
  state: MainUiState,
  onLanguageChange: (AppLanguage) -> Unit,
  onSubjectChange: (Subject) -> Unit,
  onDifficultyChange: (Difficulty) -> Unit,
  onDailyGoalChange: (Int) -> Unit,
  onFinish: () -> Unit,
) {
  var step by rememberSaveable { mutableIntStateOf(0) }
  val s = state.settings
  val isHindi = s.language == AppLanguage.HINDI
  var sliderValue by rememberSaveable(s.dailyGoal) { mutableFloatStateOf(s.dailyGoal.toFloat()) }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(
        Brush.verticalGradient(
          listOf(MidnightNavyDeep, MidnightNavy, Color(0xFF102A49)),
        ),
      )
      .safeDrawingPadding()
      .padding(24.dp),
  ) {
    // Soft ambient radial glow orbs
    Box(
      modifier = Modifier
        .size(280.dp)
        .align(Alignment.TopEnd)
        .background(
          Brush.radialGradient(listOf(CognitiveTeal.copy(alpha = 0.22f), Color.Transparent)),
        ),
    )
    Box(
      modifier = Modifier
        .size(240.dp)
        .align(Alignment.BottomStart)
        .background(
          Brush.radialGradient(listOf(GrowthGold.copy(alpha = 0.20f), Color.Transparent)),
        ),
    )

    Column(modifier = Modifier.fillMaxSize()) {
      // Top progress dots + quick Hindi switch + Skip
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
          for (i in 0..3) {
            Box(
              modifier = Modifier
                .size(width = 38.dp, height = 48.dp)
                .semantics(mergeDescendants = true) {
                  contentDescription = if (isHindi) "चरण ${i + 1} / 4" else "Step ${i + 1} of 4"
                }
                .clickable(enabled = i <= step, role = Role.Button) { step = i },
              contentAlignment = Alignment.Center,
            ) {
              Box(
                modifier = Modifier
                  .clip(RoundedCornerShape(50))
                  .background(if (i <= step) CognitiveTeal else Color.White.copy(alpha = 0.22f))
                  .then(
                    if (i == step) Modifier.size(width = 24.dp, height = 6.dp)
                    else Modifier.size(width = 10.dp, height = 6.dp),
                  ),
              )
            }
          }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
          if (step == 0) {
            Surface(
              modifier = Modifier
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(50))
                .clickable(role = Role.Button) {
                  onLanguageChange(if (isHindi) AppLanguage.BOTH else AppLanguage.HINDI)
                },
              color = Color.White.copy(alpha = 0.12f),
              shape = RoundedCornerShape(50),
            ) {
              Box(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), contentAlignment = Alignment.Center) {
                Text(
                  text = if (isHindi) "EN" else "हिंदी",
                  color = GrowthGold,
                  fontSize = 12.sp,
                  fontWeight = FontWeight.Bold,
                )
              }
            }
          }
          Text(
            text = if (isHindi) "छोड़ें" else "Skip",
            color = Color.White.copy(alpha = 0.78f),
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier
              .heightIn(min = 48.dp)
              .clickable(role = Role.Button) { onFinish() }
              .padding(horizontal = 8.dp, vertical = 12.dp),
          )
        }
      }

      // Scrollable step body so compact 5.5" screens never clip
      Column(
        modifier = Modifier
          .weight(1f)
          .fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
      ) {
        when (step) {
          0 -> {
            // Feathered hero artwork blended smoothly into MidnightNavyDeep
            Box(contentAlignment = Alignment.Center) {
              Box(
                modifier = Modifier
                  .size(226.dp)
                  .background(
                    Brush.radialGradient(listOf(CognitiveTeal.copy(alpha = 0.25f), Color.Transparent)),
                  ),
              )
              Box(
                modifier = Modifier
                  .size(192.dp)
                  .clip(RoundedCornerShape(42.dp)),
              ) {
                Image(
                  painter = painterResource(id = R.drawable.hero_cognitive_prep),
                  contentDescription = if (isHindi) "कॉग्निटिवप्रेप ब्रेन आर्टवर्क" else "CognitivePrep Brain Artwork",
                  contentScale = ContentScale.Crop,
                  modifier = Modifier.fillMaxSize(),
                )
                Box(
                  modifier = Modifier
                    .fillMaxSize()
                    .background(
                      Brush.radialGradient(
                        0.58f to Color.Transparent,
                        1.0f to MidnightNavyDeep.copy(alpha = 0.78f),
                      ),
                    ),
                )
              }
            }
            CognitivePrepWordmark(fontSize = 30.sp, letterSpacing = 1.sp, onDarkBackground = true)
            Text(
              text = if (isHindi) "आज सीखें  |  कल चमकें" else "LEARN TODAY  |  CRACK TOMORROW",
              color = GrowthGold.copy(alpha = 0.92f),
              fontSize = 12.sp,
              fontWeight = FontWeight.Bold,
              letterSpacing = 1.5.sp,
            )
            Text(
              text = if (isHindi) "राजनीति, भूगोल, समाजशास्त्र और करंट अफेयर्स को शून्य से सीखें — रोज़ बस 5 मिनट में।"
              else "Master Polity, Geography, Sociology & Current Affairs — in calm 5-minute daily cards.",
              color = Color.White.copy(alpha = 0.88f),
              fontSize = 16.sp,
              lineHeight = 23.sp,
              textAlign = TextAlign.Center,
            )
            Surface(
              shape = RoundedCornerShape(16.dp),
              color = NavySurfaceDark,
              border = BorderStroke(1.dp, NavyBorderDark),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                Text(
                  text = if (isHindi) "✓ NCERT और तथ्य जांचे" else "✓ Accuracy-Checked",
                  color = Color(0xFF4ADE80),
                  fontSize = 12.sp,
                  fontWeight = FontWeight.Bold,
                )
                Text("•", color = Color.White.copy(alpha = 0.35f))
                Text(
                  text = if (isHindi) "लॉगिन ज़रूरी नहीं" else "No Login Needed",
                  color = CognitiveTeal,
                  fontSize = 12.sp,
                  fontWeight = FontWeight.Bold,
                )
              }
            }
          }

          1 -> {
            Text(
              text = if (isHindi) "अपनी भाषा चुनें" else "Choose your language",
              color = Color.White,
              fontSize = 24.sp,
              fontWeight = FontWeight.ExtraBold,
              textAlign = TextAlign.Center,
            )
            Text(
              text = if (isHindi) "आप कभी भी 1 टैप में भाषा बदल सकते हैं।" else "You can switch anytime with 1 tap.",
              color = Color.White.copy(alpha = 0.72f),
              fontSize = 14.sp,
            )
            Spacer(modifier = Modifier.height(4.dp))
            val choices = listOf(
              Triple(
                AppLanguage.BOTH,
                if (isHindi) "English + हिंदी (सबसे बेहतर)" else "English + हिंदी (Best)",
                if (isHindi) "साफ़ अंग्रेज़ी के ठीक नीचे सरल हिंदी अर्थ पढ़ें।" else "Read crisp English with simple Hindi right below.",
              ),
              Triple(
                AppLanguage.ENGLISH,
                if (isHindi) "केवल अंग्रेज़ी (English Only)" else "English Only",
                if (isHindi) "केवल अंग्रेज़ी भाषा में कॉन्सेप्ट और क्विज़।" else "Clean distraction-free English concepts & quizzes.",
              ),
              Triple(AppLanguage.HINDI, "केवल हिंदी", "सरल देवनागरी हिंदी में कॉन्सेप्ट और क्विज़।"),
            )
            choices.forEach { (lang, title, sub) ->
              val active = s.language == lang
              Surface(
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(18.dp))
                  .clickable(role = Role.RadioButton) { onLanguageChange(lang) },
                color = if (active) Color(0xFF132E52) else NavySurfaceDark,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(if (active) 2.dp else 1.dp, if (active) CognitiveTeal else NavyBorderDark),
              ) {
                Column(modifier = Modifier.padding(16.dp)) {
                  Text(title, color = if (active) CognitiveTeal else Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                  Text(sub, color = Color.White.copy(alpha = 0.72f), fontSize = 12.5.sp)
                }
              }
            }
          }

          2 -> {
            Text(
              text = if (isHindi) "विषय और स्तर चुनें" else "Pick subject & level",
              color = Color.White,
              fontSize = 24.sp,
              fontWeight = FontWeight.ExtraBold,
              textAlign = TextAlign.Center,
            )
            Text(
              text = if (isHindi) "बिलकुल शुरुआती स्तर से आसान शुरुआत करें।" else "Start gentle — even with zero background.",
              color = Color.White.copy(alpha = 0.72f),
              fontSize = 14.sp,
            )
            Subject.entries.forEach { subj ->
              val active = s.activeSubject == subj
              val iconRes = when (subj) {
                Subject.POLITICAL_SCIENCE -> R.drawable.ic_subj_polity
                Subject.GEOGRAPHY -> R.drawable.ic_subj_geo
                Subject.SOCIOLOGY -> R.drawable.ic_subj_soc
                Subject.CURRENT_AFFAIRS -> R.drawable.ic_subj_ca
              }
              Surface(
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(16.dp))
                  .clickable(role = Role.RadioButton) { onSubjectChange(subj) },
                color = if (active) Color(0xFF132E52) else NavySurfaceDark,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(if (active) 2.dp else 1.dp, if (active) GrowthGold else NavyBorderDark),
              ) {
                Row(
                  modifier = Modifier.padding(15.dp),
                  horizontalArrangement = Arrangement.spacedBy(12.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Icon(
                    painter = painterResource(id = iconRes),
                    contentDescription = null,
                    tint = if (active) GrowthGold else CognitiveTeal,
                    modifier = Modifier.size(24.dp),
                  )
                  Column {
                    Text(
                      text = if (isHindi) subj.labelHi else subj.labelEn,
                      color = Color.White,
                      fontSize = 15.sp,
                      fontWeight = FontWeight.Bold,
                    )
                    if (s.language == AppLanguage.BOTH) {
                      Text(subj.labelHi, color = Color.White.copy(alpha = 0.68f), fontSize = 12.sp)
                    }
                  }
                }
              }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              Difficulty.entries.forEach { diff ->
                val active = s.difficulty == diff
                Surface(
                  modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 52.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(role = Role.RadioButton) { onDifficultyChange(diff) },
                  color = if (active) GrowthGold else NavySurfaceDark,
                  shape = RoundedCornerShape(14.dp),
                  border = BorderStroke(1.dp, if (active) GrowthGold else NavyBorderDark),
                ) {
                  Column(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                  ) {
                    val vibeHi = when (diff) {
                      Difficulty.EASY -> "सरल शुरुआत"
                      Difficulty.MEDIUM -> "गहरी समझ"
                      Difficulty.HARD -> "उच्च स्तर"
                    }
                    Text(
                      text = if (isHindi) diff.labelHi else diff.labelEn,
                      color = if (active) MidnightNavyDeep else Color.White,
                      fontSize = 12.5.sp,
                      fontWeight = FontWeight.Bold,
                    )
                    Text(
                      text = if (isHindi) vibeHi else diff.vibe,
                      color = if (active) MidnightNavy else Color.White.copy(alpha = 0.65f),
                      fontSize = 10.5.sp,
                    )
                  }
                }
              }
            }
          }

          3 -> {
            Text(
              text = if (isHindi) "अपनी दैनिक गति सेट करें" else "Set your calm daily pace",
              color = Color.White,
              fontSize = 24.sp,
              fontWeight = FontWeight.ExtraBold,
              textAlign = TextAlign.Center,
            )
            Text(
              text = if (isHindi) "हम आपको दिन में आसान पिक्चर कार्ड्स भेजेंगे (सुबह 8 – रात 9 बजे)।"
              else "We'll send crisp visual cards every 2–4 hours (8 AM – 9 PM).",
              color = Color.White.copy(alpha = 0.74f),
              fontSize = 13.sp,
              textAlign = TextAlign.Center,
            )
            Surface(
              modifier = Modifier.fillMaxWidth(),
              shape = RoundedCornerShape(22.dp),
              color = NavySurfaceDark,
              border = BorderStroke(1.dp, NavyBorderDark),
            ) {
              Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
              ) {
                val g = sliderValue.roundToInt()
                val quizQ = (g * 2).coerceIn(6, 15)
                Text(
                  text = if (isHindi) "$g कॉन्सेप्ट / दिन" else "$g concepts / day",
                  color = CognitiveTeal,
                  fontSize = 28.sp,
                  fontWeight = FontWeight.ExtraBold,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Slider(
                  value = sliderValue,
                  onValueChange = { sliderValue = it },
                  onValueChangeFinished = {
                    val rounded = sliderValue.roundToInt()
                    if (rounded != s.dailyGoal) onDailyGoalChange(rounded)
                  },
                  valueRange = 3f..20f,
                  steps = 16,
                  colors = SliderDefaults.colors(
                    thumbColor = GrowthGold,
                    activeTrackColor = CognitiveTeal,
                    inactiveTrackColor = NavyBorderDark,
                  ),
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                  Text(if (isHindi) "3 (आराम से)" else "3 (Light)", color = Color.White.copy(alpha = 0.6f), fontSize = 11.sp)
                  Text(if (isHindi) "20 (अधिकतम)" else "20 (Max)", color = Color.White.copy(alpha = 0.6f), fontSize = 11.sp)
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                  text = if (isHindi) "हर 4 दिन में $quizQ-प्रश्नों वाली स्मार्ट रिवीज़न क्विज़!"
                  else "Every 4 days: $quizQ-question smart mastery quiz!",
                  color = GrowthGold.copy(alpha = 0.92f),
                  fontSize = 12.sp,
                  fontWeight = FontWeight.SemiBold,
                )
              }
            }
          }
        }
      }

      // Bottom CTA Button
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        if (step > 0) {
          Surface(
            modifier = Modifier
              .height(54.dp)
              .clip(RoundedCornerShape(16.dp))
              .semantics(mergeDescendants = true) {
                contentDescription = if (isHindi) "पिछले चरण पर जाएँ" else "Previous step"
              }
              .clickable(role = Role.Button) { step-- },
            color = NavySurfaceDark,
            border = BorderStroke(1.dp, NavyBorderDark),
            shape = RoundedCornerShape(16.dp),
          ) {
            Box(modifier = Modifier.padding(horizontal = 20.dp), contentAlignment = Alignment.Center) {
              Text("←", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            }
          }
        }
        Button(
          onClick = {
            if (step < 3) step++
            else {
              onDailyGoalChange(sliderValue.roundToInt())
              onFinish()
            }
          },
          modifier = Modifier
            .weight(1f)
            .height(54.dp),
          shape = RoundedCornerShape(16.dp),
          colors = ButtonDefaults.buttonColors(containerColor = CognitiveTeal, contentColor = MidnightNavyDeep),
        ) {
          Text(
            text = when {
              step < 3 && isHindi -> "आगे बढ़ें →"
              step < 3 -> "Continue →"
              isHindi -> "सीखना शुरू करें ✨"
              else -> "Start Learning ✨"
            },
            fontSize = 16.sp,
            fontWeight = FontWeight.ExtraBold,
          )
        }
      }
    }
  }
}
