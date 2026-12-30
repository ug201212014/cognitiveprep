package com.cognitiveprep.app

import android.app.Application
import com.cognitiveprep.app.data.SettingsStore
import com.cognitiveprep.app.notifications.NotificationHelper
import com.cognitiveprep.app.notifications.Scheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class CognitivePrepApp : Application() {
  private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

  override fun onCreate() {
    super.onCreate()
    NotificationHelper.ensureChannel(this)
    appScope.launch {
      val settings = SettingsStore(this@CognitivePrepApp).getCurrent()
      if (!settings.onboardingDone) return@launch
      // Use KEEP on cold start so opening the app never resets the periodic notification timer
      Scheduler.syncSchedules(
        context = this@CognitivePrepApp,
        enabled = settings.notificationsEnabled,
        intervalHours = settings.notificationIntervalHours,
        replaceExisting = false,
      )
    }
  }
}
