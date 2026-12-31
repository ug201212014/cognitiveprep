package com.cognitiveprep.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cognitiveprep.app.R
import com.cognitiveprep.app.data.ConceptExtras
import com.cognitiveprep.app.model.AppLanguage
import com.cognitiveprep.app.model.Concept
import com.cognitiveprep.app.model.ExamTrack
import com.cognitiveprep.app.model.Subject
import com.cognitiveprep.app.ui.MainUiState
import com.cognitiveprep.app.utils.rememberRemoteNewsImage
import com.cognitiveprep.app.ui.components.AnimatedAudioWaveform
import com.cognitiveprep.app.ui.components.MascotCompanionAvatar
import com.cognitiveprep.app.ui.components.PillBadge
import com.cognitiveprep.app.ui.components.isFreshConcept
import com.cognitiveprep.app.ui.theme.CognitiveTeal
import com.cognitiveprep.app.ui.theme.EditorialSerif
import com.cognitiveprep.app.ui.theme.ErrorCrimsonBgDark
import com.cognitiveprep.app.ui.theme.ErrorCrimsonBgLight
import com.cognitiveprep.app.ui.theme.GrowthGold
import com.cognitiveprep.app.ui.theme.LocalIsDarkTheme
import com.cognitiveprep.app.ui.theme.accentColor
import com.cognitiveprep.app.ui.theme.errorTextColor
import com.cognitiveprep.app.ui.theme.goldTextColor
import com.cognitiveprep.app.ui.theme.tealTextColor
import com.cognitiveprep.app.ui.theme.tintColor
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private enum class LibraryFilter { ALL, FOLLOWING, SAVED, WEAK }

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExploreScreen(
  state: MainUiState,
  onToggleLearned: (String) -> Unit,
  onToggleBookmark: (String) -> Unit,
  onToggleFollowUp: (String) -> Unit,
  onToggleExpand: (String) -> Unit,
  onPickQuizOption: (String, Int, Boolean) -> Unit,
  onSpeak: (Concept) -> Unit,
  onShare: (Concept) -> Unit,
  onExportPdf: (List<Concept>, String) -> Unit,
) {
  val isDark = LocalIsDarkTheme.current
  val focusManager = LocalFocusManager.current
  val s = state.settings
  val isHindi = s.language == AppLanguage.HINDI
  var filter by rememberSaveable { mutableStateOf(LibraryFilter.ALL) }
  var trackFilterName by rememberSaveable { mutableStateOf<String?>(null) }
  var examFilterName by rememberSaveable { mutableStateOf<String?>(null) }
  val trackFilter = trackFilterName?.let { name -> Subject.activeTracks.firstOrNull { it.name == name } }
  val examFilter = examFilterName?.let { name -> ExamTrack.entries.firstOrNull { it.name == name } }
  var searchQuery by rememberSaveable { mutableStateOf("") }

  val filtered = remember(state.allConcepts, filter, trackFilter, examFilter, searchQuery, s.bookmarkedIds, s.followedIds, s.weakIds) {
    val q = searchQuery.trim().lowercase()
    state.allConcepts.filter { c ->
      val trackOk = trackFilter == null || c.subjectEnum == trackFilter
      val examOk = examFilter == null || (c.subjectEnum == Subject.CURRENT_AFFAIRS && c.examEnum == examFilter)
      val deckOk = when (filter) {
        LibraryFilter.ALL -> true
        LibraryFilter.FOLLOWING -> c.id in s.followedIds
        LibraryFilter.SAVED -> c.id in s.bookmarkedIds
        LibraryFilter.WEAK -> c.id in s.weakIds
      }
      val searchOk = q.isEmpty() ||
        c.termEn.lowercase().contains(q) ||
        c.termHi.lowercase().contains(q) ||
        c.definitionEn.lowercase().contains(q) ||
        c.definitionHi.lowercase().contains(q) ||
        c.staticLinkEn.lowercase().contains(q) ||
        c.staticLinkHi.lowercase().contains(q) ||
        c.sourceName.lowercase().contains(q) ||
        c.followUps.any { it.titleEn.lowercase().contains(q) || it.titleHi.lowercase().contains(q) }
      trackOk && examOk && deckOk && searchOk
    }.sortedWith(
      compareByDescending<Concept> { it.dateLabel.ifBlank { it.verification.verifiedAt } }
        .thenByDescending { it.id },
    )
  }

  val ratioUpsc = examMasteryRatio(state.allConcepts, s.learnedIds, ExamTrack.UPSC)
  val ratioSsc = examMasteryRatio(state.allConcepts, s.learnedIds, ExamTrack.SSC)
  val ratioRail = examMasteryRatio(state.allConcepts, s.learnedIds, ExamTrack.RAILWAYS)
  val ratioBank = examMasteryRatio(state.allConcepts, s.learnedIds, ExamTrack.BANKING)

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
          Text(
            text = if (isHindi) "ख़बरें और CA संग्रह" else "News & CA Hub",
            fontFamily = EditorialSerif,
            fontSize = 23.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = if (isHindi) "${state.allConcepts.size} में से ${s.learnedIds.size} सीखे"
            else "${s.learnedIds.size} of ${state.allConcepts.size} verified items read",
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        OutlinedButton(
          onClick = {
            val exportList = filtered.ifEmpty { state.allConcepts }
            val label = when {
              examFilter != null && isHindi -> "${examFilter.labelHi} CA शीट"
              examFilter != null -> "${examFilter.labelEn} CA Sheet"
              trackFilter != null && isHindi -> "${trackFilter.labelHi} शीट"
              trackFilter != null -> "${trackFilter.labelEn} Sheet"
              filter == LibraryFilter.SAVED && isHindi -> "सहेजे गए कार्ड शीट"
              filter == LibraryFilter.SAVED -> "Saved Cards Sheet"
              filter == LibraryFilter.WEAK && isHindi -> "रिवीज़न कार्ड शीट"
              filter == LibraryFilter.WEAK -> "Revision Cards Sheet"
              isHindi -> "संपूर्ण CA व ख़बरें चीट-शीट"
              else -> "Complete CA & News Cheat-Sheet"
            }
            onExportPdf(exportList, label)
          },
          modifier = Modifier.heightIn(min = 48.dp),
          contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
          shape = RoundedCornerShape(12.dp),
        ) {
          Text(
            text = if (isHindi) "PDF (${filtered.size})" else "Export PDF (${filtered.size})",
            color = tealTextColor(isDark),
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
          )
        }
      }
      Spacer(modifier = Modifier.height(8.dp))
      OutlinedTextField(
        value = searchQuery,
        onValueChange = { searchQuery = it },
        placeholder = { Text(if (isHindi) "अंग्रेजी या हिंदी में खोजें..." else "Search in English or हिंदी...", fontSize = 13.sp) },
        leadingIcon = {
          Text(
            "⌕",
            fontSize = 18.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.clearAndSetSemantics {
              contentDescription = if (isHindi) "खोज आइकन" else "Search"
            },
          )
        },
        trailingIcon = if (searchQuery.isNotEmpty()) {
          {
            Box(
              modifier = Modifier
                .size(48.dp)
                .semantics(mergeDescendants = true) {
                  contentDescription = if (isHindi) "खोज साफ करें" else "Clear search"
                }
                .clickable(
                  role = Role.Button,
                  onClickLabel = if (isHindi) "खोज साफ करें" else "Clear search",
                ) { searchQuery = "" },
              contentAlignment = Alignment.Center,
            ) {
              Text(
                "✕",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.clearAndSetSemantics { },
              )
            }
          }
        } else null,
        singleLine = true,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
        shape = RoundedCornerShape(50),
        colors = OutlinedTextFieldDefaults.colors(
          focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
          unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
          focusedBorderColor = CognitiveTeal,
          unfocusedBorderColor = Color.Transparent,
        ),
        modifier = Modifier.fillMaxWidth(),
      )
    }

    // 4-Exam PYQ Readiness Card + Weekly Consistency Strip
    item {
      ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 1.dp),
      ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            MasteryRadarChart(
              ratioPol = ratioUpsc,
              ratioGeo = ratioRail,
              ratioSoc = ratioSsc,
              ratioCa = ratioBank,
              isHindi = isHindi,
              modifier = Modifier
                .size(116.dp)
                .semantics {
                  contentDescription = if (isHindi) {
                    "परीक्षा तैयारी: यूपीएससी ${(ratioUpsc * 100).toInt()} प्रतिशत, रेलवे ${(ratioRail * 100).toInt()} प्रतिशत, एसएससी ${(ratioSsc * 100).toInt()} प्रतिशत, बैंकिंग ${(ratioBank * 100).toInt()} प्रतिशत"
                  } else {
                    "Exam readiness: UPSC ${(ratioUpsc * 100).toInt()} percent, Railways ${(ratioRail * 100).toInt()} percent, SSC ${(ratioSsc * 100).toInt()} percent, Banking ${(ratioBank * 100).toInt()} percent"
                  }
                },
            )
            Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.weight(1f)) {
              Text(
                text = if (isHindi) "4-परीक्षा CA तैयारी" else "4-Exam CA Readiness",
                fontFamily = EditorialSerif,
                fontSize = 15.5.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
              )
              RadarLegendLine(if (isHindi) "यूपीएससी (UPSC)" else "UPSC", ratioUpsc, ExamTrack.UPSC.accentColor(isDark))
              RadarLegendLine(if (isHindi) "एसएससी (SSC)" else "SSC", ratioSsc, ExamTrack.SSC.accentColor(isDark))
              RadarLegendLine(if (isHindi) "रेलवे (Railways)" else "Railways", ratioRail, ExamTrack.RAILWAYS.accentColor(isDark))
              RadarLegendLine(if (isHindi) "बैंकिंग (Banking)" else "Banking", ratioBank, ExamTrack.BANKING.accentColor(isDark))
            }
          }
          WeeklyActivityStrip(activeDateKeys = s.activeDateKeys, isHindi = isHindi, isDark = isDark)
        }
      }
    }

    // Track Toggle (All | Live News | Exam CA) + 2x2 Exam Filter Grid
    item {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          val newsCount = state.allConcepts.count { it.subjectEnum == Subject.NEWS }
          val caCount = state.allConcepts.count { it.subjectEnum == Subject.CURRENT_AFFAIRS }
          listOf(
            Triple(null, if (isHindi) "सभी (${state.allConcepts.size})" else "All (${state.allConcepts.size})", CognitiveTeal),
            Triple(Subject.NEWS, if (isHindi) "🔴 ख़बरें ($newsCount)" else "🔴 Live News ($newsCount)", Subject.NEWS.accentColor(isDark)),
            Triple(Subject.CURRENT_AFFAIRS, if (isHindi) "🎯 CA ($caCount)" else "🎯 Exam CA ($caCount)", Subject.CURRENT_AFFAIRS.accentColor(isDark)),
          ).forEach { (trk, lbl, col) ->
            val selected = trackFilter == trk
            FilterChip(
              selected = selected,
              onClick = {
                trackFilterName = trk?.name
                if (trk == Subject.NEWS) examFilterName = null
              },
              label = { Text(lbl, fontSize = 11.5.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium) },
              colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
              ),
              border = FilterChipDefaults.filterChipBorder(
                enabled = true,
                selected = selected,
                borderColor = col.copy(alpha = 0.4f),
                selectedBorderColor = Color.Transparent,
              ),
            )
          }
        }
        ExamTrack.entries.chunked(2).forEach { rowExams ->
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            rowExams.forEach { exam ->
              val totalInExam = state.allConcepts.count { it.subjectEnum == Subject.CURRENT_AFFAIRS && it.examEnum == exam }
              val mastered = state.allConcepts.count { it.subjectEnum == Subject.CURRENT_AFFAIRS && it.examEnum == exam && it.id in s.learnedIds }
              val rawPct = if (totalInExam == 0) 0f else mastered.toFloat() / totalInExam.toFloat()
              val animatedPct by animateFloatAsState(rawPct, tween(600), label = "prog_${exam.key}")
              val accent = exam.accentColor(isDark)
              val selected = examFilter == exam
              Surface(
                modifier = Modifier
                  .weight(1f)
                  .clip(RoundedCornerShape(16.dp))
                  .clickable(role = Role.Button) {
                    examFilterName = if (selected) null else exam.name
                    if (!selected) trackFilterName = Subject.CURRENT_AFFAIRS.name
                  },
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(
                  if (selected) 2.dp else 1.dp,
                  if (selected) accent else MaterialTheme.colorScheme.outlineVariant,
                ),
              ) {
                Column {
                  Box(modifier = Modifier.fillMaxWidth().height(54.dp)) {
                    Image(
                      painter = painterResource(id = R.drawable.banner_current_affairs),
                      contentDescription = null,
                      contentScale = ContentScale.Crop,
                      modifier = Modifier.fillMaxSize(),
                    )
                    Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.58f)))
                    Column(
                      modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp, vertical = 6.dp),
                      verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                      Text(
                        text = if (isHindi) exam.labelHi else exam.labelEn,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (selected) GrowthGold else Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                      Text(
                        text = "$mastered / $totalInExam",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White.copy(alpha = 0.9f),
                      )
                    }
                  }
                  LinearProgressIndicator(
                    progress = { animatedPct },
                    modifier = Modifier.fillMaxWidth().height(4.dp),
                    color = accent,
                    trackColor = MaterialTheme.colorScheme.outlineVariant,
                  )
                }
              }
            }
          }
        }
      }
    }

    item {
      val validIds = remember(state.allConcepts) { state.allConcepts.map { it.id }.toSet() }
      val followedCount = remember(s.followedIds, validIds) { s.followedIds.count { it in validIds } }
      val savedCount = remember(s.bookmarkedIds, validIds) { s.bookmarkedIds.count { it in validIds } }
      val weakCount = remember(s.weakIds, validIds) { s.weakIds.count { it in validIds } }
      LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (examFilter != null) {
          item {
            FilterChip(
              selected = true,
              onClick = { examFilterName = null },
              label = { Text("${if (isHindi) examFilter.labelHi else examFilter.shortTag} ✕", fontSize = 12.sp, fontWeight = FontWeight.Bold) },
              colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
              ),
            )
          }
        }
        items(LibraryFilter.entries) { f ->
          val active = filter == f
          FilterChip(
            selected = active,
            onClick = { filter = f },
            label = {
              Text(
                text = when (f) {
                  LibraryFilter.FOLLOWING -> if (isHindi) "🔔 फ़ॉलो-अप ($followedCount)" else "🔔 Follow-Ups ($followedCount)"
                  LibraryFilter.SAVED -> if (isHindi) "★ सहेजे ($savedCount)" else "★ Saved ($savedCount)"
                  LibraryFilter.WEAK -> if (isHindi) "रिवीज़न ($weakCount)" else "Revision ($weakCount)"
                  LibraryFilter.ALL -> if (isHindi) "सभी (${state.allConcepts.size})" else "All (${state.allConcepts.size})"
                },
                fontSize = 12.sp,
                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
              )
            },
            colors = FilterChipDefaults.filterChipColors(
              selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
              selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
              containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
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
    }

    if (filtered.isEmpty()) {
      item {
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(18.dp),
          color = MaterialTheme.colorScheme.surfaceContainerLowest,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
          Row(
            modifier = Modifier.padding(18.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            MascotCompanionAvatar(sizeDp = 48.dp, ringColor = CognitiveTeal)
            Text(
              text = when {
                searchQuery.isNotBlank() -> if (isHindi) "\"$searchQuery\" के लिए कोई कॉन्सेप्ट नहीं मिला।"
                else "No concepts match \"$searchQuery\". Try another word."
                filter == LibraryFilter.FOLLOWING -> if (isHindi) "नए अपडेट ट्रैक करने के लिए किसी भी करंट अफेयर्स कार्ड पर 🔔 फ़ॉलो दबाएँ।"
                else "Tap 🔔 Follow on any Current Affairs card to track live updates here."
                filter == LibraryFilter.SAVED -> if (isHindi) "किसी भी डेली कार्ड पर ★ दबाकर यहाँ सहेजें।"
                else "Tap ★ on any daily card to save it here."
                else -> if (isHindi) "शाबाश! अभी कोई रिवीज़न कार्ड बाकी नहीं है।"
                else "All clear! No weak items waiting in Revision right now."
              },
              fontSize = 13.sp,
              lineHeight = 19.sp,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.weight(1f),
            )
          }
        }
      }
    }

    items(filtered, key = { it.id }) { concept ->
      val accent = concept.subjectEnum.accentColor(isDark)
      val learned = concept.id in s.learnedIds
      val saved = concept.id in s.bookmarkedIds
      val isExpanded = concept.id in state.expandedExploreIds
      val bridge = remember(concept.id) { ConceptExtras.forConcept(concept) }
      val pickedBackOpt = state.exploreQuizPicks[concept.id]

      ElevatedCard(
        modifier = Modifier
          .fillMaxWidth()
          .clickable(role = Role.Button) { onToggleExpand(concept.id) },
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 1.dp),
      ) {
        Column(modifier = Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
              val pillText = if (concept.subjectEnum == Subject.NEWS) {
                "${concept.subjectEnum.tag(isHindi)} • ${concept.sourceName.ifBlank { concept.dateLabel }}"
              } else {
                val eTag = concept.examEnum?.shortTag ?: concept.subjectEnum.tag(isHindi)
                "$eTag • ${concept.dateLabel.ifBlank { if (isHindi) concept.difficultyEnum.labelHi else concept.difficultyEnum.labelEn }}"
              }
              PillBadge(
                pillText,
                concept.subjectEnum.tintColor(isDark),
                accent,
              )
              if (isFreshConcept(concept.verification.verifiedAt)) {
                PillBadge(
                  text = if (isHindi) "✨ नया" else "✨ New",
                  bgColor = if (isDark) GrowthGold else Color(0xFFFEF3C7),
                  textColor = if (isDark) Color(0xFF0B1B34) else Color(0xFF92400E),
                )
              }
            }
            Box(
              modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(50))
                .clickable(
                  role = Role.Button,
                  onClickLabel = when {
                    saved && isHindi -> "बुकमार्क हटाएँ"
                    saved -> "Remove bookmark"
                    isHindi -> "सहेजें"
                    else -> "Save concept"
                  },
                ) { onToggleBookmark(concept.id) }
                .semantics(mergeDescendants = true) {
                  contentDescription = when {
                    saved && isHindi -> "बुकमार्क में सहेजा गया"
                    saved -> "Bookmarked"
                    isHindi -> "बुकमार्क में सहेजें"
                    else -> "Bookmark concept"
                  }
                },
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = if (saved) "★" else "☆",
                color = if (saved) goldTextColor(isDark) else MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 20.sp,
                modifier = Modifier.clearAndSetSemantics { },
              )
            }
          }

          if (s.language != AppLanguage.HINDI) {
            Text(
              text = concept.termEn,
              fontFamily = EditorialSerif,
              fontSize = 17.sp,
              lineHeight = 23.sp,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSurface,
            )
          }
          if (s.language != AppLanguage.ENGLISH && (s.language == AppLanguage.HINDI || concept.termHi != concept.termEn)) {
            Text(
              text = concept.termHi,
              fontFamily = if (isHindi) EditorialSerif else MaterialTheme.typography.titleMedium.fontFamily,
              fontSize = if (isHindi) 17.sp else 14.5.sp,
              lineHeight = if (isHindi) 24.sp else 21.sp,
              fontWeight = FontWeight.Bold,
              color = if (isHindi) MaterialTheme.colorScheme.onSurface else accent,
            )
          }

          if (s.language != AppLanguage.HINDI) {
            Text(concept.definitionEn, fontSize = 13.sp, lineHeight = 19.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
          }
          if (s.language != AppLanguage.ENGLISH && (s.language == AppLanguage.HINDI || concept.definitionHi != concept.definitionEn)) {
            Text(concept.definitionHi, fontSize = 13.sp, lineHeight = 20.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
          }

          AnimatedVisibility(visible = isExpanded) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 4.dp)) {
              val newsThumb = if (concept.imageUrl.isNotBlank()) rememberRemoteNewsImage(concept.imageUrl) else null
              if (newsThumb != null) {
                Box(modifier = Modifier.fillMaxWidth().height(132.dp).clip(RoundedCornerShape(12.dp))) {
                  Image(
                    bitmap = newsThumb,
                    contentDescription = concept.imageCredit.ifBlank { concept.termEn },
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                  )
                  if (concept.imageCredit.isNotBlank()) {
                    Surface(
                      modifier = Modifier.align(Alignment.BottomEnd).padding(6.dp),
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
              }
              Box(
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(12.dp))
                  .background(concept.subjectEnum.tintColor(isDark).copy(alpha = 0.7f))
                  .padding(10.dp),
              ) {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                  Text(
                    text = if (isHindi) "आसान उदाहरण" else "EXAMPLE",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = accent,
                  )
                  if (s.language != AppLanguage.HINDI) {
                    Text(concept.exampleEn, fontSize = 12.5.sp, lineHeight = 18.sp, color = MaterialTheme.colorScheme.onSurface)
                  }
                  if (s.language != AppLanguage.ENGLISH) {
                    Text(concept.exampleHi, fontSize = 13.sp, lineHeight = 19.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                  }
                }
              }

              Text(
                text = bridge.displayRef(isHindi),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = tealTextColor(isDark),
              )

              if (concept.staticLinkEn.isNotBlank() || concept.staticLinkHi.isNotBlank()) {
                Box(
                  modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (isDark) Color(0xFF0E2933) else Color(0xFFE0F4F6))
                    .padding(10.dp),
                ) {
                  Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                      text = if (isHindi) "🔗 स्टैटिक GK लिंक" else "🔗 STATIC GK LINK",
                      fontSize = 10.sp,
                      fontWeight = FontWeight.ExtraBold,
                      color = tealTextColor(isDark),
                    )
                    if (s.language != AppLanguage.HINDI && concept.staticLinkEn.isNotBlank()) {
                      Text(concept.staticLinkEn, fontSize = 12.sp, lineHeight = 17.sp, color = MaterialTheme.colorScheme.onSurface)
                    }
                    if (s.language != AppLanguage.ENGLISH && concept.staticLinkHi.isNotBlank()) {
                      Text(concept.staticLinkHi, fontSize = 12.5.sp, lineHeight = 18.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                  }
                }
              }

              if (concept.followUps.isNotEmpty()) {
                Box(
                  modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (isDark) Color(0xFF1F1638) else Color(0xFFF3E8FF))
                    .padding(10.dp),
                ) {
                  Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                      text = if (isHindi) "🔄 फ़ॉलो-अप अपडेट" else "🔄 FOLLOW-UP DEVELOPMENTS",
                      fontSize = 10.sp,
                      fontWeight = FontWeight.ExtraBold,
                      color = accent,
                    )
                    concept.followUps.forEach { upd ->
                      val head = if (isHindi) upd.titleHi.ifBlank { upd.titleEn } else upd.titleEn.ifBlank { upd.titleHi }
                      val body = if (isHindi) upd.detailHi.ifBlank { upd.detailEn } else upd.detailEn.ifBlank { upd.detailHi }
                      Text(
                        text = (if (upd.date.isNotBlank()) "${upd.date} • " else "") + head,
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

              if (s.language != AppLanguage.HINDI) {
                Text(
                  text = "Quick check: ${concept.quiz.questionEn}",
                  fontSize = 12.5.sp,
                  fontWeight = FontWeight.SemiBold,
                  color = MaterialTheme.colorScheme.onSurface,
                )
              }
              if (s.language != AppLanguage.ENGLISH) {
                Text(
                  text = if (isHindi) "त्वरित जांच: ${concept.quiz.questionHi}" else concept.quiz.questionHi,
                  fontSize = 13.sp,
                  lineHeight = 19.sp,
                  fontWeight = FontWeight.Medium,
                  color = if (isHindi) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }

              val answered = pickedBackOpt != null
              val labels = listOf("A", "B", "C", "D")
              concept.quiz.optionsEn.take(4).forEachIndexed { idx, optEn ->
                val optHi = concept.quiz.optionsHi.getOrElse(idx) { optEn }
                val isPicked = pickedBackOpt == idx
                val isCorrect = idx == concept.quiz.correctIndex
                Surface(
                  modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(enabled = !answered, role = Role.Button) {
                      onPickQuizOption(concept.id, idx, isCorrect)
                    },
                  color = when {
                    answered && isCorrect -> if (isDark) Color(0xFF10323B) else Color(0xFFE0F4F6)
                    answered && isPicked && !isCorrect -> if (isDark) ErrorCrimsonBgDark else ErrorCrimsonBgLight
                    else -> MaterialTheme.colorScheme.surfaceVariant
                  },
                  shape = RoundedCornerShape(10.dp),
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Text("${labels[idx]}.", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                    Column(modifier = Modifier.weight(1f)) {
                      if (s.language != AppLanguage.HINDI) {
                        Text(optEn, fontSize = 12.5.sp, lineHeight = 18.sp)
                      }
                      if (s.language != AppLanguage.ENGLISH) {
                        Text(optHi, fontSize = 13.sp, lineHeight = 19.sp, color = if (isHindi) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant)
                      }
                    }
                    if (answered && isCorrect) {
                      Text(
                        "✓",
                        color = tealTextColor(isDark),
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.semantics { contentDescription = if (isHindi) "सही उत्तर" else "Correct answer" },
                      )
                    }
                    if (answered && isPicked && !isCorrect) {
                      Text(
                        "✗",
                        color = errorTextColor(isDark),
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.semantics { contentDescription = if (isHindi) "गलत उत्तर" else "Incorrect answer" },
                      )
                    }
                  }
                }
              }
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            FlowRow(
              modifier = Modifier.weight(1f),
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
              Box(
                modifier = Modifier
                  .widthIn(min = 48.dp)
                  .heightIn(min = 48.dp)
                  .clip(RoundedCornerShape(10.dp))
                  .clickable(role = Role.Button) { onToggleLearned(concept.id) }
                  .padding(horizontal = 6.dp),
                contentAlignment = Alignment.Center,
              ) {
                Text(
                  text = if (learned) (if (isHindi) "✓ सीखा" else "✓ Learned")
                  else (if (isHindi) "सीखा मार्क करें" else "Mark Learned"),
                  fontSize = 12.sp,
                  fontWeight = FontWeight.Bold,
                  color = if (learned) goldTextColor(isDark) else accent,
                )
              }
              val isPlayingThis = state.isAudioPlaying && state.speakingConceptId == concept.id
              Box(
                modifier = Modifier
                  .widthIn(min = 48.dp)
                  .heightIn(min = 48.dp)
                  .clip(RoundedCornerShape(10.dp))
                  .clickable(role = Role.Button) { onSpeak(concept) }
                  .padding(horizontal = 6.dp),
                contentAlignment = Alignment.Center,
              ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  if (isPlayingThis) {
                    AnimatedAudioWaveform(color = tealTextColor(isDark), modifier = Modifier.width(14.dp))
                    Spacer(Modifier.width(4.dp))
                  }
                  Text(
                    text = if (isPlayingThis) (if (isHindi) "रोकें" else "Stop") else (if (isHindi) "🔊 सुनें" else "🔊 Listen"),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = tealTextColor(isDark),
                  )
                }
              }
              Box(
                modifier = Modifier
                  .widthIn(min = 48.dp)
                  .heightIn(min = 48.dp)
                  .clip(RoundedCornerShape(10.dp))
                  .clickable(role = Role.Button) { onShare(concept) }
                  .padding(horizontal = 6.dp),
                contentAlignment = Alignment.Center,
              ) {
                Text(
                  text = if (isHindi) "शेयर" else "Share",
                  fontSize = 12.sp,
                  fontWeight = FontWeight.Bold,
                  color = tealTextColor(isDark),
                )
              }
              if (concept.isNewsOrCa) {
                val followed = concept.id in s.followedIds
                Box(
                  modifier = Modifier
                    .widthIn(min = 48.dp)
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(role = Role.Button) { onToggleFollowUp(concept.id) }
                    .padding(horizontal = 6.dp),
                  contentAlignment = Alignment.Center,
                ) {
                  Text(
                    text = when {
                      followed && isHindi -> "🔔 फ़ॉलो ✓"
                      followed -> "🔔 Follow ✓"
                      isHindi -> "🔔 फ़ॉलो"
                      else -> "🔔 Follow"
                    },
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (followed) goldTextColor(isDark) else accent,
                  )
                }
              }
            }
            Box(
              modifier = Modifier
                .widthIn(min = 48.dp)
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(10.dp))
                .padding(horizontal = 4.dp),
              contentAlignment = Alignment.CenterEnd,
            ) {
              Text(
                text = if (isExpanded) (if (isHindi) "कम ▴" else "Less ▴") else (if (isHindi) "प्रैक्टिस ▾" else "Practice ▾"),
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }
    }

    item { Spacer(modifier = Modifier.height(16.dp)) }
  }
}

private fun examMasteryRatio(all: List<Concept>, learned: Set<String>, exam: ExamTrack): Float {
  val total = all.count { it.subjectEnum == Subject.CURRENT_AFFAIRS && it.examEnum == exam }
  if (total == 0) return 0f
  return all.count { it.subjectEnum == Subject.CURRENT_AFFAIRS && it.examEnum == exam && it.id in learned }.toFloat() / total.toFloat()
}

@Composable
private fun RadarLegendLine(label: String, ratio: Float, color: Color) {
  Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
    Row(modifier = Modifier.weight(1f).padding(end = 4.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
      Box(modifier = Modifier.size(8.dp).clip(RoundedCornerShape(50)).background(color))
      Text(label, fontSize = 11.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    Text("${(ratio * 100).toInt()}%", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = color)
  }
}

@Composable
private fun MasteryRadarChart(
  ratioPol: Float,
  ratioGeo: Float,
  ratioSoc: Float,
  ratioCa: Float,
  isHindi: Boolean,
  modifier: Modifier = Modifier,
) {
  val gridColor = MaterialTheme.colorScheme.outline
  val labelColor = MaterialTheme.colorScheme.onSurfaceVariant.toArgb()
  val hasAny = ratioPol > 0f || ratioGeo > 0f || ratioSoc > 0f || ratioCa > 0f
  val p = ratioPol.coerceIn(0f, 1f)
  val g = ratioGeo.coerceIn(0f, 1f)
  val s = ratioSoc.coerceIn(0f, 1f)
  val c = ratioCa.coerceIn(0f, 1f)

  Canvas(modifier = modifier) {
    val cx = size.width / 2f
    val cy = size.height / 2f
    val r = size.minDimension * 0.28f
    val angles = listOf(-PI / 2, 0.0, PI / 2, PI)

    fun vertex(angle: Double, scale: Float) =
      Offset(cx + (r * scale * cos(angle)).toFloat(), cy + (r * scale * sin(angle)).toFloat())

    listOf(0.33f, 0.66f, 1.0f).forEach { ring ->
      val path = Path().apply {
        val v0 = vertex(angles[0], ring)
        moveTo(v0.x, v0.y)
        lineTo(vertex(angles[1], ring).x, vertex(angles[1], ring).y)
        lineTo(vertex(angles[2], ring).x, vertex(angles[2], ring).y)
        lineTo(vertex(angles[3], ring).x, vertex(angles[3], ring).y)
        close()
      }
      drawPath(path, gridColor, style = Stroke(width = 1.2f))
    }

    angles.forEach { a -> drawLine(gridColor, Offset(cx, cy), vertex(a, 1f), strokeWidth = 1.2f) }

    if (hasAny) {
      val dataPath = Path().apply {
        val v0 = vertex(angles[0], p.coerceAtLeast(0.08f))
        moveTo(v0.x, v0.y)
        lineTo(vertex(angles[1], g.coerceAtLeast(0.08f)).x, vertex(angles[1], g.coerceAtLeast(0.08f)).y)
        lineTo(vertex(angles[2], s.coerceAtLeast(0.08f)).x, vertex(angles[2], s.coerceAtLeast(0.08f)).y)
        lineTo(vertex(angles[3], c.coerceAtLeast(0.08f)).x, vertex(angles[3], c.coerceAtLeast(0.08f)).y)
        close()
      }
      drawPath(dataPath, CognitiveTeal.copy(alpha = 0.28f))
      drawPath(dataPath, CognitiveTeal, style = Stroke(width = 3f))
      drawCircle(GrowthGold, 4.5f, vertex(angles[0], p.coerceAtLeast(0.08f)))
      drawCircle(CognitiveTeal, 4.5f, vertex(angles[1], g.coerceAtLeast(0.08f)))
      drawCircle(Color(0xFFA78BFA), 4.5f, vertex(angles[2], s.coerceAtLeast(0.08f)))
      drawCircle(Color(0xFFFB923C), 4.5f, vertex(angles[3], c.coerceAtLeast(0.08f)))
    } else {
      drawCircle(CognitiveTeal.copy(alpha = 0.65f), 4.5f, Offset(cx, cy))
    }

    val textPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
      color = labelColor
      textSize = 8.5.sp.toPx()
      textAlign = android.graphics.Paint.Align.CENTER
      typeface = android.graphics.Typeface.create(android.graphics.Typeface.SANS_SERIF, android.graphics.Typeface.BOLD)
    }
    val topLbl = vertex(angles[0], 1.25f)
    val rightLbl = vertex(angles[1], 1.38f)
    val botLbl = vertex(angles[2], 1.40f)
    val leftLbl = vertex(angles[3], 1.38f)
    drawContext.canvas.nativeCanvas.drawText("UPSC", topLbl.x, topLbl.y, textPaint)
    drawContext.canvas.nativeCanvas.drawText("RAIL", rightLbl.x, rightLbl.y + 3f, textPaint)
    drawContext.canvas.nativeCanvas.drawText("SSC", botLbl.x, botLbl.y, textPaint)
    drawContext.canvas.nativeCanvas.drawText("BANK", leftLbl.x, leftLbl.y + 3f, textPaint)
  }
}

@Composable
private fun WeeklyActivityStrip(
  activeDateKeys: Set<String>,
  isHindi: Boolean,
  isDark: Boolean,
) {
  val fmt = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US) }
  val dayLabels = remember(isHindi) {
    if (isHindi) listOf("सो", "मं", "बु", "गु", "शु", "श", "र") else listOf("M", "T", "W", "T", "F", "S", "S")
  }
  val todayKey = fmt.format(Date())
  val days = remember(activeDateKeys, dayLabels, todayKey) {
    val cal = Calendar.getInstance()
    val dow = (cal.get(Calendar.DAY_OF_WEEK) + 5) % 7
    cal.add(Calendar.DAY_OF_YEAR, -dow)
    (0..6).map { i ->
      val key = fmt.format(cal.time)
      cal.add(Calendar.DAY_OF_YEAR, 1)
      Triple(dayLabels[i], key in activeDateKeys, key == todayKey)
    }
  }

  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(12.dp))
      .background(MaterialTheme.colorScheme.surfaceContainer)
      .padding(horizontal = 12.dp, vertical = 8.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = if (isHindi) "यह सप्ताह" else "This Week",
      fontSize = 11.sp,
      fontWeight = FontWeight.Bold,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
      days.forEach { (label, active, isToday) ->
        Box(
          modifier = Modifier
            .size(22.dp)
            .clip(RoundedCornerShape(50))
            .background(
              when {
                active -> CognitiveTeal
                isToday -> GrowthGold
                else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
              },
            ),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = label,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.ExtraBold,
            color = when {
              active || isToday -> Color(0xFF0B1B34) // High contrast >= 8.5:1
              isDark -> Color(0xFFCBD5E1)
              else -> Color(0xFF334155)
            },
          )
        }
      }
    }
  }
}
