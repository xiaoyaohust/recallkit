import Foundation
import SwiftUI
import SwiftData

enum LearnScreenState: Equatable {
    case loading
    case active
    case empty(String)
    case completed
    case failed(String)
}

struct LearnSessionSummary: Equatable {
    let studiedCount: Int
    let againCount: Int
    let hardCount: Int
    let goodCount: Int
}

@MainActor
final class LearnSessionViewModel: ObservableObject {
    @Published private(set) var screenState: LearnScreenState = .loading
    @Published private(set) var currentIndex: Int = 0
    @Published private(set) var totalCards: Int = 0
    @Published private(set) var currentCard: Card?
    @Published private(set) var favoriteCardIDs = Set<String>()
    @Published private(set) var sessionSummary: LearnSessionSummary?
    @Published var isAnswerRevealed = false

    let deck: Deck?

    private let loader: DeckLoading
    private let sessionCardLimit: Int
    private let sessionStartedAt = Date()
    private var cards: [Card] = []
    private var hasLoaded = false
    private var againCount = 0
    private var hardCount = 0
    private var goodCount = 0

    init(deck: Deck?, loader: DeckLoading = BundleDeckLoader(), sessionCardLimit: Int = 10) {
        self.deck = deck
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
            try CardProgressStore(context: context).saveLearnResult(card: currentCard, feedback: feedback)
            updateCounters(for: feedback)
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
            screenState = .failed("No deck selected for learning.")
            return
        }

        do {
            let loadedDeck = try loader.loadDeck(id: deck.id)
            let progressStore = CardProgressStore(context: context)
            let learnedCardIDs = try progressStore.learnedCardIDs(for: deck.id)
            favoriteCardIDs = try progressStore.favoriteCardIDs(for: deck.id)
            let queuedCards = Array(
                loadedDeck.cards
                    .filter { !learnedCardIDs.contains($0.id) }
                    .prefix(sessionCardLimit)
            )

            cards = queuedCards
            totalCards = queuedCards.count
            currentIndex = 0
            currentCard = queuedCards.first
            sessionSummary = nil
            isAnswerRevealed = false

            if queuedCards.isEmpty {
                screenState = .empty("This deck has no new cards left. You're caught up on introductions; come back for review when cards are due.")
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
            sessionSummary = LearnSessionSummary(
                studiedCount: cards.count,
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

    private func saveSessionIfNeeded(context: ModelContext) throws {
        guard let deck else {
            return
        }

        try StudySessionStore(context: context).saveCompletedSession(
            deckId: deck.id,
            mode: .learn,
            startedAt: sessionStartedAt,
            reviewedCount: cards.count,
            againCount: againCount,
            hardCount: hardCount,
            goodCount: goodCount
        )
    }
}
