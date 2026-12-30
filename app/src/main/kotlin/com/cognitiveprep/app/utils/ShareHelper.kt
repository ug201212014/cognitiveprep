package com.cognitiveprep.app.utils

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import androidx.core.content.FileProvider
import com.cognitiveprep.app.model.AppLanguage
import com.cognitiveprep.app.model.Concept
import com.cognitiveprep.app.model.Difficulty
import com.cognitiveprep.app.model.Subject
import com.cognitiveprep.app.notifications.FlashcardRenderer
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object ShareHelper {
  suspend fun shareConceptCard(context: Context, concept: Concept, language: AppLanguage) {
    val isHindi = language == AppLanguage.HINDI
    val (bitmap, filename, caption) = withContext(Dispatchers.Default) {
      Triple(
        FlashcardRenderer.renderShareCard(concept, language),
        "cognitiveprep_${concept.id}.png",
        if (isHindi) "मैंने CognitivePrep पर '${concept.termHi}' सीखा! आज सीखें, कल बढ़ें।"
        else "Learned '${concept.termEn}' on CognitivePrep! Learn Smarter. Grow Faster.",
      )
    }
    shareBitmap(context, bitmap, filename, caption)
  }

  suspend fun shareQuizChallenge(
    context: Context,
    score: Int,
    total: Int,
    subject: Subject,
    difficulty: Difficulty,
    streakDays: Int,
    language: AppLanguage = AppLanguage.ENGLISH,
  ) {
    val isHindi = language == AppLanguage.HINDI
    val bitmap = withContext(Dispatchers.Default) {
      FlashcardRenderer.renderQuizScoreShareCard(score, total, subject, difficulty, streakDays, language)
    }
    val caption = if (isHindi) {
      "CognitivePrep पर ${subject.labelHi} क्विज़ में $score/$total स्कोर किया! क्या आप इसे तोड़ सकते हैं?"
    } else {
      "Scored $score/$total in ${subject.labelEn} on CognitivePrep! Can you beat me?"
    }
    shareBitmap(
      context = context,
      bitmap = bitmap,
      filename = "cognitiveprep_quiz_score.png",
      caption = caption,
    )
  }

  private suspend fun shareBitmap(context: Context, bitmap: Bitmap, filename: String, caption: String) {
    val uri = withContext(Dispatchers.IO) {
      val dir = File(context.cacheDir, "shared_cards").apply { mkdirs() }
      val outFile = File(dir, filename)
      try {
        FileOutputStream(outFile).use { stream ->
          bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
        }
      } finally {
        if (!bitmap.isRecycled) bitmap.recycle()
      }
      FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
    }
    withContext(Dispatchers.Main) {
      val shareIntent = Intent(Intent.ACTION_SEND).apply {
        type = "image/png"
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_TEXT, caption)
        clipData = ClipData.newRawUri("CognitivePrep Card", uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
      }
      val chooser = Intent.createChooser(shareIntent, "Share via CognitivePrep").apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
      }
      context.startActivity(chooser)
    }
  }
}
