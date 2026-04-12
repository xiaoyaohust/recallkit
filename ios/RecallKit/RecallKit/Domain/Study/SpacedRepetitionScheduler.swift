import Foundation

enum SpacedRepetitionScheduler {
    static let startingEasinessFactor = 2.3
    static let minimumEasinessFactor = 1.3

    static func schedule(
        cardId: String,
        deckId: String,
        existingProgress: UserCardProgress?,
        feedback: StudyFeedback,
        mode: StudyMode,
        now: Date = .now,
        calendar: Calendar = .current
    ) -> UserCardProgress {
        let baseEasinessFactor = existingProgress?.easinessFactor ?? startingEasinessFactor
        let baseIntervalDays = max(0, existingProgress?.intervalDays ?? 0)
        let baseRepetitionCount = max(0, existingProgress?.repetitionCount ?? 0)
        let baseLapseCount = max(0, existingProgress?.lapseCount ?? 0)

        let nextValues = nextScheduleValues(
            baseEasinessFactor: baseEasinessFactor,
            baseIntervalDays: baseIntervalDays,
            baseRepetitionCount: baseRepetitionCount,
            baseLapseCount: baseLapseCount,
            feedback: feedback,
            mode: mode
        )

        let nextReviewAt: Date
        if mode == .learn && feedback == .again {
            nextReviewAt = now
        } else {
            nextReviewAt = addingDays(nextValues.intervalDays, to: now, calendar: calendar)
        }

        let firstLearnedAt = existingProgress?.firstLearnedAt ?? {
            if mode == .learn && feedback == .again {
                return nil
            }

            return now
        }()

        return UserCardProgress(
            cardId: cardId,
            deckId: deckId,
            status: nextValues.status,
            easinessFactor: nextValues.easinessFactor,
            intervalDays: nextValues.intervalDays,
            repetitionCount: nextValues.repetitionCount,
            lapseCount: nextValues.lapseCount,
            lastReviewedAt: now,
            nextReviewAt: nextReviewAt,
            lastResult: feedback,
            firstLearnedAt: firstLearnedAt,
            isFavorite: existingProgress?.isFavorite ?? false,
            updatedAt: now
        )
    }

    static func isDue(_ progress: UserCardProgress, now: Date = .now) -> Bool {
        guard progress.status != .new, let nextReviewAt = progress.nextReviewAt else {
            return false
        }

        return nextReviewAt <= now
    }

    private static func nextScheduleValues(
        baseEasinessFactor: Double,
        baseIntervalDays: Int,
        baseRepetitionCount: Int,
        baseLapseCount: Int,
        feedback: StudyFeedback,
        mode: StudyMode
    ) -> (
        status: CardProgressStatus,
        easinessFactor: Double,
        intervalDays: Int,
        repetitionCount: Int,
        lapseCount: Int
    ) {
        switch feedback {
        case .again:
            return (
                status: .learning,
                easinessFactor: max(minimumEasinessFactor, baseEasinessFactor - 0.2),
                intervalDays: mode == .learn ? 0 : 1,
                repetitionCount: 0,
                lapseCount: baseLapseCount + 1
            )
        case .hard:
            let intervalDays: Int
            if mode == .learn {
                intervalDays = 1
            } else {
                intervalDays = max(1, Int(ceil(Double(max(1, baseIntervalDays)) * 1.2)))
            }

            let repetitionCount = max(1, baseRepetitionCount + 1)

            return (
                status: repetitionCount >= 3 ? .review : .learning,
                easinessFactor: max(minimumEasinessFactor, baseEasinessFactor - 0.05),
                intervalDays: intervalDays,
                repetitionCount: repetitionCount,
                lapseCount: baseLapseCount
            )
        case .good:
            let easinessFactor = baseEasinessFactor + (mode == .learn ? 0.03 : 0.1)
            let intervalDays: Int
            if mode == .learn {
                intervalDays = 1
            } else if baseRepetitionCount <= 1 {
                intervalDays = 3
            } else {
                let multipliedInterval = Int((Double(max(1, baseIntervalDays)) * easinessFactor).rounded())
                intervalDays = max(baseIntervalDays + 1, multipliedInterval)
            }

            let repetitionCount = max(1, baseRepetitionCount + 1)

            return (
                status: repetitionCount >= 5 ? .mastered : .review,
                easinessFactor: easinessFactor,
                intervalDays: intervalDays,
                repetitionCount: repetitionCount,
                lapseCount: baseLapseCount
            )
        }
    }

    private static func addingDays(_ days: Int, to date: Date, calendar: Calendar) -> Date {
        guard days > 0 else {
            return date
        }

        return calendar.date(byAdding: .day, value: days, to: date) ?? date
    }
}
