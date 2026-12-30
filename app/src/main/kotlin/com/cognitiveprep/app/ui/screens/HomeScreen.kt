package com.cognitiveprep.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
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
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cognitiveprep.app.R
import com.cognitiveprep.app.data.ConceptExtras
import com.cognitiveprep.app.data.GlossaryEntry
import com.cognitiveprep.app.model.AppLanguage
import com.cognitiveprep.app.model.Concept
import com.cognitiveprep.app.model.Subject
import com.cognitiveprep.app.ui.MainUiState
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

@Composable
fun HomeScreen(
  state: MainUiState,
  onLanguageChange: (AppLanguage) -> Unit,
  onSubjectChange: (Subject) -> Unit,
  onToggleLearned: (String) -> Unit,
  onToggleBookmark: (String) -> Unit,
  onToggleFollowUp: (String) -> Unit,
  onFlipCard: (String) -> Unit,
  onPickBackQuizOption: (String, Int, Boolean) -> Unit,
  onSpeak: (Concept) -> Unit,
  onPlayAll: () -> Unit,
  onShare: (Concept) -> Unit,
  onSendCard: (Concept) -> Unit,
  onOpenRecap: () -> Unit,
  onOpenQuiz: () -> Unit,
  onAdvanceDay: () -> Unit,
  onConsumeDayConfetti: () -> Unit,
  onConsumeDeepLink: () -> Unit,
  onDismissSyncBanner: () -> Unit,
) {
  val isDark = LocalIsDarkTheme.current
  val s = state.settings
  val isHindi = s.language == AppLanguage.HINDI
  val batch = state.dailyBatch
  val pagerState = rememberPagerState(pageCount = { batch.size.coerceAtLeast(1) })
  val scope = rememberCoroutineScope()
  val scrollState = rememberScrollState()
  var showLangBar by rememberSaveable { mutableStateOf(false) }
  var showAdvanceConfirm by rememberSaveable { mutableStateOf(false) }

  // Reset pager safely when active subject, day, difficulty, or batch changes (unless deep-linking)
  val batchKey = remember(s.activeSubject, s.cycleDay, s.difficulty, batch.size, batch.firstOrNull()?.id) {
    "${s.activeSubject.key}-${s.cycleDay}-${s.difficulty.key}-${batch.size}-${batch.firstOrNull()?.id}"
  }
  LaunchedEffect(batchKey) {
    if (state.deepLinkConceptId == null && batch.isNotEmpty()) {
      pagerState.scrollToPage(0)
    }
  }

  // Deep-link jump when student taps a specific poster/quiz notification
  LaunchedEffect(state.deepLinkConceptId, batch) {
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

  Box(modifier = Modifier.fillMaxSize()) {
    Column(modifier = Modifier.fillMaxSize()) {
      Column(
        modifier = Modifier
          .weight(1f)
          .fillMaxWidth()
          .verticalScroll(scrollState)
          .padding(horizontal = 16.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        // Brand Header + 48dp touch Language selector
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          CognitivePrepBrandRow(iconSize = 26.dp, fontSize = 16.sp)
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
              text = greeting,
              fontSize = 11.5.sp,
              fontWeight = FontWeight.Medium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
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

        if (state.newlySyncedBannerCount > 0) {
          Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = if (isDark) Color(0xFF10323B) else Color(0xFFE0F4F6),
            border = BorderStroke(1.dp, CognitiveTeal),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = if (isHindi) "✨ ${state.newlySyncedBannerCount} नए कॉन्सेप्ट जुड़े!"
                else "✨ ${state.newlySyncedBannerCount} fresh AI concepts added today!",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = tealTextColor(isDark),
                modifier = Modifier.weight(1f),
              )
              Box(
                modifier = Modifier
                  .size(48.dp)
                  .clip(CircleShape)
                  .clickable(
                    role = Role.Button,
                    onClickLabel = if (isHindi) "सूचना बंद करें" else "Dismiss sync notice",
                  ) { onDismissSyncBanner() },
                contentAlignment = Alignment.Center,
              ) {
                Text("✕", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
              }
            }
          }
        }

        // Compact Midnight Navy Cycle Strip with Animated Ring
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
                  text = if (isHindi) "दिन ${s.cycleDay}/4 • $cycleStatus"
                  else "DAY ${s.cycleDay}/4 • $cycleStatus",
                  color = Color.White,
                  fontFamily = EditorialSerif,
                  fontSize = 15.sp,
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
                  .clickable(role = Role.Button) { onPlayAll() },
                color = if (state.isAudioPlaying) GrowthGold else Color.White.copy(alpha = 0.14f),
                shape = RoundedCornerShape(10.dp),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
                  horizontalArrangement = Arrangement.Center,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  if (state.isAudioPlaying) {
                    AnimatedAudioWaveform(color = MidnightNavy, modifier = Modifier.width(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (isHindi) "रोकें" else "Stop", color = MidnightNavy, fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                  } else {
                    Text(if (isHindi) "▶ सुनें" else "▶ Listen All", color = Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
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
                Box(modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp), contentAlignment = Alignment.Center) {
                  Text(if (isHindi) "1मि. दोहराई" else "1m Recap", color = GrowthGold, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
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
                Box(modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp), contentAlignment = Alignment.Center) {
                  Text(
                    text = if (s.cycleDay == 4) (if (isHindi) "क्विज़ →" else "Quiz →")
                    else (if (isHindi) "अगला दिन →" else "Next Day →"),
                    color = if (s.cycleDay == 4) MidnightNavy else Color.White,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              }
            }
          }
        }

        // Subject filter chips row (auto-scrolls to active subject chip)
        val subjectRowState = rememberLazyListState()
        LaunchedEffect(s.activeSubject) {
          val idx = Subject.entries.indexOf(s.activeSubject)
          if (idx >= 0) subjectRowState.animateScrollToItem(idx)
        }
        LazyRow(state = subjectRowState, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          items(Subject.entries) { subj ->
            val active = subj == s.activeSubject
            val accent = subj.accentColor(isDark)
            val iconRes = when (subj) {
              Subject.POLITICAL_SCIENCE -> R.drawable.ic_subj_polity
              Subject.GEOGRAPHY -> R.drawable.ic_subj_geo
              Subject.SOCIOLOGY -> R.drawable.ic_subj_soc
              Subject.CURRENT_AFFAIRS -> R.drawable.ic_subj_ca
            }
            FilterChip(
              selected = active,
              onClick = {
                onSubjectChange(subj)
                scope.launch { pagerState.scrollToPage(0) }
              },
              label = {
                Text(
                  text = if (isHindi) subj.labelHi else subj.labelEn,
                  fontSize = 12.sp,
                  fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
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
                iconColor = accent,
              ),
              border = FilterChipDefaults.filterChipBorder(
                enabled = true,
                selected = active,
                borderColor = MaterialTheme.colorScheme.outlineVariant,
                selectedBorderColor = Color.Transparent,
              ),
            )
          }
        }

        // Day Complete Celebration Card once all daily cards are done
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

        // Story progress indicators + HorizontalPager with lazy-read parallax lambda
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
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(end = 14.dp),
            pageSpacing = 10.dp,
          ) { page ->
            val concept = batch.getOrNull(page) ?: return@HorizontalPager
            val isFlipped = concept.id in state.flippedConceptIds
            val thisCardPlaying = state.isAudioPlaying && state.speakingConceptId == concept.id
            FlipStoryFlashcard(
              concept = concept,
              language = s.language,
              isFlipped = isFlipped,
              isSaved = concept.id in s.bookmarkedIds,
              isFollowed = concept.id in s.followedIds,
              isPlayingThisCard = thisCardPlaying,
              pageOffsetProvider = {
                ((pagerState.currentPage - page) + pagerState.currentPageOffsetFraction).coerceIn(-1f, 1f)
              },
              chosenBackOption = state.backQuizChoices[concept.id],
              onFlip = { onFlipCard(concept.id) },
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
        }
        Spacer(modifier = Modifier.height(6.dp))
      }

      // Pinned Thumb-Zone Bottom Bar (← | Got It ✓ | Mini-Quiz ↻ | →)
      if (batch.isNotEmpty()) {
        val safePage = pagerState.currentPage.coerceIn(0, batch.lastIndex)
        val currentConcept = batch.getOrNull(safePage)
        val doneToday = currentConcept != null && currentConcept.id in s.todayCompletedIds
        val isFlipped = currentConcept != null && currentConcept.id in state.flippedConceptIds

        Surface(
          modifier = Modifier.fillMaxWidth(),
          color = MaterialTheme.colorScheme.surfaceContainerLow,
          tonalElevation = 2.dp,
        ) {
          Column {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 8.dp),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Surface(
                modifier = Modifier
                  .widthIn(min = 48.dp)
                  .height(48.dp)
                  .clip(RoundedCornerShape(14.dp))
                  .clickable(enabled = safePage > 0, role = Role.Button) {
                    scope.launch { pagerState.animateScrollToPage((safePage - 1).coerceAtLeast(0)) }
                  }
                  .semantics { contentDescription = if (isHindi) "पिछला कार्ड" else "Previous card" },
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shape = RoundedCornerShape(14.dp),
              ) {
                Box(modifier = Modifier.padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
                  Text(
                    "←",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (safePage > 0) MaterialTheme.colorScheme.onSurface
                    else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
                  )
                }
              }

              Button(
                onClick = { currentConcept?.let { onToggleLearned(it.id) } },
                modifier = Modifier.weight(1f).height(48.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                  containerColor = if (doneToday) GrowthGold else CognitiveTeal,
                  contentColor = MidnightNavy,
                ),
              ) {
                Text(
                  text = when {
                    doneToday && isHindi -> "सीखा ✓"
                    doneToday -> "Learned ✓"
                    isHindi -> "समझ गया ✓"
                    else -> "Got It ✓"
                  },
                  fontSize = 13.sp,
                  fontWeight = FontWeight.ExtraBold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }

              OutlinedButton(
                onClick = { currentConcept?.let { onFlipCard(it.id) } },
                modifier = Modifier.weight(1f).height(48.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                shape = RoundedCornerShape(14.dp),
              ) {
                Text(
                  text = when {
                    isFlipped && isHindi -> "कार्ड ↻"
                    isFlipped -> "Concept ↻"
                    isHindi -> "मिनी-क्विज़ ↻"
                    else -> "Mini-Quiz ↻"
                  },
                  fontSize = 12.5.sp,
                  fontWeight = FontWeight.Bold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }

              Surface(
                modifier = Modifier
                  .widthIn(min = 48.dp)
                  .height(48.dp)
                  .clip(RoundedCornerShape(14.dp))
                  .clickable(enabled = safePage < batch.lastIndex, role = Role.Button) {
                    scope.launch { pagerState.animateScrollToPage((safePage + 1).coerceAtMost(batch.lastIndex)) }
                  }
                  .semantics { contentDescription = if (isHindi) "अगला कार्ड" else "Next card" },
                color = if (safePage < batch.lastIndex) {
                  if (isDark) CognitiveTeal else MidnightNavy
                } else MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(14.dp),
              ) {
                Box(modifier = Modifier.padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
                  Text(
                    "→",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (safePage < batch.lastIndex) {
                      if (isDark) MidnightNavy else CognitiveTeal
                    } else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
                  )
                }
              }
            }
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
  isPlayingThisCard: Boolean,
  pageOffsetProvider: () -> Float,
  chosenBackOption: Int?,
  onFlip: () -> Unit,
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
  val bridge = remember(concept) { ConceptExtras.forConcept(concept) }
  var selectedGlossary by remember(concept) { mutableStateOf<GlossaryEntry?>(null) }
  var expandConnect by remember(concept) { mutableStateOf(false) }

  val rotation by animateFloatAsState(
    targetValue = if (isFlipped) 180f else 0f,
    animationSpec = spring(stiffness = Spring.StiffnessLow),
    label = "card_flip",
  )

  val isolateVerticalScroll = remember {
    object : NestedScrollConnection {
      override fun onPostScroll(
        consumed: Offset,
        available: Offset,
        source: NestedScrollSource,
      ): Offset = Offset(0f, available.y)

      override suspend fun onPostFling(
        consumed: Velocity,
        available: Velocity,
      ): Velocity = Velocity(0f, available.y)
    }
  }

  ElevatedCard(
    modifier = Modifier
      .fillMaxWidth()
      .height(438.dp)
      .nestedScroll(isolateVerticalScroll)
      .graphicsLayer {
        rotationY = rotation
        cameraDistance = 14f * density
      },
    shape = RoundedCornerShape(24.dp),
    colors = CardDefaults.elevatedCardColors(containerColor = cardSurface),
    elevation = CardDefaults.elevatedCardElevation(defaultElevation = if (isDark) 2.dp else 3.dp),
  ) {
    val showBack = rotation > 90f
    Column(modifier = Modifier.fillMaxSize().graphicsLayer { rotationY = if (showBack) 180f else 0f }) {
      val bannerRes = when (concept.subjectEnum) {
        Subject.POLITICAL_SCIENCE -> R.drawable.banner_polity
        Subject.GEOGRAPHY -> R.drawable.banner_geography
        Subject.SOCIOLOGY -> R.drawable.banner_sociology
        Subject.CURRENT_AFFAIRS -> R.drawable.banner_current_affairs
      }

      // Clean compact artwork banner (82dp) with draw-phase parallax (zero recomposition lag!)
      Box(modifier = Modifier.fillMaxWidth().height(82.dp)) {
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
        Box(
          modifier = Modifier
            .fillMaxSize()
            .background(
              Brush.verticalGradient(
                0.0f to Color.Black.copy(alpha = 0.25f),
                0.70f to Color.Black.copy(alpha = 0.50f),
                1.0f to cardSurface,
              ),
            ),
        )
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .align(Alignment.TopCenter)
            .padding(horizontal = 12.dp, vertical = 2.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            PillBadge(
              text = "${concept.subjectEnum.shortTag} • ${if (isHindi) concept.difficultyEnum.labelHi else concept.difficultyEnum.labelEn.uppercase()}",
              bgColor = Color.Black.copy(alpha = 0.62f),
              textColor = Color.White,
            )
            if (concept.followUps.isNotEmpty()) {
              PillBadge(
                text = if (isHindi) "🔄 अपडेट (${concept.followUps.size})" else "🔄 Update (${concept.followUps.size})",
                bgColor = CognitiveTeal,
                textColor = MidnightNavy,
              )
            } else if (isFreshConcept(concept.verification.verifiedAt)) {
              PillBadge(
                text = if (isHindi) "✨ नया" else "✨ New",
                bgColor = GrowthGold,
                textColor = MidnightNavy,
              )
            }
          }
          Box(
            modifier = Modifier
              .size(48.dp)
              .clip(CircleShape)
              .clickable(
                role = Role.Button,
                onClickLabel = when {
                  isSaved && isHindi -> "बुकमार्क हटाएँ"
                  isSaved -> "Remove bookmark"
                  isHindi -> "रिवीज़न के लिए सहेजें"
                  else -> "Save concept"
                },
                onClick = onToggleBookmark,
              )
              .semantics {
                contentDescription = when {
                  isSaved && isHindi -> "बुकमार्क में सहेजा गया"
                  isSaved -> "Saved to bookmarks"
                  isHindi -> "बुकमार्क में सहेजें"
                  else -> "Save to bookmarks"
                }
              },
            contentAlignment = Alignment.Center,
          ) {
            Surface(shape = CircleShape, color = Color.Black.copy(alpha = 0.56f)) {
              Text(
                text = if (isSaved) "★" else "☆",
                fontSize = 16.sp,
                color = if (isSaved) GrowthGold else Color.White,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
              )
            }
          }
        }
      }

      Column(
        modifier = Modifier
          .weight(1f)
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.Top,
        ) {
          Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            if (!showBack) {
              Text(
                text = if (isHindi) concept.termHi else concept.termEn,
                fontFamily = EditorialSerif,
                fontSize = 23.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
              )
              if (language == AppLanguage.BOTH) {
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
                fontSize = 13.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.8.sp,
                color = tealTextColor(isDark),
              )
            }
          }
          Surface(
            modifier = Modifier
              .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
              .clip(RoundedCornerShape(50))
              .clickable(role = Role.Button) { onFlip() },
            color = MaterialTheme.colorScheme.surfaceVariant,
            shape = RoundedCornerShape(50),
          ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
              Text(
                text = if (showBack) (if (isHindi) "परिभाषा ↻" else "Front ↻")
                else (if (isHindi) "क्विज़ ↻" else "Flip ↻"),
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                color = tealTextColor(isDark),
              )
            }
          }
        }

        if (!showBack) {
          Text(
            text = bridge.ncertRef,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = tealTextColor(isDark),
          )

          if (language != AppLanguage.HINDI) {
            Text(concept.definitionEn, fontSize = 14.sp, lineHeight = 21.sp, color = MaterialTheme.colorScheme.onSurface)
          }
          if (language != AppLanguage.ENGLISH) {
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
                Box(
                  modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clickable(
                      role = Role.Button,
                      onClickLabel = if (isHindi) "${entry.word} का अर्थ देखें" else "Toggle glossary meaning for ${entry.word}",
                    ) { selectedGlossary = if (open) null else entry },
                  contentAlignment = Alignment.Center,
                ) {
                  Surface(
                    color = if (open) (if (isDark) CognitiveTeal else MidnightNavy) else MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(50),
                  ) {
                    Text(
                      text = "📖 ${entry.word} ${if (open) "▴" else "▾"}",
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
                    Text("${g.word}: ${g.meaningHi}", fontSize = 13.sp, lineHeight = 19.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                  text = if (isHindi) "🔗 स्टैटिक GK लिंक (UPSC / SSC)" else "🔗 STATIC GK LINK (UPSC / SSC)",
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
      if (!showBack) {
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
        val isCurrentAffairs = concept.subjectEnum == Subject.CURRENT_AFFAIRS
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = if (isCurrentAffairs) 12.dp else 16.dp, vertical = 8.dp),
          horizontalArrangement = Arrangement.spacedBy(if (isCurrentAffairs) 5.dp else 6.dp),
        ) {
          SecondaryCardPill(
            label = if (isPlayingThisCard) (if (isHindi) "रोकें" else "Stop") else (if (isHindi) "🔊 सुनें" else "🔊 Listen"),
            active = isPlayingThisCard,
            showWaveform = isPlayingThisCard,
            onClick = onSpeak,
            modifier = Modifier.weight(1f),
          )
          if (isCurrentAffairs) {
            SecondaryCardPill(
              label = when {
                isFollowed && isHindi -> "🔔 फ़ॉलो ✓"
                isFollowed -> "🔔 Follow ✓"
                isHindi -> "🔔 फ़ॉलो"
                else -> "🔔 Follow"
              },
              active = isFollowed,
              showWaveform = false,
              onClick = onToggleFollowUp,
              modifier = Modifier.weight(1f),
            )
          }
          SecondaryCardPill(
            label = if (isHindi) "शेयर" else "Share",
            active = false,
            showWaveform = false,
            onClick = onShare,
            modifier = Modifier.weight(1f),
          )
          SecondaryCardPill(
            label = if (isHindi) "नोटिफ़ाई" else "Notify",
            active = false,
            showWaveform = false,
            onClick = onSendCard,
            modifier = Modifier.weight(1f),
          )
        }
      }
    }
  }
}

@Composable
private fun SecondaryCardPill(
  label: String,
  active: Boolean,
  showWaveform: Boolean,
  onClick: () -> Unit,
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
      modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
      horizontalArrangement = Arrangement.Center,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      if (showWaveform) {
        AnimatedAudioWaveform(color = MidnightNavy, modifier = Modifier.width(14.dp))
        Spacer(Modifier.width(4.dp))
      }
      Text(
        text = label,
        fontSize = 11.5.sp,
        fontWeight = FontWeight.Bold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        color = if (active) MidnightNavy else if (isDark) Color.White else MidnightNavy,
      )
    }
  }
}
