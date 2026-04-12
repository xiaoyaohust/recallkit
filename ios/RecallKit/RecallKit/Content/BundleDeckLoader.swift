import Foundation

protocol DeckLoading {
    func loadLibrary() throws -> [LoadedDeck]
    func loadDeck(id: String) throws -> LoadedDeck
}

enum DeckLoadingError: LocalizedError {
    case missingSharedContentRoot
    case missingFile(String)

    var errorDescription: String? {
        switch self {
        case .missingSharedContentRoot:
            return "The shared-content folder could not be found in the app bundle."
        case let .missingFile(path):
            return "Missing bundled resource at path: \(path)"
        }
    }
}

struct BundleDeckLoader: DeckLoading {
    private let bundle: Bundle
    private let rootFolderName: String

    init(bundle: Bundle = .main, rootFolderName: String = "shared-content") {
        self.bundle = bundle
        self.rootFolderName = rootFolderName
    }

    func loadLibrary() throws -> [LoadedDeck] {
        let catalog: DeckCatalog = try decode(relativePath: "catalog/deck-catalog.json")

        let bundledDecks = try catalog.decks
            .sorted { $0.sortOrder < $1.sortOrder }
            .map { entry in
                let deck: Deck = try decode(relativePath: "\(entry.path)/deck.json")
                let cards: CardCollection = try decode(relativePath: "\(entry.path)/cards.json")

                return LoadedDeck(deck: deck, cards: cards.cards.sorted { $0.order < $1.order })
            }
        let importedDecks = try ImportedDeckStore.loadImportedDecks()

        return mergedDecks(bundled: bundledDecks, imported: importedDecks)
    }

    func loadDeck(id: String) throws -> LoadedDeck {
        guard let deck = try loadLibrary().first(where: { $0.deck.id == id }) else {
            throw DeckLoadingError.missingFile("deck with id \(id)")
        }

        return deck
    }

    private func decode<T: Decodable>(relativePath: String) throws -> T {
        let data = try Data(contentsOf: resolvedURL(for: relativePath))
        let decoder = JSONDecoder()
        decoder.dateDecodingStrategy = .iso8601
        return try decoder.decode(T.self, from: data)
    }

    private func resolvedURL(for relativePath: String) throws -> URL {
        guard let bundleRoot = bundle.resourceURL?.appendingPathComponent(rootFolderName, isDirectory: true) else {
            throw DeckLoadingError.missingSharedContentRoot
        }

        let fileURL = bundleRoot.appendingPathComponent(relativePath)
        guard FileManager.default.fileExists(atPath: fileURL.path) else {
            throw DeckLoadingError.missingFile(fileURL.path)
        }

        return fileURL
    }

    private func mergedDecks(bundled: [LoadedDeck], imported: [LoadedDeck]) -> [LoadedDeck] {
        var decksByID: [String: LoadedDeck] = [:]

        for deck in bundled {
            decksByID[deck.deck.id] = deck
        }

        for deck in imported {
            decksByID[deck.deck.id] = deck
        }

        return decksByID.values.sorted { lhs, rhs in
            if lhs.deck.sortOrder == rhs.deck.sortOrder {
                return lhs.deck.title < rhs.deck.title
            }
            return lhs.deck.sortOrder < rhs.deck.sortOrder
        }
    }
}
