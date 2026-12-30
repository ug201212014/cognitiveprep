package com.cognitiveprep.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.cognitiveprep.app.data.ContentRepository
import com.cognitiveprep.app.data.SettingsStore
import com.cognitiveprep.app.model.AppLanguage
import com.cognitiveprep.app.model.Concept
import com.cognitiveprep.app.model.Difficulty
import com.cognitiveprep.app.model.Subject
import com.cognitiveprep.app.model.UserSettings
import com.cognitiveprep.app.notifications.NotificationHelper
import com.cognitiveprep.app.notifications.Scheduler
import com.cognitiveprep.app.utils.AudioSpeaker
import com.cognitiveprep.app.utils.ShareHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class QuizConfidence(val label: String) {
  SURE("Sure"),
  SHAKY("Shaky"),
  GUESSING("Guessing"),
}

data class MainUiState(
  val isLoading: Boolean = true,
  val settings: UserSettings = UserSettings(),
  val allConcepts: List<Concept> = emptyList(),
  val dailyBatch: List<Concept> = emptyList(),
  val quizBatch: List<Concept> = emptyList(),
  val quizIndex: Int = 0,
  val quizAnswers: Map<String, Int> = emptyMap(),
  val quizConfidence: Map<String, QuizConfidence> = emptyMap(),
  val selectedConfidence: QuizConfidence = QuizConfidence.SURE,
  val quizFinished: Boolean = false,
  val quizScore: Int = 0,
  val highConfidenceMisses: Int = 0,
  val auditConcept: Concept? = null,
  val isRecapOpen: Boolean = false,
  val streakFreezeAvailable: Boolean = true,
  val isSyncing: Boolean = false,
  val feedbackMessage: String? = null,
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
  private val repo = ContentRepository(application)
  private val store = SettingsStore(application)
  private val speaker = AudioSpeaker(application)

  private val _uiState = MutableStateFlow(MainUiState())
  val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

  init {
    viewModelScope.launch {
      val initialConcepts = repo.loadAllApprovedConcepts()
      _uiState.update { it.copy(allConcepts = initialConcepts, isLoading = false) }
      store.settingsFlow.collect { settings ->
        val concepts = _uiState.value.allConcepts
        val daily = repo.buildDailyBatch(
          allConcepts = concepts,
          subject = settings.activeSubject,
          difficulty = settings.difficulty,
          dailyGoal = settings.dailyGoal,
          cycleDay = settings.cycleDay,
        )
        val quiz = repo.buildQuizBatch(
          allConcepts = concepts,
          subject = settings.activeSubject,
          difficulty = settings.difficulty,
          learnedIds = settings.learnedIds,
        )
        _uiState.update {
          it.copy(
            settings = settings,
            dailyBatch = daily,
            quizBatch = if (it.quizAnswers.isNotEmpty() || it.quizFinished) it.quizBatch else quiz,
          )
        }
      }
    }
  }

  override fun onCleared() {
    speaker.shutdown()
    super.onCleared()
  }

  fun completeOnboarding() = viewModelScope.launch {
    store.completeOnboarding()
    val s = _uiState.value.settings
    Scheduler.syncSchedules(getApplication(), s.notificationsEnabled, s.notificationIntervalHours)
  }

  fun setDarkMode(enabled: Boolean) = viewModelScope.launch { store.setDarkMode(enabled) }
  fun setLanguage(language: AppLanguage) = viewModelScope.launch { store.setLanguage(language) }

  fun setSubject(subject: Subject) = viewModelScope.launch {
    store.setSubject(subject)
    resetQuizInternal(subject)
  }

  fun setDifficulty(difficulty: Difficulty) = viewModelScope.launch {
    store.setDifficulty(difficulty)
    resetQuizInternal(difficulty = difficulty)
  }

  fun setDailyGoal(goal: Int) = viewModelScope.launch { store.setDailyGoal(goal) }

  fun setNotificationInterval(hours: Int) = viewModelScope.launch {
    store.setNotificationInterval(hours)
    Scheduler.syncSchedules(getApplication(), _uiState.value.settings.notificationsEnabled, hours)
    showMessage("Poster cards scheduled every ${hours}h")
  }

  fun setNotificationsEnabled(enabled: Boolean) = viewModelScope.launch {
    store.setNotificationsEnabled(enabled)
    Scheduler.syncSchedules(getApplication(), enabled, _uiState.value.settings.notificationIntervalHours)
  }

  fun toggleConceptLearned(conceptId: String) = viewModelScope.launch {
    store.markConceptLearned(conceptId, forceAdd = false)
  }

  fun toggleBookmark(conceptId: String) = viewModelScope.launch {
    store.toggleBookmark(conceptId)
    val saved = conceptId !in _uiState.value.settings.bookmarkedIds
    showMessage(if (saved) "Saved for revision" else "Removed from saved deck")
  }

  fun openAudit(concept: Concept) { _uiState.update { it.copy(auditConcept = concept) } }
  fun closeAudit() { _uiState.update { it.copy(auditConcept = null) } }
  fun openRecap() { _uiState.update { it.copy(isRecapOpen = true) } }
  fun closeRecap() { _uiState.update { it.copy(isRecapOpen = false) } }

  fun speakConcept(concept: Concept) {
    val lang = _uiState.value.settings.language
    if (lang == AppLanguage.HINDI) {
      speaker.speak("${concept.termHi}. ${concept.definitionHi}. उदाहरण: ${concept.exampleHi}", isHindi = true)
    } else {
      speaker.speak("${concept.termEn}. ${concept.definitionEn}. Example: ${concept.exampleEn}", isHindi = false)
    }
    showMessage("Playing audio summary...")
  }

  fun shareCard(concept: Concept) {
    runCatching {
      ShareHelper.shareConceptCard(getApplication(), concept, _uiState.value.settings.language)
    }.onFailure { showMessage("Could not share card: ${it.message}") }
  }

  fun shareQuizScore() {
    val s = _uiState.value
    runCatching {
      ShareHelper.shareQuizChallenge(
        context = getApplication(),
        score = s.quizScore,
        total = s.quizBatch.size,
        subject = s.settings.activeSubject,
        difficulty = s.settings.difficulty,
        streakDays = s.settings.streakDays,
      )
    }.onFailure { showMessage("Could not share score: ${it.message}") }
  }

  fun advanceCycleDay() = viewModelScope.launch {
    store.advanceCycleDay()
    showMessage("Day complete! Next day unlocked.")
  }

  fun setQuizConfidence(conf: QuizConfidence) {
    _uiState.update { it.copy(selectedConfidence = conf) }
  }

  fun pickQuizAnswer(conceptId: String, optionIndex: Int) {
    val state = _uiState.value
    if (conceptId in state.quizAnswers || state.quizFinished) return
    val current = state.quizBatch.getOrNull(state.quizIndex) ?: return
    val isRight = optionIndex == current.quiz.correctIndex
    val conf = state.selectedConfidence
    _uiState.update {
      it.copy(
        quizAnswers = it.quizAnswers + (conceptId to optionIndex),
        quizConfidence = it.quizConfidence + (conceptId to conf),
        quizScore = if (isRight) it.quizScore + 1 else it.quizScore,
        highConfidenceMisses = if (!isRight && conf == QuizConfidence.SURE) it.highConfidenceMisses + 1 else it.highConfidenceMisses,
      )
    }
  }

  fun nextQuizStep() = viewModelScope.launch {
    val state = _uiState.value
    if (state.quizIndex + 1 >= state.quizBatch.size) {
      val wrongIds = mutableSetOf<String>()
      val correctIds = mutableSetOf<String>()
      for (item in state.quizBatch) {
        if (state.quizAnswers[item.id] == item.quiz.correctIndex) correctIds.add(item.id)
        else wrongIds.add(item.id)
      }
      _uiState.update { it.copy(quizFinished = true) }
      store.recordQuizResult(state.quizScore, state.quizBatch.size, wrongIds, correctIds)
    } else {
      _uiState.update { it.copy(quizIndex = it.quizIndex + 1, selectedConfidence = QuizConfidence.SURE) }
    }
  }

  fun restartQuizForNextCycle() {
    resetQuizInternal()
    showMessage("New 4-day learning cycle ready!")
  }

  private fun resetQuizInternal(
    subject: Subject = _uiState.value.settings.activeSubject,
    difficulty: Difficulty = _uiState.value.settings.difficulty,
  ) {
    val state = _uiState.value
    val fresh = repo.buildQuizBatch(state.allConcepts, subject, difficulty, state.settings.learnedIds)
    _uiState.update {
      it.copy(
        quizBatch = fresh,
        quizIndex = 0,
        quizAnswers = emptyMap(),
        quizConfidence = emptyMap(),
        selectedConfidence = QuizConfidence.SURE,
        quizFinished = false,
        quizScore = 0,
        highConfidenceMisses = 0,
      )
    }
  }

  fun sendTestNotification(concept: Concept? = null, asQuestion: Boolean = false) {
    val state = _uiState.value
    val target = concept ?: state.dailyBatch.firstOrNull() ?: state.allConcepts.firstOrNull() ?: return
    val sent = NotificationHelper.showFlashcardNotification(
      context = getApplication(),
      concept = target,
      language = state.settings.language,
      asQuestion = asQuestion,
      notificationId = 4201,
    )
    showMessage(
      when {
        !sent -> "Please allow notifications first."
        asQuestion -> "Quiz poster notification sent!"
        else -> "Poster card notification sent!"
      }
    )
  }

  fun updateFeedUrlAndSync(url: String) = viewModelScope.launch {
    store.setRemoteFeedUrl(url)
    if (url.isBlank()) { showMessage("Using offline verified pack."); return@launch }
    _uiState.update { it.copy(isSyncing = true) }
    val result = repo.syncFromRemote(url.trim())
    val updated = repo.loadAllApprovedConcepts()
    result
      .onSuccess { added ->
        val msg = "Synced • +$added new verified concepts (${updated.size} total)"
        store.setSyncStatus(msg)
        _uiState.update { it.copy(allConcepts = updated, isSyncing = false, feedbackMessage = msg) }
      }
      .onFailure { err ->
        val msg = "Sync failed: ${err.message ?: "Check URL"}"
        store.setSyncStatus(msg)
        _uiState.update { it.copy(isSyncing = false, feedbackMessage = msg) }
      }
  }

  fun clearMessage() { _uiState.update { it.copy(feedbackMessage = null) } }
  private fun showMessage(msg: String) { _uiState.update { it.copy(feedbackMessage = msg) } }
}
