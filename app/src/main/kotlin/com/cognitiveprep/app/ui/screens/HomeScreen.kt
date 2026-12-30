package com.cognitiveprep.app.ui.screens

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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cognitiveprep.app.R
import com.cognitiveprep.app.data.ConceptExtras
import com.cognitiveprep.app.data.GlossaryEntry
import com.cognitiveprep.app.model.AppLanguage
import com.cognitiveprep.app.model.Concept
import com.cognitiveprep.app.model.Subject
import com.cognitiveprep.app.ui.MainUiState
import com.cognitiveprep.app.ui.components.CognitivePrepBrandRow
import com.cognitiveprep.app.ui.components.LanguageSelectorPill
import com.cognitiveprep.app.ui.components.PillBadge
import com.cognitiveprep.app.ui.components.VerifiedChip
import com.cognitiveprep.app.ui.theme.CognitiveTeal
import com.cognitiveprep.app.ui.theme.CognitiveTealDeep
import com.cognitiveprep.app.ui.theme.EditorialSerif
import com.cognitiveprep.app.ui.theme.GrowthGold
import com.cognitiveprep.app.ui.theme.GrowthGoldSoft
import com.cognitiveprep.app.ui.theme.LocalIsDarkTheme
import com.cognitiveprep.app.ui.theme.MidnightNavy
import com.cognitiveprep.app.ui.theme.accentColor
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
  onSpeak: (Concept) -> Unit,
  onShare: (Concept) -> Unit,
  onSendCard: (Concept) -> Unit,
  onOpenAudit: (Concept) -> Unit,
  onOpenRecap: () -> Unit,
  onOpenQuiz: () -> Unit,
  onAdvanceDay: () -> Unit,
) {
  val isDark = LocalIsDarkTheme.current
  val s = state.settings
  val batch = state.dailyBatch
  val pagerState = rememberPagerState(pageCount = { batch.size.coerceAtLeast(1) })
  val scope = rememberCoroutineScope()
  val flippedMap = remember { mutableStateMapOf<String, Boolean>() }
  val scrollState = rememberScrollState()

  val hour = remember { Calendar.getInstance().get(Calendar.HOUR_OF_DAY) }
  val greeting = when {
    hour < 12 -> "Good morning • Daily Focus"
    hour < 17 -> "Good afternoon • Daily Focus"
    else -> "Good evening • Calm Revision"
  }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .verticalScroll(scrollState)
      .padding(horizontal = 16.dp, vertical = 12.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    // Brand Header
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column {
        CognitivePrepBrandRow(iconSize = 30.dp, fontSize = 17.sp)
        Text(
          text = greeting,
          fontSize = 11.5.sp,
          fontWeight = FontWeight.Medium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      LanguageSelectorPill(selected = s.language, onSelect = onLanguageChange)
    }

    // Midnight Navy 4-Day Cycle Hero Card
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(22.dp))
        .background(Brush.linearGradient(listOf(MidnightNavy, Color(0xFF132B4F))))
        .padding(horizontal = 16.dp, vertical = 14.dp),
    ) {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column {
            Text(
              text = "DAY ${s.cycleDay} OF 4  •  ${s.difficulty.labelEn.uppercase()}  •  ${s.streakDays}D STREAK",
              color = GrowthGold,
              fontSize = 10.sp,
              fontWeight = FontWeight.Bold,
              letterSpacing = 0.7.sp,
            )
            Text(
              text = if (s.cycleDay == 4) "4-Day Quiz unlocked" else "${4 - s.cycleDay} day(s) to your next quiz",
              color = Color.White,
              fontFamily = EditorialSerif,
              fontSize = 17.sp,
              fontWeight = FontWeight.Bold,
            )
          }
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Surface(
              modifier = Modifier
                .clip(RoundedCornerShape(50))
                .clickable { onOpenRecap() },
              color = Color.White.copy(alpha = 0.14f),
              shape = RoundedCornerShape(50),
            ) {
              Text(
                text = "1m Recap",
                color = GrowthGold,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
              )
            }
            Surface(
              modifier = Modifier
                .clip(RoundedCornerShape(50))
                .clickable { if (s.cycleDay == 4) onOpenQuiz() else onAdvanceDay() },
              color = CognitiveTeal,
              shape = RoundedCornerShape(50),
            ) {
              Text(
                text = if (s.cycleDay == 4) "Quiz →" else "Next →",
                color = MidnightNavy,
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
              )
            }
          }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
          for (d in 1..4) {
            val done = d < s.cycleDay
            val cur = d == s.cycleDay
            Box(
              modifier = Modifier
                .weight(1f)
                .height(6.dp)
                .clip(RoundedCornerShape(50))
                .background(when {
                  cur -> GrowthGold
                  done -> CognitiveTeal
                  else -> Color.White.copy(alpha = 0.18f)
                }),
            )
          }
        }
      }
    }

    // Subject chips with crisp vector icons (zero emoji contrast glitches!)
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      items(Subject.entries) { subj ->
        val active = subj == s.activeSubject
        val accent = subj.accentColor(isDark)
        val iconRes = when (subj) {
          Subject.POLITICAL_SCIENCE -> R.drawable.ic_subj_polity
          Subject.GEOGRAPHY -> R.drawable.ic_subj_geo
          Subject.SOCIOLOGY -> R.drawable.ic_subj_soc
        }
        Surface(
          modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable {
              onSubjectChange(subj)
              scope.launch { pagerState.scrollToPage(0) }
            },
          color = if (active) MidnightNavy else subj.tintColor(isDark),
          border = if (active) BorderStroke(1.dp, CognitiveTeal.copy(alpha = 0.65f)) else null,
          shape = RoundedCornerShape(14.dp),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              painter = painterResource(id = iconRes),
              contentDescription = subj.labelEn,
              tint = if (active) CognitiveTeal else accent,
              modifier = Modifier.size(16.dp),
            )
            Text(
              text = if (s.language == AppLanguage.HINDI) subj.labelHi else subj.labelEn,
              color = if (active) Color.White else accent,
              fontSize = 12.sp,
              fontWeight = FontWeight.Bold,
            )
          }
        }
      }
    }

    // Story progress indicators
    if (batch.isNotEmpty()) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
          batch.forEachIndexed { idx, c ->
            val learned = c.id in s.todayCompletedIds
            val isCurrent = idx == pagerState.currentPage
            Box(
              modifier = Modifier
                .weight(1f)
                .height(5.dp)
                .clip(RoundedCornerShape(50))
                .background(when {
                  learned -> GrowthGold
                  isCurrent -> CognitiveTeal
                  else -> MaterialTheme.colorScheme.outline
                }),
            )
          }
        }
        Text(
          text = "${pagerState.currentPage + 1} / ${batch.size}",
          fontSize = 11.sp,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      HorizontalPager(
        state = pagerState,
        modifier = Modifier.fillMaxWidth(),
        pageSpacing = 12.dp,
      ) { page ->
        val concept = batch[page]
        val isFlipped = flippedMap[concept.id] == true
        FlipStoryFlashcard(
          concept = concept,
          language = s.language,
          isFlipped = isFlipped,
          isLearned = concept.id in s.todayCompletedIds,
          isSaved = concept.id in s.bookmarkedIds,
          onFlip = { flippedMap[concept.id] = !isFlipped },
          onToggleLearned = { onToggleLearned(concept.id) },
          onToggleBookmark = { onToggleBookmark(concept.id) },
          onSpeak = { onSpeak(concept) },
          onShare = { onShare(concept) },
          onSendCard = { onSendCard(concept) },
          onOpenAudit = { onOpenAudit(concept) },
        )
      }

      val currentConcept = batch.getOrNull(pagerState.currentPage)
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Surface(
          modifier = Modifier
            .height(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(enabled = pagerState.currentPage > 0) {
              scope.launch { pagerState.animateScrollToPage((pagerState.currentPage - 1).coerceAtLeast(0)) }
            },
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
          shape = RoundedCornerShape(14.dp),
        ) {
          Box(modifier = Modifier.padding(horizontal = 18.dp), contentAlignment = Alignment.Center) {
            Text(
              "←",
              fontSize = 16.sp,
              fontWeight = FontWeight.Bold,
              color = if (pagerState.currentPage > 0) MaterialTheme.colorScheme.onSurface
              else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
            )
          }
        }

        Button(
          onClick = { currentConcept?.let { flippedMap[it.id] = !(flippedMap[it.id] ?: false) } },
          modifier = Modifier.weight(1f).height(48.dp),
          shape = RoundedCornerShape(14.dp),
          colors = ButtonDefaults.buttonColors(containerColor = MidnightNavy),
        ) {
          val curFlipped = currentConcept?.let { flippedMap[it.id] == true } ?: false
          Text(
            text = if (curFlipped) "Show Concept" else "Flip for Mini-Quiz ↻",
            color = CognitiveTeal,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
          )
        }

        Surface(
          modifier = Modifier
            .height(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(enabled = pagerState.currentPage < batch.lastIndex) {
              scope.launch { pagerState.animateScrollToPage((pagerState.currentPage + 1).coerceAtMost(batch.lastIndex)) }
            },
          color = if (pagerState.currentPage < batch.lastIndex) CognitiveTeal else MaterialTheme.colorScheme.surfaceVariant,
          shape = RoundedCornerShape(14.dp),
        ) {
          Box(modifier = Modifier.padding(horizontal = 18.dp), contentAlignment = Alignment.Center) {
            Text(
              "→",
              fontSize = 16.sp,
              fontWeight = FontWeight.Bold,
              color = if (pagerState.currentPage < batch.lastIndex) MidnightNavy
              else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
            )
          }
        }
      }
    }

    Spacer(modifier = Modifier.height(10.dp))
  }
}

@Composable
private fun FlipStoryFlashcard(
  concept: Concept,
  language: AppLanguage,
  isFlipped: Boolean,
  isLearned: Boolean,
  isSaved: Boolean,
  onFlip: () -> Unit,
  onToggleLearned: () -> Unit,
  onToggleBookmark: () -> Unit,
  onSpeak: () -> Unit,
  onShare: () -> Unit,
  onSendCard: () -> Unit,
  onOpenAudit: () -> Unit,
) {
  val isDark = LocalIsDarkTheme.current
  val accent = concept.subjectEnum.accentColor(isDark)
  val tint = concept.subjectEnum.tintColor(isDark)
  val cardSurface = MaterialTheme.colorScheme.surface
  val bridge = remember(concept.id) { ConceptExtras.forConcept(concept) }
  var selectedGlossary by remember(concept.id) { mutableStateOf<GlossaryEntry?>(null) }

  val rotation by animateFloatAsState(
    targetValue = if (isFlipped) 180f else 0f,
    animationSpec = spring(stiffness = Spring.StiffnessLow),
    label = "card_flip",
  )

  Surface(
    modifier = Modifier
      .fillMaxWidth()
      .graphicsLayer {
        rotationY = rotation
        cameraDistance = 14f * density
      }
      .clickable { onFlip() },
    shape = RoundedCornerShape(24.dp),
    color = cardSurface,
    shadowElevation = if (isDark) 0.dp else 4.dp,
    border = BorderStroke(
      width = if (isLearned) 1.8.dp else 1.dp,
      color = if (isLearned) GrowthGold else MaterialTheme.colorScheme.outline,
    ),
  ) {
    val showBack = rotation > 90f
    Column(modifier = Modifier.fillMaxWidth().graphicsLayer { rotationY = if (showBack) 180f else 0f }) {
      val bannerRes = when (concept.subjectEnum) {
        Subject.POLITICAL_SCIENCE -> R.drawable.banner_polity
        Subject.GEOGRAPHY -> R.drawable.banner_geography
        Subject.SOCIOLOGY -> R.drawable.banner_sociology
      }

      // Smooth blended artwork banner (soft scrim eases into card surface!)
      Box(modifier = Modifier.fillMaxWidth().height(118.dp)) {
        Image(
          painter = painterResource(id = bannerRes),
          contentDescription = concept.subjectEnum.labelEn,
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxSize(),
        )
        Box(
          modifier = Modifier
            .fillMaxSize()
            .background(
              Brush.verticalGradient(
                0.0f to Color.Black.copy(alpha = 0.20f),
                0.42f to Color.Black.copy(alpha = 0.28f),
                0.68f to cardSurface.copy(alpha = 0.88f),
                1.0f to cardSurface,
              ),
            ),
        )
        Row(
          modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter).padding(horizontal = 14.dp, vertical = 12.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          PillBadge("${concept.subjectEnum.shortTag} • ${concept.difficultyEnum.labelEn.uppercase()}", Color.Black.copy(alpha = 0.52f), Color.White)
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            VerifiedChip(onClick = onOpenAudit)
            Surface(
              shape = CircleShape,
              color = Color.Black.copy(alpha = 0.45f),
              modifier = Modifier.clickable { onToggleBookmark() },
            ) {
              Text(
                text = if (isSaved) "★" else "☆",
                fontSize = 17.sp,
                color = if (isSaved) GrowthGold else Color.White,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
              )
            }
          }
        }
        if (!showBack) {
          Column(modifier = Modifier.align(Alignment.BottomStart).padding(horizontal = 18.dp, vertical = 6.dp)) {
            Text(
              text = if (language == AppLanguage.HINDI) concept.termHi else concept.termEn,
              fontFamily = EditorialSerif,
              fontSize = 24.sp,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSurface,
            )
            if (language == AppLanguage.BOTH) {
              Text(concept.termHi, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = accent)
            }
          }
        } else {
          Text(
            text = "QUICK MINI-CHECK",
            fontSize = 12.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 1.sp,
            color = CognitiveTeal,
            modifier = Modifier.align(Alignment.BottomStart).padding(horizontal = 18.dp, vertical = 10.dp),
          )
        }
      }

      Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (!showBack) {
          // NCERT Curriculum Bridge pill
          Text(
            text = bridge.ncertRef,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Bold,
            color = if (isDark) CognitiveTeal else CognitiveTealDeep,
          )

          if (language != AppLanguage.HINDI) {
            Text(concept.definitionEn, fontSize = 14.sp, lineHeight = 21.sp, color = MaterialTheme.colorScheme.onSurface)
          }
          if (language != AppLanguage.ENGLISH) {
            Text(concept.definitionHi, fontSize = 13.5.sp, lineHeight = 20.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
          }

          // Tap-to-explain Glossary chips
          if (bridge.glossary.isNotEmpty()) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
              bridge.glossary.forEach { entry ->
                val open = selectedGlossary?.word == entry.word
                Surface(
                  modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable { selectedGlossary = if (open) null else entry },
                  color = if (open) MidnightNavy else MaterialTheme.colorScheme.surfaceVariant,
                  shape = RoundedCornerShape(50),
                ) {
                  Text(
                    text = "? ${entry.word}",
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (open) GrowthGold else accent,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                  )
                }
              }
            }
            selectedGlossary?.let { g ->
              Box(
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(10.dp))
                  .background(if (isDark) Color(0xFF132B4F) else Color(0xFFF1F5F9))
                  .padding(10.dp),
              ) {
                Text(
                  text = "${g.word}: " + if (language == AppLanguage.HINDI) g.meaningHi else g.meaningEn,
                  fontSize = 11.5.sp,
                  color = MaterialTheme.colorScheme.onSurface,
                )
              }
            }
          }

          // Example + Connect to Today
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(14.dp))
              .background(tint.copy(alpha = if (isDark) 0.7f else 0.65f))
              .padding(12.dp),
          ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
              Text(
                text = if (language == AppLanguage.HINDI) "आसान उदाहरण" else "REAL-LIFE EXAMPLE",
                fontSize = 10.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.8.sp,
                color = accent,
              )
              if (language != AppLanguage.HINDI) Text(concept.exampleEn, fontSize = 12.5.sp, lineHeight = 18.sp, color = MaterialTheme.colorScheme.onSurface)
              if (language != AppLanguage.ENGLISH) Text(concept.exampleHi, fontSize = 12.5.sp, lineHeight = 18.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
          }

          // Connect to Today micro-case
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(12.dp))
              .background(if (isDark) Color(0xFF362A10) else GrowthGoldSoft)
              .padding(horizontal = 12.dp, vertical = 9.dp),
          ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
              Text("CONNECT TO TODAY", fontSize = 9.5.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.8.sp, color = if (isDark) GrowthGold else Color(0xFF92400E))
              Text(
                text = if (language == AppLanguage.HINDI) bridge.connectTodayHi else bridge.connectTodayEn,
                fontSize = 12.sp,
                lineHeight = 17.sp,
                color = if (isDark) Color(0xFFFDE68A) else Color(0xFF78350F),
              )
            }
          }

          // Clean action bar
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            ActionPill(if (isLearned) "Learned ✓" else "Got It ✓", isLearned, onToggleLearned, Modifier.weight(1.15f))
            ActionPill("Listen", false, onSpeak, Modifier.weight(0.9f))
            ActionPill("Share", false, onShare, Modifier.weight(0.85f))
            ActionPill("Alert", false, onSendCard, Modifier.weight(0.8f))
          }
        } else {
          // Back Face: Mini-Check MCQ
          Text(
            text = if (language == AppLanguage.HINDI) concept.quiz.questionHi else concept.quiz.questionEn,
            fontFamily = EditorialSerif,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            lineHeight = 23.sp,
            color = MaterialTheme.colorScheme.onSurface,
          )
          val opts = if (language == AppLanguage.HINDI) concept.quiz.optionsHi else concept.quiz.optionsEn
          val labels = listOf("A", "B", "C", "D")
          Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
            opts.take(4).forEachIndexed { i, opt ->
              val isCorrect = i == concept.quiz.correctIndex
              Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = if (isCorrect) (if (isDark) Color(0xFF10323B) else Color(0xFFE0F4F6)) else MaterialTheme.colorScheme.surfaceVariant,
                border = if (isCorrect) BorderStroke(1.dp, CognitiveTeal) else null,
              ) {
                Text(
                  text = "${labels[i]}. $opt" + if (isCorrect) "  ✓" else "",
                  fontSize = 12.sp,
                  fontWeight = if (isCorrect) FontWeight.Bold else FontWeight.Normal,
                  color = MaterialTheme.colorScheme.onSurface,
                  modifier = Modifier.padding(10.dp),
                )
              }
            }
          }
          Text(
            text = "Why: " + if (language == AppLanguage.HINDI) concept.quiz.explanationHi else concept.quiz.explanationEn,
            fontSize = 12.sp,
            lineHeight = 18.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }
  }
}

@Composable
private fun ActionPill(label: String, active: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
  val isDark = LocalIsDarkTheme.current
  Surface(
    modifier = modifier.clip(RoundedCornerShape(12.dp)).clickable { onClick() },
    color = if (active) GrowthGold else MaterialTheme.colorScheme.surfaceVariant,
    shape = RoundedCornerShape(12.dp),
  ) {
    Box(modifier = Modifier.padding(horizontal = 8.dp, vertical = 9.dp), contentAlignment = Alignment.Center) {
      Text(
        text = label,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        color = if (active) MidnightNavy else if (isDark) Color.White else MidnightNavy,
      )
    }
  }
}
