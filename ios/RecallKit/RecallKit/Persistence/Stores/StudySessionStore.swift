import Foundation
import SwiftData

struct StudySessionStore {
    let context: ModelContext

    func allSessions() throws -> [StudySession] {
        let descriptor = FetchDescriptor<StudySessionRecord>(
            sortBy: [SortDescriptor(\.startedAt, order: .reverse)]
        )

        return try context.fetch(descriptor)
            .map(\.studySession)
    }

    func saveCompletedSession(
        deckId: String?,
        mode: StudyMode,
        startedAt: Date,
        endedAt: Date = .now,
        reviewedCount: Int,
        againCount: Int,
        hardCount: Int,
        goodCount: Int
    ) throws {
        let record = StudySessionRecord(
            sessionId: UUID().uuidString,
            deckId: deckId,
            startedAt: startedAt,
            endedAt: endedAt,
            mode: mode,
            reviewedCount: reviewedCount,
            againCount: againCount,
            hardCount: hardCount,
            goodCount: goodCount
        )

        context.insert(record)
        try context.save()
    }

    func deleteAll() throws {
        let records = try context.fetch(FetchDescriptor<StudySessionRecord>())

        for record in records {
            context.delete(record)
        }

        try context.save()
    }
}
