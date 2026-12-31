package com.cognitiveprep.app.notifications

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils
import com.cognitiveprep.app.model.AppLanguage
import com.cognitiveprep.app.model.Concept
import com.cognitiveprep.app.model.Difficulty
import com.cognitiveprep.app.model.Subject

object FlashcardRenderer {

  private const val NOTIF_W = 1080
  private const val NOTIF_H = 540 // Exact native 2:1 Android BigPictureStyle ratio (zero crop!)

  private const val SHARE_W = 1080
  private const val SHARE_H = 1350

  /**
   * Brilliant-style bold poster card for Android notifications:
   * oversized editorial serif headline + sleek visual motif + 1 sharp takeaway.
   * Zero redundant tiny paragraph text!
   */
  fun render(
    concept: Concept,
    language: AppLanguage,
    asQuestion: Boolean = false,
  ): Bitmap {
    val bitmap = Bitmap.createBitmap(NOTIF_W, NOTIF_H, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val (startColor, endColor, accentColor) = paletteFor(concept.subjectEnum)

    drawBackground(canvas, NOTIF_W, NOTIF_H, startColor, endColor)
    drawSubjectMotif(canvas, concept.subjectEnum, NOTIF_W, NOTIF_H)

    // Top row: concise pill + CognitivePrep lockup
    val isHindi = language == AppLanguage.HINDI
    val examOrSubjEn = concept.examEnum?.shortTag ?: concept.subjectEnum.shortTag
    val examOrSubjHi = concept.examEnum?.labelHi ?: concept.subjectEnum.shortTagHi
    val badgeText = if (isHindi) {
      "$examOrSubjHi  •  ${concept.dateLabel.ifBlank { concept.difficultyEnum.labelHi }}"
    } else {
      "$examOrSubjEn  •  ${concept.dateLabel.ifBlank { concept.difficultyEnum.labelEn.uppercase() }}"
    }
    val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(48, 255, 255, 255) }
    val badgeTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.WHITE
      textSize = 20f
      letterSpacing = 0.08f
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    val bw = badgeTextPaint.measureText(badgeText) + 42f
    canvas.drawRoundRect(RectF(62f, 44f, 62f + bw, 88f), 22f, 22f, badgePaint)
    canvas.drawText(badgeText, 83f, 73f, badgeTextPaint)
    drawMiniBrand(canvas, NOTIF_W - 280f, 44f, if (asQuestion) (if (isHindi) "क्विक क्विज़" else "QUICK QUIZ") else "COGNITIVEPREP")

    if (asQuestion) {
      val qPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 42f
        typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
      }
      val question = if (isHindi) concept.quiz.questionHi else concept.quiz.questionEn
      drawTextBlock(canvas, question, 66f, 152f, NOTIF_W - 240, qPaint, maxLines = 4)

      val ctaPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#E0AF48")
        textSize = 25f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
      }
      val cta = if (isHindi) "जवाब देने और व्याख्या देखने के लिए टैप करें →"
      else "Tap to answer & see bilingual explanation →"
      canvas.drawText(cta, 66f, NOTIF_H - 58f, ctaPaint)
    } else {
      // Bold oversized editorial serif headline!
      val serifPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = if (language == AppLanguage.HINDI) 70f else 82f
        typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
      }
      val mainTerm = if (language == AppLanguage.HINDI) concept.termHi else concept.termEn
      val afterTitle = drawTextBlock(canvas, mainTerm, 66f, 146f, NOTIF_W - 240, serifPaint, maxLines = 2)

      var y = afterTitle + 6f
      if (language == AppLanguage.BOTH) {
        val hiSubPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
          color = accentColor
          textSize = 42f
          typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        y = drawTextBlock(canvas, concept.termHi, 68f, y, NOTIF_W - 240, hiSubPaint, maxLines = 1) + 22f
      } else {
        y += 18f
      }

      // Gold accent rule
      val rulePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#E0AF48")
        strokeWidth = 5f
        strokeCap = Paint.Cap.ROUND
      }
      canvas.drawLine(68f, y, 168f, y, rulePaint)

      // One crisp takeaway line (no dense mini paragraph!)
      val hookPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(242, 241, 245, 249)
        textSize = 31f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
      }
      val hook = if (language == AppLanguage.HINDI) concept.takeawayHi else concept.takeawayEn
      drawTextBlock(canvas, hook, 68f, y + 26f, NOTIF_W - 220, hookPaint, maxLines = 2)
    }

    return bitmap
  }

  /**
   * 4:5 (1080x1350) branded share card for Instagram Story / WhatsApp Status
   */
  fun renderShareCard(concept: Concept, language: AppLanguage): Bitmap {
    val bitmap = Bitmap.createBitmap(SHARE_W, SHARE_H, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val (startColor, endColor, accentColor) = paletteFor(concept.subjectEnum)

    drawBackground(canvas, SHARE_W, SHARE_H, startColor, endColor)
    drawBrainIcon(canvas, 68f, 64f, 68f)
    drawWordmarkHeader(canvas, 152f, 100f)

    val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(52, 78, 181, 192) }
    val pillText = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.WHITE
      textSize = 23f
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    val subjLabel = if (language == AppLanguage.HINDI) {
      "${concept.subjectEnum.shortTagHi}  •  ${concept.difficultyEnum.labelHi}"
    } else {
      "${concept.subjectEnum.shortTag}  •  ${concept.difficultyEnum.labelEn.uppercase()}"
    }
    canvas.drawRoundRect(RectF(68f, 178f, 68f + pillText.measureText(subjLabel) + 46f, 232f), 27f, 27f, pillPaint)
    canvas.drawText(subjLabel, 91f, 213f, pillText)

    val dayText = if (language == AppLanguage.HINDI) "दैनिक कार्ड" else "DAILY SPARK"
    val vPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#2A8B98") }
    val vw = pillText.measureText(dayText) + 42f
    canvas.drawRoundRect(RectF(SHARE_W - 68f - vw, 178f, SHARE_W - 68f, 232f), 27f, 27f, vPaint)
    canvas.drawText(dayText, SHARE_W - 68f - vw + 21f, 213f, pillText)

    val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(248, 255, 255, 255) }
    canvas.drawRoundRect(RectF(60f, 272f, SHARE_W - 60f, SHARE_H - 180f), 42f, 42f, cardPaint)
    val stripPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accentColor }
    canvas.drawRoundRect(RectF(60f, 272f, SHARE_W - 60f, 288f), 8f, 8f, stripPaint)

    val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#0B1B34")
      textSize = 64f
      typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
    }
    val subTitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#2A8B98")
      textSize = 38f
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#1E293B")
      textSize = 33f
    }
    val bodyHiPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#475569")
      textSize = 30f
    }

    var y = drawTextBlock(canvas, if (language == AppLanguage.HINDI) concept.termHi else concept.termEn, 110f, 340f, SHARE_W - 220, titlePaint, maxLines = 2) + 8f
    if (language == AppLanguage.BOTH) {
      y = drawTextBlock(canvas, concept.termHi, 110f, y, SHARE_W - 220, subTitlePaint, maxLines = 1) + 26f
    } else y += 18f

    if (language != AppLanguage.HINDI) {
      y = drawTextBlock(canvas, concept.definitionEn, 110f, y, SHARE_W - 220, bodyPaint, maxLines = 5) + 18f
    }
    if (language != AppLanguage.ENGLISH) {
      y = drawTextBlock(canvas, concept.definitionHi, 110f, y, SHARE_W - 220, bodyHiPaint, maxLines = 5) + 26f
    }

    val exTop = y.coerceAtMost(845f)
    canvas.drawRoundRect(RectF(104f, exTop, SHARE_W - 104f, exTop + 204f), 24f, 24f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#F1F5F9") })
    canvas.drawText(
      if (language == AppLanguage.HINDI) "आसान उदाहरण" else "REAL-LIFE EXAMPLE",
      132f, exTop + 44f,
      TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#2A8B98")
        textSize = 21f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
      },
    )
    drawTextBlock(
      canvas,
      if (language == AppLanguage.HINDI) concept.exampleHi else concept.exampleEn,
      132f, exTop + 64f, SHARE_W - 264,
      TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#0F172A"); textSize = 26f },
      maxLines = 4,
    )

    val tkTop = SHARE_H - 300f
    canvas.drawRoundRect(RectF(104f, tkTop, SHARE_W - 104f, tkTop + 86f), 20f, 20f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FEF3C7") })
    drawTextBlock(
      canvas,
      if (language == AppLanguage.HINDI) concept.takeawayHi else concept.takeawayEn,
      130f, tkTop + 26f, SHARE_W - 260,
      TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#92400E")
        textSize = 25f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
      },
      maxLines = 1,
    )

    val footPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.argb(225, 255, 255, 255)
      textSize = 25f
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    val foot = "Follow @cognitiveprep  •  Learn Smarter. Grow Faster."
    canvas.drawText(foot, (SHARE_W - footPaint.measureText(foot)) / 2f, SHARE_H - 94f, footPaint)
    return bitmap
  }

  /**
   * "Beat My Score" viral Instagram/Facebook Story challenge card after completing a 4-Day Quiz!
   */
  fun renderQuizScoreShareCard(
    score: Int,
    total: Int,
    subject: Subject,
    difficulty: Difficulty,
    streakDays: Int,
    language: AppLanguage = AppLanguage.ENGLISH,
  ): Bitmap {
    val bitmap = Bitmap.createBitmap(SHARE_W, SHARE_H, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val (startColor, endColor, _) = paletteFor(subject)
    drawBackground(canvas, SHARE_W, SHARE_H, startColor, endColor)
    drawSubjectMotif(canvas, subject, SHARE_W, SHARE_H)

    drawBrainIcon(canvas, (SHARE_W - 130f) / 2f, 150f, 130f)
    val cogW = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#4EB5C0"); textSize = 52f
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    val prepW = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#E0AF48"); textSize = 52f
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    val totalTitleW = cogW.measureText("COGNITIVE") + prepW.measureText("PREP") + 8f
    val tx = (SHARE_W - totalTitleW) / 2f
    canvas.drawText("COGNITIVE", tx, 344f, cogW)
    canvas.drawText("PREP", tx + cogW.measureText("COGNITIVE") + 8f, 344f, prepW)

    val pct = if (total == 0) 0 else (score * 100) / total
    val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.argb(48, 255, 255, 255)
      style = Paint.Style.STROKE
      strokeWidth = 34f
    }
    val arcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#4EB5C0")
      style = Paint.Style.STROKE
      strokeWidth = 34f
      strokeCap = Paint.Cap.ROUND
    }
    val cx = SHARE_W / 2f
    val cy = 620f
    val oval = RectF(cx - 190f, cy - 190f, cx + 190f, cy + 190f)
    canvas.drawOval(oval, ringPaint)
    canvas.drawArc(oval, -90f, 360f * (pct / 100f), false, arcPaint)

    val bigScore = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.WHITE
      textSize = 116f
      typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
    }
    val scoreTxt = "$score/$total"
    canvas.drawText(scoreTxt, cx - bigScore.measureText(scoreTxt) / 2f, cy + 36f, bigScore)

    val isHindi = language == AppLanguage.HINDI
    val pctPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#E0AF48")
      textSize = 36f
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    val pctTxt = if (isHindi) "$pct% दक्षता" else "$pct% MASTERY"
    canvas.drawText(pctTxt, cx - pctPaint.measureText(pctTxt) / 2f, cy + 92f, pctPaint)

    val challengePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.WHITE
      textSize = 54f
      typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
    }
    val c1 = if (isHindi) "क्या आप मेरा स्कोर तोड़ सकते हैं?" else "Can you beat my score?"
    canvas.drawText(c1, cx - challengePaint.measureText(c1) / 2f, 940f, challengePaint)

    val metaPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.argb(220, 226, 232, 240)
      textSize = 32f
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    val meta = if (isHindi) {
      "${subject.labelHi}  •  ${difficulty.labelHi}  •  ${streakDays} दिन स्ट्रीक"
    } else {
      "${subject.labelEn}  •  ${difficulty.labelEn}  •  ${streakDays}d Streak"
    }
    canvas.drawText(meta, cx - metaPaint.measureText(meta) / 2f, 1008f, metaPaint)

    val footPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#E0AF48")
      textSize = 28f
      letterSpacing = 0.08f
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    val f = "LEARN TODAY  |  CRACK TOMORROW"
    canvas.drawText(f, cx - footPaint.measureText(f) / 2f, 1210f, footPaint)
    val h = "@cognitiveprep"
    val hPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.argb(200, 255, 255, 255)
      textSize = 26f
    }
    canvas.drawText(h, cx - hPaint.measureText(h) / 2f, 1260f, hPaint)
    return bitmap
  }

  private fun paletteFor(subject: Subject): Triple<Int, Int, Int> = when (subject) {
    Subject.NEWS -> Triple(Color.parseColor("#09162E"), Color.parseColor("#0F766E"), Color.parseColor("#4EB5C0"))
    Subject.CURRENT_AFFAIRS -> Triple(Color.parseColor("#0B1B34"), Color.parseColor("#C2410C"), Color.parseColor("#F59E0B"))
    Subject.POLITICAL_SCIENCE -> Triple(Color.parseColor("#09162E"), Color.parseColor("#1D4ED8"), Color.parseColor("#E0AF48"))
    Subject.GEOGRAPHY -> Triple(Color.parseColor("#09162E"), Color.parseColor("#2A8B98"), Color.parseColor("#F2C86A"))
    Subject.SOCIOLOGY -> Triple(Color.parseColor("#0B1B34"), Color.parseColor("#5B21B6"), Color.parseColor("#F59E0B"))
  }

  private fun drawBackground(canvas: Canvas, w: Int, h: Int, start: Int, end: Int) {
    canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), Paint(Paint.ANTI_ALIAS_FLAG).apply {
      shader = LinearGradient(0f, 0f, w.toFloat(), h.toFloat(), start, end, Shader.TileMode.CLAMP)
    })
    canvas.drawCircle(w - 80f, 80f, w * 0.25f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(24, 78, 181, 192) })
    canvas.drawCircle(60f, h - 40f, w * 0.18f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(22, 224, 175, 72) })
  }

  private fun drawSubjectMotif(canvas: Canvas, subject: Subject, w: Int, h: Int) {
    val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.argb(38, 255, 255, 255)
      style = Paint.Style.STROKE
      strokeWidth = 3f
    }
    when (subject) {
      Subject.GEOGRAPHY -> {
        val cx = w - 120f; val cy = h * 0.55f
        canvas.drawCircle(cx, cy, 170f, linePaint)
        canvas.drawOval(RectF(cx - 85f, cy - 170f, cx + 85f, cy + 170f), linePaint)
        canvas.drawLine(cx - 170f, cy, cx + 170f, cy, linePaint)
      }
      Subject.POLITICAL_SCIENCE -> {
        val cx = w - 120f; val cy = h * 0.58f
        canvas.drawArc(RectF(cx - 150f, cy - 140f, cx + 150f, cy + 160f), 180f, 180f, false, linePaint)
        canvas.drawArc(RectF(cx - 105f, cy - 95f, cx + 105f, cy + 115f), 180f, 180f, false, linePaint)
        canvas.drawLine(cx - 170f, cy + 10f, cx + 170f, cy + 10f, linePaint)
      }
      Subject.SOCIOLOGY -> {
        val cx = w - 130f; val cy = h * 0.55f
        canvas.drawCircle(cx, cy, 110f, linePaint)
        canvas.drawCircle(cx + 60f, cy - 45f, 80f, linePaint)
        canvas.drawCircle(cx - 55f, cy + 50f, 70f, linePaint)
      }
      Subject.NEWS, Subject.CURRENT_AFFAIRS -> {
        val cx = w - 140f; val cy = h * 0.54f
        canvas.drawRect(RectF(cx - 120f, cy - 95f, cx + 120f, cy + 95f), linePaint)
        canvas.drawLine(cx - 90f, cy - 45f, cx + 90f, cy - 45f, linePaint)
        canvas.drawLine(cx - 90f, cy, cx + 90f, cy, linePaint)
        canvas.drawLine(cx - 90f, cy + 45f, cx + 30f, cy + 45f, linePaint)
      }
    }
  }

  private fun drawWordmarkHeader(canvas: Canvas, x: Float, y: Float) {
    val cogPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#4EB5C0"); textSize = 36f
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    val prepPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#E0AF48"); textSize = 36f
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    canvas.drawText("COGNITIVE", x, y, cogPaint)
    canvas.drawText("PREP", x + cogPaint.measureText("COGNITIVE") + 6f, y, prepPaint)
    canvas.drawText(
      "LEARN TODAY  |  CRACK TOMORROW", x, y + 30f,
      TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(190, 255, 255, 255); textSize = 18f; letterSpacing = 0.14f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
      },
    )
  }

  private fun drawMiniBrand(canvas: Canvas, x: Float, y: Float, label: String) {
    drawBrainIcon(canvas, x, y, 42f)
    canvas.drawText(
      label, x + 50f, y + 29f,
      TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#E0AF48"); textSize = 20f; letterSpacing = 0.06f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
      },
    )
  }

  private fun drawBrainIcon(canvas: Canvas, ox: Float, oy: Float, size: Float) {
    val sx = size / 64f
    val left = Path().apply {
      moveTo(ox + 30 * sx, oy + 9 * sx); lineTo(ox + 17 * sx, oy + 16 * sx)
      lineTo(ox + 12 * sx, oy + 30 * sx); lineTo(ox + 20 * sx, oy + 43 * sx)
      lineTo(ox + 30 * sx, oy + 50 * sx); close()
    }
    val right = Path().apply {
      moveTo(ox + 34 * sx, oy + 9 * sx); lineTo(ox + 47 * sx, oy + 16 * sx)
      lineTo(ox + 52 * sx, oy + 30 * sx); lineTo(ox + 44 * sx, oy + 43 * sx)
      lineTo(ox + 34 * sx, oy + 50 * sx); close()
    }
    canvas.drawPath(left, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#E0AF48") })
    canvas.drawPath(right, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#4EB5C0") })
    val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.WHITE; style = Paint.Style.STROKE; strokeWidth = 5f * sx
      strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND
    }
    canvas.drawPath(Path().apply {
      moveTo(ox + 11 * sx, oy + 49 * sx); lineTo(ox + 25 * sx, oy + 35 * sx)
      lineTo(ox + 32 * sx, oy + 42 * sx); lineTo(ox + 51 * sx, oy + 19 * sx)
    }, stroke)
    canvas.drawLine(ox + 41 * sx, oy + 19 * sx, ox + 51 * sx, oy + 19 * sx, stroke)
    canvas.drawLine(ox + 51 * sx, oy + 19 * sx, ox + 51 * sx, oy + 29 * sx, stroke)
  }

  private fun drawTextBlock(
    canvas: Canvas,
    text: String,
    x: Float,
    y: Float,
    maxWidth: Int,
    paint: TextPaint,
    maxLines: Int,
  ): Float {
    if (text.isEmpty()) return y
    val layout = StaticLayout.Builder.obtain(text, 0, text.length, paint, maxWidth)
      .setAlignment(Layout.Alignment.ALIGN_NORMAL)
      .setLineSpacing(3f, 1.06f)
      .setMaxLines(maxLines)
      .setEllipsize(TextUtils.TruncateAt.END)
      .build()
    canvas.save()
    canvas.translate(x, y)
    layout.draw(canvas)
    canvas.restore()
    return y + layout.height
  }
}
