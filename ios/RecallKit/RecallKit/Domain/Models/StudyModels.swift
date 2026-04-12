import Foundation

enum CardProgressStatus: String, Codable, CaseIterable, Hashable {
    case new
    case learning
    case review
    case mastered
}

enum StudyFeedback: String, Codable, CaseIterable, Hashable {
    case again
    case hard
    case good

    func title(language: AppLanguage) -> String {
        RecallKitStrings(language).feedbackTitle(self)
    }
}

enum StudyMode: String, Codable, CaseIterable, Hashable {
    case learn
    case review
}

struct UserCardProgress: Codable, Hashable, Identifiable {
    let cardId: String
    let deckId: String
    var status: CardProgressStatus
    var easinessFactor: Double
    var intervalDays: Int
    var repetitionCount: Int
    var lapseCount: Int
    var lastReviewedAt: Date?
    var nextReviewAt: Date?
    var lastResult: StudyFeedback?
    var firstLearnedAt: Date?
    var isFavorite: Bool = false
    var updatedAt: Date

    var id: String { cardId }
}

struct StudySession: Codable, Hashable, Identifiable {
    let sessionId: String
    let deckId: String?
    let startedAt: Date
    let endedAt: Date?
    let mode: StudyMode
    let reviewedCount: Int
    let againCount: Int
    let hardCount: Int
    let goodCount: Int

    var id: String { sessionId }
}
