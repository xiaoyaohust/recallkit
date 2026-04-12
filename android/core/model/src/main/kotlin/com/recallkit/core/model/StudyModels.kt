package com.recallkit.core.model

import kotlinx.serialization.Serializable

@Serializable
enum class CardProgressStatus {
    NEW,
    LEARNING,
    REVIEW,
    MASTERED,
}

@Serializable
enum class StudyFeedback {
    AGAIN,
    HARD,
    GOOD,
}

@Serializable
enum class StudyMode {
    LEARN,
    REVIEW,
}

@Serializable
data class UserCardProgress(
    val cardId: String,
    val deckId: String,
    val status: CardProgressStatus,
    val easinessFactor: Double,
    val intervalDays: Int,
    val repetitionCount: Int,
    val lapseCount: Int,
    val lastReviewedAt: String?,
    val nextReviewAt: String?,
    val lastResult: StudyFeedback?,
    val firstLearnedAt: String?,
    val isFavorite: Boolean = false,
    val updatedAt: String,
)

@Serializable
data class StudySession(
    val sessionId: String,
    val deckId: String?,
    val startedAt: String,
    val endedAt: String?,
    val mode: StudyMode,
    val reviewedCount: Int,
    val againCount: Int,
    val hardCount: Int,
    val goodCount: Int,
)
