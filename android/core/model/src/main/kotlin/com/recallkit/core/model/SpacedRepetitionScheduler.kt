package com.recallkit.core.model

import java.time.Instant
import java.time.temporal.ChronoUnit
import kotlin.math.ceil
import kotlin.math.roundToInt

object SpacedRepetitionScheduler {
    const val StartingEasinessFactor = 2.3
    private const val MinimumEasinessFactor = 1.3

    fun schedule(
        cardId: String,
        deckId: String,
        existingProgress: UserCardProgress?,
        feedback: StudyFeedback,
        mode: StudyMode,
        now: Instant = Instant.now(),
    ): UserCardProgress {
        val baseEasinessFactor = existingProgress?.easinessFactor ?: StartingEasinessFactor
        val baseIntervalDays = maxOf(0, existingProgress?.intervalDays ?: 0)
        val baseRepetitionCount = maxOf(0, existingProgress?.repetitionCount ?: 0)
        val baseLapseCount = maxOf(0, existingProgress?.lapseCount ?: 0)

        val nextValues = nextScheduleValues(
            baseEasinessFactor = baseEasinessFactor,
            baseIntervalDays = baseIntervalDays,
            baseRepetitionCount = baseRepetitionCount,
            baseLapseCount = baseLapseCount,
            feedback = feedback,
            mode = mode,
        )
        val nextReviewAt = if (mode == StudyMode.LEARN && feedback == StudyFeedback.AGAIN) {
            now
        } else {
            now.plus(nextValues.intervalDays.toLong(), ChronoUnit.DAYS)
        }
        val firstLearnedAt = existingProgress?.firstLearnedAt
            ?: if (mode == StudyMode.LEARN && feedback == StudyFeedback.AGAIN) {
                null
            } else {
                now.toString()
            }

        return UserCardProgress(
            cardId = cardId,
            deckId = deckId,
            status = nextValues.status,
            easinessFactor = nextValues.easinessFactor,
            intervalDays = nextValues.intervalDays,
            repetitionCount = nextValues.repetitionCount,
            lapseCount = nextValues.lapseCount,
            lastReviewedAt = now.toString(),
            nextReviewAt = nextReviewAt.toString(),
            lastResult = feedback,
            firstLearnedAt = firstLearnedAt,
            isFavorite = existingProgress?.isFavorite ?: false,
            updatedAt = now.toString(),
        )
    }

    fun isDue(
        progress: UserCardProgress,
        now: Instant = Instant.now(),
    ): Boolean {
        val nextReviewAt = progress.nextReviewAt ?: return false
        if (progress.status == CardProgressStatus.NEW) {
            return false
        }

        return runCatching {
            !Instant.parse(nextReviewAt).isAfter(now)
        }.getOrDefault(false)
    }

    private fun nextScheduleValues(
        baseEasinessFactor: Double,
        baseIntervalDays: Int,
        baseRepetitionCount: Int,
        baseLapseCount: Int,
        feedback: StudyFeedback,
        mode: StudyMode,
    ): ScheduleValues {
        return when (feedback) {
            StudyFeedback.AGAIN -> ScheduleValues(
                status = CardProgressStatus.LEARNING,
                easinessFactor = maxOf(MinimumEasinessFactor, baseEasinessFactor - 0.2),
                intervalDays = if (mode == StudyMode.LEARN) 0 else 1,
                repetitionCount = 0,
                lapseCount = baseLapseCount + 1,
            )

            StudyFeedback.HARD -> {
                val intervalDays = if (mode == StudyMode.LEARN) {
                    1
                } else {
                    maxOf(1, ceil(maxOf(1, baseIntervalDays).toDouble() * 1.2).toInt())
                }
                val repetitionCount = maxOf(1, baseRepetitionCount + 1)

                ScheduleValues(
                    status = if (repetitionCount >= 3) CardProgressStatus.REVIEW else CardProgressStatus.LEARNING,
                    easinessFactor = maxOf(MinimumEasinessFactor, baseEasinessFactor - 0.05),
                    intervalDays = intervalDays,
                    repetitionCount = repetitionCount,
                    lapseCount = baseLapseCount,
                )
            }

            StudyFeedback.GOOD -> {
                val easinessFactor = baseEasinessFactor + if (mode == StudyMode.LEARN) 0.03 else 0.1
                val intervalDays = if (mode == StudyMode.LEARN) {
                    1
                } else if (baseRepetitionCount <= 1) {
                    3
                } else {
                    val multipliedInterval = (maxOf(1, baseIntervalDays).toDouble() * easinessFactor).roundToInt()
                    maxOf(baseIntervalDays + 1, multipliedInterval)
                }
                val repetitionCount = maxOf(1, baseRepetitionCount + 1)

                ScheduleValues(
                    status = if (repetitionCount >= 5) CardProgressStatus.MASTERED else CardProgressStatus.REVIEW,
                    easinessFactor = easinessFactor,
                    intervalDays = intervalDays,
                    repetitionCount = repetitionCount,
                    lapseCount = baseLapseCount,
                )
            }
        }
    }

    private data class ScheduleValues(
        val status: CardProgressStatus,
        val easinessFactor: Double,
        val intervalDays: Int,
        val repetitionCount: Int,
        val lapseCount: Int,
    )
}
