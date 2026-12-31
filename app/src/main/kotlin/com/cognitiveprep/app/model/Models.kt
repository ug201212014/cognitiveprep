package com.cognitiveprep.app.model

import kotlinx.serialization.Serializable

@Serializable
enum class ExamTrack(
  val key: String,
  val labelEn: String,
  val labelHi: String,
  val shortTag: String,
  val pyqFocusEn: String,
  val pyqFocusHi: String,
) {
  UPSC(
    key = "upsc",
    labelEn = "UPSC",
    labelHi = "यूपीएससी (UPSC)",
    shortTag = "UPSC",
    pyqFocusEn = "Bills, Constitutional Links, Policy & IR PYQs",
    pyqFocusHi = "नीति, विधेयक, संविधान और अंतरराष्ट्रीय संबंध PYQs",
  ),
  SSC(
    key = "ssc",
    labelEn = "SSC",
    labelHi = "एसएससी (SSC)",
    shortTag = "SSC",
    pyqFocusEn = "Appointments, Awards, Sports, Schemes & GK PYQs",
    pyqFocusHi = "नियुक्तियाँ, पुरस्कार, खेल, योजनाएँ और स्टैटिक GK PYQs",
  ),
  RAILWAYS(
    key = "railways",
    labelEn = "Railways",
    labelHi = "रेलवे (Railways)",
    shortTag = "RAILWAYS",
    pyqFocusEn = "Science & Tech, ISRO, Defence, Infra & Fact PYQs",
    pyqFocusHi = "विज्ञान-तकनीक, अंतरिक्ष, रक्षा, इंफ्रा और तथ्य PYQs",
  ),
  BANKING(
    key = "banking",
    labelEn = "Banking",
    labelHi = "बैंकिंग (Banking)",
    shortTag = "BANKING",
    pyqFocusEn = "RBI Policy, UPI, Finance, Economy & Reports PYQs",
    pyqFocusHi = "आरबीआई नीति, यूपीआई, वित्त, अर्थव्यवस्था और रिपोर्ट PYQs",
  );

  companion object {
    fun fromKey(key: String): ExamTrack =
      entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: UPSC
  }
}

@Serializable
enum class Subject(
  val key: String,
  val labelEn: String,
  val labelHi: String,
  val shortTag: String,
  val shortTagHi: String,
  val emoji: String,
) {
  NEWS("news", "Live News", "ताज़ा ख़बरें", "NEWS", "ताज़ा ख़बरें", "📰"),
  CURRENT_AFFAIRS("ca", "CA (Exam)", "करंट अफेयर्स", "CA", "समसामयिकी", "🎯"),
  POLITICAL_SCIENCE("political_science", "Political Science", "राजनीति विज्ञान", "POLITY", "राजनीति", "⚖️"),
  GEOGRAPHY("geography", "Geography", "भूगोल", "GEO", "भूगोल", "🌍"),
  SOCIOLOGY("sociology", "Sociology", "समाजशास्त्र", "SOC", "समाज", "🤝");

  fun tag(isHindi: Boolean): String = if (isHindi) shortTagHi else shortTag

  companion object {
    val activeTracks: List<Subject> = listOf(NEWS, CURRENT_AFFAIRS)

    fun fromKey(key: String): Subject = when (key.lowercase()) {
      "news" -> NEWS
      "ca", "current_affairs" -> CURRENT_AFFAIRS
      else -> entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: CURRENT_AFFAIRS
    }
  }
}

@Serializable
enum class Difficulty(val key: String, val labelEn: String, val labelHi: String, val vibe: String) {
  EASY("easy", "Beginner", "आसान", "Gentle start"),
  MEDIUM("medium", "Intermediate", "मध्यम", "Build depth"),
  HARD("hard", "Advanced", "कठिन", "Exam mastery");

  companion object {
    fun fromKey(key: String): Difficulty =
      entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: EASY
  }
}

@Serializable
enum class AppLanguage(val label: String) {
  BOTH("EN + हिं"),
  ENGLISH("English"),
  HINDI("हिंदी")
}

@Serializable
data class QuizQuestion(
  val questionEn: String,
  val questionHi: String,
  val optionsEn: List<String>,
  val optionsHi: List<String>,
  val correctIndex: Int,
  val explanationEn: String,
  val explanationHi: String,
)

@Serializable
data class VerificationMeta(
  val status: String = "APPROVED",
  val verifiedBy: List<String> = emptyList(),
  val score: Double = 9.2,
  val notes: String = "",
  val verifiedAt: String = "",
)

@Serializable
data class FollowUpUpdate(
  val date: String = "",
  val titleEn: String = "",
  val titleHi: String = "",
  val detailEn: String = "",
  val detailHi: String = "",
)

@Serializable
data class Concept(
  val id: String,
  val subject: String,
  val dayIndex: Int,
  val difficulty: String,
  val termEn: String,
  val termHi: String,
  val definitionEn: String,
  val definitionHi: String,
  val exampleEn: String,
  val exampleHi: String,
  val takeawayEn: String,
  val takeawayHi: String,
  val quiz: QuizQuestion,
  val verification: VerificationMeta = VerificationMeta(),
  val staticLinkEn: String = "",
  val staticLinkHi: String = "",
  val dateLabel: String = "",
  val followUps: List<FollowUpUpdate> = emptyList(),
  val examTrack: String = "",
  val pyqTagEn: String = "",
  val pyqTagHi: String = "",
  val sourceName: String = "",
  val sourceUrl: String = "",
  val imageUrl: String = "",
  val imageCredit: String = "",
  val isLiveRss: Boolean = false,
  val publishedAtEpochMs: Long = 0L,
  val categoryTag: String = "",
  val highlightsEn: List<String> = emptyList(),
  val highlightsHi: List<String> = emptyList(),
) {
  val subjectEnum: Subject get() = Subject.fromKey(subject)
  val examEnum: ExamTrack? get() = ExamTrack.entries.firstOrNull { it.key.equals(examTrack, ignoreCase = true) }
  val isNewsOrCa: Boolean get() = subjectEnum == Subject.NEWS || subjectEnum == Subject.CURRENT_AFFAIRS
  val hasNativeHindi: Boolean
    get() = termHi.isNotBlank() && termHi != termEn && Regex("[\\u0900-\\u097F]").containsMatchIn(termHi)
  val difficultyEnum: Difficulty get() = Difficulty.fromKey(difficulty)
  val isApproved: Boolean get() = verification.status.equals("APPROVED", ignoreCase = true)
}

data class UserSettings(
  val onboardingDone: Boolean = false,
  val darkMode: Boolean = false,
  val soundEffectsEnabled: Boolean = true,
  val language: AppLanguage = AppLanguage.BOTH,
  val activeSubject: Subject = Subject.CURRENT_AFFAIRS,
  val activeExam: ExamTrack = ExamTrack.UPSC,
  val difficulty: Difficulty = Difficulty.MEDIUM,
  val dailyGoal: Int = 20,
  val notificationIntervalHours: Int = 2,
  val notificationsEnabled: Boolean = true,
  val quietEndHour: Int = 8,
  val quietStartHour: Int = 21,
  val remoteFeedUrl: String = DEFAULT_REMOTE_FEED_URL,
  val cycleDay: Int = 1,
  val streakDays: Int = 1,
  val learnedIds: Set<String> = emptySet(),
  val bookmarkedIds: Set<String> = emptySet(),
  val followedIds: Set<String> = emptySet(),
  val weakIds: Set<String> = emptySet(),
  val todayCompletedIds: Set<String> = emptySet(),
  val lastActiveDate: String = "",
  val notificationCursor: Int = 0,
  val activeDateKeys: Set<String> = emptySet(),
) {
  companion object {
    const val DEFAULT_REMOTE_FEED_URL =
      "https://raw.githubusercontent.com/ug201212014/cognitiveprep/main/content/feed.json"
  }
}
