package com.cognitiveprep.app.ui.screens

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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cognitiveprep.app.R
import com.cognitiveprep.app.model.AppLanguage
import com.cognitiveprep.app.model.Concept
import com.cognitiveprep.app.model.Subject
import com.cognitiveprep.app.ui.MainUiState
import com.cognitiveprep.app.ui.components.PillBadge
import com.cognitiveprep.app.ui.components.VerifiedChip
import com.cognitiveprep.app.ui.theme.CognitiveTeal
import com.cognitiveprep.app.ui.theme.EditorialSerif
import com.cognitiveprep.app.ui.theme.GrowthGold
import com.cognitiveprep.app.ui.theme.LocalIsDarkTheme
import com.cognitiveprep.app.ui.theme.MidnightNavy
import com.cognitiveprep.app.ui.theme.accentColor
import com.cognitiveprep.app.ui.theme.tintColor
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private enum class LibraryFilter(val label: String) {
  ALL("All"),
  SAVED("★ Saved"),
  WEAK("Needs Revision"),
}

@Composable
fun ExploreScreen(
  state: MainUiState,
  onSelectSubject: (Subject) -> Unit,
  onToggleLearned: (String) -> Unit,
  onToggleBookmark: (String) -> Unit,
  onShare: (Concept) -> Unit,
  onOpenAudit: (Concept) -> Unit,
) {
  val isDark = LocalIsDarkTheme.current
  val s = state.settings
  var filter by remember { mutableStateOf(LibraryFilter.ALL) }
  var subjFilter by remember { mutableStateOf<Subject?>(null) }

  val filtered = remember(state.allConcepts, filter, subjFilter, s.bookmarkedIds, s.weakIds) {
    state.allConcepts.filter { c ->
      val subjOk = subjFilter == null || c.subjectEnum == subjFilter
      val deckOk = when (filter) {
        LibraryFilter.ALL -> true
        LibraryFilter.SAVED -> c.id in s.bookmarkedIds
        LibraryFilter.WEAK -> c.id in s.weakIds
      }
      subjOk && deckOk
    }
  }

  val ratioPol = masteryRatio(state.allConcepts, s.learnedIds, Subject.POLITICAL_SCIENCE)
  val ratioGeo = masteryRatio(state.allConcepts, s.learnedIds, Subject.GEOGRAPHY)
  val ratioSoc = masteryRatio(state.allConcepts, s.learnedIds, Subject.SOCIOLOGY)

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      Column {
        Text("Subjects Hub", fontFamily = EditorialSerif, fontSize = 23.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
        Text("${s.learnedIds.size} of ${state.allConcepts.size} verified concepts mastered", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
      }
    }

    // 3-Pillar Mastery Radar Card
    item {
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
      ) {
        Row(
          modifier = Modifier.padding(16.dp),
          horizontalArrangement = Arrangement.spacedBy(14.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          MasteryRadarChart(ratioPol = ratioPol, ratioGeo = ratioGeo, ratioSoc = ratioSoc, modifier = Modifier.size(110.dp))
          Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
            Text("3-Pillar Mastery", fontFamily = EditorialSerif, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
            RadarLegendLine("Political Science", ratioPol, Subject.POLITICAL_SCIENCE.accentColor(isDark))
            RadarLegendLine("Geography", ratioGeo, Subject.GEOGRAPHY.accentColor(isDark))
            RadarLegendLine("Sociology", ratioSoc, Subject.SOCIOLOGY.accentColor(isDark))
          }
        }
      }
    }

    // Illustrated Subject Cards with animated progress fills
    item {
      Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
        Subject.entries.forEach { subj ->
          val totalInSubj = state.allConcepts.count { it.subjectEnum == subj }
          val mastered = state.allConcepts.count { it.subjectEnum == subj && it.id in s.learnedIds }
          val rawPct = if (totalInSubj == 0) 0f else mastered.toFloat() / totalInSubj.toFloat()
          val animatedPct by animateFloatAsState(rawPct, tween(600), label = "prog_${subj.key}")
          val accent = subj.accentColor(isDark)
          val bannerRes = when (subj) {
            Subject.POLITICAL_SCIENCE -> R.drawable.banner_polity
            Subject.GEOGRAPHY -> R.drawable.banner_geography
            Subject.SOCIOLOGY -> R.drawable.banner_sociology
          }
          Surface(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(20.dp))
              .clickable {
                subjFilter = if (subjFilter == subj) null else subj
                onSelectSubject(subj)
              },
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(if (subjFilter == subj) 2.dp else 1.dp, if (subjFilter == subj) accent else MaterialTheme.colorScheme.outline),
          ) {
            Column {
              Box(modifier = Modifier.fillMaxWidth().height(72.dp)) {
                Image(painter = painterResource(id = bannerRes), contentDescription = subj.labelEn, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                Box(modifier = Modifier.fillMaxSize().background(Brush.horizontalGradient(listOf(Color.Black.copy(alpha = 0.68f), Color.Black.copy(alpha = 0.15f)))))
                Row(
                  modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Column {
                    Text(subj.labelEn, fontFamily = EditorialSerif, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    Text(subj.labelHi, fontSize = 11.sp, color = Color.White.copy(alpha = 0.85f))
                  }
                  PillBadge("$mastered / $totalInSubj", Color.Black.copy(alpha = 0.55f), Color.White)
                }
              }
              Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                LinearProgressIndicator(
                  progress = { animatedPct },
                  modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(50)),
                  color = accent,
                  trackColor = MaterialTheme.colorScheme.outline,
                )
              }
            }
          }
        }
      }
    }

    item {
      LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(LibraryFilter.entries) { f ->
          val active = filter == f
          Surface(
            modifier = Modifier.clip(RoundedCornerShape(50)).clickable { filter = f },
            color = if (active) MidnightNavy else MaterialTheme.colorScheme.surfaceVariant,
            shape = RoundedCornerShape(50),
          ) {
            Text(
              text = when (f) {
                LibraryFilter.SAVED -> "★ Saved (${s.bookmarkedIds.size})"
                LibraryFilter.WEAK -> "Revision (${s.weakIds.size})"
                LibraryFilter.ALL -> "All (${state.allConcepts.size})"
              },
              color = if (active) CognitiveTeal else MaterialTheme.colorScheme.onSurface,
              fontSize = 12.sp,
              fontWeight = FontWeight.Bold,
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            )
          }
        }
      }
    }

    if (filtered.isEmpty()) {
      item {
        Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surface) {
          Text(
            text = if (filter == LibraryFilter.SAVED) "Tap ★ on any daily card to save it here."
            else "No revision items yet — keep crushing your quizzes!",
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(20.dp),
          )
        }
      }
    }

    items(filtered, key = { it.id }) { concept ->
      val accent = concept.subjectEnum.accentColor(isDark)
      val learned = concept.id in s.learnedIds
      val saved = concept.id in s.bookmarkedIds
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, if (learned) GrowthGold else MaterialTheme.colorScheme.outline),
      ) {
        Column(modifier = Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            PillBadge("${concept.subjectEnum.shortTag} • ${concept.difficultyEnum.labelEn}", concept.subjectEnum.tintColor(isDark), accent)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
              VerifiedChip(onClick = { onOpenAudit(concept) })
              Text(
                text = if (saved) "★" else "☆",
                color = if (saved) GrowthGold else MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 18.sp,
                modifier = Modifier.clickable { onToggleBookmark(concept.id) },
              )
            }
          }
          Text(
            text = if (s.language == AppLanguage.HINDI) concept.termHi else concept.termEn,
            fontFamily = EditorialSerif,
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = if (s.language == AppLanguage.HINDI) concept.definitionHi else concept.definitionEn,
            fontSize = 12.sp,
            lineHeight = 18.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
              text = if (learned) "✓ Mastered" else "Mark Learned",
              fontSize = 12.sp,
              fontWeight = FontWeight.Bold,
              color = if (learned) GrowthGold else accent,
              modifier = Modifier.clickable { onToggleLearned(concept.id) },
            )
            Text(
              text = "Share Card",
              fontSize = 12.sp,
              fontWeight = FontWeight.Bold,
              color = CognitiveTeal,
              modifier = Modifier.clickable { onShare(concept) },
            )
          }
        }
      }
    }

    item { Spacer(modifier = Modifier.height(10.dp)) }
  }
}

private fun masteryRatio(all: List<Concept>, learned: Set<String>, subject: Subject): Float {
  val total = all.count { it.subjectEnum == subject }
  if (total == 0) return 0f
  return all.count { it.subjectEnum == subject && it.id in learned }.toFloat() / total.toFloat()
}

@Composable
private fun RadarLegendLine(label: String, ratio: Float, color: Color) {
  Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
      Box(modifier = Modifier.size(8.dp).clip(RoundedCornerShape(50)).background(color))
      Text(label, fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    Text("${(ratio * 100).toInt()}%", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = color)
  }
}

@Composable
private fun MasteryRadarChart(
  ratioPol: Float,
  ratioGeo: Float,
  ratioSoc: Float,
  modifier: Modifier = Modifier,
) {
  val gridColor = MaterialTheme.colorScheme.outline
  val p = ratioPol.coerceAtLeast(0.14f)
  val g = ratioGeo.coerceAtLeast(0.14f)
  val s = ratioSoc.coerceAtLeast(0.14f)

  Canvas(modifier = modifier) {
    val cx = size.width / 2f
    val cy = size.height / 2f + 6f
    val r = size.minDimension * 0.42f
    val angles = listOf(-PI / 2, PI / 6, 5 * PI / 6)

    fun vertex(angle: Double, scale: Float) =
      Offset(cx + (r * scale * cos(angle)).toFloat(), cy + (r * scale * sin(angle)).toFloat())

    listOf(0.33f, 0.66f, 1.0f).forEach { ring ->
      val path = Path().apply {
        val v0 = vertex(angles[0], ring)
        moveTo(v0.x, v0.y)
        lineTo(vertex(angles[1], ring).x, vertex(angles[1], ring).y)
        lineTo(vertex(angles[2], ring).x, vertex(angles[2], ring).y)
        close()
      }
      drawPath(path, gridColor, style = Stroke(width = 1.2f))
    }

    angles.forEach { a -> drawLine(gridColor, Offset(cx, cy), vertex(a, 1f), strokeWidth = 1.2f) }

    val dataPath = Path().apply {
      val v0 = vertex(angles[0], p)
      moveTo(v0.x, v0.y)
      lineTo(vertex(angles[1], g).x, vertex(angles[1], g).y)
      lineTo(vertex(angles[2], s).x, vertex(angles[2], s).y)
      close()
    }
    drawPath(dataPath, CognitiveTeal.copy(alpha = 0.28f))
    drawPath(dataPath, CognitiveTeal, style = Stroke(width = 3f))
    drawCircle(GrowthGold, 4.5f, vertex(angles[0], p))
    drawCircle(CognitiveTeal, 4.5f, vertex(angles[1], g))
    drawCircle(Color(0xFFA78BFA), 4.5f, vertex(angles[2], s))
  }
}
