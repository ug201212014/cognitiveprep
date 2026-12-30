package com.cognitiveprep.app.data

import android.content.Context
import com.cognitiveprep.app.model.Concept
import com.cognitiveprep.app.model.Difficulty
import com.cognitiveprep.app.model.Subject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

class ContentRepository(private val context: Context) {

  private val json = Json {
    ignoreUnknownKeys = true
    isLenient = true
    encodeDefaults = true
  }

  private val cacheFile: File
    get() = File(context.filesDir, "verified_feed.json")

  suspend fun loadAllApprovedConcepts(): List<Concept> = withContext(Dispatchers.IO) {
    val raw = when {
      cacheFile.exists() -> cacheFile.readText(Charsets.UTF_8)
      else -> runCatching {
        context.assets.open("starter_feed.json").bufferedReader(Charsets.UTF_8).use { it.readText() }
      }.getOrDefault("[]").also { assetText ->
        if (assetText != "[]") cacheFile.writeText(assetText, Charsets.UTF_8)
      }
    }
    parseApproved(raw)
  }

  suspend fun syncFromRemote(urlString: String): Result<Int> = withContext(Dispatchers.IO) {
    runCatching {
      require(urlString.startsWith("https://") || urlString.startsWith("http://")) {
        "Enter a valid http/https feed URL."
      }
      val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
        connectTimeout = 10_000
        readTimeout = 15_000
        requestMethod = "GET"
      }
      try {
        val code = conn.responseCode
        check(code in 200..299) { "Feed returned HTTP $code" }
        val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        val incomingApproved = parseApproved(body)
        check(incomingApproved.isNotEmpty()) {
          "No multi-agent APPROVED concepts found in remote feed."
        }
        val existing = loadAllApprovedConcepts().associateBy { it.id }.toMutableMap()
        var newlyAdded = 0
        for (item in incomingApproved) {
          if (item.id !in existing) newlyAdded++
          existing[item.id] = item
        }
        val merged = existing.values.toList()
        cacheFile.writeText(json.encodeToString(merged), Charsets.UTF_8)
        newlyAdded
      } finally {
        conn.disconnect()
      }
    }
  }

  fun buildDailyBatch(
    allConcepts: List<Concept>,
    subject: Subject,
    difficulty: Difficulty,
    dailyGoal: Int,
    cycleDay: Int,
  ): List<Concept> {
    val subjectItems = allConcepts.filter { it.subjectEnum == subject }
    if (subjectItems.isEmpty()) return emptyList()

    val exactDifficulty = subjectItems.filter { it.difficultyEnum == difficulty }
    val others = subjectItems.filter { it.difficultyEnum != difficulty }

    // Rotate starting offset smoothly with cycleDay so each day surfaces fresh concepts first
    val orderedExact = rotate(exactDifficulty, (cycleDay - 1) * 1)
    val orderedOthers = rotate(others, (cycleDay - 1) * 2)
    return (orderedExact + orderedOthers).take(dailyGoal.coerceIn(1, subjectItems.size))
  }

  fun buildQuizBatch(
    allConcepts: List<Concept>,
    subject: Subject,
    difficulty: Difficulty,
    learnedIds: Set<String>,
  ): List<Concept> {
    val subjectItems = allConcepts.filter { it.subjectEnum == subject }
    if (subjectItems.isEmpty()) return emptyList()

    val learnedInSubject = subjectItems.filter { it.id in learnedIds }
    val pool = when {
      learnedInSubject.size >= 4 -> learnedInSubject
      else -> {
        val exact = subjectItems.filter { it.difficultyEnum == difficulty }
        val rest = subjectItems.filter { it.difficultyEnum != difficulty }
        (learnedInSubject + exact + rest).distinctBy { it.id }
      }
    }
    return pool.take(6)
  }

  private fun parseApproved(raw: String): List<Concept> =
    runCatching { json.decodeFromString<List<Concept>>(raw) }
      .getOrDefault(emptyList())
      .filter {
        it.isApproved &&
          it.quiz.optionsEn.size == 4 &&
          it.quiz.optionsHi.size == 4 &&
          it.quiz.correctIndex in 0..3
      }

  private fun <T> rotate(list: List<T>, offset: Int): List<T> {
    if (list.isEmpty()) return list
    val shift = ((offset % list.size) + list.size) % list.size
    return list.drop(shift) + list.take(shift)
  }
}
