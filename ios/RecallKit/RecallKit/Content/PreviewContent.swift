import Foundation

enum PreviewContent {
    static let decks: [Deck] = [
        Deck(
            id: "starter-basic-english",
            title: "Basic English Starter",
            subtitle: "30 everyday words",
            category: "language",
            description: "A calm starter deck used to validate the study flow and offline storage model.",
            language: "en",
            version: "1.0.0",
            cardCount: 30,
            estimatedMinutes: 12,
            icon: "book.closed",
            accentColor: "#2F6B5F",
            tags: ["starter", "language", "mvp"],
            sortOrder: 10,
            contentHash: "starter-basic-english-v1"
        )
    ]

    static let deckSummaries: [DeckSummary] = [
        DeckSummary(
            deck: decks[0],
            cardCount: 30,
            newCount: 30,
            dueCount: 0,
            favoriteCount: 0,
            mediaCardCount: 0,
            completionRate: 0,
            contentState: .current,
            tagSummaries: [
                DeckTagSummary(tag: "starter", cardCount: 30, dueCount: 0),
                DeckTagSummary(tag: "verb", cardCount: 12, dueCount: 0)
            ],
            statusText: "Ready to start",
            actionText: "Learn new cards"
        )
    ]

    static let homeDashboard = DeckLibraryBuilder.makeHomeDashboard(from: deckSummaries)

    static let sampleCards: [Card] = [
        Card(
            id: "starter-basic-english-001",
            deckId: "starter-basic-english",
            front: "adapt",
            back: "to change your behavior so that it fits a new situation",
            hint: "Change to fit",
            explanation: "Use it when someone becomes comfortable with a new environment, tool, or rule.",
            tags: ["starter", "verb"],
            difficulty: 1,
            examples: ["It takes time to adapt to a new city."],
            mnemonic: "Adjust to the map.",
            order: 1,
            contentType: "text",
            mediaRefs: [],
            knowledgePointId: "vocab-adapt",
            sourceRef: "starter-basic-english"
        ),
        Card(
            id: "starter-basic-english-002",
            deckId: "starter-basic-english",
            front: "balance",
            back: "a state where different parts are in the correct amount or position",
            hint: "Stable middle point",
            explanation: "Often used for physical stability, healthy routines, or financial amounts.",
            tags: ["starter", "noun"],
            difficulty: 1,
            examples: ["Work-life balance matters for long-term learning."],
            mnemonic: "A scale staying level.",
            order: 2,
            contentType: "text",
            mediaRefs: [],
            knowledgePointId: "vocab-balance",
            sourceRef: "starter-basic-english"
        ),
        Card(
            id: "starter-basic-english-003",
            deckId: "starter-basic-english",
            front: "clarify",
            back: "to make something easier to understand",
            hint: "Make it clear",
            explanation: "Useful for explanations, directions, and requirements.",
            tags: ["starter", "verb"],
            difficulty: 1,
            examples: ["The teacher clarified the final step."],
            mnemonic: "Clear + verify.",
            order: 3,
            contentType: "text",
            mediaRefs: [],
            knowledgePointId: "vocab-clarify",
            sourceRef: "starter-basic-english"
        )
    ]
}

struct PreviewDeckLoader: DeckLoading {
    func loadLibrary() throws -> [LoadedDeck] {
        [
            LoadedDeck(
                deck: PreviewContent.decks[0],
                cards: PreviewContent.sampleCards
            )
        ]
    }

    func loadDeck(id: String) throws -> LoadedDeck {
        guard id == PreviewContent.decks[0].id else {
            throw DeckLoadingError.missingFile("preview deck \(id)")
        }

        return LoadedDeck(
            deck: PreviewContent.decks[0],
            cards: PreviewContent.sampleCards
        )
    }
}
