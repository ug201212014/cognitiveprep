package com.cognitiveprep.app.model

import kotlinx.serialization.Serializable

@Serializable
enum class Subject(val key: String, val labelEn: String, val labelHi: String, val shortTag: String, val emoji: String) {
  POLITICAL_SCIENCE("political_science", "Political Science", "राजनीति विज्ञान", "POLITY", "⚖️"),
  GEOGRAPHY("geography", "Geography", "भूगोल", "GEO", "🌍"),
  SOCIOLOGY("sociology", "Sociology", "समाजशास्त्र", "SOC", "🤝"),
  CURRENT_AFFAIRS("current_affairs", "Current Affairs", "समसामयिकी", "CA", "📰");

  companion object {
    fun fromKey(key: String): Subject =
      entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: POLITICAL_SCIENCE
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
  val examTags: List<String> = emptyList(),
  val staticLinkEn: String = "",
  val staticLinkHi: String = "",
  val dateLabel: String = "",
  val followUps: List<FollowUpUpdate> = emptyList(),
) {
  val subjectEnum: Subject get() = Subject.fromKey(subject)
  val difficultyEnum: Difficulty get() = Difficulty.fromKey(difficulty)
  val isApproved: Boolean get() = verification.status.equals("APPROVED", ignoreCase = true)
}

data class UserSettings(
  val onboardingDone: Boolean = false,
  val darkMode: Boolean = false,
  val soundEffectsEnabled: Boolean = true,
  val language: AppLanguage = AppLanguage.BOTH,
  val activeSubject: Subject = Subject.POLITICAL_SCIENCE,
  val difficulty: Difficulty = Difficulty.EASY,
  val dailyGoal: Int = 5,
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
  val lastSyncStatus: String = "Multi-agent concepts ready offline",
  val quizzesCompleted: Int = 0,
  val lastQuizScore: Int = 0,
  val lastQuizTotal: Int = 0,
  val notificationCursor: Int = 0,
  val activeDateKeys: Set<String> = emptySet(),
) {
  companion object {
    const val DEFAULT_REMOTE_FEED_URL =
      "https://raw.githubusercontent.com/ug201212014/cognitiveprep/main/content/feed.json"
  }
}
