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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cognitiveprep.app.model.AppLanguage
import com.cognitiveprep.app.model.Concept
import com.cognitiveprep.app.ui.MainUiState
import com.cognitiveprep.app.ui.QuizConfidence
import com.cognitiveprep.app.ui.components.PillBadge
import com.cognitiveprep.app.ui.components.VerifiedChip
import com.cognitiveprep.app.ui.theme.CognitiveTeal
import com.cognitiveprep.app.ui.theme.EditorialSerif
import com.cognitiveprep.app.ui.theme.ErrorCrimson
import com.cognitiveprep.app.ui.theme.ErrorCrimsonBgDark
import com.cognitiveprep.app.ui.theme.ErrorCrimsonBgLight
import com.cognitiveprep.app.ui.theme.GrowthGold
import com.cognitiveprep.app.ui.theme.LocalIsDarkTheme
import com.cognitiveprep.app.ui.theme.MidnightNavy
import com.cognitiveprep.app.ui.theme.accentColor

@Composable
fun QuizScreen(
  state: MainUiState,
  onConfidenceChange: (QuizConfidence) -> Unit,
  onPickAnswer: (String, Int) -> Unit,
  onNextStep: () -> Unit,
  onShareScore: () -> Unit,
  onRestartCycle: () -> Unit,
  onOpenAudit: (Concept) -> Unit,
) {
  val isDark = LocalIsDarkTheme.current
  val haptics = LocalHapticFeedback.current
  val s = state.settings
  val lang = s.language
  val accent = s.activeSubject.accentColor(isDark)
  val total = state.quizBatch.size
  val current = state.quizBatch.getOrNull(state.quizIndex)
  val progress = if (total == 0) 0f else ((state.quizIndex + if (state.quizFinished) 1 else 0).toFloat() / total.toFloat())

  Column(
    modifier = Modifier
      .fillMaxSize()
      .verticalScroll(rememberScrollState())
      .padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column {
        Text("4-Day Cycle Quiz", fontFamily = EditorialSerif, fontSize = 23.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
        Text("${s.activeSubject.labelEn} • ${s.difficulty.labelEn}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
      }
      if (!state.quizFinished && total > 0) {
        PillBadge("Q${state.quizIndex + 1} / $total", MidnightNavy, GrowthGold)
      }
    }

    LinearProgressIndicator(
      progress = { progress.coerceIn(0f, 1f) },
      modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50)),
      color = CognitiveTeal,
      trackColor = MaterialTheme.colorScheme.outline,
    )

    if (state.quizFinished || current == null) {
      val pct = if (total == 0) 0 else (state.quizScore * 100) / total
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
      ) {
        Column(
          modifier = Modifier.padding(26.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Text(if (pct >= 70) "$pct%" else "$pct%", fontFamily = EditorialSerif, fontSize = 48.sp, fontWeight = FontWeight.Bold, color = CognitiveTeal)
          Text("${state.quizScore} / $total Correct", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onSurface)
          Text(
            text = when {
              state.highConfidenceMisses > 0 ->
                "You had ${state.highConfidenceMisses} high-confidence surprise miss(es) — re-queued into your Revision Deck for faster recall!"
              pct >= 80 -> "Outstanding mastery! Share your score card to challenge friends."
              else -> "Great progress! Missed items are queued for gentle revision."
            },
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            lineHeight = 19.sp,
          )
          Spacer(modifier = Modifier.height(6.dp))
          Button(
            onClick = onShareScore,
            modifier = Modifier.fillMaxWidth().height(50.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = GrowthGold),
          ) {
            Text("Share 'Beat My Score' Card", color = MidnightNavy, fontWeight = FontWeight.ExtraBold)
          }
          OutlinedButton(
            onClick = onRestartCycle,
            modifier = Modifier.fillMaxWidth().height(50.dp),
            shape = RoundedCornerShape(14.dp),
          ) {
            Text("Start Next 4-Day Cycle", fontWeight = FontWeight.Bold)
          }
        }
      }
    } else {
      val chosen = state.quizAnswers[current.id]
      val answered = chosen != null
      val q = current.quiz

      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
      ) {
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            PillBadge(current.termEn, MaterialTheme.colorScheme.surfaceVariant, accent)
            VerifiedChip(onClick = { onOpenAudit(current) })
          }

          if (lang != AppLanguage.HINDI) {
            Text(q.questionEn, fontFamily = EditorialSerif, fontSize = 17.5.sp, fontWeight = FontWeight.Bold, lineHeight = 25.sp, color = MaterialTheme.colorScheme.onSurface)
          }
          if (lang != AppLanguage.ENGLISH) {
            Text(q.questionHi, fontSize = 14.5.sp, lineHeight = 22.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
          }

          // Metacognitive Confidence Selector (before choosing option!)
          if (!answered) {
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
              Text("How sure are you?", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
              Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                QuizConfidence.entries.forEach { conf ->
                  val active = state.selectedConfidence == conf
                  Surface(
                    modifier = Modifier
                      .weight(1f)
                      .clip(RoundedCornerShape(10.dp))
                      .clickable { onConfidenceChange(conf) },
                    color = if (active) MidnightNavy else MaterialTheme.colorScheme.surfaceVariant,
                    border = if (active) BorderStroke(1.dp, GrowthGold) else null,
                    shape = RoundedCornerShape(10.dp),
                  ) {
                    Box(modifier = Modifier.padding(vertical = 7.dp), contentAlignment = Alignment.Center) {
                      Text(conf.label, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = if (active) GrowthGold else MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                  }
                }
              }
            }
          }

          val labels = listOf("A", "B", "C", "D")
          q.optionsEn.indices.forEach { optIdx ->
            val isPicked = chosen == optIdx
            val isCorrect = optIdx == q.correctIndex
            val bg = when {
              answered && isCorrect -> if (isDark) Color(0xFF10323B) else Color(0xFFE0F4F6)
              answered && isPicked && !isCorrect -> if (isDark) ErrorCrimsonBgDark else ErrorCrimsonBgLight
              else -> MaterialTheme.colorScheme.surfaceVariant
            }
            val border = when {
              answered && isCorrect -> CognitiveTeal
              answered && isPicked && !isCorrect -> ErrorCrimson
              else -> Color.Transparent
            }
            Surface(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .clickable(enabled = !answered) {
                  haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                  onPickAnswer(current.id, optIdx)
                },
              color = bg,
              shape = RoundedCornerShape(14.dp),
              border = if (border != Color.Transparent) BorderStroke(1.5.dp, border) else null,
            ) {
              Row(modifier = Modifier.padding(13.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.clip(RoundedCornerShape(9.dp)).background(MaterialTheme.colorScheme.surface).padding(horizontal = 9.dp, vertical = 4.dp)) {
                  Text(labels[optIdx], fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onSurface)
                }
                Column(modifier = Modifier.weight(1f)) {
                  if (lang != AppLanguage.HINDI) Text(q.optionsEn[optIdx], fontSize = 13.sp, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurface)
                  if (lang != AppLanguage.ENGLISH) Text(q.optionsHi[optIdx], fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (answered && isCorrect) Text("✓", color = CognitiveTeal, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                if (answered && isPicked && !isCorrect) Text("✗", color = ErrorCrimson, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
              }
            }
          }

          if (answered) {
            val wasSureMiss = chosen != q.correctIndex && state.quizConfidence[current.id] == QuizConfidence.SURE
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(if (isDark) Color(0xFF132B4F) else Color(0xFFF1F5F9))
                .padding(13.dp),
            ) {
              Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                  text = when {
                    chosen == q.correctIndex -> "Spot on!"
                    wasSureMiss -> "Hyper-Correction Alert — saved for fast review:"
                    else -> "Good try — here's why:"
                  },
                  fontSize = 12.sp,
                  fontWeight = FontWeight.ExtraBold,
                  color = if (chosen == q.correctIndex) CognitiveTeal else GrowthGold,
                )
                if (lang != AppLanguage.HINDI) Text(q.explanationEn, fontSize = 12.sp, lineHeight = 18.sp, color = MaterialTheme.colorScheme.onSurface)
                if (lang != AppLanguage.ENGLISH) Text(q.explanationHi, fontSize = 12.sp, lineHeight = 18.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
              }
            }
            Button(
              onClick = onNextStep,
              modifier = Modifier.fillMaxWidth().height(50.dp),
              shape = RoundedCornerShape(14.dp),
              colors = ButtonDefaults.buttonColors(containerColor = MidnightNavy),
            ) {
              Text(if (state.quizIndex + 1 >= total) "See Final Score →" else "Next Question →", color = CognitiveTeal, fontWeight = FontWeight.Bold)
            }
          }
        }
      }
    }
  }
}
