package com.cognitiveprep.app.utils

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import com.cognitiveprep.app.model.AppLanguage
import com.cognitiveprep.app.model.Concept
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Exports a clean, printable A4 CognitivePrep revision cheat-sheet PDF
 * using pure Android PdfDocument API with dynamic per-block height page breaks.
 */
object PdfExportHelper {
  private const val PAGE_W = 595 // A4 width in pt
  private const val PAGE_H = 842 // A4 height in pt
  private const val MARGIN = 40f

  suspend fun exportAndShare(
    context: Context,
    concepts: List<Concept>,
    title: String,
    language: AppLanguage,
  ) {
    if (concepts.isEmpty()) return
    val uri = withContext(Dispatchers.IO) {
      val doc = PdfDocument()
      val outFile: File
      try {
        var pageNum = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pageNum).create())
        var canvas = page.canvas

        fun drawHeader(isFirst: Boolean) {
          val bg = Paint().apply { color = Color.parseColor("#0B1B34") }
          val h = if (isFirst) 82f else 44f
          canvas.drawRect(0f, 0f, PAGE_W.toFloat(), h, bg)
          val brandPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#4EB5C0")
            textSize = if (isFirst) 20f else 13f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
          }
          canvas.drawText("COGNITIVE", MARGIN, if (isFirst) 36f else 28f, brandPaint)
          val prepPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E0AF48")
            textSize = if (isFirst) 20f else 13f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
          }
          canvas.drawText("PREP", MARGIN + brandPaint.measureText("COGNITIVE") + 2f, if (isFirst) 36f else 28f, prepPaint)

          if (isFirst) {
            val sub = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
              color = Color.WHITE
              textSize = 13f
              typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            }
            val titleLayout = buildLayout(title, (PAGE_W - MARGIN * 2).toInt(), sub)
            titleLayout?.let {
              canvas.save(); canvas.translate(MARGIN, 48f); it.draw(canvas); canvas.restore()
            }
            val tag = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
              color = Color.parseColor("#CBD5E1")
              textSize = 9.5f
            }
            val rt = "LEARN TODAY | CRACK TOMORROW"
            canvas.drawText(rt, PAGE_W - MARGIN - tag.measureText(rt), 36f, tag)
          }
        }

        drawHeader(isFirst = true)
        var y = 104f

        val termPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
          color = Color.parseColor("#0B1B34")
          textSize = 13f
          typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        val metaPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
          color = Color.parseColor("#2A8B98")
          textSize = 8.5f
          typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
          color = Color.parseColor("#1E293B")
          textSize = 10f
        }
        val exPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
          color = Color.parseColor("#475569")
          textSize = 9.5f
          typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.ITALIC)
        }
        val dividerPaint = Paint().apply {
          color = Color.parseColor("#E2E8F0")
          strokeWidth = 1f
        }

        val textWidth = (PAGE_W - MARGIN * 2).toInt()

        concepts.forEachIndexed { idx, c ->
          val term = when (language) {
            AppLanguage.HINDI -> c.termHi
            AppLanguage.ENGLISH -> c.termEn
            AppLanguage.BOTH -> "${c.termEn}  |  ${c.termHi}"
          }
          val termLayout = buildLayout(term, textWidth, termPaint)
          val defEnLayout = if (language != AppLanguage.HINDI && c.definitionEn.isNotEmpty()) buildLayout(c.definitionEn, textWidth, bodyPaint) else null
          val defHiLayout = if (language != AppLanguage.ENGLISH && c.definitionHi.isNotEmpty()) buildLayout(c.definitionHi, textWidth, bodyPaint) else null
          val ex = when {
            language == AppLanguage.HINDI && c.exampleHi.isNotBlank() -> "उदाहरण: ${c.exampleHi}"
            language == AppLanguage.ENGLISH && c.exampleEn.isNotBlank() -> "Example: ${c.exampleEn}"
            language == AppLanguage.BOTH -> listOfNotNull(
              c.exampleEn.takeIf { it.isNotBlank() }?.let { "Example: $it" },
              c.exampleHi.takeIf { it.isNotBlank() }?.let { "उदाहरण: $it" },
            ).joinToString("\n")
            else -> ""
          }
          val exLayout = if (ex.isNotBlank()) buildLayout(ex, textWidth, exPaint) else null

          val blockHeight = 14f +
            (termLayout?.height ?: 0) + 4f +
            (defEnLayout?.let { it.height + 3f } ?: 0f) +
            (defHiLayout?.let { it.height + 3f } ?: 0f) +
            (exLayout?.let { it.height + 10f } ?: 0f) +
            16f

          if (y + blockHeight > PAGE_H - MARGIN && y > 110f) {
            doc.finishPage(page)
            pageNum++
            page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pageNum).create())
            canvas = page.canvas
            drawHeader(isFirst = false)
            y = 66f
          }

          fun ensureSpace(needed: Float) {
            if (y + needed > PAGE_H - MARGIN && y > 70f) {
              doc.finishPage(page)
              pageNum++
              page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pageNum).create())
              canvas = page.canvas
              drawHeader(isFirst = false)
              y = 66f
            }
          }

          canvas.drawText(
            "${idx + 1}.  ${c.subjectEnum.shortTag}  •  ${c.difficultyEnum.labelEn.uppercase()}",
            MARGIN, y, metaPaint,
          )
          y += 6f

          termLayout?.let {
            ensureSpace(it.height + 4f)
            canvas.save(); canvas.translate(MARGIN, y); it.draw(canvas); canvas.restore()
            y += it.height + 4f
          }
          defEnLayout?.let {
            ensureSpace(it.height + 3f)
            canvas.save(); canvas.translate(MARGIN, y); it.draw(canvas); canvas.restore()
            y += it.height + 3f
          }
          defHiLayout?.let {
            ensureSpace(it.height + 3f)
            canvas.save(); canvas.translate(MARGIN, y); it.draw(canvas); canvas.restore()
            y += it.height + 3f
          }
          exLayout?.let {
            ensureSpace(it.height + 10f)
            canvas.save(); canvas.translate(MARGIN, y); it.draw(canvas); canvas.restore()
            y += it.height + 10f
          }

          canvas.drawLine(MARGIN, y, PAGE_W - MARGIN, y, dividerPaint)
          y += 16f
        }

        doc.finishPage(page)
        val dir = File(context.cacheDir, "shared_cards").apply { mkdirs() }
        outFile = File(dir, "CognitivePrep_Revision_Sheet.pdf")
        FileOutputStream(outFile).use { doc.writeTo(it) }
      } finally {
        doc.close()
      }
      FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
    }

    withContext(Dispatchers.Main) {
      val intent = Intent(Intent.ACTION_SEND).apply {
        type = "application/pdf"
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_TEXT, "CognitivePrep Revision Cheat-Sheet (${concepts.size} concepts)")
        clipData = ClipData.newRawUri("CognitivePrep PDF", uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
      }
      val chooser = Intent.createChooser(intent, "Export Revision PDF").apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
      }
      context.startActivity(chooser)
    }
  }

  private fun buildLayout(text: String, width: Int, paint: TextPaint): StaticLayout? {
    if (text.isEmpty()) return null
    return StaticLayout.Builder.obtain(text, 0, text.length, paint, width)
      .setAlignment(Layout.Alignment.ALIGN_NORMAL)
      .setLineSpacing(2f, 1.08f)
      .build()
  }
}
