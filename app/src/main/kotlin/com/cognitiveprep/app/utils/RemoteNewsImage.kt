package com.cognitiveprep.app.utils

import android.content.Context
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

sealed interface NewsImageState {
  data object Loading : NewsImageState
  data class Ready(val bitmap: ImageBitmap) : NewsImageState
  data object Fallback : NewsImageState
}

/**
 * Bounded HTTPS image fetcher with 48h auto-expiring disk + LRU cache for authentic News photos.
 */
object RemoteNewsImageCache {
  private const val IMAGE_TTL_MS = 48L * 60 * 60 * 1000L
  private const val MAX_CACHE_BYTES = 50L * 1024 * 1024
  private val memCache = object : LruCache<String, ImageBitmap>(24) {}

  fun pruneExpiredImages(context: Context, nowMs: Long = System.currentTimeMillis()) {
    val cacheDir = File(context.cacheDir, "news_images")
    if (!cacheDir.exists()) return
    val files = cacheDir.listFiles()?.toList().orEmpty()
    var totalBytes = 0L
    val valid = mutableListOf<File>()
    for (file in files) {
      if (nowMs - file.lastModified() > IMAGE_TTL_MS) {
        runCatching { file.delete() }
      } else {
        totalBytes += file.length()
        valid += file
      }
    }
    if (totalBytes > MAX_CACHE_BYTES) {
      for (oldest in valid.sortedBy { it.lastModified() }) {
        if (totalBytes <= MAX_CACHE_BYTES) break
        val len = oldest.length()
        if (runCatching { oldest.delete() }.getOrDefault(false)) {
          totalBytes -= len
        }
      }
    }
  }

  fun clearMemoryCache() {
    memCache.evictAll()
  }

  suspend fun load(context: Context, urlString: String): NewsImageState {
    val cleanUrl = urlString.trim()
    if (!cleanUrl.startsWith("https://")) return NewsImageState.Fallback
    memCache.get(cleanUrl)?.let { return NewsImageState.Ready(it) }

    return withContext(Dispatchers.IO) {
      val now = System.currentTimeMillis()
      val cacheDir = File(context.cacheDir, "news_images").apply { mkdirs() }
      pruneExpiredImages(context, now)
      val key = sha256Hex(cleanUrl)
      val diskFile = File(cacheDir, "$key.img")

      val bytes = if (diskFile.exists() &&
        now - diskFile.lastModified() <= IMAGE_TTL_MS &&
        diskFile.length() in 128L..(3L * 1024 * 1024)
      ) {
        runCatching { diskFile.readBytes() }.getOrNull()
      } else {
        fetchBoundedHttps(cleanUrl)?.also { fetched ->
          runCatching { diskFile.writeBytes(fetched) }
        }
      } ?: return@withContext NewsImageState.Fallback

      val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
      BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
      if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@withContext NewsImageState.Fallback

      var sample = 1
      while (bounds.outWidth / sample > 1080 || bounds.outHeight / sample > 900) {
        sample *= 2
      }
      val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
      val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOpts)
        ?: return@withContext NewsImageState.Fallback
      val img = bmp.asImageBitmap()
      memCache.put(cleanUrl, img)
      NewsImageState.Ready(img)
    }
  }

  private fun fetchBoundedHttps(urlString: String): ByteArray? {
    return runCatching {
      val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
        connectTimeout = 8_000
        readTimeout = 10_000
        instanceFollowRedirects = true
        setRequestProperty("User-Agent", "Mozilla/5.0")
      }
      try {
        if (conn.responseCode !in 200..299) return@runCatching null
        val contentType = conn.contentType.orEmpty().lowercase()
        if (contentType.isNotBlank() && !contentType.startsWith("image/") && !contentType.contains("octet-stream")) {
          return@runCatching null
        }
        val maxBytes = 3 * 1024 * 1024
        conn.inputStream.use { input ->
          val out = ByteArrayOutputStream()
          val buf = ByteArray(8192)
          var total = 0
          while (true) {
            val read = input.read(buf)
            if (read <= 0) break
            total += read
            if (total > maxBytes) return@runCatching null
            out.write(buf, 0, read)
          }
          out.toByteArray()
        }
      } finally {
        conn.disconnect()
      }
    }.getOrNull()
  }

  private fun sha256Hex(value: String): String {
    val digest = MessageDigest.getInstance("SHA-256").digest(value.toByteArray(Charsets.UTF_8))
    return digest.joinToString("") { "%02x".format(it) }.take(32)
  }
}

@Composable
fun rememberRemoteNewsImageState(imageUrl: String): NewsImageState {
  val context = LocalContext.current
  var state by remember(imageUrl) {
    mutableStateOf<NewsImageState>(
      if (imageUrl.startsWith("https://")) NewsImageState.Loading else NewsImageState.Fallback,
    )
  }
  LaunchedEffect(imageUrl) {
    state = if (imageUrl.startsWith("https://")) {
      NewsImageState.Loading
      RemoteNewsImageCache.load(context, imageUrl)
    } else {
      NewsImageState.Fallback
    }
  }
  return state
}
