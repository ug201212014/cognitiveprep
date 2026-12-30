package com.cognitiveprep.app.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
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
  const val EXTRA_CONCEPT_ID = "extra_concept_id"
  const val EXTRA_AS_QUESTION = "extra_as_question"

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
    notificationId: Int = (concept.id.hashCode() and 0x07FFFFFF).coerceAtLeast(100),
  ): Boolean {
    ensureChannel(context)
    if (!hasPermission(context)) return false

    // Bounded positive request code base prevents 32-bit Int overflow or PendingIntent collisions
    val safeNotifId = (notificationId and 0x07FFFFFF).coerceAtLeast(100)
    val baseReqCode = (safeNotifId % 10_000_000) * 10

    val bitmap = FlashcardRenderer.render(concept, language, asQuestion)
    val logoBitmap = loadLogoBitmap(context)
    val openIntent = Intent(context, MainActivity::class.java).apply {
      flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
      putExtra(EXTRA_CONCEPT_ID, concept.id)
      putExtra(EXTRA_AS_QUESTION, asQuestion)
    }
    val openPending = PendingIntent.getActivity(
      context, baseReqCode, openIntent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    val nextIntent = Intent(context, NotificationActionReceiver::class.java).apply {
      action = NotificationActionReceiver.ACTION_NEXT_CARD
      putExtra(NotificationActionReceiver.EXTRA_CONCEPT_ID, concept.id)
      putExtra(NotificationActionReceiver.EXTRA_NOTIF_ID, safeNotifId)
    }
    val nextPending = PendingIntent.getBroadcast(
      context, baseReqCode + 2, nextIntent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    val isHindi = language == AppLanguage.HINDI
    val isBoth = language == AppLanguage.BOTH
    val title = if (asQuestion) {
      when (language) {
        AppLanguage.HINDI -> "क्विक सवाल • ${concept.subjectEnum.labelHi}"
        AppLanguage.ENGLISH -> "Quick Quiz • ${concept.subjectEnum.labelEn}"
        AppLanguage.BOTH -> "Quick Quiz • ${concept.termEn} (${concept.termHi})"
      }
    } else {
      when (language) {
        AppLanguage.HINDI -> "${concept.termHi} • ${concept.subjectEnum.labelHi}"
        AppLanguage.ENGLISH -> "${concept.termEn} • ${concept.subjectEnum.labelEn}"
        AppLanguage.BOTH -> "${concept.termEn} (${concept.termHi})"
      }
    }

    val body = if (asQuestion) {
      if (isHindi) "विकल्प चुनने और उत्तर देखने के लिए टैप करें"
      else "Tap to flip card & try the mini-quiz"
    } else {
      when {
        isHindi -> "उदाहरण: ${concept.exampleHi}"
        isBoth -> "Example: ${concept.exampleEn}\nउदाहरण: ${concept.exampleHi}"
        else -> "Example: ${concept.exampleEn}"
      }
    }

    val summary = when {
      asQuestion && isHindi -> "मिनी-क्विज़ खोलें"
      asQuestion -> "Tap to try mini-quiz"
      isHindi -> concept.subjectEnum.labelHi
      else -> concept.subjectEnum.labelEn
    }

    val builder = NotificationCompat.Builder(context, CHANNEL_ID)
      .setSmallIcon(R.drawable.ic_stat_cognitiveprep)
      .setColor(android.graphics.Color.parseColor("#0B1B34"))
      .setContentTitle(title)
      .setContentText(body)
      .setLargeIcon(logoBitmap)
      .setStyle(
        NotificationCompat.BigPictureStyle()
          .bigPicture(bitmap)
          .bigLargeIcon(logoBitmap)
          .setSummaryText(summary),
      )
      .setContentIntent(openPending)
      .setAutoCancel(true)
      .setPriority(NotificationCompat.PRIORITY_DEFAULT)

    if (asQuestion) {
      val answerLabel = if (isHindi) "उत्तर दें →" else "Answer Now →"
      builder.addAction(0, answerLabel, openPending)
    } else {
      val gotItIntent = Intent(context, NotificationActionReceiver::class.java).apply {
        action = NotificationActionReceiver.ACTION_GOT_IT
        putExtra(NotificationActionReceiver.EXTRA_CONCEPT_ID, concept.id)
        putExtra(NotificationActionReceiver.EXTRA_NOTIF_ID, safeNotifId)
      }
      val gotItPending = PendingIntent.getBroadcast(
        context, baseReqCode + 1, gotItIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )
      val gotItLabel = if (isHindi) "समझ गया ✓" else "Got It ✓"
      builder.addAction(0, gotItLabel, gotItPending)
    }
    val nextLabel = if (isHindi) "अगला कार्ड →" else "Next Card →"
    builder.addAction(0, nextLabel, nextPending)

    return try {
      NotificationManagerCompat.from(context).notify(safeNotifId, builder.build())
      true
    } catch (_: SecurityException) {
      false
    }
  }

  fun showNewConceptsSyncedNotification(
    context: Context,
    addedCount: Int,
    language: AppLanguage,
  ) {
    if (addedCount <= 0 || !hasPermission(context)) return
    ensureChannel(context)
    val isHindi = language == AppLanguage.HINDI
    val openIntent = Intent(context, MainActivity::class.java).apply {
      flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
    }
    val openPending = PendingIntent.getActivity(
      context, 77010, openIntent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
    val title = if (isHindi) "$addedCount नए कॉन्सेप्ट तैयार हैं ✨" else "$addedCount Fresh Concepts Added ✨"
    val body = if (isHindi) "आज के कार्ड्स में नया अपडेट जुड़ गया है — देखने के लिए टैप करें।"
    else "Your daily study feed just updated with new beginner-friendly cards."

    val logoBitmap = loadLogoBitmap(context)
    val notification = NotificationCompat.Builder(context, CHANNEL_ID)
      .setSmallIcon(R.drawable.ic_stat_cognitiveprep)
      .setColor(android.graphics.Color.parseColor("#0B1B34"))
      .setLargeIcon(logoBitmap)
      .setContentTitle(title)
      .setContentText(body)
      .setContentIntent(openPending)
      .setAutoCancel(true)
      .setPriority(NotificationCompat.PRIORITY_LOW)
      .build()

    try {
      NotificationManagerCompat.from(context).notify(7701, notification)
    } catch (_: SecurityException) {
      // Ignored cleanly
    }
  }

  private fun loadLogoBitmap(context: Context): Bitmap? = runCatching {
    val raw = BitmapFactory.decodeResource(context.resources, R.drawable.ic_launcher_art) ?: return null
    Bitmap.createScaledBitmap(raw, 128, 128, true)
  }.getOrNull()
}
