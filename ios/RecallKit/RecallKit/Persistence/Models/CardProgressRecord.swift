import Foundation
import SwiftData

@Model
final class CardProgressRecord {
    @Attribute(.unique) var cardId: String
    var deckId: String
    var statusRawValue: String
    var easinessFactor: Double
    var intervalDays: Int
    var repetitionCount: Int
    var lapseCount: Int
    var lastReviewedAt: Date?
    var nextReviewAt: Date?
    var lastResultRawValue: String?
    var firstLearnedAt: Date?
    var isFavorite: Bool = false
    var updatedAt: Date

    init(
        cardId: String,
        deckId: String,
        status: CardProgressStatus,
        easinessFactor: Double,
        intervalDays: Int,
        repetitionCount: Int,
        lapseCount: Int,
        lastReviewedAt: Date?,
        nextReviewAt: Date?,
        lastResult: StudyFeedback?,
        firstLearnedAt: Date?,
        isFavorite: Bool = false,
        updatedAt: Date
    ) {
        self.cardId = cardId
        self.deckId = deckId
        self.statusRawValue = status.rawValue
        self.easinessFactor = easinessFactor
        self.intervalDays = intervalDays
        self.repetitionCount = repetitionCount
        self.lapseCount = lapseCount
        self.lastReviewedAt = lastReviewedAt
        self.nextReviewAt = nextReviewAt
        self.lastResultRawValue = lastResult?.rawValue
        self.firstLearnedAt = firstLearnedAt
        self.isFavorite = isFavorite
        self.updatedAt = updatedAt
    }

    var status: CardProgressStatus {
        get { CardProgressStatus(rawValue: statusRawValue) ?? .new }
        set { statusRawValue = newValue.rawValue }
    }

    var lastResult: StudyFeedback? {
        get {
            guard let lastResultRawValue else {
                return nil
            }

            return StudyFeedback(rawValue: lastResultRawValue)
        }
        set {
            lastResultRawValue = newValue?.rawValue
        }
    }
}
