import Foundation

enum ContentLoadState: Equatable {
    case idle
    case loading
    case loaded
    case failed(String)

    var isFailed: Bool {
        if case .failed = self { return true }
        return false
    }
}

struct LoadedDeck: Hashable, Identifiable {
    let deck: Deck
    let cards: [Card]

    var id: String { deck.id }
}

struct DeckSummary: Hashable, Identifiable {
    let deck: Deck
    let cardCount: Int
    let newCount: Int
    let dueCount: Int
    let favoriteCount: Int
    let mediaCardCount: Int
    let completionRate: Double
    let contentState: DeckContentState
    let tagSummaries: [DeckTagSummary]
    let statusText: String
    let actionText: String

    var id: String { deck.id }

    var completionPercentText: String {
        "\(Int(completionRate * 100))%"
    }
}

enum DeckContentState: Hashable {
    case current
    case updated(previousVersion: String, previousContentHash: String)

    var label: String {
        switch self {
        case .current:
            return "Content current"
        case let .updated(previousVersion, _):
            return "Updated from \(previousVersion)"
        }
    }
}

struct DeckTagSummary: Hashable, Identifiable {
    let tag: String
    let cardCount: Int
    let dueCount: Int

    var id: String { tag }
}

struct HomeDashboard: Hashable {
    let headline: String
    let supportingText: String
    let todayDueCount: Int
    let todayLearnCount: Int
    let streakDays: Int
    let totalDeckCount: Int
    let totalCardCount: Int

    static let empty = HomeDashboard(
        headline: "Preparing your offline library.",
        supportingText: "Deck metadata and starter content are loading from the app bundle.",
        todayDueCount: 0,
        todayLearnCount: 0,
        streakDays: 0,
        totalDeckCount: 0,
        totalCardCount: 0
    )
}

enum DeckLibraryBuilder {
    static func makeSummaries(
        from loadedDecks: [LoadedDeck],
        progress: [UserCardProgress] = [],
        contentStates: [String: DeckContentState] = [:],
        now: Date = .now
    ) -> [DeckSummary] {
        let progressByDeck = Dictionary(grouping: progress, by: \.deckId)

        return loadedDecks
            .sorted { lhs, rhs in
                lhs.deck.sortOrder < rhs.deck.sortOrder
            }
            .map { loadedDeck in
                let cardCount = loadedDeck.cards.count
                let deckCardIDs = Set(loadedDeck.cards.map(\.id))
                let deckProgress = (progressByDeck[loadedDeck.deck.id] ?? [])
                    .filter { deckCardIDs.contains($0.cardId) }
                let introducedCount = deckProgress
                    .filter { $0.status != .new }
                    .map(\.cardId)
                    .uniqued()
                    .count
                let favoriteCount = deckProgress
                    .filter(\.isFavorite)
                    .map(\.cardId)
                    .uniqued()
                    .count
                let mediaCardCount = loadedDeck.cards
                    .filter { $0.contentType != "text" || !$0.mediaRefs.isEmpty }
                    .count
                let newCount = max(0, cardCount - introducedCount)
                let dueCount = deckProgress.filter {
                    SpacedRepetitionScheduler.isDue($0, now: now)
                }.count
                let dueCardIDs = Set(deckProgress.filter {
                    SpacedRepetitionScheduler.isDue($0, now: now)
                }.map(\.cardId))
                let tagSummaries = makeTagSummaries(cards: loadedDeck.cards, dueCardIDs: dueCardIDs)
                let completionRate = cardCount > 0 ? Double(introducedCount) / Double(cardCount) : 0
                let statusText: String
                let actionText: String

                if dueCount > 0 {
                    statusText = "\(dueCount) due now"
                    actionText = "Review due cards"
                } else if introducedCount == 0 {
                    statusText = cardCount > 0 ? "Ready to start" : "Empty deck"
                    actionText = cardCount > 0 ? "Learn new cards" : "No cards available"
                } else if newCount > 0 {
                    statusText = "\(introducedCount) learned"
                    actionText = "Continue learning"
                } else {
                    statusText = "All cards introduced"
                    actionText = "Review when due"
                }

                return DeckSummary(
                    deck: loadedDeck.deck,
                    cardCount: cardCount,
                    newCount: newCount,
                    dueCount: dueCount,
                    favoriteCount: favoriteCount,
                    mediaCardCount: mediaCardCount,
                    completionRate: completionRate,
                    contentState: contentStates[loadedDeck.deck.id] ?? .current,
                    tagSummaries: tagSummaries,
                    statusText: statusText,
                    actionText: actionText
                )
            }
    }

    static func makeHomeDashboard(
        from summaries: [DeckSummary],
        dailyNewCardLimit: Int = 10
    ) -> HomeDashboard {
        guard let recommendedDeck = summaries.first else {
            return .empty
        }

        let dueCount = summaries.reduce(0) { $0 + $1.dueCount }
        let learnCount = min(max(1, dailyNewCardLimit), recommendedDeck.newCount)
        let totalCardCount = summaries.reduce(0) { $0 + $1.cardCount }

        let headline: String
        if dueCount > 0 {
            headline = "Review \(dueCount) due cards, then continue learning."
        } else {
            headline = "Start with \(learnCount) new cards today."
        }

        return HomeDashboard(
            headline: headline,
            supportingText: "Everything is available offline. Begin with \(recommendedDeck.deck.title) and keep the routine steady.",
            todayDueCount: dueCount,
            todayLearnCount: learnCount,
            streakDays: 0,
            totalDeckCount: summaries.count,
            totalCardCount: totalCardCount
        )
    }

    private static func makeTagSummaries(cards: [Card], dueCardIDs: Set<String>) -> [DeckTagSummary] {
        let tags = cards.flatMap(\.tags).uniqued().sorted()

        return tags.map { tag in
            let taggedCards = cards.filter { $0.tags.contains(tag) }

            return DeckTagSummary(
                tag: tag,
                cardCount: taggedCards.count,
                dueCount: taggedCards.filter { dueCardIDs.contains($0.id) }.count
            )
        }
    }
}

private extension Sequence where Element: Hashable {
    func uniqued() -> [Element] {
        var seen = Set<Element>()
        return filter { seen.insert($0).inserted }
    }
}
