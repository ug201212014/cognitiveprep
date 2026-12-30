package com.cognitiveprep.app.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.cognitiveprep.app.model.AppLanguage
import com.cognitiveprep.app.model.Difficulty
import com.cognitiveprep.app.model.Subject
import com.cognitiveprep.app.model.UserSettings
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "cognitiveprep_prefs")

class SettingsStore(private val context: Context) {

  private object Keys {
    val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
    val DARK_MODE = booleanPreferencesKey("dark_mode")
    val LANGUAGE = stringPreferencesKey("language")
    val ACTIVE_SUBJECT = stringPreferencesKey("active_subject")
    val DIFFICULTY = stringPreferencesKey("difficulty")
    val DAILY_GOAL = intPreferencesKey("daily_goal")
    val NOTIF_INTERVAL_HRS = intPreferencesKey("notif_interval_hrs")
    val NOTIF_ENABLED = booleanPreferencesKey("notif_enabled")
    val QUIET_END_HR = intPreferencesKey("quiet_end_hr")
    val QUIET_START_HR = intPreferencesKey("quiet_start_hr")
    val REMOTE_FEED_URL = stringPreferencesKey("remote_feed_url")
    val CYCLE_DAY = intPreferencesKey("cycle_day")
    val STREAK_DAYS = intPreferencesKey("streak_days")
    val LEARNED_IDS = stringSetPreferencesKey("learned_ids")
    val BOOKMARKED_IDS = stringSetPreferencesKey("bookmarked_ids")
    val WEAK_IDS = stringSetPreferencesKey("weak_ids")
    val TODAY_COMPLETED_IDS = stringSetPreferencesKey("today_completed_ids")
    val LAST_ACTIVE_DATE = stringPreferencesKey("last_active_date")
    val LAST_SYNC_STATUS = stringPreferencesKey("last_sync_status")
    val QUIZZES_COMPLETED = intPreferencesKey("quizzes_completed")
    val LAST_QUIZ_SCORE = intPreferencesKey("last_quiz_score")
    val LAST_QUIZ_TOTAL = intPreferencesKey("last_quiz_total")
    val NOTIF_CURSOR = intPreferencesKey("notif_cursor")
  }

  val settingsFlow: Flow<UserSettings> = context.dataStore.data.map { prefs ->
    val today = currentDateKey()
    val savedDate = prefs[Keys.LAST_ACTIVE_DATE].orEmpty()
    val todayCompleted =
      if (savedDate == today) prefs[Keys.TODAY_COMPLETED_IDS].orEmpty() else emptySet()

    UserSettings(
      onboardingDone = prefs[Keys.ONBOARDING_DONE] ?: false,
      darkMode = prefs[Keys.DARK_MODE] ?: false,
      language = runCatching { AppLanguage.valueOf(prefs[Keys.LANGUAGE] ?: "BOTH") }
        .getOrDefault(AppLanguage.BOTH),
      activeSubject = Subject.fromKey(prefs[Keys.ACTIVE_SUBJECT] ?: Subject.POLITICAL_SCIENCE.key),
      difficulty = Difficulty.fromKey(prefs[Keys.DIFFICULTY] ?: Difficulty.EASY.key),
      dailyGoal = (prefs[Keys.DAILY_GOAL] ?: 5).coerceIn(3, 10),
      notificationIntervalHours = (prefs[Keys.NOTIF_INTERVAL_HRS] ?: 2).coerceIn(2, 6),
      notificationsEnabled = prefs[Keys.NOTIF_ENABLED] ?: true,
      quietEndHour = (prefs[Keys.QUIET_END_HR] ?: 8).coerceIn(5, 11),
      quietStartHour = (prefs[Keys.QUIET_START_HR] ?: 21).coerceIn(18, 23),
      remoteFeedUrl = prefs[Keys.REMOTE_FEED_URL]?.takeIf { it.isNotBlank() }
        ?: DEFAULT_REMOTE_FEED_URL,
      cycleDay = (prefs[Keys.CYCLE_DAY] ?: 1).coerceIn(1, 4),
      streakDays = (prefs[Keys.STREAK_DAYS] ?: 1).coerceAtLeast(1),
      learnedIds = prefs[Keys.LEARNED_IDS].orEmpty(),
      bookmarkedIds = prefs[Keys.BOOKMARKED_IDS].orEmpty(),
      weakIds = prefs[Keys.WEAK_IDS].orEmpty(),
      todayCompletedIds = todayCompleted,
      lastActiveDate = savedDate,
      lastSyncStatus = prefs[Keys.LAST_SYNC_STATUS]
        ?: "36 verified concepts ready offline",
      quizzesCompleted = prefs[Keys.QUIZZES_COMPLETED] ?: 0,
      lastQuizScore = prefs[Keys.LAST_QUIZ_SCORE] ?: 0,
      lastQuizTotal = prefs[Keys.LAST_QUIZ_TOTAL] ?: 0,
      notificationCursor = prefs[Keys.NOTIF_CURSOR] ?: 0,
    )
  }

  suspend fun getCurrent(): UserSettings = settingsFlow.first()

  suspend fun completeOnboarding() {
    context.dataStore.edit { it[Keys.ONBOARDING_DONE] = true }
  }

  suspend fun setDarkMode(enabled: Boolean) {
    context.dataStore.edit { it[Keys.DARK_MODE] = enabled }
  }

  suspend fun setLanguage(language: AppLanguage) {
    context.dataStore.edit { it[Keys.LANGUAGE] = language.name }
  }

  suspend fun setSubject(subject: Subject) {
    context.dataStore.edit { it[Keys.ACTIVE_SUBJECT] = subject.key }
  }

  suspend fun setDifficulty(difficulty: Difficulty) {
    context.dataStore.edit { it[Keys.DIFFICULTY] = difficulty.key }
  }

  suspend fun setDailyGoal(goal: Int) {
    context.dataStore.edit { it[Keys.DAILY_GOAL] = goal.coerceIn(3, 10) }
  }

  suspend fun setNotificationInterval(hours: Int) {
    context.dataStore.edit { it[Keys.NOTIF_INTERVAL_HRS] = hours.coerceIn(2, 6) }
  }

  suspend fun setNotificationsEnabled(enabled: Boolean) {
    context.dataStore.edit { it[Keys.NOTIF_ENABLED] = enabled }
  }

  suspend fun setRemoteFeedUrl(url: String) {
    context.dataStore.edit { it[Keys.REMOTE_FEED_URL] = url.trim() }
  }

  suspend fun setSyncStatus(status: String) {
    context.dataStore.edit { it[Keys.LAST_SYNC_STATUS] = status }
  }

  suspend fun markConceptLearned(conceptId: String, forceAdd: Boolean = false) {
    val today = currentDateKey()
    context.dataStore.edit { prefs ->
      val savedDate = prefs[Keys.LAST_ACTIVE_DATE].orEmpty()
      val currentToday =
        if (savedDate == today) prefs[Keys.TODAY_COMPLETED_IDS].orEmpty().toMutableSet()
        else mutableSetOf()
      val learned = prefs[Keys.LEARNED_IDS].orEmpty().toMutableSet()
      val weak = prefs[Keys.WEAK_IDS].orEmpty().toMutableSet()

      if (forceAdd || conceptId !in currentToday) {
        currentToday.add(conceptId)
        learned.add(conceptId)
        weak.remove(conceptId)
      } else {
        currentToday.remove(conceptId)
      }
      prefs[Keys.TODAY_COMPLETED_IDS] = currentToday
      prefs[Keys.LEARNED_IDS] = learned
      prefs[Keys.WEAK_IDS] = weak
      prefs[Keys.LAST_ACTIVE_DATE] = today
    }
  }

  suspend fun toggleBookmark(conceptId: String) {
    context.dataStore.edit { prefs ->
      val current = prefs[Keys.BOOKMARKED_IDS].orEmpty().toMutableSet()
      if (conceptId in current) current.remove(conceptId) else current.add(conceptId)
      prefs[Keys.BOOKMARKED_IDS] = current
    }
  }

  suspend fun advanceCycleDay() {
    context.dataStore.edit { prefs ->
      val current = prefs[Keys.CYCLE_DAY] ?: 1
      prefs[Keys.CYCLE_DAY] = if (current >= 4) 1 else current + 1
      prefs[Keys.STREAK_DAYS] = (prefs[Keys.STREAK_DAYS] ?: 1) + 1
      prefs[Keys.TODAY_COMPLETED_IDS] = emptySet()
    }
  }

  suspend fun recordQuizResult(score: Int, total: Int, wrongIds: Set<String>, correctIds: Set<String>) {
    context.dataStore.edit { prefs ->
      prefs[Keys.QUIZZES_COMPLETED] = (prefs[Keys.QUIZZES_COMPLETED] ?: 0) + 1
      prefs[Keys.LAST_QUIZ_SCORE] = score
      prefs[Keys.LAST_QUIZ_TOTAL] = total
      prefs[Keys.CYCLE_DAY] = 1
      prefs[Keys.STREAK_DAYS] = (prefs[Keys.STREAK_DAYS] ?: 1) + 1
      val weak = prefs[Keys.WEAK_IDS].orEmpty().toMutableSet()
      weak.addAll(wrongIds)
      weak.removeAll(correctIds)
      prefs[Keys.WEAK_IDS] = weak
    }
  }

  suspend fun bumpNotificationCursor(): Int {
    var next = 0
    context.dataStore.edit { prefs ->
      val curr = prefs[Keys.NOTIF_CURSOR] ?: 0
      next = curr + 1
      prefs[Keys.NOTIF_CURSOR] = next
    }
    return next
  }

  private fun currentDateKey(): String =
    SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

  companion object {
    const val DEFAULT_REMOTE_FEED_URL =
      "https://raw.githubusercontent.com/ug201212014/cognitiveprep/main/content/feed.json"
  }
}
