package com.cognitiveprep.app

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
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
import com.cognitiveprep.app.model.AppLanguage
import com.cognitiveprep.app.model.Concept
import com.cognitiveprep.app.notifications.NotificationHelper
import com.cognitiveprep.app.ui.MainViewModel
import com.cognitiveprep.app.ui.components.RecapBottomSheet
import com.cognitiveprep.app.ui.components.SubtleDotGridOverlay
import com.cognitiveprep.app.ui.screens.ExploreScreen
import com.cognitiveprep.app.ui.screens.HomeScreen
import com.cognitiveprep.app.ui.screens.OnboardingScreen
import com.cognitiveprep.app.ui.screens.QuizScreen
import com.cognitiveprep.app.ui.screens.SettingsScreen
import com.cognitiveprep.app.ui.theme.CognitivePrepTheme
import com.cognitiveprep.app.ui.theme.CognitiveTeal
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
  private val vm: MainViewModel by viewModels()

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    handleDeepLink(intent)
    setContent { CognitivePrepEntry(vm = vm) }
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    setIntent(intent)
    handleDeepLink(intent)
  }

  private fun handleDeepLink(intent: Intent?) {
    val conceptId = intent?.getStringExtra(NotificationHelper.EXTRA_CONCEPT_ID) ?: return
    val asQuestion = intent.getBooleanExtra(NotificationHelper.EXTRA_AS_QUESTION, false)
    vm.openConceptFromNotification(conceptId, asQuestion)
    intent.removeExtra(NotificationHelper.EXTRA_CONCEPT_ID)
    intent.removeExtra(NotificationHelper.EXTRA_AS_QUESTION)
  }
}

private data class NavTab(val labelEn: String, val labelHi: String, val iconOutlined: Int, val iconFilled: Int)

private val navTabs = listOf(
  NavTab("Today", "आज", R.drawable.ic_nav_today, R.drawable.ic_nav_today_filled),
  NavTab("Library", "संग्रह", R.drawable.ic_nav_subjects, R.drawable.ic_nav_subjects_filled),
  NavTab("Quiz", "क्विज़", R.drawable.ic_nav_quiz, R.drawable.ic_nav_quiz_filled),
  NavTab("Settings", "सेटिंग्स", R.drawable.ic_nav_settings, R.drawable.ic_nav_settings_filled),
)

@Composable
private fun CognitivePrepEntry(vm: MainViewModel) {
  val state by vm.uiState.collectAsStateWithLifecycle()
  val isDark = state.settings.darkMode
  val useLightStatusIcons = !state.settings.onboardingDone || isDark
  val view = LocalView.current
  SideEffect {
    val window = (view.context as? Activity)?.window ?: return@SideEffect
    val controller = WindowCompat.getInsetsController(window, view)
    controller.isAppearanceLightStatusBars = !useLightStatusIcons
    controller.isAppearanceLightNavigationBars = !useLightStatusIcons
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
          onExamChange = vm::setExamTrack,
          onSubjectChange = vm::setSubject,
          onDifficultyChange = vm::setDifficulty,
          onDailyGoalChange = vm::setDailyGoal,
          onFinish = vm::completeOnboarding,
        )
        else -> CognitivePrepMainScaffold(vm = vm)
      }
    }
  }
}

@Composable
private fun CognitivePrepMainScaffold(vm: MainViewModel) {
  val state by vm.uiState.collectAsStateWithLifecycle()
  val isHindi = state.settings.language == AppLanguage.HINDI
  val isNewsMode = state.settings.activeSubject == com.cognitiveprep.app.model.Subject.NEWS
  var selectedTab by rememberSaveable { mutableIntStateOf(0) }
  var showSettingsInNews by rememberSaveable { mutableStateOf(false) }
  var askedNotifOnceAfterValue by rememberSaveable { mutableStateOf(false) }
  val snackbarHostState = remember { SnackbarHostState() }
  val scope = rememberCoroutineScope()
  val saveableHolder = rememberSaveableStateHolder()

  fun openAppNotificationSettings() {
    val appCtx = vm.getApplication<android.app.Application>()
    val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
      data = Uri.fromParts("package", appCtx.packageName, null)
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { appCtx.startActivity(intent) }
  }

  val permissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission(),
  ) { granted ->
    if (granted) {
      vm.setNotificationsEnabled(true)
      vm.consumeAndSendPendingNotification()
    } else {
      vm.setPendingNotification(null, false)
      vm.setNotificationsEnabled(false)
      scope.launch {
        val result = snackbarHostState.showSnackbar(
          message = if (isHindi) "नोटिफिकेशन बंद हैं। पिक्चर कार्ड पाने के लिए सेटिंग्स से चालू करें।"
          else "Notifications blocked. Enable in App Settings for picture alerts.",
          actionLabel = if (isHindi) "सेटिंग्स" else "Settings",
          duration = SnackbarDuration.Long,
        )
        if (result == SnackbarResult.ActionPerformed) {
          openAppNotificationSettings()
        }
      }
    }
  }

  fun triggerNotification(concept: Concept? = null, asQuestion: Boolean = false) {
    val context = vm.getApplication<android.app.Application>()
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !NotificationHelper.hasPermission(context)) {
      vm.setPendingNotification(concept, asQuestion)
      permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
    } else {
      vm.sendConceptNotification(concept, asQuestion)
    }
  }

  LaunchedEffect(state.deepLinkConceptId) {
    if (state.deepLinkConceptId != null) {
      selectedTab = 0
      showSettingsInNews = false
    }
  }

  LaunchedEffect(isNewsMode) {
    if (isNewsMode) {
      selectedTab = 0
    } else {
      showSettingsInNews = false
    }
  }

  BackHandler(enabled = isNewsMode && showSettingsInNews) {
    showSettingsInNews = false
  }

  fun onConceptLearnedWithDeferredNotifPrompt(conceptId: String) {
    val wasCompletedToday = conceptId in state.settings.todayCompletedIds
    vm.toggleConceptLearned(conceptId, preferTodayCompletion = true)
    if (!wasCompletedToday && !askedNotifOnceAfterValue) {
      askedNotifOnceAfterValue = true
      val ctx = vm.getApplication<android.app.Application>()
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        state.settings.notificationsEnabled &&
        !NotificationHelper.hasPermission(ctx)
      ) {
        permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
      }
    }
  }

  LaunchedEffect(state.feedbackMessage) {
    state.feedbackMessage?.let { msg ->
      snackbarHostState.showSnackbar(msg)
      vm.clearMessage()
    }
  }

  if (state.isRecapOpen) {
    val todayConcepts = state.dailyBatch.filter { it.id in state.settings.todayCompletedIds }
    val weakInSubj = state.allConcepts.filter {
      it.subjectEnum == state.settings.activeSubject &&
        (it.subjectEnum == com.cognitiveprep.app.model.Subject.NEWS || it.examEnum == state.settings.activeExam) &&
        it.id in state.settings.weakIds
    }
    val recapPool = (weakInSubj + todayConcepts + state.dailyBatch)
      .distinctBy { it.id }
      .take(3)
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
    containerColor = MaterialTheme.colorScheme.background,
    snackbarHost = {
      SnackbarHost(
        hostState = snackbarHostState,
        modifier = Modifier.padding(bottom = if (isNewsMode) 16.dp else 72.dp),
      )
    },
    bottomBar = {
      if (!isNewsMode) {
        NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainer, tonalElevation = 0.dp) {
          navTabs.forEachIndexed { index, tab ->
            NavigationBarItem(
              selected = selectedTab == index,
              onClick = { selectedTab = index },
              colors = NavigationBarItemDefaults.colors(
                selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                selectedTextColor = MaterialTheme.colorScheme.onSurface,
                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
              ),
              icon = {
                Icon(
                  painter = painterResource(id = if (selectedTab == index) tab.iconFilled else tab.iconOutlined),
                  contentDescription = null,
                  modifier = Modifier.size(22.dp),
                )
              },
              label = {
                Text(
                  text = if (isHindi) tab.labelHi else tab.labelEn,
                  fontSize = 11.sp,
                  fontWeight = if (selectedTab == index) FontWeight.Bold else FontWeight.Medium,
                )
              },
            )
          }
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
      val effectiveTab = if (isNewsMode) (if (showSettingsInNews) 3 else 0) else selectedTab
      Crossfade(targetState = effectiveTab, animationSpec = tween(200), label = "tab_crossfade") { tabIdx ->
        saveableHolder.SaveableStateProvider(key = tabIdx) {
          when (tabIdx) {
            0 -> HomeScreen(
              state = state,
              onLanguageChange = vm::setLanguage,
              onSubjectChange = vm::setSubject,
              onExamChange = vm::setExamTrack,
              onRefreshLiveNews = vm::refreshLiveNews,
              onToggleLearned = ::onConceptLearnedWithDeferredNotifPrompt,
              onToggleBookmark = vm::toggleBookmark,
              onToggleFollowUp = vm::toggleFollowUp,
              onFlipCard = vm::toggleFlipConcept,
              onPickBackQuizOption = vm::pickBackQuizOption,
              onSpeak = vm::speakConcept,
              onPlayAll = vm::toggleTodayAudioPlaylist,
              onSkipPlaylist = vm::skipAudioPlaylist,
              onCycleAudioSpeed = vm::cycleAudioSpeed,
              onShare = vm::shareCard,
              onSendCard = { c -> triggerNotification(c, asQuestion = false) },
              onOpenRecap = vm::openRecap,
              onOpenSettings = { showSettingsInNews = true },
              onOpenQuiz = {
                vm.startFreshQuizIfFinished()
                selectedTab = 2
              },
              onAdvanceDay = vm::advanceCycleDay,
              onConsumeDayConfetti = vm::consumeDayConfetti,
              onConsumeDeepLink = vm::clearDeepLink,
            )
            1 -> ExploreScreen(
              state = state,
              onToggleLearned = { id -> vm.toggleConceptLearned(id, preferTodayCompletion = false) },
              onToggleBookmark = vm::toggleBookmark,
              onToggleFollowUp = vm::toggleFollowUp,
              onToggleExpand = vm::toggleExploreExpand,
              onPickQuizOption = vm::pickExploreQuizOption,
              onSpeak = vm::speakConcept,
              onShare = vm::shareCard,
              onExportPdf = vm::exportRevisionPdf,
            )
            2 -> QuizScreen(
              state = state,
              onSelectExam = vm::setExamTrack,
              onConfidenceChange = vm::setQuizConfidence,
              onPickAnswer = vm::pickQuizAnswer,
              onNextStep = vm::nextQuizStep,
              onShareScore = vm::shareQuizScore,
              onConsumeConfetti = vm::consumeQuizConfetti,
              onRestartCycle = {
                vm.restartQuizForNextCycle()
                selectedTab = 0
              },
            )
            3 -> SettingsScreen(
              state = state,
              onDarkModeToggle = vm::setDarkMode,
              onSoundEffectsToggle = vm::setSoundEffectsEnabled,
              onLanguageChange = vm::setLanguage,
              onSubjectChange = vm::setSubject,
              onExamChange = vm::setExamTrack,
              onDailyGoalChange = vm::setDailyGoal,
              onIntervalChange = vm::setNotificationInterval,
              onNotificationsToggle = { enabled ->
                val ctx = vm.getApplication<android.app.Application>()
                if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !NotificationHelper.hasPermission(ctx)) {
                  vm.setPendingNotification(null, false)
                  permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                  vm.setNotificationsEnabled(enabled)
                }
              },
              onBack = if (isNewsMode) ({ showSettingsInNews = false }) else null,
            )
          }
        }
      }
      if (state.isExporting) {
        LinearProgressIndicator(
          modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter),
          color = CognitiveTeal,
        )
      }
    }
  }
}
