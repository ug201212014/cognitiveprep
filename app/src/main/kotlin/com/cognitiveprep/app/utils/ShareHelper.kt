package com.cognitiveprep.app.utils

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

object ShareHelper {
  fun shareConceptCard(context: Context, concept: Concept, language: AppLanguage) {
    val bitmap = FlashcardRenderer.renderShareCard(concept, language)
    shareBitmap(
      context = context,
      bitmap = bitmap,
      filename = "cognitiveprep_${concept.id}.png",
      caption = "Learned '${concept.termEn}' on CognitivePrep! Learn Smarter. Grow Faster.",
    )
  }

  fun shareQuizChallenge(
    context: Context,
    score: Int,
    total: Int,
    subject: Subject,
    difficulty: Difficulty,
    streakDays: Int,
  ) {
    val bitmap = FlashcardRenderer.renderQuizScoreShareCard(score, total, subject, difficulty, streakDays)
    shareBitmap(
      context = context,
      bitmap = bitmap,
      filename = "cognitiveprep_quiz_score.png",
      caption = "Scored $score/$total in ${subject.labelEn} on CognitivePrep! Can you beat me?",
    )
  }

  private fun shareBitmap(context: Context, bitmap: Bitmap, filename: String, caption: String) {
    val dir = File(context.cacheDir, "shared_cards").apply { mkdirs() }
    val outFile = File(dir, filename)
    FileOutputStream(outFile).use { stream ->
      bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
    }
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
    val shareIntent = Intent(Intent.ACTION_SEND).apply {
      type = "image/png"
      putExtra(Intent.EXTRA_STREAM, uri)
      putExtra(Intent.EXTRA_TEXT, caption)
      addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(shareIntent, "Share via CognitivePrep"))
  }
}
