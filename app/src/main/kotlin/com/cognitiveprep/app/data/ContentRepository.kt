package com.cognitiveprep.app.data

import android.content.Context
import android.util.Xml
import com.cognitiveprep.app.model.Concept
import com.cognitiveprep.app.model.Difficulty
import com.cognitiveprep.app.model.ExamTrack
import com.cognitiveprep.app.model.QuizQuestion
import com.cognitiveprep.app.model.Subject
import com.cognitiveprep.app.model.VerificationMeta
import com.cognitiveprep.app.utils.RemoteNewsImageCache
import java.io.File
import java.io.StringReader
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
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
import org.xmlpull.v1.XmlPullParser

class ContentRepository(private val context: Context) {

  private val json = Json {
    ignoreUnknownKeys = true
    isLenient = true
    encodeDefaults = true
  }

  private val cacheFile: File
    get() = File(context.filesDir, "verified_feed.json")

  private val liveNewsCacheFile: File
    get() = File(context.filesDir, "live_news_cache.json")

  suspend fun loadAllApprovedConcepts(): List<Concept> = withContext(Dispatchers.IO) {
    cacheMutex.withLock {
      val nowMs = System.currentTimeMillis()
      RemoteNewsImageCache.pruneExpiredImages(context, nowMs)

      val assetRaw = runCatching {
        context.assets.open("starter_feed.json").bufferedReader(Charsets.UTF_8).use { it.readText() }
      }.getOrDefault("[]")
      val starterConcepts = parseApproved(assetRaw)
        .filter { it.isNewsOrCa && isWithinNewsTtl(it, nowMs) }

      val rawCached = if (cacheFile.exists()) {
        runCatching { parseApproved(cacheFile.readText(Charsets.UTF_8)) }.getOrDefault(emptyList())
          .filter { it.isNewsOrCa }
      } else emptyList()
      val freshCached = rawCached.filter { isWithinNewsTtl(it, nowMs) }
      if (cacheFile.exists() && freshCached.size != rawCached.size) {
        writeFileAtomicLocked(cacheFile, json.encodeToString(freshCached))
      }

      val rawLive = if (liveNewsCacheFile.exists()) {
        runCatching { parseApproved(liveNewsCacheFile.readText(Charsets.UTF_8)) }.getOrDefault(emptyList())
          .filter { it.subjectEnum == Subject.NEWS }
      } else emptyList()
      val freshLive = rawLive.filter { isWithinNewsTtl(it, nowMs) }
      if (liveNewsCacheFile.exists() && freshLive.size != rawLive.size) {
        writeFileAtomicLocked(liveNewsCacheFile, json.encodeToString(freshLive))
      }

      val result = mergeFeedsLocked(starterConcepts, freshCached, freshLive, nowMs)
      if (!cacheFile.exists() || freshCached.isEmpty()) {
        val core = (starterConcepts + freshCached).distinctBy { it.id }
        if (core.isNotEmpty()) {
          writeFileAtomicLocked(cacheFile, json.encodeToString(core))
        }
      }
      _conceptsFlow.value = result
      result
    }
  }

  private fun isWithinNewsTtl(concept: Concept, nowMs: Long): Boolean {
    if (concept.subjectEnum != Subject.NEWS) return true
    val epoch = concept.publishedAtEpochMs
    if (epoch > 0L) {
      return (nowMs - epoch) <= NEWS_TTL_MS
    }
    val dateStr = concept.dateLabel.ifBlank { concept.verification.verifiedAt }
    if (dateStr.matches(Regex("\\d{4}-\\d{2}-\\d{2}"))) {
      val endOfDayMs = parseEndOfDateLocalMs(dateStr) ?: return true
      return (nowMs - endOfDayMs) <= NEWS_TTL_MS
    }
    return true
  }

  private fun mergeFeedsLocked(
    starter: List<Concept>,
    cached: List<Concept>,
    liveNews: List<Concept>,
    nowMs: Long,
  ): List<Concept> {
    val byId = LinkedHashMap<String, Concept>(starter.size + cached.size + liveNews.size)
    starter.filter { isWithinNewsTtl(it, nowMs) }.forEach { byId[it.id] = it }
    cached.filter { isWithinNewsTtl(it, nowMs) }.forEach { c ->
      val prev = byId[c.id]
      byId[c.id] = if (prev == null || shouldPreferCandidate(prev, c)) c else prev
    }
    val existingNewsKeys = byId.values
      .filter { it.subjectEnum == Subject.NEWS }
      .flatMap { listOfNotNull(it.sourceUrl.takeIf(String::isNotBlank), normHeadline(it.termEn)) }
      .toHashSet()
    liveNews.filter { isWithinNewsTtl(it, nowMs) }.forEach { live ->
      val urlDup = live.sourceUrl.isNotBlank() && live.sourceUrl in existingNewsKeys
      val titleDup = normHeadline(live.termEn) in existingNewsKeys
      if (!urlDup && !titleDup) {
        byId[live.id] = live
      }
    }
    return byId.values.toList()
  }

  private fun shouldPreferCandidate(current: Concept, candidate: Concept): Boolean {
    if (current.examTrack.isNotBlank() && candidate.examTrack.isBlank()) return false
    if (candidate.examTrack.isNotBlank() && current.examTrack.isBlank()) return true
    if (candidate.followUps.size > current.followUps.size) return true
    if (candidate.imageUrl.isNotBlank() && current.imageUrl.isBlank()) return true
    val candDate = candidate.verification.verifiedAt
    val currDate = current.verification.verifiedAt
    return candDate.isNotBlank() && candDate > currDate
  }

  suspend fun syncFromRemote(urlString: String): Result<Int> = withContext(Dispatchers.IO) {
    runCatching {
      val nowMs = System.currentTimeMillis()
      RemoteNewsImageCache.pruneExpiredImages(context, nowMs)
      val trimmed = urlString.trim()
      require(trimmed.startsWith("https://")) {
        "Feed URL must use https://."
      }
      val conn = (URL(trimmed).openConnection() as HttpURLConnection).apply {
        connectTimeout = 8_000
        readTimeout = 12_000
        setRequestProperty("Accept", "application/json")
      }
      val raw = try {
        val code = conn.responseCode
        if (code !in 200..299) {
          throw IllegalStateException("Feed server returned HTTP $code")
        }
        readBoundedUtf8(conn.inputStream, MAX_REMOTE_BYTES)
      } finally {
        conn.disconnect()
      }

      val incomingApproved = parseApproved(raw)
        .filter { it.isNewsOrCa && isWithinNewsTtl(it, nowMs) }
      if (incomingApproved.isEmpty()) return@runCatching 0

      cacheMutex.withLock {
        val assetRaw = runCatching {
          context.assets.open("starter_feed.json").bufferedReader(Charsets.UTF_8).use { it.readText() }
        }.getOrDefault("[]")
        val starter = parseApproved(assetRaw).filter { it.isNewsOrCa && isWithinNewsTtl(it, nowMs) }
        val cached = if (cacheFile.exists()) {
          runCatching { parseApproved(cacheFile.readText(Charsets.UTF_8)) }.getOrDefault(emptyList())
            .filter { it.isNewsOrCa && isWithinNewsTtl(it, nowMs) }
        } else emptyList()
        val liveNews = if (liveNewsCacheFile.exists()) {
          runCatching { parseApproved(liveNewsCacheFile.readText(Charsets.UTF_8)) }.getOrDefault(emptyList())
            .filter { it.subjectEnum == Subject.NEWS && isWithinNewsTtl(it, nowMs) }
        } else emptyList()

        val existing = LinkedHashMap<String, Concept>(starter.size + cached.size)
        starter.forEach { existing[it.id] = it }
        cached.forEach { c ->
          val prev = existing[c.id]
          if (prev == null || shouldPreferCandidate(prev, c)) existing[c.id] = c
        }
        // Purge cloud-deleted expired News IDs from cached storage as well
        val remoteNewsIds = incomingApproved.filter { it.subjectEnum == Subject.NEWS }.map { it.id }.toSet()
        if (remoteNewsIds.isNotEmpty()) {
          existing.entries.removeAll { (id, c) ->
            c.subjectEnum == Subject.NEWS && !isWithinNewsTtl(c, nowMs) && id !in remoteNewsIds
          }
        }
        var newlyAdded = 0
        for (item in incomingApproved) {
          val prev = existing[item.id]
          if (prev == null) {
            if (item.subjectEnum == Subject.CURRENT_AFFAIRS && item.examTrack.isBlank()) continue
            newlyAdded++
            existing[item.id] = item
          } else {
            val keepsExamTag = item.examTrack.isNotBlank() || prev.examTrack.isBlank()
            val gainedFollowUp = item.followUps.size > prev.followUps.size
            if (gainedFollowUp) newlyAdded++
            val notDowngrade = keepsExamTag &&
              item.followUps.size >= prev.followUps.size &&
              (item.verification.verifiedAt.isBlank() ||
                prev.verification.verifiedAt.isBlank() ||
                item.verification.verifiedAt >= prev.verification.verifiedAt)
            if (gainedFollowUp || shouldPreferCandidate(prev, item) || (notDowngrade && item != prev)) {
              existing[item.id] = item
            }
          }
        }
        val core = existing.values.filter { isWithinNewsTtl(it, nowMs) }
        writeFileAtomicLocked(cacheFile, json.encodeToString(core))
        writeFileAtomicLocked(liveNewsCacheFile, json.encodeToString(liveNews))
        _conceptsFlow.value = mergeFeedsLocked(core, emptyList(), liveNews, nowMs)
        newlyAdded
      }
    }
  }

  /**
   * Fetches breaking official headlines + real press images IN PARALLEL from authentic
   * Government / National News RSS feeds, purging any >48h expired stories from phone cache.
   */
  suspend fun syncLiveOfficialNews(): Result<Int> = withContext(Dispatchers.IO) {
    runCatching {
      val nowMs = System.currentTimeMillis()
      RemoteNewsImageCache.pruneExpiredImages(context, nowMs)

      val fetched = coroutineScope {
        OFFICIAL_NEWS_RSS_FEEDS.map { (sourceLabel, feedUrl) ->
          async {
            val xmlRaw = fetchBoundedUrl(feedUrl, MAX_RSS_BYTES) ?: return@async emptyList()
            parseRssToNewsConcepts(xmlRaw, sourceLabel, nowMs)
          }
        }.awaitAll().flatten()
      }.filter { isWithinNewsTtl(it, nowMs) }

      val deduped = fetched
        .sortedWith(
          compareByDescending<Concept> { it.publishedAtEpochMs }
            .thenByDescending { it.imageUrl.isNotBlank() },
        )
        .distinctBy { normHeadline(it.termEn) }
        .take(50)

      cacheMutex.withLock {
        val assetRaw = runCatching {
          context.assets.open("starter_feed.json").bufferedReader(Charsets.UTF_8).use { it.readText() }
        }.getOrDefault("[]")
        val starter = parseApproved(assetRaw).filter { it.isNewsOrCa && isWithinNewsTtl(it, nowMs) }
        val cached = if (cacheFile.exists()) {
          runCatching { parseApproved(cacheFile.readText(Charsets.UTF_8)) }.getOrDefault(emptyList())
            .filter { it.isNewsOrCa && isWithinNewsTtl(it, nowMs) }
        } else emptyList()

        writeFileAtomicLocked(cacheFile, json.encodeToString(cached))
        if (deduped.isNotEmpty() || !liveNewsCacheFile.exists()) {
          writeFileAtomicLocked(liveNewsCacheFile, json.encodeToString(deduped))
          _conceptsFlow.value = mergeFeedsLocked(starter, cached, deduped, nowMs)
        } else {
          val existingLive = runCatching {
            parseApproved(liveNewsCacheFile.readText(Charsets.UTF_8))
          }.getOrDefault(emptyList()).filter { it.subjectEnum == Subject.NEWS && isWithinNewsTtl(it, nowMs) }
          writeFileAtomicLocked(liveNewsCacheFile, json.encodeToString(existingLive))
          _conceptsFlow.value = mergeFeedsLocked(starter, cached, existingLive, nowMs)
        }
        deduped.size
      }
    }
  }

  fun buildDailyBatch(
    allConcepts: List<Concept>,
    subject: Subject,
    exam: ExamTrack = ExamTrack.UPSC,
    difficulty: Difficulty,
    dailyGoal: Int,
    cycleDay: Int,
    pinnedConceptId: String? = null,
  ): List<Concept> {
    val track = if (subject == Subject.NEWS) Subject.NEWS else Subject.CURRENT_AFFAIRS
    val nowMs = System.currentTimeMillis()
    val rawItems = allConcepts.filter { it.subjectEnum == track && isWithinNewsTtl(it, nowMs) }

    val sortedItems = if (track == Subject.NEWS) {
      rawItems.sortedWith(
        compareByDescending<Concept> { it.publishedAtEpochMs }
          .thenByDescending { it.dateLabel.ifBlank { it.verification.verifiedAt } }
          .thenByDescending { it.imageUrl.isNotBlank() }
          .thenByDescending { it.isLiveRss }
          .thenByDescending { it.followUps.size }
          .thenByDescending { it.id },
      )
    } else {
      val strictExam = rawItems.filter { it.examEnum == exam }
      val pool = if (strictExam.isNotEmpty()) strictExam else rawItems
      pool.sortedWith(
        compareByDescending<Concept> { it.dateLabel.ifBlank { it.verification.verifiedAt } }
          .thenByDescending { it.followUps.size }
          .thenByDescending { it.id },
      )
    }

    val pinned = pinnedConceptId?.let { id ->
      sortedItems.firstOrNull { it.id == id } ?: allConcepts.firstOrNull { it.id == id }
    }
    if (sortedItems.isEmpty()) return listOfNotNull(pinned)

    if (track == Subject.NEWS) {
      val cap = 50.coerceAtMost(sortedItems.size)
      val head = sortedItems.take(cap)
      return if (pinned != null && head.none { it.id == pinned.id }) {
        listOf(pinned) + head.take((cap - 1).coerceAtLeast(0))
      } else {
        head
      }
    }

    val exactDifficulty = sortedItems.filter { it.examEnum == exam }
    val others = sortedItems.filter { it !in exactDifficulty }
    val combined = (exactDifficulty + others).distinctBy { it.id }

    val goal = dailyGoal.coerceIn(1, 20).coerceAtMost(combined.size)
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
    exam: ExamTrack = ExamTrack.UPSC,
    difficulty: Difficulty = Difficulty.MEDIUM,
    learnedIds: Set<String>,
    weakIds: Set<String> = emptySet(),
    dailyGoal: Int = 20,
  ): List<Concept> {
    val caItems = allConcepts.filter { it.subjectEnum == Subject.CURRENT_AFFAIRS }
    val strictExam = caItems.filter { it.examEnum == exam }
    val examItems = strictExam.ifEmpty { caItems }
      .sortedWith(
        compareByDescending<Concept> { it.dateLabel.ifBlank { it.verification.verifiedAt } }
          .thenByDescending { it.id },
      )
    if (examItems.isEmpty()) return emptyList()

    val weakInExam = examItems.filter { it.id in weakIds }
    val learnedInExam = examItems.filter { it.id in learnedIds }
    val exact = examItems.filter { it.difficultyEnum == difficulty }
    val pool = (weakInExam + learnedInExam + exact + examItems).distinctBy { it.id }
    val maxQuestions = (dailyGoal * 2).coerceIn(6, 15).coerceAtMost(pool.size)
    return pool.take(maxQuestions)
  }

  private fun parseRssToNewsConcepts(xmlText: String, sourceLabel: String, nowMs: Long): List<Concept> {
    val results = mutableListOf<Concept>()
    val todayIso = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(nowMs))
    runCatching {
      val parser = Xml.newPullParser()
      parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
      parser.setInput(StringReader(xmlText))

      var inItem = false
      var currentTag = ""
      var title = ""
      var link = ""
      var desc = ""
      var contentEncoded = ""
      var categoryRaw = ""
      var pubDate = ""
      var mediaUrl = ""

      var event = parser.eventType
      while (event != XmlPullParser.END_DOCUMENT && results.size < 15) {
        when (event) {
          XmlPullParser.START_TAG -> {
            val tag = parser.name.orEmpty().lowercase()
            currentTag = tag
            if (tag == "item" || tag == "entry") {
              inItem = true
              title = ""; link = ""; desc = ""; contentEncoded = ""; categoryRaw = ""; pubDate = ""; mediaUrl = ""
            } else if (inItem && (tag == "media:content" || tag == "media:thumbnail" || tag == "enclosure")) {
              val candidateUrl = parser.getAttributeValue(null, "url")
                ?: parser.getAttributeValue(null, "href")
              val mimeType = parser.getAttributeValue(null, "type").orEmpty().lowercase()
              if (candidateUrl != null && candidateUrl.startsWith("https://") &&
                (mimeType.isBlank() || mimeType.startsWith("image/")) &&
                mediaUrl.isBlank()
              ) {
                mediaUrl = candidateUrl.trim()
              }
            } else if (inItem && tag == "link") {
              val href = parser.getAttributeValue(null, "href")
              if (href != null && href.startsWith("https://") && link.isBlank()) {
                link = href.trim()
              }
            }
          }
          XmlPullParser.TEXT -> {
            if (inItem) {
              val txt = parser.text.orEmpty()
              when (currentTag) {
                "title" -> title += txt
                "link" -> link += txt
                "description", "summary" -> desc += txt
                "content:encoded" -> contentEncoded += txt
                "category" -> if (categoryRaw.isBlank()) categoryRaw += txt
                "pubdate", "published", "updated" -> pubDate += txt
              }
            }
          }
          XmlPullParser.END_TAG -> {
            val tag = parser.name.orEmpty().lowercase()
            if ((tag == "item" || tag == "entry") && inItem) {
              inItem = false
              val cleanTitle = stripHtml(title).trim()
              val cleanLink = link.trim()
              if (cleanTitle.length >= 12 && cleanLink.startsWith("https://")) {
                if (mediaUrl.isBlank()) {
                  mediaUrl = extractImageFromHtml(contentEncoded.ifBlank { desc })
                }
                val rawBody = stripHtml(contentEncoded.ifBlank { desc })
                  .ifBlank { stripHtml(desc) }
                  .trim()
                val (cleanSummary, highlights) = buildNewsBriefAndHighlights(rawBody, cleanTitle)
                val catTag = inferNewsCategoryTag(categoryRaw, sourceLabel, cleanTitle)
                val epochMs = parseRssDateEpochMs(pubDate) ?: nowMs
                val dateIso = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(epochMs))
                val idHash = sha256Short("$sourceLabel|$cleanTitle")
                if ((nowMs - epochMs) <= NEWS_TTL_MS) {
                  results.add(
                    Concept(
                      id = "live-$idHash",
                      subject = "news",
                      dayIndex = 1,
                      difficulty = "medium",
                      termEn = cleanTitle,
                      termHi = cleanTitle,
                      definitionEn = cleanSummary,
                      definitionHi = cleanSummary,
                      exampleEn = "",
                      exampleHi = "",
                      takeawayEn = cleanTitle.split(" ").take(12).joinToString(" "),
                      takeawayHi = cleanTitle.split(" ").take(12).joinToString(" "),
                      quiz = QuizQuestion(
                        questionEn = "Source verification for: $cleanTitle",
                        questionHi = "आधिकारिक स्रोत सत्यापन: $cleanTitle",
                        optionsEn = listOf(sourceLabel, "Social Media Rumour", "Unverified Forum", "Unknown Blog"),
                        optionsHi = listOf(sourceLabel, "अपुष्ट सोशल मीडिया", "अनाम मंच", "अप्रमाणित ब्लॉग"),
                        correctIndex = 0,
                        explanationEn = "Verified directly from $sourceLabel ($dateIso).",
                        explanationHi = "यह समाचार सीधे $sourceLabel ($dateIso) के आधिकारिक फ़ीड से सत्यापित है।",
                      ),
                      verification = VerificationMeta(
                        status = "APPROVED",
                        verifiedBy = listOf("OfficialRSS"),
                        score = 9.5,
                        notes = "Direct authentic feed from $sourceLabel",
                        verifiedAt = dateIso,
                      ),
                      dateLabel = dateIso.ifBlank { todayIso },
                      examTrack = "all",
                      sourceName = sourceLabel,
                      sourceUrl = cleanLink,
                      imageUrl = mediaUrl,
                      imageCredit = if (mediaUrl.isNotBlank()) "Photo: $sourceLabel" else "",
                      isLiveRss = true,
                      publishedAtEpochMs = epochMs,
                      categoryTag = catTag,
                      highlightsEn = highlights,
                      highlightsHi = highlights,
                    ),
                  )
                }
              }
            }
            currentTag = ""
          }
        }
        event = parser.next()
      }
    }
    return results
  }

  private fun fetchBoundedUrl(urlString: String, maxBytes: Int): String? {
    if (!urlString.startsWith("https://")) return null
    return runCatching {
      val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
        connectTimeout = 6_000
        readTimeout = 8_000
        instanceFollowRedirects = true
        setRequestProperty("User-Agent", "Mozilla/5.0")
      }
      try {
        if (conn.responseCode !in 200..299) return@runCatching null
        readBoundedUtf8(conn.inputStream, maxBytes)
      } finally {
        conn.disconnect()
      }
    }.getOrNull()
  }

  private fun stripHtml(html: String): String {
    return html
      .replace(Regex("<!\\[CDATA\\[|\\]\\]>"), " ")
      .replace(Regex("<[^>]+>"), " ")
      .replace("&amp;", "&")
      .replace("&quot;", "\"")
      .replace("&#39;", "'")
      .replace("&nbsp;", " ")
      .replace(Regex("\\s+"), " ")
      .trim()
  }

  private fun extractImageFromHtml(html: String): String {
    val match = Regex("<img[^>]+src=[\"'](https://[^\"']+)[\"']", RegexOption.IGNORE_CASE).find(html)
    val url = match?.groupValues?.getOrNull(1)?.trim().orEmpty()
    if (Regex("(?i)(favicon|site-logo|brand-logo|default-avatar)").containsMatchIn(url)) return ""
    return url
  }

  private fun buildNewsBriefAndHighlights(rawBody: String, fallbackTitle: String): Pair<String, List<String>> {
    val clean = rawBody
      .replace(Regex("(?i)(read more|also read|click here|follow us on).*$"), "")
      .replace(Regex("\\s+"), " ")
      .trim()
      .ifBlank { fallbackTitle }
    val lead = if (clean.length <= 520) clean else {
      val slice = clean.take(520)
      val lastStop = maxOf(slice.lastIndexOf(". "), slice.lastIndexOf("? "), slice.lastIndexOf("! "))
      if (lastStop > 240) slice.substring(0, lastStop + 1).trim()
      else slice.substringBeforeLast(' ', slice).trimEnd() + "..."
    }
    val tailStart = if (clean.length > lead.length) lead.length else 0
    val remainder = if (tailStart > 0) clean.substring(tailStart).trim() else clean
    val bullets = remainder
      .split(Regex("(?<=[.!?])\\s+|;\\s+"))
      .map { it.trim() }
      .filter { it.length in 24..160 && !it.equals(lead, ignoreCase = true) && !it.startsWith("http") }
      .distinct()
      .take(3)
    return lead to bullets
  }

  private fun inferNewsCategoryTag(rawCat: String, sourceLabel: String, title: String): String {
    val cleaned = stripHtml(rawCat).trim()
    if (cleaned.length in 3..18) return cleaned.uppercase(Locale.US)
    val t = title.lowercase(Locale.US)
    return when {
      "rbi" in sourceLabel.lowercase() || "business" in sourceLabel.lowercase() ||
        listOf("gdp", "rbi", "bank", "market", "rupee", "tax", "inflation", "sensex").any { it in t } -> "ECONOMY"
      "pib" in sourceLabel.lowercase() ||
        listOf("cabinet", "ministry", "pm ", "modi", "scheme", "bill", "parliament").any { it in t } -> "POLICY"
      listOf("isro", "ai ", "tech", "space", "satellite", "missile", "rail", "metro").any { it in t } -> "TECH & INFRA"
      listOf("cricket", "medal", "olympic", "world cup", "match").any { it in t } -> "SPORTS"
      listOf("trump", "un ", "china", "russia", "ukraine", "summit", "global").any { it in t } -> "WORLD"
      else -> "INDIA"
    }
  }

  private fun parseRssDateEpochMs(raw: String): Long? {
    val clean = raw.trim()
    if (clean.isBlank()) return null
    val patterns = listOf(
      "EEE, dd MMM yyyy HH:mm:ss Z",
      "EEE, dd MMM yyyy HH:mm:ss zzz",
      "yyyy-MM-dd'T'HH:mm:ssXXX",
      "yyyy-MM-dd'T'HH:mm:ss'Z'",
      "yyyy-MM-dd'T'HH:mm:ss",
      "yyyy-MM-dd",
    )
    for (p in patterns) {
      val parsed = runCatching {
        SimpleDateFormat(p, Locale.US).parse(clean)
      }.getOrNull()
      if (parsed != null) return parsed.time
    }
    return null
  }

  private fun parseEndOfDateLocalMs(dateStr: String): Long? {
    return runCatching {
      val d = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(dateStr) ?: return null
      val cal = Calendar.getInstance().apply {
        time = d
        set(Calendar.HOUR_OF_DAY, 23)
        set(Calendar.MINUTE, 59)
        set(Calendar.SECOND, 59)
        set(Calendar.MILLISECOND, 999)
      }
      cal.timeInMillis
    }.getOrNull()
  }

  private fun normHeadline(title: String): String =
    title.lowercase(Locale.US).replace(Regex("[^a-z0-9\\u0900-\\u097f]+"), " ").trim()

  private fun sha256Short(text: String): String {
    val bytes = MessageDigest.getInstance("SHA-256").digest(text.toByteArray(Charsets.UTF_8))
    return bytes.joinToString("") { "%02x".format(it) }.take(10)
  }

  private fun writeFileAtomicLocked(target: File, content: String) {
    val parent = target.parentFile ?: context.filesDir
    parent.mkdirs()
    val tmp = File.createTempFile("feed_tmp_", ".tmp", parent)
    try {
      tmp.writeText(content, Charsets.UTF_8)
      if (!tmp.renameTo(target)) {
        target.writeText(content, Charsets.UTF_8)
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
    const val NEWS_TTL_MS = 48L * 60 * 60 * 1000L
    private const val MAX_REMOTE_BYTES = 4 * 1024 * 1024
    private const val MAX_RSS_BYTES = 1024 * 1024
    private val OFFICIAL_NEWS_RSS_FEEDS = listOf(
      "The Hindu" to "https://www.thehindu.com/news/national/feeder/default.rss",
      "The Hindu Business" to "https://www.thehindu.com/business/feeder/default.rss",
      "Indian Express" to "https://indianexpress.com/section/india/feed/",
      "Indian Express Biz" to "https://indianexpress.com/section/business/feed/",
      "PIB India" to "https://pib.gov.in/RssMain.aspx?ModId=6&Lang=1&Regid=3",
      "RBI Press Release" to "https://www.rbi.org.in/pressreleases_rss.xml",
    )
    private val cacheMutex = Mutex()
    private val _conceptsFlow = MutableStateFlow<List<Concept>>(emptyList())
    val conceptsFlow: StateFlow<List<Concept>> = _conceptsFlow.asStateFlow()
  }
}
