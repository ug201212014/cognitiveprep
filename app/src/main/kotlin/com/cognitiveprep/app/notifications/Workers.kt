package com.cognitiveprep.app.notifications

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.cognitiveprep.app.data.ContentRepository
import com.cognitiveprep.app.data.SettingsStore
import java.util.Calendar
import java.util.concurrent.TimeUnit

class FlashcardWorker(
  context: Context,
  params: WorkerParameters,
) : CoroutineWorker(context, params) {

  override suspend fun doWork(): Result {
    val store = SettingsStore(applicationContext)
    val repo = ContentRepository(applicationContext)
    val settings = store.getCurrent()

    if (!settings.notificationsEnabled) return Result.success()

    // Respect quiet hours so user is not disturbed at night
    val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    if (hour < settings.quietEndHour || hour >= settings.quietStartHour) {
      return Result.success()
    }

    val all = repo.loadAllApprovedConcepts()
    val batch = repo.buildDailyBatch(
      allConcepts = all,
      subject = settings.activeSubject,
      difficulty = settings.difficulty,
      dailyGoal = settings.dailyGoal,
      cycleDay = settings.cycleDay,
    )
    if (batch.isEmpty()) return Result.success()

    val cursor = store.bumpNotificationCursor()
    val concept = batch[cursor % batch.size]
    val asQuestion = cursor % 3 == 2 // Every 3rd card is a quick revision question

    NotificationHelper.showFlashcardNotification(
      context = applicationContext,
      concept = concept,
      language = settings.language,
      asQuestion = asQuestion,
    )
    return Result.success()
  }
}

class DailySyncWorker(
  context: Context,
  params: WorkerParameters,
) : CoroutineWorker(context, params) {

  override suspend fun doWork(): Result {
    val store = SettingsStore(applicationContext)
    val repo = ContentRepository(applicationContext)
    val settings = store.getCurrent()

    if (settings.remoteFeedUrl.isBlank()) return Result.success()

    val result = repo.syncFromRemote(settings.remoteFeedUrl)
    result
      .onSuccess { added ->
        store.setSyncStatus("Auto-synced • +$added verified concepts")
      }
      .onFailure { err ->
        store.setSyncStatus("Sync failed: ${err.message ?: "Network error"}")
      }
    return Result.success()
  }
}

object Scheduler {
  private const val CARD_WORK_NAME = "cognitiveprep_flashcard_periodic"
  private const val SYNC_WORK_NAME = "cognitiveprep_daily_ai_sync"

  fun syncSchedules(context: Context, enabled: Boolean, intervalHours: Int) {
    val wm = WorkManager.getInstance(context)
    if (!enabled) {
      wm.cancelUniqueWork(CARD_WORK_NAME)
    } else {
      val interval = intervalHours.coerceIn(1, 6).toLong()
      val request = PeriodicWorkRequestBuilder<FlashcardWorker>(interval, TimeUnit.HOURS)
        .setInitialDelay(interval, TimeUnit.HOURS)
        .build()
      wm.enqueueUniquePeriodicWork(
        CARD_WORK_NAME,
        ExistingPeriodicWorkPolicy.UPDATE,
        request,
      )
    }

    val syncConstraints = Constraints.Builder()
      .setRequiredNetworkType(NetworkType.CONNECTED)
      .build()
    val syncRequest = PeriodicWorkRequestBuilder<DailySyncWorker>(24, TimeUnit.HOURS)
      .setConstraints(syncConstraints)
      .build()
    wm.enqueueUniquePeriodicWork(
      SYNC_WORK_NAME,
      ExistingPeriodicWorkPolicy.KEEP,
      syncRequest,
    )
  }
}
