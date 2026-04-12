import Foundation
import SwiftData

struct CardSearchResult: Identifiable, Equatable {
    let card: Card
    let deck: Deck
    let isFavorite: Bool

    var id: String { card.id }
}

@MainActor
final class CardSearchViewModel: ObservableObject {
    @Published var query = ""
    @Published private(set) var results: [CardSearchResult] = []
    @Published private(set) var loadState: ContentLoadState = .idle

    private let loader: DeckLoading
    private var loadedDecks: [LoadedDeck] = []
    private var favoriteCardIDs = Set<String>()

    init(loader: DeckLoading = BundleDeckLoader()) {
        self.loader = loader
    }

    func loadIfNeeded(context: ModelContext) {
        guard loadState == .idle else {
            return
        }

        reload(context: context)
    }

    func reload(context: ModelContext) {
        loadState = .loading

        do {
            loadedDecks = try loader.loadLibrary()
            favoriteCardIDs = try CardProgressStore(context: context).favoriteCardIDs()
            rebuildResults()
            loadState = .loaded
        } catch {
            results = []
            loadState = .failed(error.localizedDescription)
        }
    }

    func updateQuery(_ value: String) {
        query = value
        rebuildResults()
    }

    func toggleFavorite(card: Card, context: ModelContext) {
        do {
            let nextValue = !favoriteCardIDs.contains(card.id)
            try CardProgressStore(context: context).setFavorite(card: card, isFavorite: nextValue)

            if nextValue {
                favoriteCardIDs.insert(card.id)
            } else {
                favoriteCardIDs.remove(card.id)
            }

            rebuildResults()
        } catch {
            loadState = .failed(error.localizedDescription)
        }
    }

    private func rebuildResults() {
        let normalizedQuery = query
            .trimmingCharacters(in: .whitespacesAndNewlines)
            .lowercased()

        results = loadedDecks
            .flatMap { loadedDeck in
                loadedDeck.cards.map { card in
                    CardSearchResult(
                        card: card,
                        deck: loadedDeck.deck,
                        isFavorite: favoriteCardIDs.contains(card.id)
                    )
                }
            }
            .filter { result in
                guard !normalizedQuery.isEmpty else {
                    return true
                }

                return searchableText(for: result).contains(normalizedQuery)
            }
            .sorted { lhs, rhs in
                if lhs.deck.sortOrder == rhs.deck.sortOrder {
                    return lhs.card.order < rhs.card.order
                }

                return lhs.deck.sortOrder < rhs.deck.sortOrder
            }
            .prefix(80)
            .map { $0 }
    }

    private func searchableText(for result: CardSearchResult) -> String {
        var tokens: [String] = [
            result.deck.title,
            result.deck.category,
            result.card.front,
            result.card.back,
            result.card.tags.joined(separator: " "),
            result.card.examples.joined(separator: " ")
        ]

        if let hint = result.card.hint {
            tokens.append(hint)
        }
        if let explanation = result.card.explanation {
            tokens.append(explanation)
        }
        if let mnemonic = result.card.mnemonic {
            tokens.append(mnemonic)
        }

        return tokens.joined(separator: " ").lowercased()
    }
}
