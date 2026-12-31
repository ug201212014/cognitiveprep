package com.cognitiveprep.app.notifications

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.cognitiveprep.app.data.ContentRepository
import com.cognitiveprep.app.data.SettingsStore
import com.cognitiveprep.app.widget.DailySparkWidget
import java.util.Calendar
import java.util.concurrent.CancellationException
import java.util.concurrent.TimeUnit

class FlashcardWorker(
  context: Context,
  params: WorkerParameters,
) : CoroutineWorker(context, params) {

  override suspend fun doWork(): Result {
    return try {
      val store = SettingsStore(applicationContext)
      val repo = ContentRepository(applicationContext)
      val settings = store.getCurrent()

      if (!settings.notificationsEnabled || !settings.onboardingDone) return Result.success()

      // Respect quiet hours, scheduling a catch-up delivery right when quiet hours end
      val now = Calendar.getInstance()
      val hour = now.get(Calendar.HOUR_OF_DAY)
      if (hour < settings.quietEndHour || hour >= settings.quietStartHour) {
        val nextWake = (now.clone() as Calendar).apply {
          if (hour >= settings.quietStartHour) add(Calendar.DAY_OF_YEAR, 1)
          set(Calendar.HOUR_OF_DAY, settings.quietEndHour)
          set(Calendar.MINUTE, 5)
          set(Calendar.SECOND, 0)
        }
        val delayMs = (nextWake.timeInMillis - now.timeInMillis).coerceAtLeast(60_000L)
        val catchup = OneTimeWorkRequestBuilder<FlashcardWorker>()
          .setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
          .build()
        WorkManager.getInstance(applicationContext).enqueueUniqueWork(
          "cognitiveprep_quiet_catchup",
          ExistingWorkPolicy.REPLACE,
          catchup,
        )
        return Result.success()
      }

      val all = repo.loadAllApprovedConcepts()
      val batch = repo.buildDailyBatch(
        allConcepts = all,
        subject = settings.activeSubject,
        exam = settings.activeExam,
        difficulty = settings.difficulty,
        dailyGoal = settings.dailyGoal,
        cycleDay = settings.cycleDay,
      )
      if (batch.isEmpty()) return Result.success()

      val prioritized = (
        batch.filter { it.id in settings.weakIds } +
          batch.filter { it.id !in settings.learnedIds } +
          batch
        ).distinctBy { it.id }

      val cursor = store.bumpNotificationCursor() and Int.MAX_VALUE
      val concept = prioritized[cursor % prioritized.size]
      // Live News stays strictly quiz-free even in periodic alerts
      val asQuestion = if (settings.activeSubject == com.cognitiveprep.app.model.Subject.NEWS) false else cursor % 3 == 2

      NotificationHelper.showFlashcardNotification(
        context = applicationContext,
        concept = concept,
        language = settings.language,
        asQuestion = asQuestion,
      )
      Result.success()
    } catch (ce: CancellationException) {
      throw ce
    } catch (_: Exception) {
      if (runAttemptCount < 3) Result.retry() else Result.failure()
    }
  }
}

class DailySyncWorker(
  context: Context,
  params: WorkerParameters,
) : CoroutineWorker(context, params) {

  override suspend fun doWork(): Result {
    return try {
      val store = SettingsStore(applicationContext)
      val repo = ContentRepository(applicationContext)
      val settings = store.getCurrent()

      if (settings.remoteFeedUrl.isBlank()) return Result.success()

      val result = repo.syncFromRemote(settings.remoteFeedUrl)
      repo.syncLiveOfficialNews()
      result.fold(
        onSuccess = { added ->
          DailySparkWidget.requestRefresh(applicationContext)
          if (added > 0 && settings.notificationsEnabled && settings.onboardingDone) {
            NotificationHelper.showNewConceptsSyncedNotification(
              context = applicationContext,
              addedCount = added,
              language = settings.language,
            )
          }
          Result.success()
        },
        onFailure = {
          if (runAttemptCount < 3) Result.retry() else Result.success()
        },
      )
    } catch (ce: CancellationException) {
      throw ce
    } catch (_: Exception) {
      if (runAttemptCount < 3) Result.retry() else Result.failure()
    }
  }
}

object Scheduler {
  private const val CARD_WORK_NAME = "cognitiveprep_flashcard_periodic"
  private const val SYNC_WORK_NAME = "cognitiveprep_daily_ai_sync"

  fun syncSchedules(
    context: Context,
    enabled: Boolean,
    intervalHours: Int,
    replaceExisting: Boolean = true,
  ) {
    val wm = WorkManager.getInstance(context)
    val cardPolicy = if (replaceExisting) ExistingPeriodicWorkPolicy.UPDATE else ExistingPeriodicWorkPolicy.KEEP
    if (!enabled) {
      wm.cancelUniqueWork(CARD_WORK_NAME)
    } else {
      val interval = intervalHours.coerceIn(1, 6).toLong()
      val request = PeriodicWorkRequestBuilder<FlashcardWorker>(interval, TimeUnit.HOURS)
        .setInitialDelay(interval, TimeUnit.HOURS)
        .build()
      wm.enqueueUniquePeriodicWork(
        CARD_WORK_NAME,
        cardPolicy,
        request,
      )
    }

    val syncConstraints = Constraints.Builder()
      .setRequiredNetworkType(NetworkType.CONNECTED)
      .build()
    val syncRequest = PeriodicWorkRequestBuilder<DailySyncWorker>(1, TimeUnit.HOURS)
      .setConstraints(syncConstraints)
      .build()
    wm.enqueueUniquePeriodicWork(
      SYNC_WORK_NAME,
      ExistingPeriodicWorkPolicy.KEEP,
      syncRequest,
    )
  }
}
