package com.cognitiveprep.app.data

import android.content.Context
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.cognitiveprep.app.model.AppLanguage
import com.cognitiveprep.app.model.Difficulty
import com.cognitiveprep.app.model.ExamTrack
import com.cognitiveprep.app.model.Subject
import com.cognitiveprep.app.model.UserSettings
import com.cognitiveprep.app.model.UserSettings.Companion.DEFAULT_REMOTE_FEED_URL
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "cognitiveprep_prefs")

class SettingsStore(private val context: Context) {

  private object Keys {
    val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
    val DARK_MODE = booleanPreferencesKey("dark_mode")
    val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
    val LANGUAGE = stringPreferencesKey("language")
    val ACTIVE_SUBJECT = stringPreferencesKey("active_subject")
    val ACTIVE_EXAM = stringPreferencesKey("active_exam")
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
    val FOLLOWED_IDS = stringSetPreferencesKey("followed_ids")
    val WEAK_IDS = stringSetPreferencesKey("weak_ids")
    val TODAY_COMPLETED_IDS = stringSetPreferencesKey("today_completed_ids")
    val LAST_ACTIVE_DATE = stringPreferencesKey("last_active_date")
    val NOTIF_CURSOR = intPreferencesKey("notif_cursor")
    val ACTIVE_DATE_KEYS = stringSetPreferencesKey("active_date_keys")
  }

  val settingsFlow: Flow<UserSettings> = context.dataStore.data
    .catch { exc ->
      if (exc is IOException) emit(emptyPreferences()) else throw exc
    }
    .map { prefs ->
    val today = currentDateKey()
    val savedDate = prefs[Keys.LAST_ACTIVE_DATE].orEmpty()
    val todayCompleted =
      if (savedDate == today) prefs[Keys.TODAY_COMPLETED_IDS].orEmpty() else emptySet()
    val storedStreak = (prefs[Keys.STREAK_DAYS] ?: 0).coerceAtLeast(0)
    val effectiveStreak = if (savedDate.isNotEmpty() && daysBetween(savedDate, today) > 1) 0 else storedStreak

    UserSettings(
      onboardingDone = prefs[Keys.ONBOARDING_DONE] ?: false,
      darkMode = prefs[Keys.DARK_MODE] ?: false,
      soundEffectsEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
      language = runCatching { AppLanguage.valueOf(prefs[Keys.LANGUAGE] ?: "BOTH") }
        .getOrDefault(AppLanguage.BOTH),
      activeSubject = run {
        val raw = Subject.fromKey(prefs[Keys.ACTIVE_SUBJECT] ?: Subject.CURRENT_AFFAIRS.key)
        if (raw == Subject.NEWS || raw == Subject.CURRENT_AFFAIRS) raw else Subject.CURRENT_AFFAIRS
      },
      activeExam = ExamTrack.fromKey(prefs[Keys.ACTIVE_EXAM] ?: ExamTrack.UPSC.key),
      difficulty = Difficulty.fromKey(prefs[Keys.DIFFICULTY] ?: Difficulty.MEDIUM.key),
      dailyGoal = (prefs[Keys.DAILY_GOAL] ?: 20).coerceIn(3, 20),
      notificationIntervalHours = (prefs[Keys.NOTIF_INTERVAL_HRS] ?: 2).coerceIn(2, 6),
      notificationsEnabled = prefs[Keys.NOTIF_ENABLED] ?: true,
      quietEndHour = (prefs[Keys.QUIET_END_HR] ?: 8).coerceIn(5, 11),
      quietStartHour = (prefs[Keys.QUIET_START_HR] ?: 21).coerceIn(18, 23),
      remoteFeedUrl = prefs[Keys.REMOTE_FEED_URL]?.takeIf { it.isNotBlank() }
        ?: DEFAULT_REMOTE_FEED_URL,
      cycleDay = (prefs[Keys.CYCLE_DAY] ?: 1).coerceIn(1, 4),
      streakDays = effectiveStreak,
      learnedIds = prefs[Keys.LEARNED_IDS].orEmpty(),
      bookmarkedIds = prefs[Keys.BOOKMARKED_IDS].orEmpty(),
      followedIds = prefs[Keys.FOLLOWED_IDS].orEmpty(),
      weakIds = prefs[Keys.WEAK_IDS].orEmpty(),
      todayCompletedIds = todayCompleted,
      lastActiveDate = savedDate,
      notificationCursor = prefs[Keys.NOTIF_CURSOR] ?: 0,
      activeDateKeys = prefs[Keys.ACTIVE_DATE_KEYS].orEmpty(),
    )
  }

  suspend fun getCurrent(): UserSettings = settingsFlow.first()

  suspend fun completeOnboarding() {
    context.dataStore.edit { it[Keys.ONBOARDING_DONE] = true }
  }

  suspend fun setDarkMode(enabled: Boolean) {
    context.dataStore.edit { it[Keys.DARK_MODE] = enabled }
  }

  suspend fun setSoundEffectsEnabled(enabled: Boolean) {
    context.dataStore.edit { it[Keys.SOUND_ENABLED] = enabled }
  }

  suspend fun setLanguage(language: AppLanguage) {
    context.dataStore.edit { it[Keys.LANGUAGE] = language.name }
  }

  suspend fun setSubject(subject: Subject) {
    val clean = if (subject == Subject.NEWS || subject == Subject.CURRENT_AFFAIRS) subject else Subject.CURRENT_AFFAIRS
    context.dataStore.edit { it[Keys.ACTIVE_SUBJECT] = clean.key }
  }

  suspend fun setExamTrack(exam: ExamTrack) {
    context.dataStore.edit { it[Keys.ACTIVE_EXAM] = exam.key }
  }

  suspend fun setDifficulty(difficulty: Difficulty) {
    context.dataStore.edit { it[Keys.DIFFICULTY] = difficulty.key }
  }

  suspend fun setDailyGoal(goal: Int) {
    context.dataStore.edit { it[Keys.DAILY_GOAL] = goal.coerceIn(3, 20) }
  }

  suspend fun setNotificationInterval(hours: Int) {
    context.dataStore.edit { it[Keys.NOTIF_INTERVAL_HRS] = hours.coerceIn(2, 6) }
  }

  suspend fun setNotificationsEnabled(enabled: Boolean) {
    context.dataStore.edit { it[Keys.NOTIF_ENABLED] = enabled }
  }

  suspend fun markConceptLearned(conceptId: String, forceAdd: Boolean = false) {
    if (forceAdd) {
      val today = currentDateKey()
      context.dataStore.edit { prefs ->
        val savedDate = prefs[Keys.LAST_ACTIVE_DATE].orEmpty()
        val currentToday =
          if (savedDate == today) prefs[Keys.TODAY_COMPLETED_IDS].orEmpty().toMutableSet()
          else mutableSetOf()
        val learned = prefs[Keys.LEARNED_IDS].orEmpty().toMutableSet()
        val weak = prefs[Keys.WEAK_IDS].orEmpty().toMutableSet()

        currentToday.add(conceptId)
        learned.add(conceptId)
        weak.remove(conceptId)

        prefs[Keys.TODAY_COMPLETED_IDS] = currentToday
        prefs[Keys.LEARNED_IDS] = learned
        prefs[Keys.WEAK_IDS] = weak
        updateStreakLocked(prefs, today, savedDate)
      }
    } else {
      toggleConceptLearned(conceptId)
    }
  }

  suspend fun toggleConceptLearned(conceptId: String, preferTodayCompletion: Boolean = false): Boolean {
    val today = currentDateKey()
    var nowLearned = false
    context.dataStore.edit { prefs ->
      val savedDate = prefs[Keys.LAST_ACTIVE_DATE].orEmpty()
      val currentToday =
        if (savedDate == today) prefs[Keys.TODAY_COMPLETED_IDS].orEmpty().toMutableSet()
        else mutableSetOf()
      val learned = prefs[Keys.LEARNED_IDS].orEmpty().toMutableSet()
      val weak = prefs[Keys.WEAK_IDS].orEmpty().toMutableSet()

      val isDoneInContext = if (preferTodayCompletion) conceptId in currentToday else conceptId in learned
      if (isDoneInContext) {
        currentToday.remove(conceptId)
        if (!preferTodayCompletion || conceptId in learned) {
          learned.remove(conceptId)
        }
        nowLearned = false
      } else {
        learned.add(conceptId)
        currentToday.add(conceptId)
        weak.remove(conceptId)
        nowLearned = true
        updateStreakLocked(prefs, today, savedDate)
      }
      prefs[Keys.LEARNED_IDS] = learned
      prefs[Keys.TODAY_COMPLETED_IDS] = currentToday
      prefs[Keys.WEAK_IDS] = weak
    }
    return nowLearned
  }

  suspend fun toggleBookmark(conceptId: String): Boolean {
    var saved = false
    context.dataStore.edit { prefs ->
      val current = prefs[Keys.BOOKMARKED_IDS].orEmpty().toMutableSet()
      saved = if (conceptId in current) {
        current.remove(conceptId)
        false
      } else {
        current.add(conceptId)
        true
      }
      prefs[Keys.BOOKMARKED_IDS] = current
    }
    return saved
  }

  suspend fun toggleFollowUp(conceptId: String): Boolean {
    var followed = false
    context.dataStore.edit { prefs ->
      val current = prefs[Keys.FOLLOWED_IDS].orEmpty().toMutableSet()
      followed = if (conceptId in current) {
        current.remove(conceptId)
        false
      } else {
        current.add(conceptId)
        true
      }
      prefs[Keys.FOLLOWED_IDS] = current
    }
    return followed
  }

  suspend fun recordBackQuizAttempt(conceptId: String, isCorrect: Boolean) {
    val today = currentDateKey()
    context.dataStore.edit { prefs ->
      val savedDate = prefs[Keys.LAST_ACTIVE_DATE].orEmpty()
      val weak = prefs[Keys.WEAK_IDS].orEmpty().toMutableSet()
      val learned = prefs[Keys.LEARNED_IDS].orEmpty().toMutableSet()
      val currentToday =
        if (savedDate == today) prefs[Keys.TODAY_COMPLETED_IDS].orEmpty().toMutableSet()
        else mutableSetOf()
      if (isCorrect) {
        weak.remove(conceptId)
        learned.add(conceptId)
        currentToday.add(conceptId)
        updateStreakLocked(prefs, today, savedDate)
      } else {
        weak.add(conceptId)
      }
      prefs[Keys.WEAK_IDS] = weak
      prefs[Keys.LEARNED_IDS] = learned
      prefs[Keys.TODAY_COMPLETED_IDS] = currentToday
    }
  }

  suspend fun advanceCycleDay() {
    val today = currentDateKey()
    context.dataStore.edit { prefs ->
      val savedDate = prefs[Keys.LAST_ACTIVE_DATE].orEmpty()
      val current = prefs[Keys.CYCLE_DAY] ?: 1
      prefs[Keys.CYCLE_DAY] = if (current >= 4) 1 else current + 1
      prefs[Keys.TODAY_COMPLETED_IDS] = emptySet()
      updateStreakLocked(prefs, today, savedDate)
    }
  }

  suspend fun recordQuizResult(
    score: Int,
    total: Int,
    wrongIds: Set<String>,
    correctIds: Set<String>,
  ) {
    val today = currentDateKey()
    context.dataStore.edit { prefs ->
      val savedDate = prefs[Keys.LAST_ACTIVE_DATE].orEmpty()
      if ((prefs[Keys.CYCLE_DAY] ?: 1) >= 4) {
        prefs[Keys.CYCLE_DAY] = 1
        prefs[Keys.TODAY_COMPLETED_IDS] = emptySet()
      }
      val weak = prefs[Keys.WEAK_IDS].orEmpty().toMutableSet()
      weak.addAll(wrongIds)
      weak.removeAll(correctIds)
      prefs[Keys.WEAK_IDS] = weak
      updateStreakLocked(prefs, today, savedDate)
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

  /** Removes orphaned >48h expired News IDs from DataStore preferences without touching Exam CA progress. */
  suspend fun pruneDeletedNewsIds(activeNewsIds: Set<String>) {
    context.dataStore.edit { prefs ->
      fun filterSet(key: androidx.datastore.preferences.core.Preferences.Key<Set<String>>) {
        val cur = prefs[key].orEmpty()
        if (cur.isEmpty()) return
        val pruned = cur.filterTo(HashSet()) { id ->
          val isNewsId = id.startsWith("news-") || id.startsWith("live-")
          !isNewsId || id in activeNewsIds
        }
        if (pruned.size != cur.size) prefs[key] = pruned
      }
      filterSet(Keys.LEARNED_IDS)
      filterSet(Keys.BOOKMARKED_IDS)
      filterSet(Keys.FOLLOWED_IDS)
      filterSet(Keys.TODAY_COMPLETED_IDS)
      filterSet(Keys.WEAK_IDS)
    }
  }

  private fun updateStreakLocked(
    prefs: MutablePreferences,
    today: String,
    savedDate: String,
  ) {
    val activeDates = prefs[Keys.ACTIVE_DATE_KEYS].orEmpty().toMutableSet()
    activeDates.add(today)
    // Retain recent 21 days to keep preferences small
    prefs[Keys.ACTIVE_DATE_KEYS] = activeDates.sortedDescending().take(21).toSet()

    if (savedDate == today) return
    val currentStreak = (prefs[Keys.STREAK_DAYS] ?: 0).coerceAtLeast(0)
    val gap = if (savedDate.isEmpty()) 0 else daysBetween(savedDate, today)
    prefs[Keys.STREAK_DAYS] = when {
      savedDate.isEmpty() -> 1
      gap == 1 -> (currentStreak + 1).coerceAtLeast(1)
      gap > 1 -> 1
      else -> currentStreak.coerceAtLeast(1)
    }
    prefs[Keys.LAST_ACTIVE_DATE] = today
  }

  private fun daysBetween(olderKey: String, newerKey: String): Int {
    return runCatching {
      val utc = TimeZone.getTimeZone("UTC")
      val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
        isLenient = false
        timeZone = utc
      }
      val d1 = fmt.parse(olderKey) ?: return 0
      val d2 = fmt.parse(newerKey) ?: return 0
      val c1 = Calendar.getInstance(utc).apply {
        time = d1
        set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
      }
      val c2 = Calendar.getInstance(utc).apply {
        time = d2
        set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
      }
      ((c2.timeInMillis - c1.timeInMillis) / (24L * 60 * 60 * 1000)).toInt()
    }.getOrDefault(0)
  }

  private fun currentDateKey(): String =
    SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
}
