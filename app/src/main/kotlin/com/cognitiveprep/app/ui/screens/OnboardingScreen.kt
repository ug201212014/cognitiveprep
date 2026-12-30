package com.cognitiveprep.app.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.Image
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.cognitiveprep.app.R
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cognitiveprep.app.model.AppLanguage
import com.cognitiveprep.app.model.Difficulty
import com.cognitiveprep.app.model.Subject
import com.cognitiveprep.app.ui.MainUiState
import com.cognitiveprep.app.ui.components.CognitivePrepBrainIcon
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
  var step by remember { mutableIntStateOf(0) }
  val s = state.settings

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
    // Soft ambient radial glow orbs (no hard circle edges)
    Box(
      modifier = Modifier
        .size(280.dp)
        .align(Alignment.TopEnd)
        .background(
          Brush.radialGradient(
            listOf(CognitiveTeal.copy(alpha = 0.22f), Color.Transparent),
          ),
        ),
    )
    Box(
      modifier = Modifier
        .size(240.dp)
        .align(Alignment.BottomStart)
        .background(
          Brush.radialGradient(
            listOf(GrowthGold.copy(alpha = 0.20f), Color.Transparent),
          ),
        ),
    )

    Column(
      modifier = Modifier.fillMaxSize(),
      verticalArrangement = Arrangement.SpaceBetween,
    ) {
      // Top progress dots
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          for (i in 0..3) {
            Box(
              modifier = Modifier
                .height(6.dp)
                .clip(RoundedCornerShape(50))
                .background(if (i <= step) CognitiveTeal else Color.White.copy(alpha = 0.2f))
                .then(if (i == step) Modifier.size(width = 28.dp, height = 6.dp) else Modifier.size(width = 12.dp, height = 6.dp)),
            )
          }
        }
        Text(
          text = "Skip",
          color = Color.White.copy(alpha = 0.65f),
          fontSize = 13.sp,
          fontWeight = FontWeight.SemiBold,
          modifier = Modifier.clickable { onFinish() },
        )
      }

      // Main step content
      Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        when (step) {
          0 -> {
            // Frameless floating brain hero artwork (blends seamlessly into Midnight Navy!)
            Box(contentAlignment = Alignment.Center) {
              Box(
                modifier = Modifier
                  .size(230.dp)
                  .background(
                    Brush.radialGradient(
                      listOf(CognitiveTeal.copy(alpha = 0.25f), Color.Transparent),
                    ),
                  ),
              )
              Image(
                painter = painterResource(id = R.drawable.hero_cognitive_prep),
                contentDescription = "CognitivePrep Hero",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                  .size(198.dp)
                  .clip(RoundedCornerShape(36.dp)),
              )
            }
            CognitivePrepWordmark(fontSize = 30.sp, letterSpacing = 1.sp)
            Text(
              text = "LEARN TODAY  |  CRACK TOMORROW",
              color = GrowthGold.copy(alpha = 0.9f),
              fontSize = 12.sp,
              fontWeight = FontWeight.Bold,
              letterSpacing = 1.5.sp,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
              text = "Master Polity, Geography & Sociology from zero — in calm 5-minute daily cards.",
              color = Color.White.copy(alpha = 0.85f),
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
                Text("✓ Verified AI Cards", color = Color(0xFF4ADE80), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Text("•", color = Color.White.copy(alpha = 0.35f))
                Text("No Login Needed", color = CognitiveTeal, fontSize = 12.sp, fontWeight = FontWeight.Bold)
              }
            }
          }

          1 -> {
            Text("🌐", fontSize = 44.sp)
            Text("Choose your language", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
            Text("You can switch anytime with 1 tap.", color = Color.White.copy(alpha = 0.7f), fontSize = 14.sp)
            Spacer(modifier = Modifier.height(8.dp))
            val choices = listOf(
              Triple(AppLanguage.BOTH, "English + हिंदी (Best)", "Read crisp English with simple Hindi right below."),
              Triple(AppLanguage.ENGLISH, "English Only", "Clean distraction-free English concepts & quizzes."),
              Triple(AppLanguage.HINDI, "केवल हिंदी", "सरल देवनागरी हिंदी में कॉन्सेप्ट और क्विज़।"),
            )
            choices.forEach { (lang, title, sub) ->
              val active = s.language == lang
              Surface(
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(18.dp))
                  .clickable { onLanguageChange(lang) },
                color = if (active) Color(0xFF132E52) else NavySurfaceDark,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(if (active) 2.dp else 1.dp, if (active) CognitiveTeal else NavyBorderDark),
              ) {
                Column(modifier = Modifier.padding(16.dp)) {
                  Text(title, color = if (active) CognitiveTeal else Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                  Text(sub, color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp)
                }
              }
            }
          }

          2 -> {
            Text("🎯", fontSize = 44.sp)
            Text("Pick subject & level", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
            Text("Start gentle — even with zero background.", color = Color.White.copy(alpha = 0.7f), fontSize = 14.sp)
            Spacer(modifier = Modifier.height(4.dp))
            Subject.entries.forEach { subj ->
              val active = s.activeSubject == subj
              Surface(
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(16.dp))
                  .clickable { onSubjectChange(subj) },
                color = if (active) Color(0xFF132E52) else NavySurfaceDark,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(if (active) 2.dp else 1.dp, if (active) GrowthGold else NavyBorderDark),
              ) {
                Row(
                  modifier = Modifier.padding(15.dp),
                  horizontalArrangement = Arrangement.spacedBy(12.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Text(subj.emoji, fontSize = 24.sp)
                  Column {
                    Text(subj.labelEn, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    Text(subj.labelHi, color = Color.White.copy(alpha = 0.65f), fontSize = 12.sp)
                  }
                }
              }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              Difficulty.entries.forEach { diff ->
                val active = s.difficulty == diff
                Surface(
                  modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onDifficultyChange(diff) },
                  color = if (active) GrowthGold else NavySurfaceDark,
                  shape = RoundedCornerShape(14.dp),
                  border = BorderStroke(1.dp, if (active) GrowthGold else NavyBorderDark),
                ) {
                  Column(
                    modifier = Modifier.padding(vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                  ) {
                    Text(diff.labelEn, color = if (active) MidnightNavyDeep else Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Text(diff.vibe, color = if (active) MidnightNavy else Color.White.copy(alpha = 0.6f), fontSize = 10.sp)
                  }
                }
              }
            }
          }

          3 -> {
            Text("✨", fontSize = 44.sp)
            Text("Set your calm daily pace", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
            Text("We'll send crisp visual cards every 2–3 hours (8 AM – 9 PM).", color = Color.White.copy(alpha = 0.72f), fontSize = 13.sp, textAlign = TextAlign.Center)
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
                Text("${s.dailyGoal} concepts / day", color = CognitiveTeal, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold)
                Spacer(modifier = Modifier.height(6.dp))
                Slider(
                  value = s.dailyGoal.toFloat(),
                  onValueChange = { onDailyGoalChange(it.roundToInt()) },
                  valueRange = 3f..10f,
                  steps = 6,
                  colors = SliderDefaults.colors(thumbColor = GrowthGold, activeTrackColor = CognitiveTeal),
                )
                Text(
                  "4-day quiz cycle = ${s.dailyGoal * 4} concepts per mini-test",
                  color = GrowthGold.copy(alpha = 0.9f),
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
              .clickable { step-- },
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
          onClick = { if (step < 3) step++ else onFinish() },
          modifier = Modifier
            .weight(1f)
            .height(54.dp),
          shape = RoundedCornerShape(16.dp),
          colors = ButtonDefaults.buttonColors(containerColor = CognitiveTeal, contentColor = MidnightNavyDeep),
        ) {
          Text(
            text = if (step < 3) "Continue →" else "Start Learning ✨",
            fontSize = 16.sp,
            fontWeight = FontWeight.ExtraBold,
          )
        }
      }
    }
  }
}
