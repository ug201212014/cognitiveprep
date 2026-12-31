package com.cognitiveprep.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.cognitiveprep.app.MainActivity
import com.cognitiveprep.app.R
import com.cognitiveprep.app.data.ContentRepository
import com.cognitiveprep.app.data.SettingsStore
import com.cognitiveprep.app.model.AppLanguage
import com.cognitiveprep.app.notifications.NotificationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

class DailySparkWidget : AppWidgetProvider() {
  override fun onUpdate(
    context: Context,
    appWidgetManager: AppWidgetManager,
    appWidgetIds: IntArray,
  ) {
    val pending = goAsync()
    CoroutineScope(Dispatchers.IO).launch {
      try {
        withTimeoutOrNull(8_500L) {
          val store = SettingsStore(context.applicationContext)
        val repo = ContentRepository(context.applicationContext)
        val settings = store.getCurrent()
        val batch = repo.buildDailyBatch(
          allConcepts = repo.loadAllApprovedConcepts(),
          subject = settings.activeSubject,
          exam = settings.activeExam,
          difficulty = settings.difficulty,
          dailyGoal = settings.dailyGoal,
          cycleDay = settings.cycleDay,
        )
        val concept = batch.firstOrNull()
        val launchIntent = Intent(context, MainActivity::class.java).apply {
          flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
          if (concept != null) putExtra(NotificationHelper.EXTRA_CONCEPT_ID, concept.id)
        }
        val pi = PendingIntent.getActivity(
          context, 991, launchIntent,
          PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val isHindi = settings.language == AppLanguage.HINDI
        val streakText = if (isHindi) {
          "दिन ${settings.cycleDay}/4  •  ${settings.streakDays} दिन स्ट्रीक"
        } else {
          "Day ${settings.cycleDay}/4  •  ${settings.streakDays}d streak"
        }

        for (id in appWidgetIds) {
          val views = RemoteViews(context.packageName, R.layout.widget_daily_spark)
          views.setOnClickPendingIntent(R.id.widget_root, pi)
          views.setTextViewText(R.id.widget_streak, streakText)
          if (concept != null) {
            val term = when (settings.language) {
              AppLanguage.HINDI -> concept.termHi
              AppLanguage.ENGLISH -> concept.termEn
              AppLanguage.BOTH -> "${concept.termEn} (${concept.termHi})"
            }
            val hook = when (settings.language) {
              AppLanguage.HINDI -> concept.takeawayHi
              AppLanguage.ENGLISH -> concept.takeawayEn
              AppLanguage.BOTH -> "${concept.takeawayEn}\n${concept.takeawayHi}"
            }
            views.setTextViewText(R.id.widget_term, term)
            views.setTextViewText(R.id.widget_takeaway, hook)
          } else {
            views.setTextViewText(R.id.widget_term, "CognitivePrep")
            views.setTextViewText(R.id.widget_takeaway, if (isHindi) "दैनिक कार्ड देखने के लिए खोलें" else "Open app to load your daily card")
          }
          appWidgetManager.updateAppWidget(id, views)
        }
        }
      } catch (_: Throwable) {
        // Keep widget safe from uncaught exceptions during background update
      } finally {
        pending.finish()
      }
    }
  }

  companion object {
    fun requestRefresh(context: Context) {
      val manager = AppWidgetManager.getInstance(context)
      val component = ComponentName(context, DailySparkWidget::class.java)
      val ids = manager.getAppWidgetIds(component)
      if (ids.isEmpty()) return
      val intent = Intent(context, DailySparkWidget::class.java).apply {
        action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
        putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
      }
      context.sendBroadcast(intent)
    }
  }
}
