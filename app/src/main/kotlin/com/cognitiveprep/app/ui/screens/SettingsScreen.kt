package com.cognitiveprep.app.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cognitiveprep.app.model.AppLanguage
import com.cognitiveprep.app.model.Difficulty
import com.cognitiveprep.app.ui.MainUiState
import com.cognitiveprep.app.ui.components.LanguageSelectorPill
import com.cognitiveprep.app.ui.components.PillBadge
import com.cognitiveprep.app.ui.theme.CognitiveTeal
import com.cognitiveprep.app.ui.theme.GrowthGold
import com.cognitiveprep.app.ui.theme.LocalIsDarkTheme
import com.cognitiveprep.app.ui.theme.MidnightNavy
import com.cognitiveprep.app.ui.theme.VerifiedEmerald
import com.cognitiveprep.app.ui.theme.VerifiedEmeraldBgLight
import com.cognitiveprep.app.ui.theme.gradientPair
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
  state: MainUiState,
  onDarkModeToggle: (Boolean) -> Unit,
  onLanguageChange: (AppLanguage) -> Unit,
  onDifficultyChange: (Difficulty) -> Unit,
  onDailyGoalChange: (Int) -> Unit,
  onIntervalChange: (Int) -> Unit,
  onNotificationsToggle: (Boolean) -> Unit,
  onSendConceptTest: () -> Unit,
  onSendQuizTest: () -> Unit,
  onSyncFeed: (String) -> Unit,
) {
  val s = state.settings
  val isDark = LocalIsDarkTheme.current
  var showAdvancedSync by remember { mutableStateOf(false) }
  var urlInput by remember(s.remoteFeedUrl) { mutableStateOf(s.remoteFeedUrl) }
  val sample = state.dailyBatch.firstOrNull() ?: state.allConcepts.firstOrNull()

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    item {
      Column {
        Text("Settings", fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onSurface)
        Text("Personalize your vibe, pace & daily picture alerts", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
      }
    }

    // Appearance & Language
    item {
      CleanCard(title = "Look & Language") {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column {
            Text("Dark Focus Mode", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
            Text("Midnight navy theme for night reading", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
          }
          Switch(
            checked = s.darkMode,
            onCheckedChange = onDarkModeToggle,
            colors = SwitchDefaults.colors(
              checkedThumbColor = Color.White,
              checkedTrackColor = CognitiveTeal,
              uncheckedThumbColor = Color.White,
              uncheckedTrackColor = Color(0xFFCBD5E1),
              uncheckedBorderColor = Color(0xFF94A3B8),
            ),
          )
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text("Language", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
          LanguageSelectorPill(selected = s.language, onSelect = onLanguageChange)
        }
        Text("Difficulty Level", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          Difficulty.entries.forEach { diff ->
            val selected = s.difficulty == diff
            Surface(
              modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(12.dp))
                .clickable { onDifficultyChange(diff) },
              color = if (selected) MidnightNavy else MaterialTheme.colorScheme.surfaceVariant,
              shape = RoundedCornerShape(12.dp),
            ) {
              Column(
                modifier = Modifier.padding(vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
              ) {
                Text(diff.labelEn, color = if (selected) CognitiveTeal else MaterialTheme.colorScheme.onSurface, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Text(diff.labelHi, color = if (selected) GrowthGold else MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp)
              }
            }
          }
        }
      }
    }

    // Daily Target
    item {
      CleanCard(title = "Daily Goal") {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
          Text("New concepts per day", fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface)
          Text("${s.dailyGoal} / day", fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = CognitiveTeal)
        }
        Slider(
          value = s.dailyGoal.toFloat(),
          onValueChange = { onDailyGoalChange(it.roundToInt()) },
          valueRange = 3f..10f,
          steps = 6,
          colors = SliderDefaults.colors(thumbColor = GrowthGold, activeTrackColor = CognitiveTeal),
        )
        Text("Every 4 days = ${s.dailyGoal * 4} concepts reviewed before your quiz!", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
      }
    }

    // Live Image Notification Studio Preview
    item {
      CleanCard(title = "2–3 Hour Image Notifications") {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text("Enable Picture Alerts", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
            Text("Quiet at night • Active 8:00 AM – 9:00 PM", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
          }
          Switch(
            checked = s.notificationsEnabled,
            onCheckedChange = onNotificationsToggle,
            colors = SwitchDefaults.colors(
              checkedThumbColor = Color.White,
              checkedTrackColor = if (isDark) CognitiveTeal else MidnightNavy,
              uncheckedThumbColor = Color.White,
              uncheckedTrackColor = Color(0xFF94A3B8),
              uncheckedBorderColor = Color(0xFF64748B),
            ),
          )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          listOf(2, 3, 4).forEach { hrs ->
            val selected = s.notificationIntervalHours == hrs
            Surface(
              modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(10.dp))
                .clickable { onIntervalChange(hrs) },
              color = if (selected) CognitiveTeal else MaterialTheme.colorScheme.surfaceVariant,
              shape = RoundedCornerShape(10.dp),
            ) {
              Text(
                text = "Every ${hrs}h",
                color = if (selected) MidnightNavy else MaterialTheme.colorScheme.onSurface,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(vertical = 9.dp, horizontal = 8.dp),
              )
            }
          }
        }

        // Live preview card inside Settings
        if (sample != null) {
          val (g1, g2) = sample.subjectEnum.gradientPair()
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(16.dp))
              .background(Brush.linearGradient(listOf(g1, g2)))
              .padding(14.dp),
          ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Text("${sample.subjectEnum.shortTag} • VERIFIED ✓", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Text("PREVIEW", color = GrowthGold, fontSize = 10.sp, fontWeight = FontWeight.Bold)
              }
              Text(
                text = if (s.language == AppLanguage.HINDI) sample.termHi else sample.termEn,
                color = GrowthGold,
                fontSize = 15.sp,
                fontWeight = FontWeight.ExtraBold,
              )
              Text(
                text = if (s.language == AppLanguage.HINDI) sample.takeawayHi else sample.takeawayEn,
                color = Color.White.copy(alpha = 0.9f),
                fontSize = 11.sp,
              )
              Spacer(modifier = Modifier.height(2.dp))
              Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Got It ✓", color = CognitiveTeal, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Text("Next Card →", color = GrowthGold, fontSize = 10.sp, fontWeight = FontWeight.Bold)
              }
            }
          }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
          Button(
            onClick = onSendConceptTest,
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
              containerColor = if (isDark) CognitiveTeal else MidnightNavy,
            ),
          ) {
            Text(
              "Send Concept Pic",
              color = if (isDark) MidnightNavy else CognitiveTeal,
              fontSize = 12.sp,
              fontWeight = FontWeight.Bold,
            )
          }
          OutlinedButton(
            onClick = onSendQuizTest,
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(12.dp),
          ) {
            Text("Send Quiz Pic", fontSize = 12.sp, fontWeight = FontWeight.Bold)
          }
        }
      }
    }

    // Subtle hidden Admin / Content Sync toggle (clutter-free for normal users!)
    item {
      CleanCard(title = "Verified Content Status") {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          PillBadge("✓ ${state.allConcepts.size} Multi-Agent Approved", VerifiedEmeraldBgLight, VerifiedEmerald)
          Text(
            text = if (showAdvancedSync) "Hide Admin ▴" else "Admin Sync ▾",
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = CognitiveTeal,
            modifier = Modifier.clickable { showAdvancedSync = !showAdvancedSync },
          )
        }
        Text(s.lastSyncStatus, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)

        if (showAdvancedSync) {
          OutlinedTextField(
            value = urlInput,
            onValueChange = { urlInput = it },
            label = { Text("GitHub raw feed.json URL") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
          Button(
            onClick = { onSyncFeed(urlInput) },
            enabled = !state.isSyncing,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = CognitiveTeal),
          ) {
            Text(
              if (state.isSyncing) "Syncing..." else "Sync Daily AI Feed",
              color = MidnightNavy,
              fontWeight = FontWeight.Bold,
            )
          }
        }
      }
    }

    item { Spacer(modifier = Modifier.height(10.dp)) }
  }
}

@Composable
private fun CleanCard(
  title: String,
  content: @Composable () -> Unit,
) {
  Surface(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(20.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Text(title, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onSurface)
      content()
    }
  }
}
