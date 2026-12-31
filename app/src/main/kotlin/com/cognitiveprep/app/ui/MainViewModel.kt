package com.cognitiveprep.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.cognitiveprep.app.data.ContentRepository
import com.cognitiveprep.app.data.SettingsStore
import com.cognitiveprep.app.model.AppLanguage
import com.cognitiveprep.app.model.Concept
import com.cognitiveprep.app.model.Difficulty
import com.cognitiveprep.app.model.ExamTrack
import com.cognitiveprep.app.model.Subject
import com.cognitiveprep.app.model.UserSettings
import com.cognitiveprep.app.notifications.NotificationHelper
import com.cognitiveprep.app.notifications.Scheduler
import com.cognitiveprep.app.utils.AudioSpeaker
import com.cognitiveprep.app.utils.PdfExportHelper
import com.cognitiveprep.app.utils.PlaylistUtterance
import com.cognitiveprep.app.utils.ShareHelper
import com.cognitiveprep.app.utils.SoundFxHelper
import com.cognitiveprep.app.widget.DailySparkWidget
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class QuizConfidence(val labelEn: String, val labelHi: String) {
  SURE("Sure", "पक्का"),
  SHAKY("Shaky", "थोड़ा शक"),
  GUESSING("Guessing", "अंदाज़ा"),
}

data class MainUiState(
  val isLoading: Boolean = true,
  val isSyncingLiveNews: Boolean = false,
  val settings: UserSettings = UserSettings(),
  val allConcepts: List<Concept> = emptyList(),
  val dailyBatch: List<Concept> = emptyList(),
  val quizBatch: List<Concept> = emptyList(),
  val quizSubject: Subject = Subject.CURRENT_AFFAIRS,
  val quizExam: ExamTrack = ExamTrack.UPSC,
  val quizIndex: Int = 0,
  val quizAnswers: Map<String, Int> = emptyMap(),
  val quizConfidence: Map<String, QuizConfidence> = emptyMap(),
  val selectedConfidence: QuizConfidence? = null,
  val quizFinished: Boolean = false,
  val quizScore: Int = 0,
  val highConfidenceMisses: Int = 0,
  val isRecapOpen: Boolean = false,
  val isAudioPlaying: Boolean = false,
  val speakingConceptId: String? = null,
  val activePlaylistIds: List<String> = emptyList(),
  val audioSpeedRate: Float = 1.0f,
  val isExporting: Boolean = false,
  val deepLinkConceptId: String? = null,
  val feedbackMessage: String? = null,
  // ViewModel-preserved interactive & celebration state (survives tab Crossfade & rotations)
  val flippedConceptIds: Set<String> = emptySet(),
  val backQuizChoices: Map<String, Int> = emptyMap(),
  val expandedExploreIds: Set<String> = emptySet(),
  val exploreQuizPicks: Map<String, Int> = emptyMap(),
  val dayConfettiEventId: Int = 0,
  val quizConfettiEventId: Int = 0,
  val pendingNotificationConceptId: String? = null,
  val pendingNotificationAsQuestion: Boolean = false,
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
  private val repo = ContentRepository(application)
  private val store = SettingsStore(application)
  private val speaker = AudioSpeaker(application)

  private val deepLinkState = MutableStateFlow<Pair<String?, Boolean>>(null to false)
  private val pinnedSessionId = MutableStateFlow<String?>(null)
  private var lastFinishedCycleDay4 = false
  private val _uiState = MutableStateFlow(MainUiState())
  val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

  init {
    viewModelScope.launch {
      speaker.isPlaying.collect { playing ->
        _uiState.update {
          it.copy(
            isAudioPlaying = playing,
            speakingConceptId = if (playing) it.speakingConceptId else null,
            activePlaylistIds = if (playing) it.activePlaylistIds else emptyList(),
          )
        }
      }
    }
    viewModelScope.launch {
      speaker.currentPlaylistIndex.collect { idx ->
        if (idx != null) {
          _uiState.update { state ->
            val targetId = state.activePlaylistIds.getOrNull(idx)
            if (targetId != null) state.copy(speakingConceptId = targetId) else state
          }
        }
      }
    }
    viewModelScope.launch {
      speaker.speechRate.collect { rate ->
        _uiState.update { it.copy(audioSpeedRate = rate) }
      }
    }
    viewModelScope.launch {
      speaker.hindiVoiceUnavailable.collect { missing ->
        if (missing) {
          showMessage(
            if (_uiState.value.settings.language == AppLanguage.HINDI)
              "डिवाइस पर हिंदी आवाज़ उपलब्ध नहीं है — अंग्रेज़ी में सुनाया जा रहा है"
            else "Hindi TTS voice not installed on device — playing English instead",
          )
          speaker.clearHindiWarning()
        }
      }
    }
    viewModelScope.launch {
      val initialConcepts = repo.loadAllApprovedConcepts()
      _uiState.update { it.copy(allConcepts = initialConcepts, isLoading = false) }

      launch {
        val url = store.getCurrent().remoteFeedUrl
        if (url.startsWith("https://")) {
          repo.syncFromRemote(url).onSuccess { added ->
            if (added > 0) {
              DailySparkWidget.requestRefresh(getApplication())
            }
          }
        }
      }

      launch {
        repo.syncLiveOfficialNews()
      }

      combine(
        ContentRepository.conceptsFlow,
        store.settingsFlow,
        deepLinkState,
        pinnedSessionId,
      ) { liveConcepts, rawSettings, deepLink, sessionPin ->
        val concepts = liveConcepts.ifEmpty { initialConcepts }
        if (concepts.isNotEmpty()) {
          val activeNewsIds = concepts.filter { it.subjectEnum == Subject.NEWS }.mapTo(HashSet()) { it.id }
          launch { store.pruneDeletedNewsIds(activeNewsIds) }
        }
        val todayKey = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val settings = if (rawSettings.lastActiveDate.isNotEmpty() && rawSettings.lastActiveDate != todayKey) {
          rawSettings.copy(todayCompletedIds = emptySet())
        } else rawSettings

        val (deepConceptId, deepFlip) = deepLink
        val deepFound = deepConceptId?.let { id -> concepts.firstOrNull { it.id == id } }
        if (deepConceptId != null && deepFound == null) {
          // Deep-linked concept does not exist in feed; clear so state cannot stay stuck
          deepLinkState.value = null to false
          pinnedSessionId.value = null
        }

        // If deep-link targets News/CA, align track + exam reactively
        val targetSubject = if (deepFound != null && deepFound.isNewsOrCa && deepFound.subjectEnum != settings.activeSubject) {
          launch { store.setSubject(deepFound.subjectEnum) }
          deepFound.subjectEnum
        } else settings.activeSubject

        val deepExam = deepFound?.examEnum
        val targetExam = if (deepExam != null && deepExam != settings.activeExam) {
          launch { store.setExamTrack(deepExam) }
          deepExam
        } else settings.activeExam

        val effectivePin = deepFound?.id ?: sessionPin?.takeIf { pin ->
          concepts.any { it.id == pin && it.subjectEnum == targetSubject }
        }

        val daily = repo.buildDailyBatch(
          allConcepts = concepts,
          subject = targetSubject,
          exam = targetExam,
          difficulty = settings.difficulty,
          dailyGoal = settings.dailyGoal,
          cycleDay = settings.cycleDay,
          pinnedConceptId = effectivePin,
        )
        val quiz = repo.buildQuizBatch(
          allConcepts = concepts,
          exam = targetExam,
          difficulty = settings.difficulty,
          learnedIds = settings.learnedIds,
          weakIds = settings.weakIds,
          dailyGoal = settings.dailyGoal,
        )
        _uiState.update { state ->
          val sameExamInProgress =
            state.quizExam == targetExam && (state.quizAnswers.isNotEmpty() || state.quizFinished)
          val nextQuizBatch = if (sameExamInProgress) state.quizBatch else quiz
          val safeQuizIndex = if (nextQuizBatch.isEmpty()) 0 else {
            if (sameExamInProgress) state.quizIndex.coerceIn(0, nextQuizBatch.lastIndex) else 0
          }
          state.copy(
            settings = settings,
            allConcepts = concepts,
            dailyBatch = daily,
            quizBatch = nextQuizBatch,
            quizSubject = Subject.CURRENT_AFFAIRS,
            quizExam = targetExam,
            quizIndex = safeQuizIndex,
            quizAnswers = if (sameExamInProgress) state.quizAnswers else emptyMap(),
            quizConfidence = if (sameExamInProgress) state.quizConfidence else emptyMap(),
            selectedConfidence = if (sameExamInProgress) state.selectedConfidence else null,
            quizFinished = if (sameExamInProgress) state.quizFinished else false,
            quizScore = if (sameExamInProgress) state.quizScore else 0,
            highConfidenceMisses = if (sameExamInProgress) state.highConfidenceMisses else 0,
            deepLinkConceptId = deepFound?.id,
            flippedConceptIds = if (deepFound != null && deepFlip) state.flippedConceptIds + deepFound.id else state.flippedConceptIds,
          )
        }
      }.collect()
    }
  }

  override fun onCleared() {
    speaker.shutdown()
    super.onCleared()
  }

  fun openConceptFromNotification(conceptId: String, flipToQuiz: Boolean) {
    if (conceptId.isBlank()) return
    pinnedSessionId.value = conceptId
    deepLinkState.value = conceptId to flipToQuiz
  }

  fun clearDeepLink() {
    deepLinkState.value = null to false
  }

  fun consumeDayConfetti() { _uiState.update { it.copy(dayConfettiEventId = 0) } }
  fun consumeQuizConfetti() { _uiState.update { it.copy(quizConfettiEventId = 0) } }

  fun setPendingNotification(concept: Concept?, asQuestion: Boolean) {
    _uiState.update { it.copy(pendingNotificationConceptId = concept?.id, pendingNotificationAsQuestion = asQuestion) }
  }

  fun consumeAndSendPendingNotification() {
    val state = _uiState.value
    val target = state.pendingNotificationConceptId?.let { id -> state.allConcepts.firstOrNull { it.id == id } }
    val asQuestion = state.pendingNotificationAsQuestion
    _uiState.update { it.copy(pendingNotificationConceptId = null, pendingNotificationAsQuestion = false) }
    sendConceptNotification(target, asQuestion)
  }

  fun toggleFlipConcept(conceptId: String) {
    playFlipChime()
    _uiState.update { state ->
      val next = if (conceptId in state.flippedConceptIds) state.flippedConceptIds - conceptId
      else state.flippedConceptIds + conceptId
      state.copy(flippedConceptIds = next)
    }
  }

  fun pickBackQuizOption(conceptId: String, optIdx: Int, isCorrect: Boolean) = viewModelScope.launch {
    if (conceptId in _uiState.value.backQuizChoices) return@launch
    val beforeBatch = _uiState.value.dailyBatch
    val wasCompleteBefore = beforeBatch.isNotEmpty() && beforeBatch.all { it.id in _uiState.value.settings.todayCompletedIds }
    _uiState.update { it.copy(backQuizChoices = it.backQuizChoices + (conceptId to optIdx)) }
    store.recordBackQuizAttempt(conceptId, isCorrect)
    if (isCorrect) {
      val s = _uiState.value
      val doneAfter = s.dailyBatch.count { it.id == conceptId || it.id in s.settings.todayCompletedIds }
      val justCompletedDay = !wasCompleteBefore && s.dailyBatch.isNotEmpty() && doneAfter >= s.dailyBatch.size
      if (justCompletedDay) {
        _uiState.update { it.copy(dayConfettiEventId = it.dayConfettiEventId + 1) }
        if (s.settings.soundEffectsEnabled) SoundFxHelper.playCelebration()
      } else {
        playCorrectChime()
      }
      DailySparkWidget.requestRefresh(getApplication())
    } else if (_uiState.value.settings.soundEffectsEnabled) {
      SoundFxHelper.playTap()
    }
  }

  fun toggleExploreExpand(conceptId: String) {
    _uiState.update { state ->
      val next = if (conceptId in state.expandedExploreIds) state.expandedExploreIds - conceptId
      else state.expandedExploreIds + conceptId
      state.copy(expandedExploreIds = next)
    }
  }

  fun pickExploreQuizOption(conceptId: String, optIdx: Int, isCorrect: Boolean) {
    if (conceptId in _uiState.value.exploreQuizPicks) return
    if (isCorrect) playCorrectChime() else if (_uiState.value.settings.soundEffectsEnabled) SoundFxHelper.playTap()
    _uiState.update { it.copy(exploreQuizPicks = it.exploreQuizPicks + (conceptId to optIdx)) }
  }

  fun completeOnboarding() = viewModelScope.launch {
    store.completeOnboarding()
    val s = _uiState.value.settings
    Scheduler.syncSchedules(
      getApplication(),
      enabled = s.notificationsEnabled,
      intervalHours = s.notificationIntervalHours,
      replaceExisting = true,
    )
    DailySparkWidget.requestRefresh(getApplication())
  }

  fun setDarkMode(enabled: Boolean) = viewModelScope.launch { store.setDarkMode(enabled) }
  fun setSoundEffectsEnabled(enabled: Boolean) = viewModelScope.launch { store.setSoundEffectsEnabled(enabled) }

  private fun playFlipChime() {
    if (_uiState.value.settings.soundEffectsEnabled) SoundFxHelper.playFlip()
  }

  private fun playCorrectChime() {
    if (_uiState.value.settings.soundEffectsEnabled) SoundFxHelper.playCorrect()
  }

  private fun stopAudioInternal() {
    speaker.stop()
    _uiState.update { it.copy(isAudioPlaying = false, speakingConceptId = null, activePlaylistIds = emptyList()) }
  }

  fun setLanguage(language: AppLanguage) = viewModelScope.launch {
    stopAudioInternal()
    store.setLanguage(language)
    DailySparkWidget.requestRefresh(getApplication())
  }

  fun setSubject(subject: Subject) = viewModelScope.launch {
    stopAudioInternal()
    pinnedSessionId.value = null
    _uiState.update { it.copy(flippedConceptIds = emptySet(), backQuizChoices = emptyMap()) }
    store.setSubject(subject)
    if (subject == Subject.NEWS && _uiState.value.allConcepts.none { it.isLiveRss }) {
      repo.syncLiveOfficialNews()
    }
    DailySparkWidget.requestRefresh(getApplication())
  }

  fun setExamTrack(exam: ExamTrack) = viewModelScope.launch {
    stopAudioInternal()
    pinnedSessionId.value = null
    _uiState.update { it.copy(flippedConceptIds = emptySet(), backQuizChoices = emptyMap()) }
    store.setExamTrack(exam)
    resetQuizInternal(exam = exam)
    DailySparkWidget.requestRefresh(getApplication())
  }

  fun refreshLiveNews() = viewModelScope.launch {
    if (_uiState.value.isSyncingLiveNews) return@launch
    _uiState.update { it.copy(isSyncingLiveNews = true) }
    val isHindi = _uiState.value.settings.language == AppLanguage.HINDI
    val liveResult = repo.syncLiveOfficialNews()
    val url = _uiState.value.settings.remoteFeedUrl
    if (url.startsWith("https://")) {
      repo.syncFromRemote(url)
    }
    _uiState.update { it.copy(isSyncingLiveNews = false) }
    liveResult.fold(
      onSuccess = { count ->
        showMessage(
          when {
            count > 0 && isHindi -> "🔴 $count ताज़ा आधिकारिक ख़बरें अपडेट हुईं (PIB/DD/RBI)"
            count > 0 -> "🔴 Updated $count live official stories (PIB / DD News / RBI)"
            isHindi -> "ताज़ा ख़बरें पहले से अपडेटेड हैं"
            else -> "Live news is already up to date"
          },
        )
      },
      onFailure = {
        showMessage(if (isHindi) "नेटवर्क उपलब्ध नहीं — ऑफलाइन कार्ड दिखाए जा रहे हैं" else "Offline — showing cached verified cards")
      },
    )
  }

  fun setDifficulty(difficulty: Difficulty) = viewModelScope.launch {
    store.setDifficulty(difficulty)
    val state = _uiState.value
    if (state.quizAnswers.isEmpty() || state.quizFinished) {
      resetQuizInternal(difficulty = difficulty)
    }
    DailySparkWidget.requestRefresh(getApplication())
  }

  fun setDailyGoal(goal: Int) = viewModelScope.launch { store.setDailyGoal(goal) }

  fun setNotificationInterval(hours: Int) = viewModelScope.launch {
    store.setNotificationInterval(hours)
    Scheduler.syncSchedules(
      getApplication(),
      enabled = _uiState.value.settings.notificationsEnabled,
      intervalHours = hours,
      replaceExisting = true,
    )
    val isHindi = _uiState.value.settings.language == AppLanguage.HINDI
    showMessage(
      if (isHindi) "हर ${hours} घंटे में पिक्चर कार्ड शेड्यूल हो गए"
      else "Poster cards scheduled every ${hours}h",
    )
  }

  fun setNotificationsEnabled(enabled: Boolean) = viewModelScope.launch {
    val wasEnabled = _uiState.value.settings.notificationsEnabled
    store.setNotificationsEnabled(enabled)
    if (wasEnabled != enabled) {
      Scheduler.syncSchedules(
        getApplication(),
        enabled = enabled,
        intervalHours = _uiState.value.settings.notificationIntervalHours,
        replaceExisting = true,
      )
    }
  }

  fun toggleConceptLearned(conceptId: String, preferTodayCompletion: Boolean = false) = viewModelScope.launch {
    val beforeBatch = _uiState.value.dailyBatch
    val wasCompleteBefore = beforeBatch.isNotEmpty() && beforeBatch.all { it.id in _uiState.value.settings.todayCompletedIds }
    val nowLearned = store.toggleConceptLearned(conceptId, preferTodayCompletion = preferTodayCompletion)
    if (nowLearned) {
      val s = _uiState.value
      val doneAfter = s.dailyBatch.count { it.id == conceptId || it.id in s.settings.todayCompletedIds }
      val justCompletedDay = !wasCompleteBefore && s.dailyBatch.isNotEmpty() && doneAfter >= s.dailyBatch.size
      if (justCompletedDay) {
        _uiState.update { it.copy(dayConfettiEventId = it.dayConfettiEventId + 1) }
        if (s.settings.soundEffectsEnabled) SoundFxHelper.playCelebration()
      } else if (s.settings.soundEffectsEnabled) {
        SoundFxHelper.playCorrect()
      }
      DailySparkWidget.requestRefresh(getApplication())
    }
  }

  fun toggleBookmark(conceptId: String) = viewModelScope.launch {
    val saved = store.toggleBookmark(conceptId)
    val isHindi = _uiState.value.settings.language == AppLanguage.HINDI
    showMessage(
      when {
        saved && isHindi -> "रिवीज़न के लिए सहेजा गया ★"
        saved -> "Saved for revision ★"
        isHindi -> "सेव्ड डेक से हटाया गया"
        else -> "Removed from saved deck"
      },
    )
  }

  fun toggleFollowUp(conceptId: String) = viewModelScope.launch {
    val followed = store.toggleFollowUp(conceptId)
    val isHindi = _uiState.value.settings.language == AppLanguage.HINDI
    showMessage(
      when {
        followed && isHindi -> "🔔 फ़ॉलो-अप चालू! इस खबर के नए अपडेट यहाँ दिखेंगे।"
        followed -> "🔔 Follow-up on! New updates on this story will appear here."
        isHindi -> "फ़ॉलो-अप से हटाया गया"
        else -> "Stopped following updates"
      },
    )
  }

  fun openRecap() { _uiState.update { it.copy(isRecapOpen = true) } }
  fun closeRecap() { _uiState.update { it.copy(isRecapOpen = false) } }

  fun speakConcept(concept: Concept) {
    if (_uiState.value.isAudioPlaying && _uiState.value.speakingConceptId == concept.id) {
      stopAudioInternal()
      return
    }
    _uiState.update { it.copy(speakingConceptId = concept.id, activePlaylistIds = emptyList()) }
    val lang = _uiState.value.settings.language
    val isNews = concept.subjectEnum == Subject.NEWS
    val enText = if (isNews) {
      val srcPrefix = concept.sourceName.takeIf { it.isNotBlank() }?.let { "$it. " }.orEmpty()
      "$srcPrefix${concept.termEn}. ${concept.definitionEn}"
    } else {
      "${concept.termEn}. ${concept.definitionEn}. Example: ${concept.exampleEn}"
    }
    val hiText = if (isNews) {
      "${concept.termHi}. ${concept.definitionHi}"
    } else {
      "${concept.termHi}. ${concept.definitionHi}. उदाहरण: ${concept.exampleHi}"
    }
    if (lang == AppLanguage.HINDI && concept.hasNativeHindi) {
      speaker.speak(hiText, fallbackEnglish = enText, isHindi = true)
    } else {
      speaker.speak(enText, isHindi = false)
    }
  }

  fun toggleTodayAudioPlaylist(startIndex: Int = 0) {
    val isHindi = _uiState.value.settings.language == AppLanguage.HINDI
    if (_uiState.value.isAudioPlaying) {
      stopAudioInternal()
      showMessage(if (isHindi) "ऑडियो रोका गया" else "Audio stopped")
      return
    }
    val batch = _uiState.value.dailyBatch
    if (batch.isEmpty()) return
    val isNews = _uiState.value.settings.activeSubject == Subject.NEWS
    val items = batch.mapIndexed { idx, c ->
      val enLine = if (isNews) {
        val src = c.sourceName.ifBlank { "Official Source" }
        "Story ${idx + 1} from $src: ${c.termEn}. ${c.definitionEn}"
      } else {
        "Concept ${idx + 1}: ${c.termEn}. ${c.definitionEn}. Remember: ${c.takeawayEn}"
      }
      val useHi = isHindi && c.hasNativeHindi
      val hiLine = if (useHi) {
        if (isNews) "ख़बर ${idx + 1}: ${c.termHi}. ${c.definitionHi}"
        else "कॉन्सेप्ट ${idx + 1}: ${c.termHi}. ${c.definitionHi}. याद रखें: ${c.takeawayHi}"
      } else enLine
      PlaylistUtterance(
        text = if (useHi) hiLine else enLine,
        fallbackEnglish = enLine,
        isHindi = useHi,
      )
    }
    val safeStart = startIndex.coerceIn(0, batch.lastIndex)
    _uiState.update {
      it.copy(
        activePlaylistIds = batch.map { item -> item.id },
        speakingConceptId = batch[safeStart].id,
      )
    }
    speaker.speakPlaylist(items, startIndex = safeStart)
  }

  fun skipAudioPlaylist(delta: Int) {
    val state = _uiState.value
    val ids = state.activePlaylistIds
    if (ids.isEmpty()) return
    val curIdx = ids.indexOf(state.speakingConceptId).takeIf { it >= 0 } ?: 0
    val nextIdx = curIdx + delta
    if (nextIdx !in ids.indices) {
      stopAudioInternal()
      return
    }
    _uiState.update { it.copy(speakingConceptId = ids[nextIdx]) }
    speaker.skipPlaylistTo(nextIdx)
  }

  fun cycleAudioSpeed() {
    val rate = speaker.cycleSpeed()
    val isHindi = _uiState.value.settings.language == AppLanguage.HINDI
    showMessage(if (isHindi) "ऑडियो गति: ${rate}x" else "Audio speed: ${rate}x")
  }

  fun exportRevisionPdf(concepts: List<Concept>, title: String) = viewModelScope.launch {
    val isHindi = _uiState.value.settings.language == AppLanguage.HINDI
    if (concepts.isEmpty()) {
      showMessage(if (isHindi) "निर्यात करने के लिए कोई कॉन्सेप्ट नहीं है।" else "No concepts to export.")
      return@launch
    }
    _uiState.update { it.copy(isExporting = true) }
    runCatching {
      PdfExportHelper.exportAndShare(getApplication(), concepts, title, _uiState.value.settings.language)
    }.onFailure {
      showMessage(
        if (isHindi) "PDF तैयार नहीं हो सका: ${it.message ?: "त्रुटि"}"
        else "Could not export PDF: ${it.message}",
      )
    }
    _uiState.update { it.copy(isExporting = false) }
  }

  fun shareCard(concept: Concept) = viewModelScope.launch {
    val isHindi = _uiState.value.settings.language == AppLanguage.HINDI
    _uiState.update { it.copy(isExporting = true) }
    runCatching {
      ShareHelper.shareConceptCard(getApplication(), concept, _uiState.value.settings.language)
    }.onFailure {
      showMessage(
        if (isHindi) "कार्ड शेयर नहीं हो सका: ${it.message ?: "त्रुटि"}"
        else "Could not share card: ${it.message}",
      )
    }
    _uiState.update { it.copy(isExporting = false) }
  }

  fun shareQuizScore() = viewModelScope.launch {
    val s = _uiState.value
    if (s.quizBatch.isEmpty()) return@launch
    val isHindi = s.settings.language == AppLanguage.HINDI
    _uiState.update { it.copy(isExporting = true) }
    runCatching {
      ShareHelper.shareQuizChallenge(
        context = getApplication(),
        score = s.quizScore,
        total = s.quizBatch.size,
        subject = s.quizSubject,
        difficulty = s.settings.difficulty,
        streakDays = s.settings.streakDays,
        language = s.settings.language,
      )
    }.onFailure {
      showMessage(
        if (isHindi) "स्कोर शेयर नहीं हो सका: ${it.message ?: "त्रुटि"}"
        else "Could not share score: ${it.message}",
      )
    }
    _uiState.update { it.copy(isExporting = false) }
  }

  fun advanceCycleDay() = viewModelScope.launch {
    pinnedSessionId.value = null
    store.advanceCycleDay()
    _uiState.update { it.copy(flippedConceptIds = emptySet(), backQuizChoices = emptyMap(), dayConfettiEventId = 0) }
    DailySparkWidget.requestRefresh(getApplication())
    val isHindi = _uiState.value.settings.language == AppLanguage.HINDI
    showMessage(if (isHindi) "दिन पूरा हुआ! अगला दिन अनलॉक 🎉" else "Day complete! Next day unlocked 🎉")
  }

  fun setQuizConfidence(conf: QuizConfidence) {
    _uiState.update { state ->
      val next = if (state.selectedConfidence == conf) null else conf
      state.copy(selectedConfidence = next)
    }
  }

  fun pickQuizAnswer(conceptId: String, optionIndex: Int) {
    val state = _uiState.value
    if (conceptId in state.quizAnswers || state.quizFinished) return
    val current = state.quizBatch.getOrNull(state.quizIndex) ?: return
    val isRight = optionIndex == current.quiz.correctIndex
    if (state.settings.soundEffectsEnabled) {
      if (isRight) SoundFxHelper.playCorrect() else SoundFxHelper.playTap()
    }
    val conf = state.selectedConfidence
    _uiState.update {
      it.copy(
        quizAnswers = it.quizAnswers + (conceptId to optionIndex),
        quizConfidence = if (conf != null) it.quizConfidence + (conceptId to conf) else it.quizConfidence,
        quizScore = if (isRight) it.quizScore + 1 else it.quizScore,
        highConfidenceMisses = if (!isRight && conf == QuizConfidence.SURE) it.highConfidenceMisses + 1 else it.highConfidenceMisses,
      )
    }
  }

  fun nextQuizStep() = viewModelScope.launch {
    val state = _uiState.value
    if (state.quizFinished || state.quizBatch.isEmpty()) return@launch
    val curQuestion = state.quizBatch.getOrNull(state.quizIndex) ?: return@launch
    // Prevent rapid double-tap before recomposition from advancing two questions at once
    if (curQuestion.id !in state.quizAnswers) return@launch
    if (state.quizIndex + 1 >= state.quizBatch.size) {
      val wrongIds = mutableSetOf<String>()
      val correctIds = mutableSetOf<String>()
      for (item in state.quizBatch) {
        if (state.quizAnswers[item.id] == item.quiz.correctIndex) correctIds.add(item.id)
        else wrongIds.add(item.id)
      }
      val wasDay4 = state.settings.cycleDay >= 4
      lastFinishedCycleDay4 = wasDay4
      val highScore = state.quizScore * 100 >= state.quizBatch.size * 70
      _uiState.update {
        it.copy(
          quizFinished = true,
          quizConfettiEventId = if (highScore) it.quizConfettiEventId + 1 else 0,
          flippedConceptIds = if (wasDay4) emptySet() else it.flippedConceptIds,
          backQuizChoices = if (wasDay4) emptyMap() else it.backQuizChoices,
        )
      }
      if (highScore && state.settings.soundEffectsEnabled) {
        SoundFxHelper.playCelebration()
      }
      store.recordQuizResult(state.quizScore, state.quizBatch.size, wrongIds, correctIds)
      DailySparkWidget.requestRefresh(getApplication())
    } else {
      _uiState.update { it.copy(quizIndex = it.quizIndex + 1, selectedConfidence = null) }
    }
  }

  fun restartQuizForNextCycle() {
    pinnedSessionId.value = null
    val startedNewCycle = lastFinishedCycleDay4
    lastFinishedCycleDay4 = false
    if (startedNewCycle) {
      _uiState.update { it.copy(flippedConceptIds = emptySet(), backQuizChoices = emptyMap(), dayConfettiEventId = 0) }
    }
    resetQuizInternal()
    val isHindi = _uiState.value.settings.language == AppLanguage.HINDI
    showMessage(
      when {
        startedNewCycle && isHindi -> "नया 4-दिन साइकिल तैयार है!"
        startedNewCycle -> "New 4-day learning cycle ready!"
        isHindi -> "नई अभ्यास क्विज़ तैयार है!"
        else -> "Fresh practice quiz ready!"
      },
    )
  }

  fun startFreshQuizIfFinished() {
    if (_uiState.value.quizFinished || _uiState.value.quizBatch.isEmpty()) {
      resetQuizInternal()
    }
  }

  private fun resetQuizInternal(
    exam: ExamTrack = _uiState.value.settings.activeExam,
    difficulty: Difficulty = _uiState.value.settings.difficulty,
  ) {
    val state = _uiState.value
    val fresh = repo.buildQuizBatch(
      allConcepts = state.allConcepts,
      exam = exam,
      difficulty = difficulty,
      learnedIds = state.settings.learnedIds,
      weakIds = state.settings.weakIds,
      dailyGoal = state.settings.dailyGoal,
    )
    _uiState.update {
      it.copy(
        quizBatch = fresh,
        quizSubject = Subject.CURRENT_AFFAIRS,
        quizExam = exam,
        quizIndex = 0,
        quizAnswers = emptyMap(),
        quizConfidence = emptyMap(),
        selectedConfidence = null,
        quizFinished = false,
        quizScore = 0,
        highConfidenceMisses = 0,
        quizConfettiEventId = 0,
      )
    }
  }

  fun sendConceptNotification(concept: Concept? = null, asQuestion: Boolean = false) = viewModelScope.launch {
    val state = _uiState.value
    val isHindi = state.settings.language == AppLanguage.HINDI
    val target = concept ?: state.dailyBatch.firstOrNull() ?: state.allConcepts.firstOrNull() ?: return@launch
    val sent = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
      NotificationHelper.showFlashcardNotification(
        context = getApplication(),
        concept = target,
        language = state.settings.language,
        asQuestion = asQuestion,
        notificationId = 4201,
      )
    }
    showMessage(
      when {
        !sent && isHindi -> "कृपया पहले नोटिफिकेशन की अनुमति दें।"
        !sent -> "Please allow notifications first."
        asQuestion && isHindi -> "क्विज़ पोस्टर नोटिफिकेशन भेजा गया!"
        asQuestion -> "Quiz poster notification sent!"
        isHindi -> "पोस्टर कार्ड नोटिफिकेशन भेजा गया!"
        else -> "Poster card notification sent!"
      },
    )
  }

  fun clearMessage() { _uiState.update { it.copy(feedbackMessage = null) } }
  private fun showMessage(msg: String) { _uiState.update { it.copy(feedbackMessage = msg) } }
}
