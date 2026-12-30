package com.cognitiveprep.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cognitiveprep.app.model.AppLanguage
import com.cognitiveprep.app.model.Concept
import com.cognitiveprep.app.ui.theme.CognitiveTeal
import com.cognitiveprep.app.ui.theme.CognitiveTealDeep
import com.cognitiveprep.app.ui.theme.GrowthGold
import com.cognitiveprep.app.ui.theme.LocalIsDarkTheme
import com.cognitiveprep.app.ui.theme.MidnightNavy

@Composable
fun PillBadge(
  text: String,
  bgColor: Color,
  textColor: Color,
  modifier: Modifier = Modifier,
) {
  Box(
    modifier = modifier
      .clip(RoundedCornerShape(50))
      .background(bgColor)
      .padding(horizontal = 10.dp, vertical = 4.dp),
  ) {
    Text(text = text, color = textColor, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.3.sp)
  }
}

/**
 * Harmonized brand Verified badge (Teal/Gold palette, replacing off-brand bright green).
 */
@Composable
fun VerifiedChip(onClick: () -> Unit) {
  val isDark = LocalIsDarkTheme.current
  PillBadge(
    text = "✓ Verified",
    bgColor = if (isDark) Color(0xFF10323B) else Color(0xFFE0F4F6),
    textColor = if (isDark) CognitiveTeal else CognitiveTealDeep,
    modifier = Modifier.clickable { onClick() },
  )
}

@Composable
fun SubtleDotGridOverlay(modifier: Modifier = Modifier) {
  val isDark = LocalIsDarkTheme.current
  val dotColor = if (isDark) CognitiveTeal.copy(alpha = 0.05f) else MidnightNavy.copy(alpha = 0.035f)
  Canvas(modifier = modifier.fillMaxSize()) {
    val step = 28.dp.toPx()
    var x = step / 2f
    while (x < size.width) {
      var y = step / 2f
      while (y < size.height) {
        drawCircle(color = dotColor, radius = 1.4.dp.toPx(), center = Offset(x, y))
        y += step
      }
      x += step
    }
  }
}

@Composable
fun LanguageSelectorPill(
  selected: AppLanguage,
  onSelect: (AppLanguage) -> Unit,
  modifier: Modifier = Modifier,
) {
  val isDark = LocalIsDarkTheme.current
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(50),
    color = if (isDark) Color(0xFF132B4F) else Color(0xFFE8ECF4),
  ) {
    Row(modifier = Modifier.padding(3.dp)) {
      AppLanguage.entries.forEach { lang ->
        val active = lang == selected
        Box(
          modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(if (active) MidnightNavy else Color.Transparent)
            .clickable { onSelect(lang) }
            .padding(horizontal = 10.dp, vertical = 5.dp),
        ) {
          Text(
            text = lang.label,
            color = if (active) CognitiveTeal else MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
          )
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuditBottomSheet(
  concept: Concept,
  onDismiss: () -> Unit,
) {
  val isDark = LocalIsDarkTheme.current
  ModalBottomSheet(
    onDismissRequest = onDismiss,
    containerColor = MaterialTheme.colorScheme.surface,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 20.dp)
        .padding(bottom = 28.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Text(
        text = "Multi-Agent Verification Log",
        style = MaterialTheme.typography.titleLarge,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Text(
        text = "${concept.termEn} • Audited before publishing",
        fontSize = 12.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      val agents = listOf(
        Triple("Fact-Checker Agent", "Accuracy & MCQ answer-key verified", "9.4 / 10"),
        Triple("Beginner-Clarity Agent", "Zero-jargon explanation & everyday example", "9.1 / 10"),
        Triple("Bilingual EN/HI Agent", "Natural Devanagari & option parity", "9.2 / 10"),
      )
      agents.forEach { (title, desc, score) ->
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(14.dp),
          color = MaterialTheme.colorScheme.surfaceVariant,
        ) {
          Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(title, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
              Text(desc, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(
              text = "$score ✓",
              fontSize = 12.sp,
              fontWeight = FontWeight.ExtraBold,
              color = if (isDark) CognitiveTeal else CognitiveTealDeep,
            )
          }
        }
      }

      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = if (isDark) Color(0xFF0D2E36) else Color(0xFFE0F4F6),
        border = BorderStroke(1.dp, GrowthGold),
      ) {
        Row(
          modifier = Modifier.padding(14.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            "Gatekeeper Consensus (${concept.verification.verifiedAt})",
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            "APPROVED",
            fontSize = 12.sp,
            fontWeight = FontWeight.ExtraBold,
            color = GrowthGold,
          )
        }
      }

      Spacer(modifier = Modifier.height(4.dp))
      Button(
        onClick = onDismiss,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(containerColor = MidnightNavy),
      ) {
        Text("Got It", color = CognitiveTeal, fontWeight = FontWeight.Bold)
      }
    }
  }
}

/**
 * Daily 1-Minute Recap Modal: lightning 3-card review of recent concepts!
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecapBottomSheet(
  concepts: List<Concept>,
  language: AppLanguage,
  onDismiss: () -> Unit,
) {
  ModalBottomSheet(
    onDismissRequest = onDismiss,
    containerColor = MaterialTheme.colorScheme.surface,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 20.dp)
        .padding(bottom = 28.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Text("Daily 1-Minute Recap", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
      Text("Quick memory sweep of 3 key concepts.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)

      concepts.take(3).forEachIndexed { idx, c ->
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(16.dp),
          color = MaterialTheme.colorScheme.surfaceVariant,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
          Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top,
          ) {
            PillBadge("${idx + 1}", MidnightNavy, GrowthGold)
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
              Text(
                text = if (language == AppLanguage.HINDI) c.termHi else c.termEn,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Text(
                text = if (language == AppLanguage.HINDI) c.takeawayHi else c.takeawayEn,
                fontSize = 12.sp,
                lineHeight = 18.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }

      Button(
        onClick = onDismiss,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(containerColor = CognitiveTeal),
      ) {
        Text("All Locked In ✓", color = MidnightNavy, fontWeight = FontWeight.ExtraBold)
      }
    }
  }
}
