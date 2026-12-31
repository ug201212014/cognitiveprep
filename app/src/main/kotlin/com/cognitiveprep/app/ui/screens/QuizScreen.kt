package com.cognitiveprep.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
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
import com.cognitiveprep.app.model.Subject
import com.cognitiveprep.app.ui.MainUiState
import com.cognitiveprep.app.ui.QuizConfidence
import com.cognitiveprep.app.ui.components.ConfettiBurstOverlay
import com.cognitiveprep.app.ui.components.MascotCompanionAvatar
import com.cognitiveprep.app.ui.components.PillBadge
import com.cognitiveprep.app.ui.theme.CognitiveTeal
import com.cognitiveprep.app.ui.theme.EditorialSerif
import com.cognitiveprep.app.ui.theme.ErrorCrimsonBgDark
import com.cognitiveprep.app.ui.theme.ErrorCrimsonBgLight
import com.cognitiveprep.app.ui.theme.GrowthGold
import com.cognitiveprep.app.ui.theme.LocalIsDarkTheme
import com.cognitiveprep.app.ui.theme.MidnightNavy
import com.cognitiveprep.app.ui.theme.accentColor
import com.cognitiveprep.app.ui.theme.errorTextColor
import com.cognitiveprep.app.ui.theme.goldTextColor
import com.cognitiveprep.app.ui.theme.tealTextColor

@Composable
fun QuizScreen(
  state: MainUiState,
  onConfidenceChange: (QuizConfidence) -> Unit,
  onPickAnswer: (String, Int) -> Unit,
  onNextStep: () -> Unit,
  onShareScore: () -> Unit,
  onSelectSubject: (Subject) -> Unit,
  onConsumeConfetti: () -> Unit,
  onRestartCycle: () -> Unit,
) {
  val isDark = LocalIsDarkTheme.current
  val haptics = LocalHapticFeedback.current
  val s = state.settings
  val lang = s.language
  val isHindi = lang == AppLanguage.HINDI
  val quizSubject = state.quizSubject
  val accent = quizSubject.accentColor(isDark)
  val total = state.quizBatch.size
  val current = state.quizBatch.getOrNull(state.quizIndex)
  val progress = if (total == 0) 0f else ((state.quizIndex + 1).toFloat() / total.toFloat())
  var showBilingualHindiInBoth by rememberSaveable { mutableStateOf(true) }
  var showReviewMistakes by rememberSaveable { mutableStateOf(false) }
  androidx.compose.runtime.LaunchedEffect(state.quizBatch, state.quizFinished) {
    if (!state.quizFinished) showReviewMistakes = false
  }

  Box(modifier = Modifier.fillMaxSize()) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
          Text(
            text = if (isHindi) "4-दिन साइकिल क्विज़" else "4-Day Cycle Quiz",
            fontFamily = EditorialSerif,
            fontSize = 23.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = if (isHindi) "${quizSubject.labelHi} • ${s.difficulty.labelHi}"
            else "${quizSubject.labelEn} • ${s.difficulty.labelEn}",
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        if (!state.quizFinished && total > 0) {
          PillBadge(
            text = if (isHindi) "प्र.${state.quizIndex + 1} / $total" else "Q${state.quizIndex + 1} / $total",
            bgColor = MidnightNavy,
            textColor = GrowthGold,
          )
        }
      }

      LinearProgressIndicator(
        progress = { progress.coerceIn(0f, 1f) },
        modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50)),
        color = CognitiveTeal,
        trackColor = MaterialTheme.colorScheme.outlineVariant,
      )

      val quizSubjectRowState = rememberLazyListState()
      LaunchedEffect(s.activeSubject) {
        val idx = Subject.entries.indexOf(s.activeSubject)
        if (idx >= 0) quizSubjectRowState.animateScrollToItem(idx)
      }
      LazyRow(
        state = quizSubjectRowState,
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        items(Subject.entries) { subj ->
          val selected = subj == s.activeSubject
          val chipAccent = subj.accentColor(isDark)
          val iconRes = when (subj) {
            Subject.POLITICAL_SCIENCE -> R.drawable.ic_subj_polity
            Subject.GEOGRAPHY -> R.drawable.ic_subj_geo
            Subject.SOCIOLOGY -> R.drawable.ic_subj_soc
            Subject.CURRENT_AFFAIRS -> R.drawable.ic_subj_ca
          }
          FilterChip(
            selected = selected,
            onClick = { onSelectSubject(subj) },
            label = {
              Text(
                text = if (isHindi) subj.labelHi else subj.labelEn,
                fontSize = 12.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
              )
            },
            leadingIcon = {
              Icon(
                painter = painterResource(id = iconRes),
                contentDescription = null,
                modifier = Modifier.size(16.dp),
              )
            },
            colors = FilterChipDefaults.filterChipColors(
              selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
              selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
              selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
              containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
              labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
              iconColor = chipAccent,
            ),
            border = FilterChipDefaults.filterChipBorder(
              enabled = true,
              selected = selected,
              borderColor = MaterialTheme.colorScheme.outlineVariant,
              selectedBorderColor = Color.Transparent,
            ),
          )
        }
      }

      when {
        total == 0 -> {
          ElevatedCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
            elevation = CardDefaults.elevatedCardElevation(defaultElevation = 1.dp),
          ) {
            Column(
              modifier = Modifier.padding(26.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Text(
                text = if (isHindi) "क्विज़ तैयार हो रही है" else "Quiz not ready yet",
                fontFamily = EditorialSerif,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Text(
                text = if (isHindi) "आज के कार्ड देखें ताकि आपकी 4-दिन की क्विज़ बन सके।"
                else "Explore today's cards first so we can build your 4-day revision quiz.",
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
              )
              Button(
                onClick = onRestartCycle,
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                  containerColor = if (isDark) CognitiveTeal else MidnightNavy,
                  contentColor = if (isDark) MidnightNavy else CognitiveTeal,
                ),
              ) {
                Text(if (isHindi) "आज के कार्ड पर जाएँ" else "Back to Today's Cards", fontWeight = FontWeight.Bold)
              }
            }
          }
        }

        state.quizFinished || current == null -> {
          val pct = (state.quizScore * 100) / total
          val animatedPct by animateIntAsState(targetValue = pct, animationSpec = tween(750), label = "quiz_pct")
          ElevatedCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
            elevation = CardDefaults.elevatedCardElevation(defaultElevation = 1.dp),
          ) {
            Column(
              modifier = Modifier.padding(24.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              MascotCompanionAvatar(
                sizeDp = 56.dp,
                ringColor = if (pct >= 70) GrowthGold else CognitiveTeal,
              )
              Text("$animatedPct%", fontFamily = EditorialSerif, fontSize = 48.sp, fontWeight = FontWeight.Bold, color = tealTextColor(isDark))
              Text(
                text = if (isHindi) "${state.quizScore} / $total सही" else "${state.quizScore} / $total Correct",
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Text(
                text = when {
                  state.highConfidenceMisses > 0 ->
                    if (isHindi) "${state.highConfidenceMisses} 'पक्का' उत्तर गलत हुए — रिवीज़न डेक में जोड़ दिए गए हैं ताकि पक्के से याद हो जाएँ!"
                    else "${state.highConfidenceMisses} high-confidence surprise miss(es) saved to your Revision Deck so they stick next time!"
                  pct >= 80 ->
                    if (isHindi) "शानदार प्रदर्शन! अपना स्कोर कार्ड दोस्तों के साथ शेयर करें।"
                    else "Outstanding mastery! Share your score card to challenge friends."
                  else ->
                    if (isHindi) "बढ़िया अभ्यास! गलत सवाल आसान रिवीज़न में जुड़ गए हैं।"
                    else "Great progress! Missed items are queued for gentle revision."
                },
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                lineHeight = 19.sp,
              )

              Spacer(modifier = Modifier.height(4.dp))
              Button(
                onClick = onShareScore,
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = GrowthGold, contentColor = MidnightNavy),
              ) {
                Text(if (isHindi) "स्कोर कार्ड शेयर करें" else "Share 'Beat My Score' Card", fontWeight = FontWeight.ExtraBold)
              }
              OutlinedButton(
                onClick = onRestartCycle,
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = RoundedCornerShape(14.dp),
              ) {
                Text(if (isHindi) "नया 4-दिन साइकिल शुरू करें" else "Start Next 4-Day Cycle", fontWeight = FontWeight.Bold)
              }
              TextButton(onClick = { showReviewMistakes = !showReviewMistakes }) {
                Text(
                  text = if (showReviewMistakes) (if (isHindi) "समीक्षा छिपाएँ ▴" else "Hide Answer Review ▴")
                  else (if (isHindi) "सभी उत्तर देखें ▾" else "Review All Answers ▾"),
                  color = tealTextColor(isDark),
                  fontWeight = FontWeight.Bold,
                )
              }

              AnimatedVisibility(visible = showReviewMistakes) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                  state.quizBatch.forEachIndexed { i, item ->
                    val picked = state.quizAnswers[item.id]
                    val right = picked == item.quiz.correctIndex
                    Surface(
                      modifier = Modifier.fillMaxWidth(),
                      shape = RoundedCornerShape(12.dp),
                      color = MaterialTheme.colorScheme.surfaceContainer,
                    ) {
                      Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(
                          modifier = Modifier.fillMaxWidth(),
                          horizontalArrangement = Arrangement.SpaceBetween,
                          verticalAlignment = Alignment.CenterVertically,
                        ) {
                          val title = when (lang) {
                            AppLanguage.HINDI -> "${i + 1}. ${item.termHi}"
                            AppLanguage.ENGLISH -> "${i + 1}. ${item.termEn}"
                            AppLanguage.BOTH -> "${i + 1}. ${item.termEn} (${item.termHi})"
                          }
                          Text(
                            text = title,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f).padding(end = 8.dp),
                          )
                          Text(
                            text = if (right) "✓" else "✗",
                            color = if (right) tealTextColor(isDark) else errorTextColor(isDark),
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.semantics {
                              contentDescription = if (right) {
                                if (isHindi) "सही उत्तर" else "Correct"
                              } else {
                                if (isHindi) "गलत उत्तर" else "Incorrect"
                              }
                            },
                          )
                        }
                        if (lang != AppLanguage.HINDI) {
                          Text(
                            text = "Answer: ${item.quiz.optionsEn.getOrElse(item.quiz.correctIndex) { "" }}",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                          )
                        }
                        if (lang != AppLanguage.ENGLISH) {
                          Text(
                            text = "सही: ${item.quiz.optionsHi.getOrElse(item.quiz.correctIndex) { "" }}",
                            fontSize = 13.sp,
                            lineHeight = 19.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                          )
                        }
                      }
                    }
                  }
                }
              }
            }
          }
        }

        else -> {
          val chosen = state.quizAnswers[current.id]
          val answered = chosen != null
          val q = current.quiz
          val showHiHere = lang == AppLanguage.HINDI || (lang == AppLanguage.BOTH && showBilingualHindiInBoth)

          ElevatedCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
            elevation = CardDefaults.elevatedCardElevation(defaultElevation = 1.dp),
          ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f, fill = false).padding(end = 6.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                  PillBadge(
                    text = if (lang == AppLanguage.HINDI) current.termHi else current.termEn,
                    bgColor = MaterialTheme.colorScheme.surfaceVariant,
                    textColor = accent,
                  )
                  if (lang == AppLanguage.BOTH) {
                    Text(
                      text = current.termHi,
                      fontSize = 12.sp,
                      fontWeight = FontWeight.Bold,
                      color = accent,
                      modifier = Modifier.padding(start = 4.dp),
                    )
                  }
                }
                if (lang == AppLanguage.BOTH) {
                  Surface(
                    modifier = Modifier
                      .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                      .clip(RoundedCornerShape(50))
                      .clickable(role = Role.Button) { showBilingualHindiInBoth = !showBilingualHindiInBoth },
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(50),
                  ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                      Text(
                        text = if (showBilingualHindiInBoth) "हिं ✓" else "+ हिं",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = tealTextColor(isDark),
                      )
                    }
                  }
                }
              }

              if (lang != AppLanguage.HINDI) {
                Text(q.questionEn, fontFamily = EditorialSerif, fontSize = 17.5.sp, fontWeight = FontWeight.Bold, lineHeight = 25.sp, color = MaterialTheme.colorScheme.onSurface)
              }
              if (showHiHere) {
                Text(q.questionHi, fontSize = 14.5.sp, lineHeight = 22.sp, color = if (isHindi) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant)
              }

              val labels = listOf("A", "B", "C", "D")
              q.optionsEn.take(4).forEachIndexed { optIdx, optEn ->
                val optHi = q.optionsHi.getOrElse(optIdx) { optEn }
                val isPicked = chosen == optIdx
                val isCorrect = optIdx == q.correctIndex
                val bg = when {
                  answered && isCorrect -> if (isDark) Color(0xFF10323B) else Color(0xFFE0F4F6)
                  answered && isPicked && !isCorrect -> if (isDark) ErrorCrimsonBgDark else ErrorCrimsonBgLight
                  else -> MaterialTheme.colorScheme.surfaceVariant
                }
                val border = when {
                  answered && isCorrect -> CognitiveTeal
                  answered && isPicked && !isCorrect -> errorTextColor(isDark)
                  else -> Color.Transparent
                }
                Surface(
                  modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(enabled = !answered, role = Role.Button) {
                      haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                      onPickAnswer(current.id, optIdx)
                    },
                  color = bg,
                  shape = RoundedCornerShape(14.dp),
                  border = if (border != Color.Transparent) BorderStroke(1.5.dp, border) else null,
                ) {
                  Row(modifier = Modifier.padding(13.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                      modifier = Modifier
                        .clip(RoundedCornerShape(9.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                        .padding(horizontal = 9.dp, vertical = 4.dp),
                    ) {
                      Text(labels[optIdx], fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onSurface)
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                      if (lang != AppLanguage.HINDI) Text(optEn, fontSize = 13.5.sp, lineHeight = 19.sp, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurface)
                      if (showHiHere) Text(optHi, fontSize = 13.sp, lineHeight = 20.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (answered && isCorrect) {
                      Text(
                        "✓",
                        color = tealTextColor(isDark),
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 16.sp,
                        modifier = Modifier.semantics { contentDescription = if (isHindi) "सही उत्तर" else "Correct answer" },
                      )
                    }
                    if (answered && isPicked && !isCorrect) {
                      Text(
                        "✗",
                        color = errorTextColor(isDark),
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 16.sp,
                        modifier = Modifier.semantics { contentDescription = if (isHindi) "गलत उत्तर" else "Incorrect answer" },
                      )
                    }
                  }
                }
              }

              if (!answered) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                  Text(
                    text = if (isHindi) "वैकल्पिक: आपको कितना विश्वास है?" else "Confidence check (optional):",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                  Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    QuizConfidence.entries.forEach { conf ->
                      val active = state.selectedConfidence == conf
                      Surface(
                        modifier = Modifier
                          .weight(1f)
                          .heightIn(min = 48.dp)
                          .clip(RoundedCornerShape(50))
                          .clickable(role = Role.RadioButton) { onConfidenceChange(conf) },
                        color = if (active) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                        border = BorderStroke(
                          1.dp,
                          if (active) CognitiveTeal else MaterialTheme.colorScheme.outlineVariant,
                        ),
                        shape = RoundedCornerShape(50),
                      ) {
                        Box(modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp), contentAlignment = Alignment.Center) {
                          Text(
                            text = if (isHindi) conf.labelHi else conf.labelEn,
                            fontSize = 11.5.sp,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            color = if (active) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                          )
                        }
                      }
                    }
                  }
                }
              }

              if (answered) {
                val conf = state.quizConfidence[current.id]
                val wasSureMiss = chosen != q.correctIndex && conf == QuizConfidence.SURE
                val wasHumbleWin = chosen == q.correctIndex && (conf == QuizConfidence.SHAKY || conf == QuizConfidence.GUESSING)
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
                        wasHumbleWin -> if (isHindi) "ईमानदार प्रयास और बिल्कुल सही जवाब! ✨" else "Honest guess & you nailed it! ✨"
                        chosen == q.correctIndex -> if (isHindi) "बिल्कुल सही!" else "Spot on!"
                        wasSureMiss -> if (isHindi) "अरे! पक्का लगा पर गलत हुआ — रिवीज़न में जोड़ दिया:" else "Tricky one! Saved to Revision so it sticks:"
                        else -> if (isHindi) "अच्छा प्रयास — सही व्याख्या:" else "Good try — here's why:"
                      },
                      fontSize = 12.5.sp,
                      fontWeight = FontWeight.ExtraBold,
                      color = if (chosen == q.correctIndex) tealTextColor(isDark) else goldTextColor(isDark),
                    )
                    if (lang != AppLanguage.HINDI) Text(q.explanationEn, fontSize = 12.5.sp, lineHeight = 18.sp, color = MaterialTheme.colorScheme.onSurface)
                    if (showHiHere) Text(q.explanationHi, fontSize = 13.sp, lineHeight = 19.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                  }
                }
                Button(
                  onClick = onNextStep,
                  modifier = Modifier.fillMaxWidth().height(50.dp),
                  shape = RoundedCornerShape(14.dp),
                  colors = ButtonDefaults.buttonColors(
                    containerColor = if (isDark) CognitiveTeal else MidnightNavy,
                    contentColor = if (isDark) MidnightNavy else CognitiveTeal,
                  ),
                ) {
                  Text(
                    text = when {
                      state.quizIndex + 1 >= total && isHindi -> "अंतिम स्कोर देखें →"
                      state.quizIndex + 1 >= total -> "See Final Score →"
                      isHindi -> "अगला सवाल →"
                      else -> "Next Question →"
                    },
                    fontWeight = FontWeight.Bold,
                  )
                }
              }
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(16.dp))
    }
    ConfettiBurstOverlay(triggerKey = state.quizConfettiEventId, onFinished = onConsumeConfetti)
  }
}
