package com.cognitiveprep.app.utils

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle

/**
 * Launches a Chrome Custom Tab (with browser fallback) for verified https:// news sources
 * without requiring an external androidx.browser dependency.
 */
fun openVerifiedArticle(context: Context, urlString: String): Boolean {
  val clean = urlString.trim()
  if (!clean.startsWith("https://")) return false
  val intent = Intent(Intent.ACTION_VIEW, Uri.parse(clean)).apply {
    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    putExtras(Bundle().apply { putBinder("android.support.customtabs.extra.SESSION", null) })
    putExtra("android.support.customtabs.extra.TOOLBAR_COLOR", 0xFF0B1B34.toInt())
    putExtra("android.support.customtabs.extra.ENABLE_URLBAR_HIDING", true)
    putExtra("android.support.customtabs.extra.TITLE_VISIBILITY", 1)
  }
  return runCatching {
    context.startActivity(intent)
    true
  }.getOrElse {
    val fallback = Intent(Intent.ACTION_VIEW, Uri.parse(clean)).apply {
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching {
      context.startActivity(fallback)
      true
    }.getOrDefault(false)
  }
}
