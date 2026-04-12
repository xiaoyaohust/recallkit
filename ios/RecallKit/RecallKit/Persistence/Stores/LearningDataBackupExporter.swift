import Foundation
import SwiftData

struct LearningDataBackup: Codable {
    let version: Int
    let exportedAt: Date
    let progress: [UserCardProgress]
    let sessions: [StudySession]
}

enum LearningDataBackupExporter {
    static func makeBackupData(context: ModelContext) throws -> Data {
        let backup = LearningDataBackup(
            version: 1,
            exportedAt: .now,
            progress: try CardProgressStore(context: context).allProgress(),
            sessions: try StudySessionStore(context: context).allSessions()
        )
        let encoder = JSONEncoder()
        encoder.dateEncodingStrategy = .iso8601
        encoder.outputFormatting = [.prettyPrinted, .sortedKeys]
        return try encoder.encode(backup)
    }
}
