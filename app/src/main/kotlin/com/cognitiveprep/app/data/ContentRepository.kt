package com.cognitiveprep.app.data

import android.content.Context
import com.cognitiveprep.app.model.Concept
import com.cognitiveprep.app.model.Difficulty
import com.cognitiveprep.app.model.Subject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.decodeFromJsonElement

class ContentRepository(private val context: Context) {

  private val json = Json {
    ignoreUnknownKeys = true
    isLenient = true
    encodeDefaults = true
  }

  private val cacheFile: File
    get() = File(context.filesDir, "verified_feed.json")

  suspend fun loadAllApprovedConcepts(): List<Concept> = withContext(Dispatchers.IO) {
    cacheMutex.withLock {
      val assetRaw = runCatching {
        context.assets.open("starter_feed.json").bufferedReader(Charsets.UTF_8).use { it.readText() }
      }.getOrDefault("[]")
      val starterConcepts = parseApproved(assetRaw)

      val cachedConcepts = if (cacheFile.exists()) {
        runCatching { parseApproved(cacheFile.readText(Charsets.UTF_8)) }.getOrDefault(emptyList())
      } else {
        emptyList()
      }

      // Merge starter_feed + cached concepts without losing remote updates (e.g. followUps or fresher timestamps)
      val byId = LinkedHashMap<String, Concept>(starterConcepts.size + cachedConcepts.size)
      starterConcepts.forEach { byId[it.id] = it }
      cachedConcepts.forEach { cached ->
        val existing = byId[cached.id]
        byId[cached.id] = if (existing == null || shouldPreferCandidate(existing, cached)) cached else existing
      }
      val result = byId.values.toList()

      if (!cacheFile.exists() || cachedConcepts.isEmpty()) {
        if (result.isNotEmpty()) {
          writeCacheAtomicLocked(json.encodeToString(result))
        }
      }
      _conceptsFlow.value = result
      result
    }
  }

  private fun shouldPreferCandidate(current: Concept, candidate: Concept): Boolean {
    if (candidate.followUps.size > current.followUps.size) return true
    val candDate = candidate.verification.verifiedAt
    val currDate = current.verification.verifiedAt
    return candDate.isNotBlank() && candDate > currDate
  }

  suspend fun syncFromRemote(urlString: String): Result<Int> = withContext(Dispatchers.IO) {
    runCatching {
      val trimmed = urlString.trim()
      require(trimmed.startsWith("https://")) {
        "Feed URL must use https://."
      }
      val conn = (URL(trimmed).openConnection() as HttpURLConnection).apply {
        connectTimeout = 10_000
        readTimeout = 15_000
        useCaches = false
        requestMethod = "GET"
      }
      val body = try {
        val code = conn.responseCode
        check(code in 200..299) { "Feed returned HTTP $code" }
        readBoundedUtf8(conn.inputStream, MAX_REMOTE_BYTES)
      } finally {
        conn.disconnect()
      }
      val incomingApproved = parseApproved(body)
      check(incomingApproved.isNotEmpty()) {
        "No multi-agent APPROVED concepts found in remote feed."
      }

      cacheMutex.withLock {
        val assetRaw = runCatching {
          context.assets.open("starter_feed.json").bufferedReader(Charsets.UTF_8).use { it.readText() }
        }.getOrDefault("[]")
        val starter = parseApproved(assetRaw)
        val cached = if (cacheFile.exists()) {
          runCatching { parseApproved(cacheFile.readText(Charsets.UTF_8)) }.getOrDefault(emptyList())
        } else emptyList()
        val existing = LinkedHashMap<String, Concept>(starter.size + cached.size)
        starter.forEach { existing[it.id] = it }
        cached.forEach { c ->
          val prev = existing[c.id]
          if (prev == null || shouldPreferCandidate(prev, c)) existing[c.id] = c
        }
        var newlyAdded = 0
        for (item in incomingApproved) {
          val prev = existing[item.id]
          if (prev == null) {
            newlyAdded++
            existing[item.id] = item
          } else {
            val gainedFollowUp = item.followUps.size > prev.followUps.size
            if (gainedFollowUp) newlyAdded++
            val notDowngrade = item.followUps.size >= prev.followUps.size &&
              (item.verification.verifiedAt.isBlank() ||
                prev.verification.verifiedAt.isBlank() ||
                item.verification.verifiedAt >= prev.verification.verifiedAt)
            if (gainedFollowUp || shouldPreferCandidate(prev, item) || (notDowngrade && item != prev)) {
              existing[item.id] = item
            }
          }
        }
        val merged = existing.values.toList()
        writeCacheAtomicLocked(json.encodeToString(merged))
        _conceptsFlow.value = merged
        newlyAdded
      }
    }
  }

  fun buildDailyBatch(
    allConcepts: List<Concept>,
    subject: Subject,
    difficulty: Difficulty,
    dailyGoal: Int,
    cycleDay: Int,
    pinnedConceptId: String? = null,
  ): List<Concept> {
    val rawSubjectItems = allConcepts.filter { it.subjectEnum == subject }
    val subjectItems = if (subject == Subject.CURRENT_AFFAIRS) {
      rawSubjectItems.sortedWith(
        compareByDescending<Concept> { it.dateLabel.ifBlank { it.verification.verifiedAt } }
          .thenByDescending { it.followUps.size }
          .thenByDescending { it.id },
      )
    } else {
      rawSubjectItems
    }
    val pinned = pinnedConceptId?.let { id ->
      subjectItems.firstOrNull { it.id == id } ?: allConcepts.firstOrNull { it.id == id }
    }
    if (subjectItems.isEmpty()) return listOfNotNull(pinned)

    val exactDifficulty = subjectItems.filter { it.difficultyEnum == difficulty }
    val others = subjectItems.filter { it.difficultyEnum != difficulty }
    val combined = exactDifficulty + others

    val goal = dailyGoal.coerceIn(1, 20).coerceAtMost(subjectItems.size)
    val offset = ((cycleDay - 1).coerceAtLeast(0) * goal) % combined.size
    val batch = rotate(combined, offset).take(goal)

    return if (pinned != null && batch.none { it.id == pinned.id }) {
      if (goal <= 1) listOf(pinned) else listOf(pinned) + batch.take(goal - 1)
    } else {
      batch
    }
  }

  fun buildQuizBatch(
    allConcepts: List<Concept>,
    subject: Subject,
    difficulty: Difficulty,
    learnedIds: Set<String>,
    weakIds: Set<String> = emptySet(),
    dailyGoal: Int = 5,
  ): List<Concept> {
    val rawSubjectItems = allConcepts.filter { it.subjectEnum == subject }
    val subjectItems = if (subject == Subject.CURRENT_AFFAIRS) {
      rawSubjectItems.sortedWith(
        compareByDescending<Concept> { it.dateLabel.ifBlank { it.verification.verifiedAt } }
          .thenByDescending { it.id },
      )
    } else {
      rawSubjectItems
    }
    if (subjectItems.isEmpty()) return emptyList()

    val weakInSubj = subjectItems.filter { it.id in weakIds }
    val learnedInSubj = subjectItems.filter { it.id in learnedIds }
    val exact = subjectItems.filter { it.difficultyEnum == difficulty }
    val pool = (weakInSubj + learnedInSubj + exact + subjectItems).distinctBy { it.id }
    val maxQuestions = (dailyGoal * 2).coerceIn(6, 15).coerceAtMost(pool.size)
    return pool.take(maxQuestions)
  }

  private fun writeCacheAtomicLocked(content: String) {
    val parent = cacheFile.parentFile ?: context.filesDir
    parent.mkdirs()
    val tmp = File.createTempFile("verified_feed_", ".tmp", parent)
    try {
      tmp.writeText(content, Charsets.UTF_8)
      if (!tmp.renameTo(cacheFile)) {
        cacheFile.writeText(content, Charsets.UTF_8)
      }
    } finally {
      if (tmp.exists()) tmp.delete()
    }
  }

  private fun parseApproved(raw: String): List<Concept> {
    val array = runCatching { json.parseToJsonElement(raw) as? JsonArray }.getOrNull()
      ?: return emptyList()
    return array.mapNotNull { el ->
      runCatching { json.decodeFromJsonElement<Concept>(el) }.getOrNull()
    }.filter {
      it.isApproved &&
        it.id.isNotBlank() &&
        it.termEn.isNotBlank() &&
        it.termHi.isNotBlank() &&
        it.quiz.optionsEn.size == 4 &&
        it.quiz.optionsHi.size == 4 &&
        it.quiz.optionsEn.all { o -> o.isNotBlank() } &&
        it.quiz.optionsHi.all { o -> o.isNotBlank() } &&
        it.quiz.correctIndex in 0..3
    }
  }

  private fun readBoundedUtf8(stream: java.io.InputStream, maxBytes: Int): String {
    val buffer = ByteArray(8192)
    val out = java.io.ByteArrayOutputStream()
    var total = 0
    while (true) {
      val read = stream.read(buffer)
      if (read <= 0) break
      total += read
      check(total <= maxBytes) { "Remote feed exceeds ${maxBytes / (1024 * 1024)} MB safety cap." }
      out.write(buffer, 0, read)
    }
    return out.toString(Charsets.UTF_8.name())
  }

  private fun <T> rotate(list: List<T>, offset: Int): List<T> {
    if (list.isEmpty()) return list
    val shift = ((offset % list.size) + list.size) % list.size
    return list.drop(shift) + list.take(shift)
  }

  companion object {
    private const val MAX_REMOTE_BYTES = 4 * 1024 * 1024
    private val cacheMutex = Mutex()
    private val _conceptsFlow = MutableStateFlow<List<Concept>>(emptyList())
    val conceptsFlow: StateFlow<List<Concept>> = _conceptsFlow.asStateFlow()
  }
}
