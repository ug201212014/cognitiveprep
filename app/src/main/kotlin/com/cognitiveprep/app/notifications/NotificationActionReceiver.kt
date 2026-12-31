package com.cognitiveprep.app.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationManagerCompat
import com.cognitiveprep.app.data.ContentRepository
import com.cognitiveprep.app.data.SettingsStore
import com.cognitiveprep.app.widget.DailySparkWidget
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

class NotificationActionReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent) {
    val pendingResult = goAsync()
    val conceptId = intent.getStringExtra(EXTRA_CONCEPT_ID).orEmpty()
    val notifId = intent.getIntExtra(EXTRA_NOTIF_ID, 0)
    val action = intent.action

    CoroutineScope(Dispatchers.IO).launch {
      try {
        withTimeoutOrNull(8_500L) {
          val store = SettingsStore(context.applicationContext)
          val repo = ContentRepository(context.applicationContext)
          val settings = store.getCurrent()

          when (action) {
            ACTION_GOT_IT -> {
              if (conceptId.isNotBlank()) store.markConceptLearned(conceptId, forceAdd = true)
              NotificationManagerCompat.from(context).cancel(notifId)
              DailySparkWidget.requestRefresh(context.applicationContext)
            }
            ACTION_NEXT_CARD -> {
              val all = repo.loadAllApprovedConcepts()
              val batch = repo.buildDailyBatch(
                allConcepts = all,
                subject = settings.activeSubject,
                exam = settings.activeExam,
                difficulty = settings.difficulty,
                dailyGoal = settings.dailyGoal,
                cycleDay = settings.cycleDay,
              )
              if (batch.isNotEmpty()) {
                val cursor = store.bumpNotificationCursor()
                val idx = (cursor and Int.MAX_VALUE) % batch.size
                val next = batch[idx]
                NotificationHelper.showFlashcardNotification(
                  context = context.applicationContext,
                  concept = next,
                  language = settings.language,
                  asQuestion = if (settings.activeSubject == com.cognitiveprep.app.model.Subject.NEWS) false else (cursor and Int.MAX_VALUE) % 3 == 2,
                  notificationId = notifId,
                  preserveNotificationId = notifId >= 100,
                )
              }
            }
          }
        }
      } catch (_: Throwable) {
        // Prevent uncaught exceptions inside goAsync() broadcast receiver from crashing process
      } finally {
        pendingResult.finish()
      }
    }
  }

  companion object {
    const val ACTION_GOT_IT = "com.cognitiveprep.app.ACTION_GOT_IT"
    const val ACTION_NEXT_CARD = "com.cognitiveprep.app.ACTION_NEXT_CARD"
    const val EXTRA_CONCEPT_ID = "extra_concept_id"
    const val EXTRA_NOTIF_ID = "extra_notif_id"
  }
}
