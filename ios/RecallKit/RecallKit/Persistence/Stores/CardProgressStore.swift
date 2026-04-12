import Foundation
import SwiftData

struct CardProgressStore {
    let context: ModelContext

    func allProgress() throws -> [UserCardProgress] {
        try context.fetch(FetchDescriptor<CardProgressRecord>())
            .map { $0.userProgress }
    }

    func favoriteCardIDs(for deckId: String? = nil) throws -> Set<String> {
        let records = try context.fetch(FetchDescriptor<CardProgressRecord>())

        return Set(
            records
                .filter { record in
                    guard record.isFavorite else {
                        return false
                    }

                    if let deckId {
                        return record.deckId == deckId
                    }

                    return true
                }
                .map(\.cardId)
        )
    }

    func setFavorite(card: Card, isFavorite: Bool, now: Date = .now) throws {
        let existingRecord = try fetchRecord(cardId: card.id)

        if let existingRecord {
            existingRecord.isFavorite = isFavorite
            existingRecord.updatedAt = now
        } else {
            context.insert(
                CardProgressRecord(
                    cardId: card.id,
                    deckId: card.deckId,
                    status: .new,
                    easinessFactor: SpacedRepetitionScheduler.startingEasinessFactor,
                    intervalDays: 0,
                    repetitionCount: 0,
                    lapseCount: 0,
                    lastReviewedAt: nil,
                    nextReviewAt: nil,
                    lastResult: nil,
                    firstLearnedAt: nil,
                    isFavorite: isFavorite,
                    updatedAt: now
                )
            )
        }

        try context.save()
    }

    func learnedCardIDs(for deckId: String) throws -> Set<String> {
        let targetDeckId = deckId
        let descriptor = FetchDescriptor<CardProgressRecord>(
            predicate: #Predicate { record in
                record.deckId == targetDeckId
            }
        )

        let records = try context.fetch(descriptor)
        return Set(
            records
                .filter { $0.status != .new }
                .map(\.cardId)
        )
    }

    func dueProgressByCardID(for deckId: String, now: Date = .now) throws -> [String: UserCardProgress] {
        let targetDeckId = deckId
        let descriptor = FetchDescriptor<CardProgressRecord>(
            predicate: #Predicate { record in
                record.deckId == targetDeckId
            }
        )

        let dueProgress = try context.fetch(descriptor)
            .map { $0.userProgress }
            .filter { SpacedRepetitionScheduler.isDue($0, now: now) }

        return Dictionary(uniqueKeysWithValues: dueProgress.map { ($0.cardId, $0) })
    }

    func saveLearnResult(card: Card, feedback: StudyFeedback, now: Date = .now) throws {
        try saveStudyResult(card: card, feedback: feedback, mode: .learn, now: now)
    }

    func saveReviewResult(card: Card, feedback: StudyFeedback, now: Date = .now) throws {
        try saveStudyResult(card: card, feedback: feedback, mode: .review, now: now)
    }

    func deleteAll() throws {
        let records = try context.fetch(FetchDescriptor<CardProgressRecord>())

        for record in records {
            context.delete(record)
        }

        try context.save()
    }

    private func saveStudyResult(card: Card, feedback: StudyFeedback, mode: StudyMode, now: Date) throws {
        let existingRecord = try fetchRecord(cardId: card.id)
        let scheduledProgress = SpacedRepetitionScheduler.schedule(
            cardId: card.id,
            deckId: card.deckId,
            existingProgress: existingRecord?.userProgress,
            feedback: feedback,
            mode: mode,
            now: now
        )
        let record = existingRecord ?? CardProgressRecord(progress: scheduledProgress)

        if existingRecord == nil {
            context.insert(record)
        } else {
            record.apply(scheduledProgress)
        }

        try context.save()
    }

    private func fetchRecord(cardId: String) throws -> CardProgressRecord? {
        let targetCardId = cardId
        let descriptor = FetchDescriptor<CardProgressRecord>(
            predicate: #Predicate { record in
                record.cardId == targetCardId
            }
        )

        return try context.fetch(descriptor).first
    }
}

private extension CardProgressRecord {
    convenience init(progress: UserCardProgress) {
        self.init(
            cardId: progress.cardId,
            deckId: progress.deckId,
            status: progress.status,
            easinessFactor: progress.easinessFactor,
            intervalDays: progress.intervalDays,
            repetitionCount: progress.repetitionCount,
            lapseCount: progress.lapseCount,
            lastReviewedAt: progress.lastReviewedAt,
            nextReviewAt: progress.nextReviewAt,
            lastResult: progress.lastResult,
            firstLearnedAt: progress.firstLearnedAt,
            isFavorite: progress.isFavorite,
            updatedAt: progress.updatedAt
        )
    }

    var userProgress: UserCardProgress {
        UserCardProgress(
            cardId: cardId,
            deckId: deckId,
            status: status,
            easinessFactor: easinessFactor,
            intervalDays: intervalDays,
            repetitionCount: repetitionCount,
            lapseCount: lapseCount,
            lastReviewedAt: lastReviewedAt,
            nextReviewAt: nextReviewAt,
            lastResult: lastResult,
            firstLearnedAt: firstLearnedAt,
            isFavorite: isFavorite,
            updatedAt: updatedAt
        )
    }

    func apply(_ progress: UserCardProgress) {
        deckId = progress.deckId
        status = progress.status
        easinessFactor = progress.easinessFactor
        intervalDays = progress.intervalDays
        repetitionCount = progress.repetitionCount
        lapseCount = progress.lapseCount
        lastReviewedAt = progress.lastReviewedAt
        nextReviewAt = progress.nextReviewAt
        lastResult = progress.lastResult
        firstLearnedAt = progress.firstLearnedAt
        isFavorite = progress.isFavorite
        updatedAt = progress.updatedAt
    }
}
