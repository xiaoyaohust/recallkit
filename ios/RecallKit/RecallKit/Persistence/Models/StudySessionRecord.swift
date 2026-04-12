import Foundation
import SwiftData

@Model
final class StudySessionRecord {
    @Attribute(.unique) var sessionId: String
    var deckId: String?
    var startedAt: Date
    var endedAt: Date?
    var modeRawValue: String
    var reviewedCount: Int
    var againCount: Int
    var hardCount: Int
    var goodCount: Int

    init(
        sessionId: String,
        deckId: String?,
        startedAt: Date,
        endedAt: Date?,
        mode: StudyMode,
        reviewedCount: Int,
        againCount: Int,
        hardCount: Int,
        goodCount: Int
    ) {
        self.sessionId = sessionId
        self.deckId = deckId
        self.startedAt = startedAt
        self.endedAt = endedAt
        self.modeRawValue = mode.rawValue
        self.reviewedCount = reviewedCount
        self.againCount = againCount
        self.hardCount = hardCount
        self.goodCount = goodCount
    }

    var mode: StudyMode {
        get { StudyMode(rawValue: modeRawValue) ?? .learn }
        set { modeRawValue = newValue.rawValue }
    }

    var studySession: StudySession {
        StudySession(
            sessionId: sessionId,
            deckId: deckId,
            startedAt: startedAt,
            endedAt: endedAt,
            mode: mode,
            reviewedCount: reviewedCount,
            againCount: againCount,
            hardCount: hardCount,
            goodCount: goodCount
        )
    }
}
