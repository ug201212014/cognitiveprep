package com.cognitiveprep.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.cognitiveprep.app.MainActivity
import com.cognitiveprep.app.R
import com.cognitiveprep.app.data.ContentRepository
import com.cognitiveprep.app.data.SettingsStore
import com.cognitiveprep.app.model.AppLanguage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class DailySparkWidget : AppWidgetProvider() {
  override fun onUpdate(
    context: Context,
    appWidgetManager: AppWidgetManager,
    appWidgetIds: IntArray,
  ) {
    val pending = goAsync()
    CoroutineScope(Dispatchers.IO).launch {
      try {
        val store = SettingsStore(context.applicationContext)
        val repo = ContentRepository(context.applicationContext)
        val settings = store.getCurrent()
        val batch = repo.buildDailyBatch(
          repo.loadAllApprovedConcepts(),
          settings.activeSubject,
          settings.difficulty,
          settings.dailyGoal,
          settings.cycleDay,
        )
        val concept = batch.firstOrNull()
        val launchIntent = Intent(context, MainActivity::class.java)
        val pi = PendingIntent.getActivity(
          context, 991, launchIntent,
          PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        for (id in appWidgetIds) {
          val views = RemoteViews(context.packageName, R.layout.widget_daily_spark)
          views.setOnClickPendingIntent(R.id.widget_root, pi)
          views.setTextViewText(R.id.widget_streak, "Day ${settings.cycleDay}/4  •  ${settings.streakDays}d")
          if (concept != null) {
            val term = if (settings.language == AppLanguage.HINDI) concept.termHi else concept.termEn
            val hook = if (settings.language == AppLanguage.HINDI) concept.takeawayHi else concept.takeawayEn
            views.setTextViewText(R.id.widget_term, term)
            views.setTextViewText(R.id.widget_takeaway, hook)
          }
          appWidgetManager.updateAppWidget(id, views)
        }
      } finally {
        pending.finish()
      }
    }
  }
}
