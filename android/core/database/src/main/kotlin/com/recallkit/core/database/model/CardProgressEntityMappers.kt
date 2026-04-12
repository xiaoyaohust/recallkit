package com.recallkit.core.database.model

import com.recallkit.core.model.CardProgressStatus
import com.recallkit.core.model.StudyFeedback
import com.recallkit.core.model.UserCardProgress

fun CardProgressEntity.toUserCardProgress(): UserCardProgress {
    return UserCardProgress(
        cardId = cardId,
        deckId = deckId,
        status = runCatching { CardProgressStatus.valueOf(status) }.getOrDefault(CardProgressStatus.NEW),
        easinessFactor = easinessFactor,
        intervalDays = intervalDays,
        repetitionCount = repetitionCount,
        lapseCount = lapseCount,
        lastReviewedAt = lastReviewedAt,
        nextReviewAt = nextReviewAt,
        lastResult = lastResult?.let { rawValue ->
            runCatching { StudyFeedback.valueOf(rawValue) }.getOrNull()
        },
        firstLearnedAt = firstLearnedAt,
        isFavorite = isFavorite,
        updatedAt = updatedAt,
    )
}

fun UserCardProgress.toEntity(): CardProgressEntity {
    return CardProgressEntity(
        cardId = cardId,
        deckId = deckId,
        status = status.name,
        easinessFactor = easinessFactor,
        intervalDays = intervalDays,
        repetitionCount = repetitionCount,
        lapseCount = lapseCount,
        lastReviewedAt = lastReviewedAt,
        nextReviewAt = nextReviewAt,
        lastResult = lastResult?.name,
        firstLearnedAt = firstLearnedAt,
        isFavorite = isFavorite,
        updatedAt = updatedAt,
    )
}
