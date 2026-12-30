package com.cognitiveprep.app

import android.Manifest
import android.app.Activity
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.cognitiveprep.app.model.Concept
import com.cognitiveprep.app.notifications.NotificationHelper
import com.cognitiveprep.app.ui.MainViewModel
import com.cognitiveprep.app.ui.components.AuditBottomSheet
import com.cognitiveprep.app.ui.components.RecapBottomSheet
import com.cognitiveprep.app.ui.components.SubtleDotGridOverlay
import com.cognitiveprep.app.ui.screens.ExploreScreen
import com.cognitiveprep.app.ui.screens.HomeScreen
import com.cognitiveprep.app.ui.screens.OnboardingScreen
import com.cognitiveprep.app.ui.screens.QuizScreen
import com.cognitiveprep.app.ui.screens.SettingsScreen
import com.cognitiveprep.app.ui.theme.CognitivePrepTheme
import com.cognitiveprep.app.ui.theme.CognitiveTeal
import com.cognitiveprep.app.ui.theme.CognitiveTealSoft
import com.cognitiveprep.app.ui.theme.MidnightNavy
import com.cognitiveprep.app.ui.theme.NavyElevatedDark

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent { CognitivePrepEntry() }
  }
}

private data class NavTab(val label: String, val iconRes: Int)

private val navTabs = listOf(
  NavTab("Today", R.drawable.ic_nav_today),
  NavTab("Subjects", R.drawable.ic_nav_subjects),
  NavTab("Quiz", R.drawable.ic_nav_quiz),
  NavTab("Settings", R.drawable.ic_nav_settings),
)

@Composable
private fun CognitivePrepEntry(vm: MainViewModel = viewModel()) {
  val state by vm.uiState.collectAsStateWithLifecycle()
  val isDark = state.settings.darkMode
  val useLightStatusIcons = !state.settings.onboardingDone || isDark
  val view = LocalView.current
  SideEffect {
    val window = (view.context as? Activity)?.window ?: return@SideEffect
    WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !useLightStatusIcons
  }

  CognitivePrepTheme(darkTheme = isDark) {
    Surface(
      modifier = Modifier.fillMaxSize(),
      color = MaterialTheme.colorScheme.background,
    ) {
      when {
        state.isLoading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
          CircularProgressIndicator(color = CognitiveTeal)
        }
        !state.settings.onboardingDone -> OnboardingScreen(
          state = state,
          onLanguageChange = vm::setLanguage,
          onSubjectChange = vm::setSubject,
          onDifficultyChange = vm::setDifficulty,
          onDailyGoalChange = vm::setDailyGoal,
          onFinish = vm::completeOnboarding,
        )
        else -> CognitivePrepMainScaffold(vm = vm, isDark = isDark)
      }
    }
  }
}

@Composable
private fun CognitivePrepMainScaffold(vm: MainViewModel, isDark: Boolean) {
  val state by vm.uiState.collectAsStateWithLifecycle()
  var selectedTab by remember { mutableIntStateOf(0) }
  val snackbarHostState = remember { SnackbarHostState() }

  val permissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission(),
  ) { granted -> if (granted) vm.sendTestNotification() }

  fun triggerNotification(concept: Concept? = null, asQuestion: Boolean = false) {
    val context = vm.getApplication<android.app.Application>()
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !NotificationHelper.hasPermission(context)) {
      permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
    } else {
      vm.sendTestNotification(concept, asQuestion)
    }
  }

  LaunchedEffect(state.feedbackMessage) {
    state.feedbackMessage?.let { msg ->
      snackbarHostState.showSnackbar(msg)
      vm.clearMessage()
    }
  }

  state.auditConcept?.let { auditTarget ->
    AuditBottomSheet(concept = auditTarget, onDismiss = vm::closeAudit)
  }

  if (state.isRecapOpen) {
    val recapPool = state.allConcepts.filter { it.id in state.settings.learnedIds }.ifEmpty { state.dailyBatch }
    RecapBottomSheet(
      concepts = recapPool,
      language = state.settings.language,
      onDismiss = vm::closeRecap,
    )
  }

  Scaffold(
    modifier = Modifier
      .fillMaxSize()
      .safeDrawingPadding(),
    snackbarHost = { SnackbarHost(snackbarHostState) },
    bottomBar = {
      NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
        navTabs.forEachIndexed { index, tab ->
          NavigationBarItem(
            selected = selectedTab == index,
            onClick = { selectedTab = index },
            colors = NavigationBarItemDefaults.colors(
              selectedIconColor = if (isDark) CognitiveTeal else MidnightNavy,
              selectedTextColor = if (isDark) CognitiveTeal else MidnightNavy,
              unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
              unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
              indicatorColor = if (isDark) NavyElevatedDark else CognitiveTealSoft,
            ),
            icon = {
              Icon(
                painter = painterResource(id = tab.iconRes),
                contentDescription = tab.label,
                modifier = Modifier.size(22.dp),
              )
            },
            label = {
              Text(
                text = tab.label,
                fontSize = 11.sp,
                fontWeight = if (selectedTab == index) FontWeight.Bold else FontWeight.Medium,
              )
            },
          )
        }
      }
    },
  ) { innerPadding ->
    Box(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding),
    ) {
      SubtleDotGridOverlay()
      when (selectedTab) {
        0 -> HomeScreen(
          state = state,
          onLanguageChange = vm::setLanguage,
          onSubjectChange = vm::setSubject,
          onToggleLearned = vm::toggleConceptLearned,
          onToggleBookmark = vm::toggleBookmark,
          onSpeak = vm::speakConcept,
          onShare = vm::shareCard,
          onSendCard = { c -> triggerNotification(c, asQuestion = false) },
          onOpenAudit = vm::openAudit,
          onOpenRecap = vm::openRecap,
          onOpenQuiz = { selectedTab = 2 },
          onAdvanceDay = vm::advanceCycleDay,
        )
        1 -> ExploreScreen(
          state = state,
          onSelectSubject = vm::setSubject,
          onToggleLearned = vm::toggleConceptLearned,
          onToggleBookmark = vm::toggleBookmark,
          onShare = vm::shareCard,
          onOpenAudit = vm::openAudit,
        )
        2 -> QuizScreen(
          state = state,
          onConfidenceChange = vm::setQuizConfidence,
          onPickAnswer = vm::pickQuizAnswer,
          onNextStep = vm::nextQuizStep,
          onShareScore = vm::shareQuizScore,
          onRestartCycle = {
            vm.restartQuizForNextCycle()
            selectedTab = 0
          },
          onOpenAudit = vm::openAudit,
        )
        3 -> SettingsScreen(
          state = state,
          onDarkModeToggle = vm::setDarkMode,
          onLanguageChange = vm::setLanguage,
          onDifficultyChange = vm::setDifficulty,
          onDailyGoalChange = vm::setDailyGoal,
          onIntervalChange = vm::setNotificationInterval,
          onNotificationsToggle = vm::setNotificationsEnabled,
          onSendConceptTest = { triggerNotification(asQuestion = false) },
          onSendQuizTest = { triggerNotification(asQuestion = true) },
          onSyncFeed = vm::updateFeedUrlAndSync,
        )
      }
    }
  }
}
