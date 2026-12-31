package com.cognitiveprep.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.PagerSnapDistance
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cognitiveprep.app.R
import com.cognitiveprep.app.data.ConceptExtras
import com.cognitiveprep.app.data.GlossaryEntry
import com.cognitiveprep.app.model.AppLanguage
import com.cognitiveprep.app.model.Concept
import com.cognitiveprep.app.model.ExamTrack
import com.cognitiveprep.app.model.Subject
import com.cognitiveprep.app.ui.MainUiState
import com.cognitiveprep.app.utils.NewsImageState
import com.cognitiveprep.app.utils.openVerifiedArticle
import com.cognitiveprep.app.utils.rememberRemoteNewsImageState
import com.cognitiveprep.app.ui.components.AnimatedAudioWaveform
import com.cognitiveprep.app.ui.components.AnimatedProgressRing
import com.cognitiveprep.app.ui.components.CognitivePrepBrandRow
import com.cognitiveprep.app.ui.components.ConfettiBurstOverlay
import com.cognitiveprep.app.ui.components.LanguageSelectorPill
import com.cognitiveprep.app.ui.components.MascotCompanionAvatar
import com.cognitiveprep.app.ui.components.PillBadge
import com.cognitiveprep.app.ui.components.isFreshConcept
import com.cognitiveprep.app.ui.theme.CognitiveTeal
import com.cognitiveprep.app.ui.theme.EditorialSerif
import com.cognitiveprep.app.ui.theme.ErrorCrimsonBgDark
import com.cognitiveprep.app.ui.theme.ErrorCrimsonBgLight
import com.cognitiveprep.app.ui.theme.GrowthGold
import com.cognitiveprep.app.ui.theme.GrowthGoldSoft
import com.cognitiveprep.app.ui.theme.LocalIsDarkTheme
import com.cognitiveprep.app.ui.theme.MidnightNavy
import com.cognitiveprep.app.ui.theme.accentColor
import com.cognitiveprep.app.ui.theme.errorTextColor
import com.cognitiveprep.app.ui.theme.goldTextColor
import com.cognitiveprep.app.ui.theme.tealTextColor
import com.cognitiveprep.app.ui.theme.tintColor
import java.util.Calendar
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
  state: MainUiState,
  onLanguageChange: (AppLanguage) -> Unit,
  onSubjectChange: (Subject) -> Unit,
  onExamChange: (ExamTrack) -> Unit,
  onRefreshLiveNews: () -> Unit,
  onToggleLearned: (String) -> Unit,
  onToggleBookmark: (String) -> Unit,
  onToggleFollowUp: (String) -> Unit,
  onFlipCard: (String) -> Unit,
  onPickBackQuizOption: (String, Int, Boolean) -> Unit,
  onSpeak: (Concept) -> Unit,
  onPlayAll: (Int) -> Unit,
  onSkipPlaylist: (Int) -> Unit,
  onCycleAudioSpeed: () -> Unit,
  onShare: (Concept) -> Unit,
  onSendCard: (Concept) -> Unit,
  onOpenRecap: () -> Unit,
  onOpenSettings: () -> Unit,
  onOpenQuiz: () -> Unit,
  onAdvanceDay: () -> Unit,
  onConsumeDayConfetti: () -> Unit,
  onConsumeDeepLink: () -> Unit,
) {
  val isDark = LocalIsDarkTheme.current
  val s = state.settings
  val isHindi = s.language == AppLanguage.HINDI
  val batch = state.dailyBatch
  val isNewsMode = s.activeSubject == Subject.NEWS
  val pagerState = rememberPagerState(pageCount = { batch.size.coerceAtLeast(1) })
  val scope = rememberCoroutineScope()
  val scrollState = rememberScrollState()
  var showLangBar by rememberSaveable { mutableStateOf(false) }
  var showAdvanceConfirm by rememberSaveable { mutableStateOf(false) }

  // Reset Exam CA pager safely when active exam, day, or batch changes (never hijack Live News)
  val batchKey = remember(s.activeSubject, s.activeExam, s.cycleDay, batch.size, batch.firstOrNull()?.id) {
    "${s.activeSubject.key}-${s.activeExam.key}-${s.cycleDay}-${batch.size}-${batch.firstOrNull()?.id}"
  }
  LaunchedEffect(batchKey, isNewsMode) {
    if (!isNewsMode && state.deepLinkConceptId == null && batch.isNotEmpty()) {
      pagerState.scrollToPage(0)
    }
  }

  // Deep-link jump for Exam CA cards only (Live News deep link handled by newsPagerState)
  LaunchedEffect(state.deepLinkConceptId, batch, isNewsMode) {
    if (isNewsMode) return@LaunchedEffect
    val targetId = state.deepLinkConceptId ?: return@LaunchedEffect
    val idx = batch.indexOfFirst { it.id == targetId }
    if (idx >= 0) {
      pagerState.animateScrollToPage(idx)
      onConsumeDeepLink()
    }
  }

  val todayDoneCount = remember(batch, s.todayCompletedIds) {
    batch.count { it.id in s.todayCompletedIds }
  }
  val isDayComplete = batch.isNotEmpty() && todayDoneCount >= batch.size

  val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
  val greeting = when {
    isHindi -> when {
      hour < 12 -> "सुप्रभात"
      hour < 17 -> "नमस्ते"
      else -> "शुभ संध्या"
    }
    hour < 12 -> "Good morning"
    hour < 17 -> "Good afternoon"
    else -> "Good evening"
  }

  val daysLeft = 4 - s.cycleDay
  val cycleStatus = when {
    s.cycleDay == 4 -> if (isHindi) "4-दिन की क्विज़ तैयार" else "Quiz Unlocked"
    daysLeft == 1 -> if (isHindi) "क्विज़ में 1 दिन" else "1 day to quiz"
    else -> if (isHindi) "क्विज़ में $daysLeft दिन" else "$daysLeft days to quiz"
  }

  if (showAdvanceConfirm) {
    AlertDialog(
      onDismissRequest = { showAdvanceConfirm = false },
      title = {
        Text(
          text = if (isHindi) "अगले दिन पर जाएँ?" else "Move to Next Day?",
          fontFamily = EditorialSerif,
          fontWeight = FontWeight.Bold,
        )
      },
      text = {
        Text(
          text = if (isHindi) "आपने आज के $todayDoneCount / ${batch.size} कार्ड पूरे किए हैं। क्या आप अभी अगला दिन अनलॉक करना चाहते हैं?"
          else "You've learned $todayDoneCount of ${batch.size} cards today. Advance to the next day anyway?",
        )
      },
      confirmButton = {
        Button(
          onClick = {
            showAdvanceConfirm = false
            onAdvanceDay()
            scope.launch { pagerState.scrollToPage(0) }
          },
          colors = ButtonDefaults.buttonColors(containerColor = CognitiveTeal, contentColor = MidnightNavy),
        ) {
          Text(if (isHindi) "हाँ, आगे बढ़ें" else "Next Day →", fontWeight = FontWeight.Bold)
        }
      },
      dismissButton = {
        TextButton(onClick = { showAdvanceConfirm = false }) {
          Text(if (isHindi) "यहीं रहें" else "Stay Here")
        }
      },
    )
  }

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val compactViewport = maxHeight < 620.dp
    Column(
      modifier = Modifier
        .fillMaxSize()
        .then(if (compactViewport && !isNewsMode) Modifier.verticalScroll(scrollState) else Modifier)
        .padding(horizontal = 16.dp, vertical = 6.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Dedicated distraction-free Newsroom state (NO exam chips, NO source filter chips)
        val newsPagerState = rememberPagerState(pageCount = { batch.size.coerceAtLeast(1) })
        val newsBatchKey = if (isNewsMode) "${batch.size}-${batch.firstOrNull()?.id}" else ""
        var lastNewsBatchKey by rememberSaveable { mutableStateOf(newsBatchKey) }

        LaunchedEffect(newsBatchKey, isNewsMode) {
          if (isNewsMode && newsBatchKey != lastNewsBatchKey) {
            lastNewsBatchKey = newsBatchKey
            if (state.deepLinkConceptId == null && !state.isAudioPlaying && batch.isNotEmpty()) {
              newsPagerState.scrollToPage(0)
            }
          } else if (!isNewsMode) {
            lastNewsBatchKey = ""
          }
        }
        // Brand Header + 48dp touch Language selector (+ Settings/Mode switch in distraction-free News mode)
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          CognitivePrepBrandRow(iconSize = 26.dp, fontSize = 16.sp)
          Row(
            modifier = Modifier.weight(1f, fill = false),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            if (!isNewsMode) {
              Text(
                text = greeting,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f, fill = false),
              )
            }
            Surface(
              modifier = Modifier
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(50))
                .clickable(
                  role = Role.Button,
                  onClickLabel = if (isHindi) "भाषा बदलें" else "Change language",
                ) { showLangBar = !showLangBar },
              color = MaterialTheme.colorScheme.primaryContainer,
              shape = RoundedCornerShape(50),
            ) {
              Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                Text(
                  text = "${s.language.label} ▾",
                  fontSize = 11.sp,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
              }
            }
            if (isNewsMode) {
              Surface(
                modifier = Modifier
                  .size(48.dp)
                  .clip(CircleShape)
                  .semantics(mergeDescendants = true) {
                    contentDescription = if (isHindi) "सेटिंग्स और परीक्षा मोड" else "Settings & Exam Mode"
                  }
                  .clickable(role = Role.Button, onClick = onOpenSettings),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                shape = CircleShape,
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Text(
                    text = "⚙",
                    fontSize = 18.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.clearAndSetSemantics { },
                  )
                }
              }
            }
          }
        }

        AnimatedVisibility(visible = showLangBar) {
          LanguageSelectorPill(
            selected = s.language,
            onSelect = {
              onLanguageChange(it)
              showLangBar = false
            },
            modifier = Modifier.fillMaxWidth(),
          )
        }

        // (Newsroom state initialized above before layout split)
        LaunchedEffect(state.speakingConceptId, isNewsMode, state.isAudioPlaying) {
          if (!isNewsMode || !state.isAudioPlaying) return@LaunchedEffect
          val activeId = state.speakingConceptId ?: return@LaunchedEffect
          val idx = batch.indexOfFirst { it.id == activeId }
          if (idx >= 0 && idx != newsPagerState.currentPage) {
            newsPagerState.animateScrollToPage(idx)
          }
        }
        LaunchedEffect(state.deepLinkConceptId, batch, isNewsMode) {
          if (!isNewsMode) return@LaunchedEffect
          val targetId = state.deepLinkConceptId ?: return@LaunchedEffect
          val idx = batch.indexOfFirst { it.id == targetId }
          if (idx >= 0) {
            newsPagerState.animateScrollToPage(idx)
            onConsumeDeepLink()
          }
        }

        // Only show Exam Track rail when in Exam CA mode (never clutter Live News screen with exams)
        if (!isNewsMode) {
          val selectorRowState = rememberLazyListState()
          LaunchedEffect(s.activeSubject, s.activeExam) {
            val targetIdx = 2 + ExamTrack.entries.indexOf(s.activeExam)
            if (targetIdx >= 0) selectorRowState.animateScrollToItem(targetIdx.coerceAtLeast(0))
          }
          val pulseTransition = rememberInfiniteTransition(label = "live_pulse")
          val pulseScale by pulseTransition.animateFloat(
            initialValue = 0.85f,
            targetValue = 1.18f,
            animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing), RepeatMode.Reverse),
            label = "live_dot_scale",
          )
          LazyRow(
            state = selectorRowState,
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            item(key = "track_news") {
              FilterChip(
                selected = false,
                onClick = {
                  onSubjectChange(Subject.NEWS)
                },
                leadingIcon = {
                  Box(
                    modifier = Modifier
                      .size(8.dp)
                      .graphicsLayer { scaleX = pulseScale; scaleY = pulseScale }
                      .clip(CircleShape)
                      .background(Color(0xFFEF4444)),
                  )
                },
                label = {
                  Text(
                    text = if (isHindi) "ताज़ा ख़बरें" else "Live News",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                  )
                },
                colors = FilterChipDefaults.filterChipColors(
                  containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                  labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                ),
                border = FilterChipDefaults.filterChipBorder(
                  enabled = true,
                  selected = false,
                  borderColor = Subject.NEWS.accentColor(isDark).copy(alpha = 0.45f),
                  selectedBorderColor = Color.Transparent,
                ),
              )
            }
            item(key = "divider_news_exams") {
              VerticalDivider(
                modifier = Modifier.height(22.dp),
                thickness = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant,
              )
            }
            items(ExamTrack.entries, key = { it.key }) { exam ->
              val selected = s.activeExam == exam
              val examAccent = exam.accentColor(isDark)
              FilterChip(
                selected = selected,
                onClick = {
                  onExamChange(exam)
                  onSubjectChange(Subject.CURRENT_AFFAIRS)
                  scope.launch { pagerState.scrollToPage(0) }
                },
                label = {
                  Text(
                    text = exam.shortTag,
                    fontSize = 12.sp,
                    fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                  )
                },
                colors = FilterChipDefaults.filterChipColors(
                  selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                  selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                  containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                  labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                ),
                border = FilterChipDefaults.filterChipBorder(
                  enabled = true,
                  selected = selected,
                  borderColor = examAccent.copy(alpha = 0.42f),
                  selectedBorderColor = Color.Transparent,
                ),
              )
            }
          }
        }

        if (isNewsMode) {
          // Dedicated Newsroom Digest Header (Zero Exam Chips, Zero Source Filter Chips, Zero 48h Clutter)
          val isMorning = hour in 5..14
          val curIdx = if (batch.isEmpty()) 0 else newsPagerState.currentPage.coerceIn(0, batch.lastIndex)
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(16.dp))
              .background(
                Brush.linearGradient(
                  if (isMorning) listOf(MidnightNavy, Color(0xFF15375D))
                  else listOf(MidnightNavy, Color(0xFF0E3439)),
                ),
              )
              .padding(horizontal = 14.dp, vertical = 10.dp),
          ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f).padding(end = 6.dp)) {
                  Text(
                    text = when {
                      isMorning && isHindi -> "☀️ प्रातः समाचार"
                      isMorning -> "☀️ Morning News"
                      isHindi -> "🌙 संध्या समाचार"
                      else -> "🌙 Evening News"
                    },
                    color = Color.White,
                    fontFamily = EditorialSerif,
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  val storyDateText = batch.getOrNull(curIdx)?.dateLabel.orEmpty()
                    .ifBlank { java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date()) }
                  Text(
                    text = if (batch.isEmpty()) {
                      if (isHindi) "ताज़ा ख़बरें लोड हो रही हैं..." else "Loading news..."
                    } else {
                      storyDateText
                    },
                    color = Color.White.copy(alpha = 0.78f),
                    fontSize = 11.sp,
                  )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                  Surface(
                    modifier = Modifier
                      .heightIn(min = 40.dp)
                      .clip(RoundedCornerShape(10.dp))
                      .clickable(role = Role.Button) { onPlayAll(curIdx) },
                    color = if (state.isAudioPlaying) GrowthGold else Color.White.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(10.dp),
                  ) {
                    Row(
                      modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                      if (state.isAudioPlaying) {
                        AnimatedAudioWaveform(color = MidnightNavy, modifier = Modifier.width(12.dp))
                        Text(if (isHindi) "रोकें" else "Stop", color = MidnightNavy, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                      } else {
                        Text(if (isHindi) "▶ सुनें" else "▶ Listen", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                      }
                    }
                  }
                  Surface(
                    modifier = Modifier
                      .heightIn(min = 40.dp)
                      .clip(RoundedCornerShape(10.dp))
                      .clickable(role = Role.Button, enabled = !state.isSyncingLiveNews) { onRefreshLiveNews() },
                    color = Color.White.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(10.dp),
                  ) {
                    Row(
                      modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                      if (state.isSyncingLiveNews) {
                        CircularProgressIndicator(modifier = Modifier.size(11.dp), strokeWidth = 2.dp, color = CognitiveTeal)
                      }
                      Text(
                        text = if (state.isSyncingLiveNews) (if (isHindi) "लाइव..." else "Sync...") else "↻ Live",
                        color = GrowthGold,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                      )
                    }
                  }
                }
              }
              val progress = if (batch.isEmpty()) 0f else (curIdx + 1).toFloat() / batch.size.toFloat()
              LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier.fillMaxWidth().height(3.dp).clip(RoundedCornerShape(50)),
                color = CognitiveTeal,
                trackColor = Color.White.copy(alpha = 0.18f),
              )
            }
          }

          // Compact Mini Audio Player Bar (shown ONLY while listening hands-free)
          AnimatedVisibility(visible = state.isAudioPlaying && state.activePlaylistIds.isNotEmpty()) {
            val activePos = state.activePlaylistIds.indexOf(state.speakingConceptId).takeIf { it >= 0 } ?: curIdx
            Surface(
              modifier = Modifier.fillMaxWidth(),
              shape = RoundedCornerShape(14.dp),
              color = if (isDark) Color(0xFF0E2C34) else Color(0xFFE6F6F8),
              border = BorderStroke(1.dp, CognitiveTeal.copy(alpha = 0.55f)),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Row(
                  modifier = Modifier.weight(1f),
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  AnimatedAudioWaveform(color = tealTextColor(isDark), modifier = Modifier.width(14.dp))
                  Text(
                    text = if (isHindi) "ख़बर ${activePos + 1} / ${state.activePlaylistIds.size}"
                    else "Playing ${activePos + 1} / ${state.activePlaylistIds.size}",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurface,
                  )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
                  listOf(
                    "⏮" to { onSkipPlaylist(-1) },
                    "⏹" to { onPlayAll(activePos) },
                    "⏭" to { onSkipPlaylist(1) },
                  ).forEachIndexed { bIdx, (glyph, action) ->
                    Box(
                      modifier = Modifier
                        .defaultMinSize(minWidth = 40.dp, minHeight = 40.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(role = Role.Button, onClick = action),
                      contentAlignment = Alignment.Center,
                    ) {
                      Text(
                        text = glyph,
                        fontSize = 14.sp,
                        color = if (bIdx == 1) tealTextColor(isDark) else MaterialTheme.colorScheme.onSurface,
                      )
                    }
                  }
                  Surface(
                    modifier = Modifier
                      .defaultMinSize(minHeight = 36.dp)
                      .clip(RoundedCornerShape(50))
                      .clickable(role = Role.Button, onClick = onCycleAudioSpeed),
                    color = CognitiveTeal.copy(alpha = 0.18f),
                    shape = RoundedCornerShape(50),
                  ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)) {
                      Text(
                        text = "${state.audioSpeedRate}x",
                        fontSize = 11.sp,
                        maxLines = 1,
                        fontWeight = FontWeight.ExtraBold,
                        color = tealTextColor(isDark),
                      )
                    }
                  }
                }
              }
            }
          }

          // Buttery Inshorts-style vertical swipe News Reader (no nested PullToRefresh gesture stealing)
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .weight(1f),
          ) {
            if (batch.isNotEmpty()) {
              val newsFlingBehavior = PagerDefaults.flingBehavior(
                state = newsPagerState,
                pagerSnapDistance = PagerSnapDistance.atMost(1),
                snapPositionalThreshold = 0.20f,
                snapAnimationSpec = spring(
                  dampingRatio = Spring.DampingRatioNoBouncy,
                  stiffness = Spring.StiffnessMedium,
                ),
              )
              VerticalPager(
                state = newsPagerState,
                beyondViewportPageCount = 2,
                flingBehavior = newsFlingBehavior,
                key = { page -> batch.getOrNull(page)?.id ?: page },
                modifier = Modifier.fillMaxSize(),
                pageSpacing = 12.dp,
              ) { page ->
                val newsItem = batch.getOrNull(page) ?: return@VerticalPager
                val nextNewsItem = batch.getOrNull(page + 1)
                val thisCardPlaying = state.isAudioPlaying && state.speakingConceptId == newsItem.id
                LiveNewsStoryCard(
                  concept = newsItem,
                  nextHeadline = nextNewsItem?.let { if (isHindi && it.hasNativeHindi) it.termHi else it.termEn },
                  language = s.language,
                  isPlayingThisCard = thisCardPlaying,
                  compactViewport = compactViewport,
                  onSpeak = { onSpeak(newsItem) },
                  onShare = { onShare(newsItem) },
                  onNextStory = {
                    if (nextNewsItem != null) {
                      scope.launch { newsPagerState.animateScrollToPage(page + 1) }
                    }
                  },
                )
              }
            } else {
              ElevatedCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
              ) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                  Text(
                    text = if (isHindi) "ताज़ा ख़बरें लोड करने के लिए नीचे खींचें या Live पर टैप करें।"
                    else "Pull down or tap ↻ Live to load the latest news stories.",
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                  Button(
                    onClick = onRefreshLiveNews,
                    colors = ButtonDefaults.buttonColors(containerColor = CognitiveTeal, contentColor = MidnightNavy),
                  ) {
                    Text(if (isHindi) "↻ अभी ख़बरें लाएँ" else "↻ Load Live News", fontWeight = FontWeight.Bold)
                  }
                }
              }
            }
          }
        } else {
          // Exam CA Mode: Midnight Navy 4-Day Cycle Strip + Day Complete + Horizontal Flashcard Pager
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(18.dp))
              .background(Brush.linearGradient(listOf(MidnightNavy, Color(0xFF132B4F))))
              .padding(horizontal = 14.dp, vertical = 10.dp),
          ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f).padding(end = 6.dp)) {
                  Text(
                    text = if (isHindi) "${s.activeExam.shortTag} • दिन ${s.cycleDay}/4 • $cycleStatus"
                    else "${s.activeExam.shortTag} • DAY ${s.cycleDay}/4 • $cycleStatus",
                    color = Color.White,
                    fontFamily = EditorialSerif,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                  AnimatedProgressRing(done = todayDoneCount, total = batch.size, sizeDp = 34.dp)
                  PillBadge(
                    text = if (isHindi) "${s.streakDays} दिन स्ट्रीक" else "${s.streakDays}d Streak",
                    bgColor = Color.White.copy(alpha = 0.14f),
                    textColor = GrowthGold,
                  )
                }
              }

              Row(horizontalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.fillMaxWidth()) {
                for (d in 1..4) {
                  val done = d < s.cycleDay
                  val cur = d == s.cycleDay
                  Box(
                    modifier = Modifier
                      .weight(1f)
                      .height(4.dp)
                      .clip(RoundedCornerShape(50))
                      .background(when {
                        cur -> GrowthGold
                        done -> CognitiveTeal
                        else -> Color.White.copy(alpha = 0.2f)
                      }),
                  )
                }
              }

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Surface(
                  modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(role = Role.Button) { onPlayAll(0) },
                  color = if (state.isAudioPlaying) GrowthGold else Color.White.copy(alpha = 0.14f),
                  shape = RoundedCornerShape(10.dp),
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    if (state.isAudioPlaying) {
                      AnimatedAudioWaveform(color = MidnightNavy, modifier = Modifier.width(14.dp))
                      Spacer(Modifier.width(4.dp))
                      Text(if (isHindi) "रोकें" else "Stop", color = MidnightNavy, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    } else {
                      Text(if (isHindi) "▶ सुनें" else "▶ Listen All", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                  }
                }
                Surface(
                  modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(role = Role.Button) { onOpenRecap() },
                  color = Color.White.copy(alpha = 0.14f),
                  shape = RoundedCornerShape(10.dp),
                ) {
                  Box(modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp), contentAlignment = Alignment.Center) {
                    Text(if (isHindi) "1मि. दोहराई" else "1m Recap", color = GrowthGold, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                  }
                }
                Surface(
                  modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(role = Role.Button) {
                      if (s.cycleDay == 4) onOpenQuiz()
                      else if (todayDoneCount == 0) showAdvanceConfirm = true
                      else {
                        onAdvanceDay()
                        scope.launch { pagerState.scrollToPage(0) }
                      }
                    },
                  color = if (s.cycleDay == 4) CognitiveTeal else Color.White.copy(alpha = 0.22f),
                  border = if (s.cycleDay == 4) null else BorderStroke(1.dp, CognitiveTeal.copy(alpha = 0.7f)),
                  shape = RoundedCornerShape(10.dp),
                ) {
                  Box(modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp), contentAlignment = Alignment.Center) {
                    Text(
                      text = if (s.cycleDay == 4) (if (isHindi) "क्विज़ →" else "Quiz →")
                      else (if (isHindi) "अगला दिन →" else "Next Day →"),
                      color = if (s.cycleDay == 4) MidnightNavy else Color.White,
                      fontSize = 11.sp,
                      fontWeight = FontWeight.ExtraBold,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                }
              }
            }
          }

          AnimatedVisibility(visible = isDayComplete) {
            Surface(
              modifier = Modifier.fillMaxWidth(),
              shape = RoundedCornerShape(18.dp),
              color = if (isDark) Color(0xFF0D2E36) else Color(0xFFE0F4F6),
              border = BorderStroke(1.5.dp, CognitiveTeal),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Row(
                  modifier = Modifier.weight(1f).padding(end = 8.dp),
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  MascotCompanionAvatar(sizeDp = 40.dp, ringColor = CognitiveTeal)
                  Column {
                    Text(
                      text = if (isHindi) "🎉 दिन ${s.cycleDay} पूरा हुआ!" else "🎉 Day ${s.cycleDay} Complete!",
                      fontFamily = EditorialSerif,
                      fontSize = 15.5.sp,
                      fontWeight = FontWeight.Bold,
                      color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                      text = if (isHindi) "सभी ${batch.size} कार्ड सीख लिए — दोहराई करें या आगे बढ़ें।"
                      else "All ${batch.size} cards learned today! Try Recap or next day.",
                      fontSize = 11.5.sp,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }
                Button(
                  onClick = {
                    if (s.cycleDay == 4) onOpenQuiz()
                    else {
                      onAdvanceDay()
                      scope.launch { pagerState.scrollToPage(0) }
                    }
                  },
                  modifier = Modifier.heightIn(min = 48.dp),
                  contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                  shape = RoundedCornerShape(12.dp),
                  colors = ButtonDefaults.buttonColors(containerColor = CognitiveTeal, contentColor = MidnightNavy),
                ) {
                  Text(
                    text = if (s.cycleDay == 4) (if (isHindi) "क्विज़ →" else "Quiz →")
                    else (if (isHindi) "दिन ${s.cycleDay + 1} →" else "Day ${s.cycleDay + 1} →"),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                  )
                }
              }
            }
          }

          // Story progress indicators + HorizontalPager for Exam CA Study Cards
          if (batch.isNotEmpty()) {
            val safeCurrentPage = pagerState.currentPage.coerceIn(0, batch.lastIndex)
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                batch.forEachIndexed { idx, c ->
                  val doneToday = c.id in s.todayCompletedIds
                  val isCurrent = idx == safeCurrentPage
                  Box(
                    modifier = Modifier
                      .weight(1f)
                      .height(24.dp)
                      .clip(RoundedCornerShape(50))
                      .semantics(mergeDescendants = true) {
                        contentDescription = if (isHindi) "कार्ड ${idx + 1} / ${batch.size}" else "Card ${idx + 1} of ${batch.size}"
                      }
                      .clickable(role = Role.Tab) {
                        scope.launch { pagerState.animateScrollToPage(idx) }
                      },
                    contentAlignment = Alignment.Center,
                  ) {
                    Box(
                      modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(50))
                        .background(when {
                          doneToday -> GrowthGold
                          isCurrent -> CognitiveTeal
                          else -> MaterialTheme.colorScheme.outlineVariant
                        }),
                    )
                  }
                }
              }
              Text(
                text = "${safeCurrentPage + 1} / ${batch.size}  •  " +
                  (if (isHindi) "$todayDoneCount/${batch.size} आज" else "$todayDoneCount/${batch.size} done"),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }

            HorizontalPager(
              state = pagerState,
              key = { page -> batch.getOrNull(page)?.id ?: page },
              modifier = Modifier
                .fillMaxWidth()
                .then(if (compactViewport) Modifier.height(440.dp) else Modifier.weight(1f)),
              contentPadding = PaddingValues(end = 14.dp),
              pageSpacing = 10.dp,
            ) { page ->
              val concept = batch.getOrNull(page) ?: return@HorizontalPager
              val isFlipped = concept.id in state.flippedConceptIds
              val thisCardPlaying = state.isAudioPlaying && state.speakingConceptId == concept.id
              val hasNextCard = page < batch.lastIndex
              FlipStoryFlashcard(
                concept = concept,
                language = s.language,
                isFlipped = isFlipped,
                isSaved = concept.id in s.bookmarkedIds,
                isFollowed = concept.id in s.followedIds,
                isDoneToday = concept.id in s.todayCompletedIds,
                isPlayingThisCard = thisCardPlaying,
                hasNextCard = hasNextCard,
                pageOffsetProvider = {
                  ((pagerState.currentPage - page) + pagerState.currentPageOffsetFraction).coerceIn(-1f, 1f)
                },
                chosenBackOption = state.backQuizChoices[concept.id],
                onFlip = { onFlipCard(concept.id) },
                onToggleLearned = { onToggleLearned(concept.id) },
                onAdvanceCard = {
                  if (hasNextCard) {
                    scope.launch { pagerState.animateScrollToPage((page + 1).coerceAtMost(batch.lastIndex)) }
                  }
                },
                onPickBackOption = { optIdx ->
                  onPickBackQuizOption(concept.id, optIdx, optIdx == concept.quiz.correctIndex)
                },
                onToggleBookmark = { onToggleBookmark(concept.id) },
                onToggleFollowUp = { onToggleFollowUp(concept.id) },
                onSpeak = { onSpeak(concept) },
                onShare = { onShare(concept) },
                onSendCard = { onSendCard(concept) },
              )
            }
          } else {
            ElevatedCard(
              modifier = Modifier.fillMaxWidth(),
              shape = RoundedCornerShape(20.dp),
              colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
            ) {
              Text(
                text = if (isHindi) "इस परीक्षा के कार्ड लोड हो रहे हैं — कृपया थोड़ी देर बाद देखें।"
                else "Cards for this exam are syncing — check back shortly or switch exams above.",
                fontSize = 14.sp,
                lineHeight = 20.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(20.dp),
              )
            }
          }
        }
    }
    ConfettiBurstOverlay(triggerKey = state.dayConfettiEventId, onFinished = onConsumeDayConfetti)
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FlipStoryFlashcard(
  concept: Concept,
  language: AppLanguage,
  isFlipped: Boolean,
  isSaved: Boolean,
  isFollowed: Boolean,
  isDoneToday: Boolean,
  isPlayingThisCard: Boolean,
  hasNextCard: Boolean,
  pageOffsetProvider: () -> Float,
  chosenBackOption: Int?,
  onFlip: () -> Unit,
  onToggleLearned: () -> Unit,
  onAdvanceCard: () -> Unit,
  onPickBackOption: (Int) -> Unit,
  onToggleBookmark: () -> Unit,
  onToggleFollowUp: () -> Unit,
  onSpeak: () -> Unit,
  onShare: () -> Unit,
  onSendCard: () -> Unit,
) {
  val isDark = LocalIsDarkTheme.current
  val isHindi = language == AppLanguage.HINDI
  val haptics = LocalHapticFeedback.current
  val accent = concept.subjectEnum.accentColor(isDark)
  val tint = concept.subjectEnum.tintColor(isDark)
  val cardSurface = MaterialTheme.colorScheme.surfaceContainerLowest
  val bridge = remember(concept.id) { ConceptExtras.forConcept(concept) }
  var selectedGlossary by remember(concept.id) { mutableStateOf<GlossaryEntry?>(null) }
  var expandConnect by remember(concept.id) { mutableStateOf(false) }

  val rotation by animateFloatAsState(
    targetValue = if (isFlipped) 180f else 0f,
    animationSpec = spring(stiffness = Spring.StiffnessLow),
    label = "card_flip",
  )

  ElevatedCard(
    modifier = Modifier
      .fillMaxSize()
      .graphicsLayer {
        rotationY = rotation
        cameraDistance = 14f * density
      },
    shape = RoundedCornerShape(24.dp),
    colors = CardDefaults.elevatedCardColors(containerColor = cardSurface),
    elevation = CardDefaults.elevatedCardElevation(defaultElevation = if (isDark) 2.dp else 3.dp),
  ) {
    val showBack = rotation > 90f
    val faceScrollState = remember(concept.id, showBack) { ScrollState(0) }
    Column(modifier = Modifier.fillMaxSize().graphicsLayer { rotationY = if (showBack) 180f else 0f }) {
      val newsPhotoState = rememberRemoteNewsImageState(concept.imageUrl)
      val isNewsCard = concept.subjectEnum == Subject.NEWS
      val bannerRes = when (concept.subjectEnum) {
        Subject.NEWS, Subject.CURRENT_AFFAIRS -> R.drawable.banner_current_affairs
        Subject.POLITICAL_SCIENCE -> R.drawable.banner_polity
        Subject.GEOGRAPHY -> R.drawable.banner_geography
        Subject.SOCIOLOGY -> R.drawable.banner_sociology
      }

      // Compact banner on Exam CA card; back is ultra-slim header strip
      val frontBannerHeight = 84.dp
      Box(modifier = Modifier.fillMaxWidth().height(if (showBack) 48.dp else frontBannerHeight)) {
        if (!showBack) {
          if (newsPhotoState is NewsImageState.Ready) {
            Image(
              bitmap = newsPhotoState.bitmap,
              contentDescription = concept.imageCredit.ifBlank { concept.termEn },
              contentScale = ContentScale.Crop,
              modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                  scaleX = 1.06f
                  scaleY = 1.06f
                  translationX = pageOffsetProvider() * 32f
                },
            )
          } else {
            Image(
              painter = painterResource(id = bannerRes),
              contentDescription = null,
              contentScale = ContentScale.Crop,
              modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                  scaleX = 1.12f
                  scaleY = 1.12f
                  translationX = pageOffsetProvider() * 44f
                },
            )
          }
          Box(
            modifier = Modifier
              .fillMaxSize()
              .background(
                Brush.verticalGradient(
                  0.0f to Color.Black.copy(alpha = 0.25f),
                  0.68f to Color.Black.copy(alpha = 0.45f),
                  1.0f to cardSurface,
                ),
              ),
          )
        } else {
          Box(
            modifier = Modifier
              .fillMaxSize()
              .background(tint.copy(alpha = if (isDark) 0.85f else 0.75f)),
          )
        }
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .align(Alignment.TopCenter)
            .padding(horizontal = 12.dp, vertical = 2.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(
            modifier = Modifier.weight(1f, fill = false).padding(end = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            val badgeLabel = if (isNewsCard) {
              val srcShort = concept.sourceName.ifBlank { if (isHindi) "ताज़ा ख़बर" else "LIVE NEWS" }
              if (concept.isLiveRss) "🔴 LIVE • $srcShort" else "📰 $srcShort"
            } else {
              val examTag = concept.examEnum?.shortTag ?: "CA"
              val datePart = concept.dateLabel.ifBlank { if (isHindi) concept.difficultyEnum.labelHi else concept.difficultyEnum.labelEn.uppercase() }
              "🎯 $examTag • $datePart"
            }
            PillBadge(
              text = badgeLabel,
              bgColor = Color.Black.copy(alpha = 0.66f),
              textColor = Color.White,
            )
            if (concept.followUps.isNotEmpty() && !showBack) {
              PillBadge(
                text = if (isHindi) "🔄 ${concept.followUps.size}" else "🔄 ${concept.followUps.size}",
                bgColor = CognitiveTeal,
                textColor = MidnightNavy,
              )
            }
          }
          Row(horizontalArrangement = Arrangement.spacedBy((-4).dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
              modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .semantics(mergeDescendants = true) {
                  contentDescription = if (isHindi) "कार्ड शेयर करें" else "Share card"
                }
                .clickable(
                  role = Role.Button,
                  onClickLabel = if (isHindi) "कार्ड शेयर करें" else "Share card",
                  onClick = onShare,
                ),
              contentAlignment = Alignment.Center,
            ) {
              Surface(shape = CircleShape, color = Color.Black.copy(alpha = 0.56f)) {
                Text(
                  text = "↗",
                  fontSize = 15.sp,
                  fontWeight = FontWeight.Bold,
                  color = Color.White,
                  modifier = Modifier
                    .clearAndSetSemantics { }
                    .padding(horizontal = 8.dp, vertical = 3.dp),
                )
              }
            }
            Box(
              modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .semantics(mergeDescendants = true) {
                  contentDescription = if (isHindi) "नोटिफिकेशन भेजें" else "Send poster notification"
                }
                .clickable(
                  role = Role.Button,
                  onClickLabel = if (isHindi) "नोटिफिकेशन भेजें" else "Send poster notification",
                  onClick = onSendCard,
                ),
              contentAlignment = Alignment.Center,
            ) {
              Surface(shape = CircleShape, color = Color.Black.copy(alpha = 0.56f)) {
                Text(
                  text = "🔔",
                  fontSize = 13.sp,
                  color = Color.White,
                  modifier = Modifier
                    .clearAndSetSemantics { }
                    .padding(horizontal = 7.dp, vertical = 4.dp),
                )
              }
            }
            Box(
              modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .semantics(mergeDescendants = true) {
                  contentDescription = when {
                    isSaved && isHindi -> "बुकमार्क में सहेजा गया"
                    isSaved -> "Saved to bookmarks"
                    isHindi -> "बुकमार्क में सहेजें"
                    else -> "Save to bookmarks"
                  }
                }
                .clickable(
                  role = Role.Button,
                  onClickLabel = when {
                    isSaved && isHindi -> "बुकमार्क हटाएँ"
                    isSaved -> "Remove bookmark"
                    isHindi -> "रिवीज़न के लिए सहेजें"
                    else -> "Save concept"
                  },
                  onClick = onToggleBookmark,
                ),
              contentAlignment = Alignment.Center,
            ) {
              Surface(shape = CircleShape, color = Color.Black.copy(alpha = 0.56f)) {
                Text(
                  text = if (isSaved) "★" else "☆",
                  fontSize = 15.sp,
                  color = if (isSaved) GrowthGold else Color.White,
                  modifier = Modifier
                    .clearAndSetSemantics { }
                    .padding(horizontal = 8.dp, vertical = 3.dp),
                )
              }
            }
          }
        }
        if (!showBack && concept.imageCredit.isNotBlank()) {
          Surface(
            modifier = Modifier
              .align(Alignment.BottomEnd)
              .padding(horizontal = 10.dp, vertical = 6.dp),
            shape = RoundedCornerShape(50),
            color = Color.Black.copy(alpha = 0.68f),
          ) {
            Text(
              text = "📷 ${if (isHindi) concept.imageCredit.replace("Photo:", "श्रेय:") else concept.imageCredit}",
              fontSize = 9.5.sp,
              fontWeight = FontWeight.SemiBold,
              color = Color.White,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
            )
          }
        }
      }

      Column(
        modifier = Modifier
          .weight(1f)
          .verticalScroll(faceScrollState)
          .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        if (!showBack) {
          Text(
            text = if (isHindi) concept.termHi else concept.termEn,
            fontFamily = EditorialSerif,
            fontSize = 22.sp,
            lineHeight = 28.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
          )
          if (language == AppLanguage.BOTH && concept.termHi.isNotBlank() && concept.termHi != concept.termEn) {
            Text(
              text = concept.termHi,
              fontSize = 14.5.sp,
              lineHeight = 21.sp,
              fontWeight = FontWeight.Bold,
              color = accent,
            )
          }
        } else {
          Text(
            text = if (isHindi) "मिनी-क्विज़ आज़माएँ" else "QUICK MINI-CHECK",
            fontSize = 12.5.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 0.8.sp,
            color = tealTextColor(isDark),
          )
        }

        if (!showBack) {
          Text(
            text = bridge.displayRef(isHindi),
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = tealTextColor(isDark),
          )
          val pyqLine = if (isHindi) concept.pyqTagHi else concept.pyqTagEn
          if (pyqLine.isNotBlank()) {
            Surface(
              shape = RoundedCornerShape(10.dp),
              color = if (isDark) Color(0xFF152942) else Color(0xFFEFF6FF),
            ) {
              Text(
                text = "📊 $pyqLine",
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = accent,
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
              )
            }
          }

          if (language != AppLanguage.HINDI) {
            Text(concept.definitionEn, fontSize = 14.sp, lineHeight = 21.sp, color = MaterialTheme.colorScheme.onSurface)
          }
          if (language != AppLanguage.ENGLISH && (language == AppLanguage.HINDI || concept.definitionHi != concept.definitionEn)) {
            Text(concept.definitionHi, fontSize = 13.5.sp, lineHeight = 20.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
          }

          if (bridge.glossary.isNotEmpty()) {
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              verticalArrangement = Arrangement.spacedBy(4.dp),
              modifier = Modifier.fillMaxWidth(),
            ) {
              bridge.glossary.forEach { entry ->
                val open = selectedGlossary?.word == entry.word
                val wordLabel = entry.displayWord(isHindi)
                Box(
                  modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clickable(
                      role = Role.Button,
                      onClickLabel = if (isHindi) "$wordLabel का अर्थ देखें" else "Toggle glossary meaning for $wordLabel",
                    ) { selectedGlossary = if (open) null else entry },
                  contentAlignment = Alignment.Center,
                ) {
                  Surface(
                    color = if (open) (if (isDark) CognitiveTeal else MidnightNavy) else MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(50),
                  ) {
                    Text(
                      text = "📖 $wordLabel ${if (open) "▴" else "▾"}",
                      fontSize = 11.5.sp,
                      fontWeight = FontWeight.Bold,
                      color = if (open) (if (isDark) MidnightNavy else GrowthGold) else accent,
                      modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    )
                  }
                }
              }
            }
            selectedGlossary?.let { g ->
              val wordLabel = g.displayWord(isHindi)
              Box(
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(12.dp))
                  .background(if (isDark) Color(0xFF132B4F) else Color(0xFFF1F5F9))
                  .padding(10.dp),
              ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                  if (language != AppLanguage.HINDI) {
                    Text("${g.word}: ${g.meaningEn}", fontSize = 12.sp, lineHeight = 18.sp, color = MaterialTheme.colorScheme.onSurface)
                  }
                  if (language != AppLanguage.ENGLISH) {
                    Text("$wordLabel: ${g.meaningHi}", fontSize = 13.sp, lineHeight = 19.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                  }
                }
              }
            }
          }

          Box(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(14.dp))
              .background(tint.copy(alpha = if (isDark) 0.72f else 0.75f))
              .padding(11.dp),
          ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
              Text(
                text = if (isHindi) "आसान उदाहरण" else "REAL-LIFE EXAMPLE",
                fontSize = 10.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.8.sp,
                color = accent,
              )
              if (language != AppLanguage.HINDI) {
                Text(concept.exampleEn, fontSize = 12.5.sp, lineHeight = 18.sp, color = MaterialTheme.colorScheme.onSurface)
              }
              if (language != AppLanguage.ENGLISH) {
                Text(concept.exampleHi, fontSize = 13.sp, lineHeight = 19.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
              }
            }
          }

          Surface(
            modifier = Modifier
              .fillMaxWidth()
              .heightIn(min = 48.dp)
              .clip(RoundedCornerShape(12.dp))
              .clickable(role = Role.Button) { expandConnect = !expandConnect },
            color = if (isDark) Color(0xFF362A10) else GrowthGoldSoft,
            shape = RoundedCornerShape(12.dp),
          ) {
            Column(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
              verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
              Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                  text = if (isHindi) "आज से जोड़ें ${if (expandConnect) "▴" else "▾"}" else "CONNECT TO TODAY ${if (expandConnect) "▴" else "▾"}",
                  fontSize = 10.sp,
                  fontWeight = FontWeight.ExtraBold,
                  letterSpacing = 0.8.sp,
                  color = goldTextColor(isDark),
                )
                if (!expandConnect) {
                  Text(
                    text = if (isHindi) "टैप करें" else "Tap to expand",
                    fontSize = 10.5.sp,
                    color = goldTextColor(isDark),
                  )
                }
              }
              if (expandConnect) {
                if (language != AppLanguage.HINDI) {
                  Text(bridge.connectTodayEn, fontSize = 12.5.sp, lineHeight = 18.sp, color = if (isDark) Color(0xFFFDE68A) else Color(0xFF78350F))
                }
                if (language != AppLanguage.ENGLISH) {
                  Text(bridge.connectTodayHi, fontSize = 13.sp, lineHeight = 19.sp, color = if (isDark) Color(0xFFFDE68A) else Color(0xFF78350F))
                }
              }
            }
          }

          if (concept.staticLinkEn.isNotBlank() || concept.staticLinkHi.isNotBlank()) {
            Surface(
              modifier = Modifier.fillMaxWidth(),
              color = if (isDark) Color(0xFF0E2933) else Color(0xFFE0F4F6),
              shape = RoundedCornerShape(12.dp),
              border = BorderStroke(1.dp, CognitiveTeal.copy(alpha = 0.45f)),
            ) {
              Column(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp),
              ) {
                Text(
                  text = if (isHindi) "🔗 स्टैटिक GK लिंक" else "🔗 STATIC GK LINK",
                  fontSize = 10.sp,
                  fontWeight = FontWeight.ExtraBold,
                  letterSpacing = 0.7.sp,
                  color = tealTextColor(isDark),
                )
                if (language != AppLanguage.HINDI && concept.staticLinkEn.isNotBlank()) {
                  Text(concept.staticLinkEn, fontSize = 12.sp, lineHeight = 17.sp, color = MaterialTheme.colorScheme.onSurface)
                }
                if (language != AppLanguage.ENGLISH && concept.staticLinkHi.isNotBlank()) {
                  Text(concept.staticLinkHi, fontSize = 12.5.sp, lineHeight = 18.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
              }
            }
          }

          if (concept.followUps.isNotEmpty() || isFollowed) {
            Surface(
              modifier = Modifier.fillMaxWidth(),
              color = if (isDark) Color(0xFF1F1638) else Color(0xFFF3E8FF),
              shape = RoundedCornerShape(12.dp),
              border = BorderStroke(1.dp, if (isFollowed) GrowthGold else accent.copy(alpha = 0.45f)),
            ) {
              Column(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Text(
                    text = if (isHindi) "🔄 फ़ॉलो-अप अपडेट" else "🔄 FOLLOW-UP DEVELOPMENTS",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.7.sp,
                    color = accent,
                  )
                  if (isFollowed) {
                    Text(
                      text = if (isHindi) "🔔 फ़ॉलोइंग ✓" else "🔔 Following ✓",
                      fontSize = 10.sp,
                      fontWeight = FontWeight.Bold,
                      color = goldTextColor(isDark),
                    )
                  }
                }
                if (concept.followUps.isEmpty()) {
                  Text(
                    text = if (isHindi) "इस विषय पर कोई भी नया सरकारी/परीक्षा अपडेट आने पर वह यहीं दिखेगा।"
                    else "Following! Any new development on this topic will appear right here automatically.",
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                } else {
                  concept.followUps.forEach { upd ->
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                      val head = if (isHindi) upd.titleHi.ifBlank { upd.titleEn } else upd.titleEn.ifBlank { upd.titleHi }
                      val body = if (isHindi) upd.detailHi.ifBlank { upd.detailEn } else upd.detailEn.ifBlank { upd.detailHi }
                      Text(
                        text = buildString {
                          if (upd.date.isNotBlank()) append("${upd.date} • ")
                          append(head)
                        },
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                      )
                      if (body.isNotBlank()) {
                        Text(body, fontSize = 11.5.sp, lineHeight = 17.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                      }
                    }
                  }
                }
              }
            }
          }

          // Punchy Bilingual Memory Hook
          Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              verticalAlignment = Alignment.Top,
            ) {
              Text("💡", fontSize = 12.sp)
              Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                if (language != AppLanguage.HINDI) {
                  Text(
                    text = concept.takeawayEn,
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                  )
                }
                if (language != AppLanguage.ENGLISH) {
                  Text(
                    text = concept.takeawayHi,
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
            }
          }

        } else {
          if (language != AppLanguage.HINDI) {
            Text(
              concept.quiz.questionEn,
              fontFamily = EditorialSerif,
              fontSize = 16.sp,
              fontWeight = FontWeight.Bold,
              lineHeight = 23.sp,
              color = MaterialTheme.colorScheme.onSurface,
            )
          }
          if (language != AppLanguage.ENGLISH) {
            Text(
              concept.quiz.questionHi,
              fontSize = 14.sp,
              fontWeight = FontWeight.Medium,
              lineHeight = 21.sp,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          val labels = listOf("A", "B", "C", "D")
          val answered = chosenBackOption != null
          Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
            concept.quiz.optionsEn.take(4).forEachIndexed { i, optEn ->
              val optHi = concept.quiz.optionsHi.getOrElse(i) { optEn }
              val isPicked = chosenBackOption == i
              val isCorrect = i == concept.quiz.correctIndex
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
                  .heightIn(min = 48.dp)
                  .clip(RoundedCornerShape(12.dp))
                  .clickable(enabled = !answered, role = Role.Button) {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onPickBackOption(i)
                  },
                shape = RoundedCornerShape(12.dp),
                color = bg,
                border = if (border != Color.Transparent) BorderStroke(1.5.dp, border) else null,
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Text("${labels[i]}.", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onSurface)
                  Column(modifier = Modifier.weight(1f)) {
                    if (language != AppLanguage.HINDI) {
                      Text(optEn, fontSize = 12.5.sp, lineHeight = 18.sp, color = MaterialTheme.colorScheme.onSurface)
                    }
                    if (language != AppLanguage.ENGLISH) {
                      Text(optHi, fontSize = 13.sp, lineHeight = 19.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                  }
                  if (answered && isCorrect) {
                    Text(
                      "✓",
                      color = tealTextColor(isDark),
                      fontWeight = FontWeight.ExtraBold,
                      modifier = Modifier.semantics { contentDescription = if (isHindi) "सही उत्तर" else "Correct answer" },
                    )
                  }
                  if (answered && isPicked && !isCorrect) {
                    Text(
                      "✗",
                      color = errorTextColor(isDark),
                      fontWeight = FontWeight.ExtraBold,
                      modifier = Modifier.semantics { contentDescription = if (isHindi) "गलत उत्तर" else "Incorrect answer" },
                    )
                  }
                }
              }
            }
          }
          if (answered) {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
              if (language != AppLanguage.HINDI) {
                Text("Why: ${concept.quiz.explanationEn}", fontSize = 12.sp, lineHeight = 18.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
              }
              if (language != AppLanguage.ENGLISH) {
                Text("क्यों: ${concept.quiz.explanationHi}", fontSize = 13.sp, lineHeight = 19.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
              }
            }
          } else {
            Text(
              text = if (isHindi) "जांचने के लिए कोई विकल्प चुनें" else "Tap an option to check your recall",
              fontSize = 11.5.sp,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
      val isFollowable = concept.isNewsOrCa
      if (!showBack) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
          horizontalArrangement = Arrangement.spacedBy(if (isFollowable) 5.dp else 6.dp),
        ) {
          SecondaryCardPill(
            label = if (isPlayingThisCard) (if (isHindi) "रोकें" else "Stop") else (if (isHindi) "सुनें" else "Listen"),
            active = isPlayingThisCard,
            showWaveform = isPlayingThisCard,
            onClick = onSpeak,
            compact = isFollowable,
            modifier = Modifier.weight(1f),
          )
          if (isFollowable) {
            SecondaryCardPill(
              label = when {
                isFollowed && isHindi -> "फ़ॉलो ✓"
                isFollowed -> "Followed"
                isHindi -> "+ फ़ॉलो"
                else -> "+ Follow"
              },
              active = isFollowed,
              showWaveform = false,
              onClick = onToggleFollowUp,
              compact = true,
              modifier = Modifier.weight(1f),
            )
          }
          SecondaryCardPill(
            label = if (isHindi) "क्विज़ ↻" else "Quiz ↻",
            active = false,
            showWaveform = false,
            onClick = onFlip,
            compact = isFollowable,
            modifier = Modifier.weight(1f),
          )
          CardPrimaryActionPill(
            label = when {
              isDoneToday && isHindi -> "सीखा ✓"
              isDoneToday -> "Done ✓"
              isHindi -> "सीख लिया"
              else -> "Got It ✓"
            },
            completed = isDoneToday,
            onClick = onToggleLearned,
            modifier = Modifier.weight(1.1f),
          )
        }
      } else {
        val backAnswered = chosenBackOption != null
        val backCorrect = chosenBackOption == concept.quiz.correctIndex
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          SecondaryCardPill(
            label = if (isHindi) "परिभाषा ↻" else "Card ↻",
            active = false,
            showWaveform = false,
            onClick = onFlip,
            modifier = Modifier.weight(0.9f),
          )
          CardPrimaryActionPill(
            label = when {
              backAnswered && backCorrect && hasNextCard -> if (isHindi) "सही • आगे →" else "Mastered • Next →"
              backAnswered && backCorrect -> if (isHindi) "मास्टर ✓" else "Mastered ✓"
              backAnswered && hasNextCard -> if (isHindi) "रिवीज़न • आगे →" else "Review • Next →"
              backAnswered -> if (isHindi) "रिवीज़न में जुड़ा" else "Queued Review"
              isDoneToday -> if (isHindi) "सीखा ✓" else "Done ✓"
              else -> if (isHindi) "सीख लिया ✓" else "Got It ✓"
            },
            completed = (backAnswered && backCorrect) || (!backAnswered && isDoneToday),
            onClick = {
              if (backAnswered) {
                if (hasNextCard) onAdvanceCard() else onFlip()
              } else {
                onToggleLearned()
                if (hasNextCard) onAdvanceCard()
              }
            },
            modifier = Modifier.weight(1.5f),
          )
        }
      }
    }
  }
}

@Composable
private fun CardPrimaryActionPill(
  label: String,
  completed: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier
      .heightIn(min = 48.dp)
      .clip(RoundedCornerShape(12.dp))
      .clickable(role = Role.Button, onClick = onClick),
    color = if (completed) GrowthGold else CognitiveTeal,
    shape = RoundedCornerShape(12.dp),
  ) {
    Box(
      modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp),
      contentAlignment = Alignment.Center,
    ) {
      Text(
        text = label,
        fontSize = 11.sp,
        fontWeight = FontWeight.ExtraBold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        softWrap = false,
        color = MidnightNavy,
      )
    }
  }
}

@Composable
private fun SecondaryCardPill(
  label: String,
  active: Boolean,
  showWaveform: Boolean,
  onClick: () -> Unit,
  compact: Boolean = false,
  modifier: Modifier = Modifier,
) {
  val isDark = LocalIsDarkTheme.current
  val scale by animateFloatAsState(
    targetValue = if (active) 1.04f else 1f,
    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
    label = "pill_bounce",
  )
  Surface(
    modifier = modifier
      .heightIn(min = 48.dp)
      .graphicsLayer { scaleX = scale; scaleY = scale }
      .clip(RoundedCornerShape(12.dp))
      .clickable(role = Role.Button, onClick = onClick),
    color = if (active) GrowthGold else MaterialTheme.colorScheme.surfaceVariant,
    shape = RoundedCornerShape(12.dp),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = if (compact) 4.dp else 6.dp, vertical = 8.dp),
      horizontalArrangement = Arrangement.Center,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      if (showWaveform) {
        AnimatedAudioWaveform(color = MidnightNavy, modifier = Modifier.width(12.dp))
        Spacer(Modifier.width(3.dp))
      }
      Text(
        text = label,
        fontSize = if (compact) 10.5.sp else 11.sp,
        fontWeight = FontWeight.Bold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        softWrap = false,
        color = if (active) MidnightNavy else if (isDark) Color.White else MidnightNavy,
      )
    }
  }
}


@Composable
private fun LiveNewsStoryCard(
  concept: Concept,
  nextHeadline: String?,
  language: AppLanguage,
  isPlayingThisCard: Boolean,
  compactViewport: Boolean,
  onSpeak: () -> Unit,
  onShare: () -> Unit,
  onNextStory: () -> Unit,
) {
  val context = LocalContext.current
  val isDark = LocalIsDarkTheme.current
  val isHindi = language == AppLanguage.HINDI
  val newsAccent = Subject.NEWS.accentColor(isDark)
  val cardSurface = MaterialTheme.colorScheme.surfaceContainerLowest
  val imageState = rememberRemoteNewsImageState(concept.imageUrl)
  val scrollState = remember(concept.id) { ScrollState(0) }
  val heroHeight = when {
    imageState is NewsImageState.Fallback && concept.imageUrl.isBlank() -> if (compactViewport) 96.dp else 144.dp
    compactViewport -> 148.dp
    else -> 252.dp
  }
  val freshnessText = remember(concept.id, concept.publishedAtEpochMs, concept.dateLabel, isHindi) {
    formatRelativeNewsTime(concept.publishedAtEpochMs, concept.dateLabel, isHindi)
  }
  val readTimeLabel = remember(concept.id, concept.definitionEn, isHindi) {
    val words = concept.definitionEn.split(Regex("\\s+")).size
    val mins = (words / 130).coerceAtLeast(1)
    if (isHindi) "$mins मिनट पठन" else "$mins min read"
  }
  val derivedBullets = remember(concept.id, language) {
    val explicit = if (isHindi && concept.hasNativeHindi && concept.highlightsHi.isNotEmpty()) {
      concept.highlightsHi
    } else {
      concept.highlightsEn
    }
    if (explicit.isNotEmpty()) explicit.take(3)
    else {
      val srcText = if (isHindi && concept.hasNativeHindi) concept.definitionHi else concept.definitionEn
      val splits = srcText
        .split(Regex("(?<=[.।!?])\\s+|;\\s+"))
        .map { it.trim() }
        .filter { it.length >= 22 }
      if (splits.size >= 2) splits.drop(1).take(3) else emptyList()
    }
  }

  ElevatedCard(
    modifier = Modifier.fillMaxSize(),
    shape = RoundedCornerShape(24.dp),
    colors = CardDefaults.elevatedCardColors(containerColor = cardSurface),
    elevation = CardDefaults.elevatedCardElevation(defaultElevation = if (isDark) 2.dp else 3.dp),
  ) {
    Column(modifier = Modifier.fillMaxSize()) {
      // Larger Hero Photo / Shimmer / Broadsheet Press Desk Header
      Box(modifier = Modifier.fillMaxWidth().height(heroHeight)) {
        when (imageState) {
          is NewsImageState.Loading -> ShimmerHeroBox(modifier = Modifier.fillMaxSize())
          is NewsImageState.Ready -> {
            Image(
              bitmap = imageState.bitmap,
              contentDescription = concept.imageCredit.ifBlank { concept.termEn },
              contentScale = ContentScale.Crop,
              modifier = Modifier.fillMaxSize(),
            )
            Box(
              modifier = Modifier
                .fillMaxSize()
                .background(
                  Brush.verticalGradient(
                    0.00f to Color.Black.copy(alpha = 0.44f),
                    0.35f to Color.Transparent,
                    0.75f to Color.Black.copy(alpha = 0.34f),
                    1.00f to cardSurface,
                  ),
                ),
            )
          }
          is NewsImageState.Fallback -> BroadsheetDeskFallback(
            sourceName = concept.sourceName.ifBlank { "INDIA NEWS" },
            cardSurface = cardSurface,
            modifier = Modifier.fillMaxSize(),
          )
        }

        // Top Row: Clean Source Tag + Share button (backend verification stays off UI)
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .align(Alignment.TopCenter)
            .padding(horizontal = 12.dp, vertical = 4.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          val srcLabel = concept.sourceName.ifBlank { if (isHindi) "ताज़ा समाचार" else "INDIA NEWS" }
          Surface(
            modifier = Modifier.weight(1f, fill = false).padding(end = 8.dp),
            shape = RoundedCornerShape(50),
            color = Color(0xCC070E1C),
            border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.25f)),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              if (concept.isLiveRss) {
                Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(Color(0xFFEF4444)))
              }
              Text(
                text = srcLabel,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
          Box(
            modifier = Modifier
              .size(48.dp)
              .clip(CircleShape)
              .semantics(mergeDescendants = true) {
                contentDescription = if (isHindi) "ख़बर शेयर करें" else "Share story"
              }
              .clickable(role = Role.Button, onClick = onShare),
            contentAlignment = Alignment.Center,
          ) {
            Surface(shape = CircleShape, color = Color.Black.copy(alpha = 0.56f)) {
              Text(
                "↗",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                modifier = Modifier.clearAndSetSemantics { }.padding(horizontal = 8.dp, vertical = 3.dp),
              )
            }
          }
        }

        // Bottom Badges: Relative Freshness + Photo Credit
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .align(Alignment.BottomCenter)
            .padding(horizontal = 12.dp, vertical = 8.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          if (freshnessText.isNotBlank()) {
            Surface(
              modifier = Modifier.weight(1f, fill = false).padding(end = 8.dp),
              shape = RoundedCornerShape(50),
              color = Color(0xB8070E1C),
              border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.22f)),
            ) {
              Text(
                text = "🕒 $freshnessText",
                fontSize = 9.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
              )
            }
          } else {
            Spacer(modifier = Modifier.width(1.dp))
          }
          if (concept.imageCredit.isNotBlank()) {
            Surface(
              shape = RoundedCornerShape(50),
              color = Color(0xB8070E1C),
              border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.22f)),
              modifier = Modifier.widthIn(max = 180.dp),
            ) {
              Text(
                text = "📷 ${if (isHindi) concept.imageCredit.replace("Photo:", "श्रेय:") else concept.imageCredit}",
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Medium,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
              )
            }
          }
        }
      }

      // Editorial News Body: only activate inner scroll if text actually overflows so 100% of swipes drive VerticalPager smoothly
      Column(
        modifier = Modifier
          .weight(1f)
          .verticalScroll(scrollState, enabled = scrollState.maxValue > 0)
          .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        val catLabel = concept.categoryTag.ifBlank { "INDIA" }
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Surface(
            shape = RoundedCornerShape(6.dp),
            color = newsAccent.copy(alpha = 0.16f),
          ) {
            Text(
              text = catLabel,
              fontSize = 9.5.sp,
              fontWeight = FontWeight.ExtraBold,
              letterSpacing = 0.7.sp,
              color = tealTextColor(isDark),
              modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
            )
          }
          Text(
            text = listOfNotNull(readTimeLabel, concept.dateLabel.takeIf { it.isNotBlank() }).joinToString("  •  "),
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Text(
            text = if (isHindi && concept.hasNativeHindi) concept.termHi else concept.termEn,
            fontFamily = EditorialSerif,
            fontSize = 20.5.sp,
            lineHeight = 27.5.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
          )
          if (language == AppLanguage.BOTH && concept.hasNativeHindi) {
            Text(
              text = concept.termHi,
              fontSize = 14.sp,
              lineHeight = 20.sp,
              fontWeight = FontWeight.Bold,
              color = newsAccent,
            )
          }
        }

        if (language != AppLanguage.HINDI || !concept.hasNativeHindi) {
          Text(
            text = concept.definitionEn,
            fontSize = 15.sp,
            lineHeight = 23.sp,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.92f),
          )
        }
        if (language != AppLanguage.ENGLISH && concept.hasNativeHindi) {
          Text(
            text = concept.definitionHi,
            fontSize = 14.5.sp,
            lineHeight = 22.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }

        // Pure Editorial Key Highlights (2-3 short news bullets, zero exam clutter)
        if (derivedBullets.isNotEmpty()) {
          Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
          ) {
            Column(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Text(
                text = if (isHindi) "मुख्य बिंदु" else "KEY HIGHLIGHTS",
                fontSize = 9.5.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.8.sp,
                color = tealTextColor(isDark),
              )
              derivedBullets.forEach { bullet ->
                Row(
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                  verticalAlignment = Alignment.Top,
                ) {
                  Box(
                    modifier = Modifier
                      .padding(top = 6.dp)
                      .size(5.dp)
                      .clip(CircleShape)
                      .background(newsAccent),
                  )
                  Text(
                    text = bullet,
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.88f),
                  )
                }
              }
            }
          }
        }

        // Developing Story Timeline (rendered ONLY when real official follow-ups exist)
        if (concept.followUps.isNotEmpty()) {
          Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            color = if (isDark) Color(0xFF152736) else Color(0xFFF0FDFB),
            border = BorderStroke(1.dp, newsAccent.copy(alpha = 0.45f)),
          ) {
            Column(
              modifier = Modifier.padding(12.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Text(
                text = if (isHindi) "🔄 ताज़ा घटनाक्रम" else "🔄 DEVELOPING TIMELINE",
                fontSize = 10.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.8.sp,
                color = tealTextColor(isDark),
              )
              concept.followUps.forEach { upd ->
                val head = if (isHindi && upd.titleHi.isNotBlank()) upd.titleHi else upd.titleEn.ifBlank { upd.titleHi }
                val body = if (isHindi && upd.detailHi.isNotBlank()) upd.detailHi else upd.detailEn.ifBlank { upd.detailHi }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Top) {
                  Box(
                    modifier = Modifier
                      .padding(top = 5.dp)
                      .size(7.dp)
                      .clip(CircleShape)
                      .background(newsAccent),
                  )
                  Column {
                    Text(
                      text = (if (upd.date.isNotBlank()) "${upd.date} • " else "") + head,
                      fontSize = 12.sp,
                      fontWeight = FontWeight.Bold,
                      color = MaterialTheme.colorScheme.onSurface,
                    )
                    if (body.isNotBlank()) {
                      Text(
                        text = body,
                        fontSize = 11.5.sp,
                        lineHeight = 17.sp,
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

      // Subtle Up Next Headline Preview Strip (fills lower space cleanly & invites next swipe)
      if (!nextHeadline.isNullOrBlank()) {
        Surface(
          modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onNextStory),
          color = MaterialTheme.colorScheme.surfaceContainerLow,
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = if (isHindi) "अगली ख़बर:" else "Up Next:",
              fontSize = 11.sp,
              fontWeight = FontWeight.ExtraBold,
              color = tealTextColor(isDark),
            )
            Text(
              text = nextHeadline,
              fontSize = 11.5.sp,
              fontWeight = FontWeight.Medium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f),
            )
            Text(
              text = "→",
              fontSize = 12.sp,
              fontWeight = FontWeight.Bold,
              color = tealTextColor(isDark),
            )
          }
        }
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

      // Minimal 2-Button Reader Footer: Listen + Read Story
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 14.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        SecondaryCardPill(
          label = if (isPlayingThisCard) (if (isHindi) "रोकें" else "Stop") else (if (isHindi) "🔊 सुनें" else "🔊 Listen"),
          active = isPlayingThisCard,
          showWaveform = isPlayingThisCard,
          onClick = onSpeak,
          modifier = Modifier.weight(1f),
        )
        val hasValidSourceUrl = concept.sourceUrl.startsWith("https://")
        CardPrimaryActionPill(
          label = when {
            hasValidSourceUrl && isHindi -> "पूरी ख़बर पढ़ें ↗"
            hasValidSourceUrl -> "Read Story ↗"
            isHindi -> "शेयर करें ↗"
            else -> "Share Story ↗"
          },
          completed = false,
          onClick = {
            if (hasValidSourceUrl) openVerifiedArticle(context, concept.sourceUrl) else onShare()
          },
          modifier = Modifier.weight(1.3f),
        )
      }
    }
  }
}

@Composable
private fun ShimmerHeroBox(modifier: Modifier = Modifier) {
  val inf = rememberInfiniteTransition(label = "news_shimmer")
  val shift by inf.animateFloat(
    initialValue = -300f,
    targetValue = 1200f,
    animationSpec = infiniteRepeatable(tween(1150, easing = LinearEasing), RepeatMode.Restart),
    label = "shimmer_x",
  )
  Box(
    modifier = modifier.background(
      Brush.linearGradient(
        colors = listOf(
          Color(0xFF0E223D),
          Color(0xFF193961),
          Color(0xFF0E223D),
        ),
        start = Offset(shift, 0f),
        end = Offset(shift + 380f, 240f),
      ),
    ),
  )
}

@Composable
private fun BroadsheetDeskFallback(
  sourceName: String,
  cardSurface: Color,
  modifier: Modifier = Modifier,
) {
  val monogram = when {
    sourceName.contains("RBI", ignoreCase = true) -> "RBI"
    sourceName.contains("PIB", ignoreCase = true) -> "PIB"
    sourceName.contains("Hindu", ignoreCase = true) -> "TH"
    sourceName.contains("Express", ignoreCase = true) -> "IE"
    else -> "NEWS"
  }
  Box(
    modifier = modifier.background(
      Brush.linearGradient(listOf(Color(0xFF08172B), Color(0xFF0F5257))),
    ),
  ) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val step = 22.dp.toPx()
      var x = step
      while (x < size.width) {
        var y = step
        while (y < size.height) {
          drawCircle(
            color = CognitiveTeal.copy(alpha = 0.14f),
            radius = 1.3.dp.toPx(),
            center = Offset(x, y),
          )
          y += step
        }
        x += step
      }
    }
    Text(
      text = monogram,
      fontFamily = EditorialSerif,
      fontSize = 46.sp,
      fontWeight = FontWeight.Black,
      color = Color.White.copy(alpha = 0.10f),
      modifier = Modifier.align(Alignment.BottomStart).padding(start = 18.dp, bottom = 22.dp),
    )
    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(
          Brush.verticalGradient(
            0.0f to Color.Transparent,
            0.78f to Color.Transparent,
            1.0f to cardSurface,
          ),
        ),
    )
  }
}

private fun formatRelativeNewsTime(epochMs: Long, dateLabel: String, isHindi: Boolean): String {
  if (epochMs > 0L) {
    val diffMs = (System.currentTimeMillis() - epochMs).coerceAtLeast(0L)
    val mins = diffMs / 60_000L
    val hours = diffMs / 3_600_000L
    return when {
      mins < 2 -> if (isHindi) "अभी-अभी" else "Just now"
      mins < 60 -> if (isHindi) "$mins मि. पहले" else "${mins}m ago"
      hours < 24 -> if (isHindi) "$hours घंटे पहले" else "${hours}h ago"
      hours < 48 -> if (isHindi) "कल" else "Yesterday"
      else -> dateLabel
    }
  }
  return dateLabel
}
