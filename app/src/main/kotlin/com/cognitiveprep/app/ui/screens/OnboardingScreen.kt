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
import com.cognitiveprep.app.model.ExamTrack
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
  onExamChange: (ExamTrack) -> Unit,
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
                .size(width = 22.dp, height = 48.dp)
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
                    if (i == step) Modifier.size(width = 18.dp, height = 6.dp)
                    else Modifier.size(width = 8.dp, height = 6.dp),
                  ),
              )
            }
          }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
          if (step == 0) {
            Surface(
              shape = RoundedCornerShape(50),
              color = Color.White.copy(alpha = 0.12f),
              border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
            ) {
              Row(
                modifier = Modifier.padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                listOf(
                  AppLanguage.ENGLISH to "EN",
                  AppLanguage.HINDI to "हिंदी",
                  AppLanguage.BOTH to "EN+हिं",
                ).forEach { (lang, label) ->
                  val active = s.language == lang
                  Surface(
                    modifier = Modifier
                      .heightIn(min = 38.dp)
                      .clip(RoundedCornerShape(50))
                      .clickable(role = Role.RadioButton) { onLanguageChange(lang) },
                    shape = RoundedCornerShape(50),
                    color = if (active) GrowthGold else Color.Transparent,
                  ) {
                    Box(
                      modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                      contentAlignment = Alignment.Center,
                    ) {
                      Text(
                        text = label,
                        color = if (active) MidnightNavyDeep else Color.White.copy(alpha = 0.88f),
                        fontSize = 11.sp,
                        fontWeight = if (active) FontWeight.ExtraBold else FontWeight.SemiBold,
                      )
                    }
                  }
                }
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
              text = if (isHindi) "ताज़ा ख़बरें और परीक्षा-केंद्रित करंट अफेयर्स — सटीक तथ्यों व PYQ पैटर्न के साथ।"
              else "Live verified News & PYQ-backed Current Affairs — for UPSC, SSC, Railways & Banking.",
              color = Color.White.copy(alpha = 0.88f),
              fontSize = 15.5.sp,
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
                  text = if (isHindi) "✓ प्रामाणिक स्रोत" else "✓ Authentic Sources",
                  color = Color(0xFF4ADE80),
                  fontSize = 12.sp,
                  fontWeight = FontWeight.Bold,
                )
                Text("•", color = Color.White.copy(alpha = 0.35f))
                Text(
                  text = if (isHindi) "PYQ आधारित CA" else "PYQ-Analyzed CA",
                  color = CognitiveTeal,
                  fontSize = 12.sp,
                  fontWeight = FontWeight.Bold,
                )
              }
            }
          }

          1 -> {
            // Second screen puts Live News right alongside UPSC, SSC, Railways & Banking
            Text(
              text = if (isHindi) "अपना विषय या परीक्षा चुनें" else "Choose News or your exam",
              color = Color.White,
              fontSize = 23.sp,
              fontWeight = FontWeight.ExtraBold,
              textAlign = TextAlign.Center,
            )
            Text(
              text = if (isHindi) "ताज़ा ख़बरें पढ़ें या चुनी हुई परीक्षा के PYQ आधारित CA पाएं।"
              else "Read ad-free Live News or PYQ-based Current Affairs for your exam.",
              color = Color.White.copy(alpha = 0.74f),
              fontSize = 13.sp,
              textAlign = TextAlign.Center,
            )
            val newsActive = s.activeSubject == Subject.NEWS
            Surface(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .clickable(role = Role.RadioButton) { onSubjectChange(Subject.NEWS) },
              color = if (newsActive) Color(0xFF0E353A) else NavySurfaceDark,
              shape = RoundedCornerShape(16.dp),
              border = BorderStroke(if (newsActive) 2.dp else 1.dp, if (newsActive) CognitiveTeal else NavyBorderDark),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Box(
                  modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (newsActive) CognitiveTeal else Color.White.copy(alpha = 0.1f)),
                  contentAlignment = Alignment.Center,
                ) {
                  Text("🔴", fontSize = 17.sp)
                }
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = if (isHindi) "ताज़ा ख़बरें (Live News)" else "Live News Briefs",
                    color = if (newsActive) CognitiveTeal else Color.White,
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                  )
                  Text(
                    text = if (isHindi) "असली तस्वीर, स्रोत श्रेय व लाइव अपडेट • बिना किसी क्विज़ के"
                    else "Real news photos with source credit • Zero quiz clutter",
                    color = Color.White.copy(alpha = 0.72f),
                    fontSize = 11.sp,
                  )
                }
              }
            }
            ExamTrack.entries.forEach { exam ->
              val active = s.activeSubject != Subject.NEWS && s.activeExam == exam
              Surface(
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(16.dp))
                  .clickable(role = Role.RadioButton) {
                    onExamChange(exam)
                    onSubjectChange(Subject.CURRENT_AFFAIRS)
                  },
                color = if (active) Color(0xFF132E52) else NavySurfaceDark,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(if (active) 2.dp else 1.dp, if (active) GrowthGold else NavyBorderDark),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                  horizontalArrangement = Arrangement.spacedBy(12.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Box(
                    modifier = Modifier
                      .size(36.dp)
                      .clip(RoundedCornerShape(10.dp))
                      .background(if (active) GrowthGold else Color.White.copy(alpha = 0.1f)),
                    contentAlignment = Alignment.Center,
                  ) {
                    Text(
                      text = when (exam) {
                        ExamTrack.UPSC -> "🏛️"
                        ExamTrack.SSC -> "📋"
                        ExamTrack.RAILWAYS -> "🚆"
                        ExamTrack.BANKING -> "🏦"
                      },
                      fontSize = 17.sp,
                    )
                  }
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = if (isHindi) exam.labelHi else exam.labelEn,
                      color = if (active) GrowthGold else Color.White,
                      fontSize = 15.5.sp,
                      fontWeight = FontWeight.ExtraBold,
                    )
                    Text(
                      text = if (isHindi) exam.pyqFocusHi else exam.pyqFocusEn,
                      color = Color.White.copy(alpha = 0.72f),
                      fontSize = 11.sp,
                    )
                  }
                }
              }
            }
          }

          2 -> {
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
            val isNews = s.activeSubject == Subject.NEWS
            val choices = listOf(
              Triple(
                AppLanguage.BOTH,
                if (isHindi) "English + हिंदी (सबसे बेहतर)" else "English + हिंदी (Best)",
                when {
                  isNews && isHindi -> "ताज़ा ख़बरें अंग्रेज़ी व सरल हिंदी में साथ पढ़ें।"
                  isNews -> "Read crisp English news with simple Hindi summary."
                  isHindi -> "साफ़ अंग्रेज़ी के ठीक नीचे सरल हिंदी अर्थ पढ़ें।"
                  else -> "Read crisp English with simple Hindi right below."
                },
              ),
              Triple(
                AppLanguage.ENGLISH,
                if (isHindi) "केवल अंग्रेज़ी (English Only)" else "English Only",
                when {
                  isNews && isHindi -> "केवल अंग्रेज़ी भाषा में ताज़ा समाचार।"
                  isNews -> "Clean distraction-free English news stories & bulletins."
                  isHindi -> "केवल अंग्रेज़ी भाषा में कॉन्सेप्ट और क्विज़।"
                  else -> "Clean distraction-free English concepts & quizzes."
                },
              ),
              Triple(
                AppLanguage.HINDI,
                "केवल हिंदी",
                if (isNews) "सरल हिंदी और स्पष्ट समाचार बुलेटिन।" else "सरल देवनागरी हिंदी में कॉन्सेप्ट और क्विज़।",
              ),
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

          3 -> {
            val isNews = s.activeSubject == Subject.NEWS
            Text(
              text = when {
                isNews && isHindi -> "दैनिक समाचार बुलेटिन चुनें"
                isNews -> "Set your daily news digest"
                isHindi -> "अपनी दैनिक गति सेट करें"
                else -> "Set your calm daily pace"
              },
              color = Color.White,
              fontSize = 24.sp,
              fontWeight = FontWeight.ExtraBold,
              textAlign = TextAlign.Center,
            )
            Text(
              text = when {
                isNews && isHindi -> "ताज़ा आधिकारिक ख़बरें बिना किसी क्विज़ के पढ़ें और सुनें।"
                isNews -> "Read & listen to verified news calmly — zero quizzes."
                isHindi -> "हम आपको दिन में आसान पिक्चर कार्ड्स भेजेंगे (सुबह 8 – रात 9 बजे)।"
                else -> "We'll send crisp visual cards every 2–4 hours (8 AM – 9 PM)."
              },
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
                  text = when {
                    isNews && isHindi -> "रोज़ 50 ताज़ा ख़बरें"
                    isNews -> "Up to 50 live stories daily"
                    isHindi -> "$g कॉन्सेप्ट / दिन"
                    else -> "$g concepts / day"
                  },
                  color = CognitiveTeal,
                  fontSize = if (isNews) 23.sp else 28.sp,
                  fontWeight = FontWeight.ExtraBold,
                  textAlign = TextAlign.Center,
                )
                if (!isNews) {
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
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                  text = when {
                    isNews && isHindi -> "असली तस्वीरों, मुख्य बिंदुओं और साफ़ सारांश के साथ ताज़ा समाचार • बिना किसी क्विज़ के"
                    isNews -> "Crisp full briefs, real news photos & audio digest • Zero quizzes"
                    isHindi -> "हर 4 दिन में $quizQ-प्रश्नों वाली स्मार्ट रिवीज़न क्विज़!"
                    else -> "Every 4 days: $quizQ-question smart mastery quiz!"
                  },
                  color = GrowthGold.copy(alpha = 0.92f),
                  fontSize = 12.sp,
                  fontWeight = FontWeight.SemiBold,
                  textAlign = TextAlign.Center,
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
              s.activeSubject == Subject.NEWS && isHindi -> "ताज़ा ख़बरें पढ़ें 📰"
              s.activeSubject == Subject.NEWS -> "Read Live News 📰"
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
