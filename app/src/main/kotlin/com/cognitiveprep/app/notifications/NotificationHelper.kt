package com.cognitiveprep.app.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.cognitiveprep.app.MainActivity
import com.cognitiveprep.app.R
import com.cognitiveprep.app.model.AppLanguage
import com.cognitiveprep.app.model.Concept

object NotificationHelper {

  const val CHANNEL_ID = "cognitiveprep_cards"
  private const val CHANNEL_NAME = "Daily Concept Cards"

  fun ensureChannel(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
      val channel = NotificationChannel(
        CHANNEL_ID,
        CHANNEL_NAME,
        NotificationManager.IMPORTANCE_DEFAULT,
      ).apply {
        description = "CognitivePrep visual flashcards & quick revision quiz alerts."
      }
      manager.createNotificationChannel(channel)
    }
  }

  fun hasPermission(context: Context): Boolean =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
        PackageManager.PERMISSION_GRANTED
    } else true

  fun showFlashcardNotification(
    context: Context,
    concept: Concept,
    language: AppLanguage,
    asQuestion: Boolean = false,
    notificationId: Int = concept.id.hashCode(),
  ): Boolean {
    ensureChannel(context)
    if (!hasPermission(context)) return false

    val bitmap = FlashcardRenderer.render(concept, language, asQuestion)
    val openIntent = Intent(context, MainActivity::class.java).apply {
      flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
    }
    val openPending = PendingIntent.getActivity(
      context, notificationId, openIntent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    val gotItIntent = Intent(context, NotificationActionReceiver::class.java).apply {
      action = NotificationActionReceiver.ACTION_GOT_IT
      putExtra(NotificationActionReceiver.EXTRA_CONCEPT_ID, concept.id)
      putExtra(NotificationActionReceiver.EXTRA_NOTIF_ID, notificationId)
    }
    val gotItPending = PendingIntent.getBroadcast(
      context, notificationId * 10 + 1, gotItIntent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    val nextIntent = Intent(context, NotificationActionReceiver::class.java).apply {
      action = NotificationActionReceiver.ACTION_NEXT_CARD
      putExtra(NotificationActionReceiver.EXTRA_CONCEPT_ID, concept.id)
      putExtra(NotificationActionReceiver.EXTRA_NOTIF_ID, notificationId)
    }
    val nextPending = PendingIntent.getBroadcast(
      context, notificationId * 10 + 2, nextIntent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    val title = if (asQuestion) {
      if (language == AppLanguage.HINDI) "क्विक सवाल • ${concept.subjectEnum.labelHi}"
      else "Quick Quiz • ${concept.subjectEnum.labelEn}"
    } else {
      when (language) {
        AppLanguage.HINDI -> "${concept.termHi} • ${concept.subjectEnum.labelHi}"
        AppLanguage.ENGLISH -> "${concept.termEn} • ${concept.subjectEnum.labelEn}"
        AppLanguage.BOTH -> "${concept.termEn} (${concept.termHi})"
      }
    }

    val body = if (asQuestion) {
      if (language == AppLanguage.HINDI) concept.quiz.questionHi else concept.quiz.questionEn
    } else {
      if (language == AppLanguage.HINDI) concept.definitionHi else concept.definitionEn
    }

    val notification = NotificationCompat.Builder(context, CHANNEL_ID)
      .setSmallIcon(R.drawable.ic_stat_cognitiveprep)
      .setColor(android.graphics.Color.parseColor("#2A8B98"))
      .setContentTitle(title)
      .setContentText(body)
      .setLargeIcon(bitmap)
      .setStyle(
        NotificationCompat.BigPictureStyle()
          .bigPicture(bitmap)
          .bigLargeIcon(null as android.graphics.Bitmap?)
          .setSummaryText(if (asQuestion) "Tap to answer" else concept.takeawayEn),
      )
      .setContentIntent(openPending)
      .addAction(0, "Got It ✓", gotItPending)
      .addAction(0, "Next Card →", nextPending)
      .setAutoCancel(true)
      .setPriority(NotificationCompat.PRIORITY_DEFAULT)
      .build()

    NotificationManagerCompat.from(context).notify(notificationId, notification)
    return true
  }
}
