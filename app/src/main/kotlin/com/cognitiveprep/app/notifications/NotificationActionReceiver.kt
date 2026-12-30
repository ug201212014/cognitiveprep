package com.cognitiveprep.app.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationManagerCompat
import com.cognitiveprep.app.data.ContentRepository
import com.cognitiveprep.app.data.SettingsStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class NotificationActionReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent) {
    val pendingResult = goAsync()
    val conceptId = intent.getStringExtra(EXTRA_CONCEPT_ID).orEmpty()
    val notifId = intent.getIntExtra(EXTRA_NOTIF_ID, 0)
    val action = intent.action

    CoroutineScope(Dispatchers.IO).launch {
      try {
        val store = SettingsStore(context.applicationContext)
        val repo = ContentRepository(context.applicationContext)
        val settings = store.getCurrent()

        when (action) {
          ACTION_GOT_IT -> {
            if (conceptId.isNotBlank()) store.markConceptLearned(conceptId, forceAdd = true)
            NotificationManagerCompat.from(context).cancel(notifId)
          }
          ACTION_NEXT_CARD -> {
            val all = repo.loadAllApprovedConcepts()
            val batch = repo.buildDailyBatch(
              all, settings.activeSubject, settings.difficulty, settings.dailyGoal, settings.cycleDay
            )
            if (batch.isNotEmpty()) {
              val cursor = store.bumpNotificationCursor()
              val next = batch[cursor % batch.size]
              NotificationHelper.showFlashcardNotification(
                context = context.applicationContext,
                concept = next,
                language = settings.language,
                asQuestion = cursor % 3 == 2,
                notificationId = notifId,
              )
            }
          }
        }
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
