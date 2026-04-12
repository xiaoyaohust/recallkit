import Foundation

enum ImportedDeckStoreError: LocalizedError {
    case invalidPackage(String)
    case manualDeckNotFound(String)
    case bundledDeckIsReadOnly(String)

    var errorDescription: String? {
        switch self {
        case let .invalidPackage(message):
            return message
        case let .manualDeckNotFound(deckID):
            return "Manual deck \(deckID) could not be found."
        case let .bundledDeckIsReadOnly(deckID):
            return "Deck \(deckID) is bundled content and cannot be edited."
        }
    }
}

struct ManualDeckDraft: Hashable {
    let title: String
    let description: String
    let languageCode: String
}

struct ManualCardDraft: Hashable {
    let front: String
    let back: String
    let hint: String?
    let explanation: String?
    let tags: [String]
}

enum ImportedDeckStore {
    static let manualDeckIDPrefix = "custom-"

    private static let packageFileName = "deck-package.json"

    static func isManualDeckID(_ deckID: String) -> Bool {
        deckID.hasPrefix(manualDeckIDPrefix)
    }

    static func loadImportedDecks(fileManager: FileManager = .default) throws -> [LoadedDeck] {
        let rootURL = try importedDeckRootURL(fileManager: fileManager)

        guard fileManager.fileExists(atPath: rootURL.path) else {
            return []
        }

        let packageURLs = try fileManager
            .contentsOfDirectory(at: rootURL, includingPropertiesForKeys: nil)
            .map { $0.appendingPathComponent(packageFileName) }
            .filter { fileManager.fileExists(atPath: $0.path) }

        return try packageURLs
            .map(loadPackage(from:))
            .sorted { lhs, rhs in
                if lhs.deck.sortOrder == rhs.deck.sortOrder {
                    return lhs.deck.title < rhs.deck.title
                }
                return lhs.deck.sortOrder < rhs.deck.sortOrder
            }
    }

    @discardableResult
    static func importPackage(from sourceURL: URL, fileManager: FileManager = .default) throws -> LoadedDeck {
        let data = try Data(contentsOf: sourceURL)
        let package = try decodePackage(from: data)
        try writePackage(package, fileManager: fileManager)
        return makeLoadedDeck(from: package)
    }

    @discardableResult
    static func importAnyPackage(
        from sourceURL: URL,
        languageCode: String,
        fileManager: FileManager = .default
    ) throws -> LoadedDeck {
        let data = try Data(contentsOf: sourceURL)

        if let package = try? decodePackage(from: data) {
            try writePackage(package, fileManager: fileManager)
            return makeLoadedDeck(from: package)
        }

        guard let rawText = String(data: data, encoding: .utf8) else {
            throw ImportedDeckStoreError.invalidPackage("The selected file is not valid UTF-8 text.")
        }

        return try importBulkText(
            rawText,
            title: sourceURL.deletingPathExtension().lastPathComponent,
            languageCode: languageCode,
            fileManager: fileManager
        )
    }

    @discardableResult
    static func importBulkText(
        _ rawText: String,
        title: String,
        languageCode: String,
        fileManager: FileManager = .default
    ) throws -> LoadedDeck {
        let package = try BulkDeckTextImporter.makePackage(
            rawText: rawText,
            options: BulkDeckTextImportOptions(
                title: title,
                description: "Imported from CSV, TSV, plain text, clipboard, or shared text.",
                languageCode: languageCode
            )
        )
        try writePackage(package, fileManager: fileManager)
        return makeLoadedDeck(from: package)
    }

    @discardableResult
    static func createManualDeck(
        draft: ManualDeckDraft,
        fileManager: FileManager = .default
    ) throws -> LoadedDeck {
        let now = Date()
        let deckID = "\(manualDeckIDPrefix)\(UUID().uuidString.lowercased())"
        let title = draft.title.trimmingCharacters(in: .whitespacesAndNewlines)
        let description = draft.description.trimmingCharacters(in: .whitespacesAndNewlines)
        let deck = Deck(
            id: deckID,
            title: title,
            subtitle: "Custom deck",
            category: "custom",
            description: description.isEmpty ? "A custom deck created on this device." : description,
            language: draft.languageCode,
            version: "1.0.0",
            cardCount: 0,
            estimatedMinutes: 1,
            icon: "square.and.pencil",
            accentColor: "#2F6B5F",
            tags: ["custom"],
            sortOrder: manualSortOrder(now: now),
            contentHash: manualContentHash(deckID: deckID, cardCount: 0, now: now)
        )
        let package = DeckImportPackage(
            deck: deck,
            cards: CardCollection(deckId: deck.id, version: deck.version, cards: [])
        )

        try writePackage(package, fileManager: fileManager)
        return makeLoadedDeck(from: package)
    }

    @discardableResult
    static func addManualCard(
        to deckID: String,
        draft: ManualCardDraft,
        fileManager: FileManager = .default
    ) throws -> LoadedDeck {
        guard isManualDeckID(deckID) else {
            throw ImportedDeckStoreError.bundledDeckIsReadOnly(deckID)
        }

        let url = try packageURL(for: deckID, fileManager: fileManager)
        guard fileManager.fileExists(atPath: url.path) else {
            throw ImportedDeckStoreError.manualDeckNotFound(deckID)
        }

        let package = try loadImportPackage(from: url)
        let nextOrder = (package.cards.cards.map(\.order).max() ?? 0) + 1
        let cardID = "\(deckID)-card-\(UUID().uuidString.lowercased())"
        let trimmedHint = draft.hint?.trimmingCharacters(in: .whitespacesAndNewlines)
        let trimmedExplanation = draft.explanation?.trimmingCharacters(in: .whitespacesAndNewlines)
        let card = Card(
            id: cardID,
            deckId: deckID,
            front: draft.front.trimmingCharacters(in: .whitespacesAndNewlines),
            back: draft.back.trimmingCharacters(in: .whitespacesAndNewlines),
            hint: trimmedHint?.isEmpty == true ? nil : trimmedHint,
            explanation: trimmedExplanation?.isEmpty == true ? nil : trimmedExplanation,
            tags: draft.tags,
            difficulty: 1,
            examples: [],
            mnemonic: nil,
            order: nextOrder,
            contentType: "text",
            mediaRefs: [],
            knowledgePointId: cardID,
            sourceRef: "manual"
        )
        var cards = package.cards.cards
        cards.append(card)

        let updatedDeck = updatedManualDeck(
            package.deck,
            cardCount: cards.count,
            tags: Array(Set(cards.flatMap(\.tags) + ["custom"])).sorted()
        )
        let updatedPackage = DeckImportPackage(
            deck: updatedDeck,
            cards: CardCollection(deckId: deckID, version: updatedDeck.version, cards: cards)
        )

        try writePackage(updatedPackage, fileManager: fileManager)
        return makeLoadedDeck(from: updatedPackage)
    }

    private static func loadPackage(from url: URL) throws -> LoadedDeck {
        let package = try loadImportPackage(from: url)
        return makeLoadedDeck(from: package)
    }

    private static func loadImportPackage(from url: URL) throws -> DeckImportPackage {
        let data = try Data(contentsOf: url)
        let package = try decodePackage(from: data)
        try validate(package: package)
        return package
    }

    private static func decodePackage(from data: Data) throws -> DeckImportPackage {
        let decoder = JSONDecoder()
        return try decoder.decode(DeckImportPackage.self, from: data)
    }

    private static func encodePackage(_ package: DeckImportPackage) throws -> Data {
        let encoder = JSONEncoder()
        encoder.outputFormatting = [.prettyPrinted, .sortedKeys]
        return try encoder.encode(package)
    }

    private static func validate(package: DeckImportPackage) throws {
        let deck = package.deck
        let cards = package.cards.cards

        guard package.cards.deckId == deck.id else {
            throw ImportedDeckStoreError.invalidPackage("Imported cards deckId does not match the deck id.")
        }

        guard deck.cardCount == cards.count else {
            throw ImportedDeckStoreError.invalidPackage("Imported deck cardCount does not match the number of cards.")
        }

        let cardIDs = cards.map(\.id)
        guard Set(cardIDs).count == cardIDs.count else {
            throw ImportedDeckStoreError.invalidPackage("Imported deck contains duplicate card ids.")
        }

        for card in cards {
            guard card.deckId == deck.id else {
                throw ImportedDeckStoreError.invalidPackage("Imported card \(card.id) has a mismatched deckId.")
            }
            guard !card.front.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty,
                  !card.back.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty else {
                throw ImportedDeckStoreError.invalidPackage("Imported card \(card.id) has an empty front or back.")
            }
        }
    }

    private static func makeLoadedDeck(from package: DeckImportPackage) -> LoadedDeck {
        LoadedDeck(
            deck: package.deck,
            cards: package.cards.cards.sorted { $0.order < $1.order }
        )
    }

    private static func writePackage(
        _ package: DeckImportPackage,
        fileManager: FileManager
    ) throws {
        try validate(package: package)
        let targetDirectory = try importedDeckRootURL(fileManager: fileManager)
            .appendingPathComponent(package.deck.id, isDirectory: true)
        try fileManager.createDirectory(at: targetDirectory, withIntermediateDirectories: true)
        try encodePackage(package)
            .write(to: targetDirectory.appendingPathComponent(packageFileName), options: .atomic)
    }

    private static func packageURL(
        for deckID: String,
        fileManager: FileManager
    ) throws -> URL {
        try importedDeckRootURL(fileManager: fileManager)
            .appendingPathComponent(deckID, isDirectory: true)
            .appendingPathComponent(packageFileName)
    }

    private static func updatedManualDeck(
        _ deck: Deck,
        cardCount: Int,
        tags: [String],
        now: Date = .now
    ) -> Deck {
        Deck(
            id: deck.id,
            title: deck.title,
            subtitle: deck.subtitle,
            category: deck.category,
            description: deck.description,
            language: deck.language,
            version: deck.version,
            cardCount: cardCount,
            estimatedMinutes: max(1, (cardCount + 2) / 3),
            icon: deck.icon,
            accentColor: deck.accentColor,
            tags: tags,
            sortOrder: deck.sortOrder,
            contentHash: manualContentHash(deckID: deck.id, cardCount: cardCount, now: now)
        )
    }

    private static func manualSortOrder(now: Date) -> Int {
        10_000 + Int(now.timeIntervalSince1970.truncatingRemainder(dividingBy: 100_000))
    }

    private static func manualContentHash(deckID: String, cardCount: Int, now: Date) -> String {
        "\(deckID)-manual-\(cardCount)-\(Int(now.timeIntervalSince1970))"
    }

    private static func importedDeckRootURL(fileManager: FileManager) throws -> URL {
        let appSupportURL = try fileManager.url(
            for: .applicationSupportDirectory,
            in: .userDomainMask,
            appropriateFor: nil,
            create: true
        )
        let rootURL = appSupportURL
            .appendingPathComponent("RecallKit", isDirectory: true)
            .appendingPathComponent("ImportedDecks", isDirectory: true)
        try fileManager.createDirectory(at: rootURL, withIntermediateDirectories: true)
        return rootURL
    }
}
