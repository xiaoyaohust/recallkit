import Foundation
import SwiftData
import SwiftUI

enum ReviewScreenState: Equatable {
    case loading
    case active
    case empty(String)
    case completed
    case failed(String)
}

struct ReviewSessionSummary: Equatable {
    let reviewedCount: Int
    let againCount: Int
    let hardCount: Int
    let goodCount: Int
}

@MainActor
final class ReviewSessionViewModel: ObservableObject {
    @Published private(set) var screenState: ReviewScreenState = .loading
    @Published private(set) var currentIndex: Int = 0
    @Published private(set) var totalCards: Int = 0
    @Published private(set) var currentCard: Card?
    @Published private(set) var favoriteCardIDs = Set<String>()
    @Published private(set) var sessionSummary: ReviewSessionSummary?
    @Published var isAnswerRevealed = false

    let deck: Deck?
    let tagFilter: String?
    let favoriteOnly: Bool

    private let loader: DeckLoading
    private let sessionCardLimit: Int
    private let sessionStartedAt = Date()
    private var cards: [Card] = []
    private var requeuedAgainCardIDs = Set<String>()
    private var hasLoaded = false
    private var againCount = 0
    private var hardCount = 0
    private var goodCount = 0

    init(
        deck: Deck?,
        tagFilter: String? = nil,
        favoriteOnly: Bool = false,
        loader: DeckLoading = BundleDeckLoader(),
        sessionCardLimit: Int = 20
    ) {
        self.deck = deck
        self.tagFilter = tagFilter
        self.favoriteOnly = favoriteOnly
        self.loader = loader
        self.sessionCardLimit = max(1, sessionCardLimit)
    }

    func loadIfNeeded(context: ModelContext) {
        guard !hasLoaded else {
            return
        }

        hasLoaded = true
        load(context: context)
    }

    func toggleReveal() {
        guard screenState == .active else {
            return
        }

        withAnimation(.easeInOut(duration: 0.2)) {
            isAnswerRevealed.toggle()
        }
    }

    func submit(_ feedback: StudyFeedback, context: ModelContext) {
        guard let currentCard else {
            return
        }

        do {
            try CardProgressStore(context: context).saveReviewResult(card: currentCard, feedback: feedback)
            updateCounters(for: feedback)
            requeueAgainCardIfNeeded(currentCard, feedback: feedback)
            try advance(context: context)
        } catch {
            screenState = .failed(error.localizedDescription)
        }
    }

    func toggleFavorite(context: ModelContext) {
        guard let currentCard else {
            return
        }

        do {
            let nextValue = !favoriteCardIDs.contains(currentCard.id)
            try CardProgressStore(context: context).setFavorite(card: currentCard, isFavorite: nextValue)
            if nextValue {
                favoriteCardIDs.insert(currentCard.id)
            } else {
                favoriteCardIDs.remove(currentCard.id)
            }
        } catch {
            screenState = .failed(error.localizedDescription)
        }
    }

    var currentCardIsFavorite: Bool {
        guard let currentCard else {
            return false
        }

        return favoriteCardIDs.contains(currentCard.id)
    }

    var progressText: String {
        guard totalCards > 0 else {
            return "0 / 0"
        }

        return "\(min(currentIndex + 1, totalCards)) / \(totalCards)"
    }

    private func load(context: ModelContext) {
        guard let deck else {
            screenState = .failed("No deck selected for review.")
            return
        }

        do {
            let loadedDeck = try loader.loadDeck(id: deck.id)
            let progressStore = CardProgressStore(context: context)
            favoriteCardIDs = try progressStore.favoriteCardIDs(for: deck.id)
            let progressByCardID = Dictionary(
                try progressStore
                    .allProgress()
                    .filter { $0.deckId == deck.id }
                    .map { ($0.cardId, $0) },
                uniquingKeysWith: { _, latest in latest }
            )
            let dueProgressByCardID = try progressStore.dueProgressByCardID(for: deck.id)
            let queuedCards = Array(
                loadedDeck.cards
                    .filter { card in
                        if favoriteOnly {
                            guard let progress = progressByCardID[card.id] else {
                                return false
                            }
                            return progress.isFavorite && progress.status != .new
                        }

                        return dueProgressByCardID[card.id] != nil
                    }
                    .filter { card in
                        tagFilter.map { card.tags.contains($0) } ?? true
                    }
                    .sorted { lhs, rhs in
                        let lhsDueDate = progressByCardID[lhs.id]?.nextReviewAt ?? .distantFuture
                        let rhsDueDate = progressByCardID[rhs.id]?.nextReviewAt ?? .distantFuture

                        if lhsDueDate == rhsDueDate {
                            return lhs.order < rhs.order
                        }

                        return lhsDueDate < rhsDueDate
                    }
                    .prefix(sessionCardLimit)
            )

            cards = queuedCards
            totalCards = queuedCards.count
            currentIndex = 0
            currentCard = queuedCards.first
            sessionSummary = nil
            isAnswerRevealed = false
            requeuedAgainCardIDs = []

            if queuedCards.isEmpty {
                if favoriteOnly {
                    screenState = .empty("No favorite cards are ready for review yet. Mark cards while studying, then come back here for a focused pass.")
                } else if let tagFilter {
                    screenState = .empty("No cards tagged \(tagFilter) are due right now. Try another tag, or learn new cards to keep momentum.")
                } else {
                    screenState = .empty("No cards are due for this deck right now. If you want to keep momentum, learn up to 10 new cards and they will return on schedule.")
                }
            } else {
                screenState = .active
            }
        } catch {
            screenState = .failed(error.localizedDescription)
        }
    }

    private func advance(context: ModelContext) throws {
        currentIndex += 1
        isAnswerRevealed = false

        if currentIndex >= cards.count {
            try saveSessionIfNeeded(context: context)
            currentCard = nil
            sessionSummary = ReviewSessionSummary(
                reviewedCount: cards.count,
                againCount: againCount,
                hardCount: hardCount,
                goodCount: goodCount
            )
            screenState = .completed
        } else {
            currentCard = cards[currentIndex]
            screenState = .active
        }
    }

    private func updateCounters(for feedback: StudyFeedback) {
        switch feedback {
        case .again:
            againCount += 1
        case .hard:
            hardCount += 1
        case .good:
            goodCount += 1
        }
    }

    private func requeueAgainCardIfNeeded(_ card: Card, feedback: StudyFeedback) {
        guard feedback == .again, !requeuedAgainCardIDs.contains(card.id) else {
            return
        }

        requeuedAgainCardIDs.insert(card.id)
        let targetIndex = min(currentIndex + 3, cards.count)
        cards.insert(card, at: targetIndex)
        totalCards = cards.count
    }

    private func saveSessionIfNeeded(context: ModelContext) throws {
        guard let deck else {
            return
        }

        try StudySessionStore(context: context).saveCompletedSession(
            deckId: deck.id,
            mode: .review,
            startedAt: sessionStartedAt,
            reviewedCount: cards.count,
            againCount: againCount,
            hardCount: hardCount,
            goodCount: goodCount
        )
    }
}
