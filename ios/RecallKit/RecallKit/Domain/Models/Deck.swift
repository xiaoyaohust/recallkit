import Foundation

struct DeckCatalog: Codable, Hashable {
    let version: String
    let generatedAt: Date
    let decks: [DeckCatalogEntry]
}

struct DeckCatalogEntry: Codable, Hashable, Identifiable {
    let id: String
    let path: String
    let title: String
    let subtitle: String
    let category: String
    let description: String
    let language: String
    let version: String
    let cardCount: Int
    let estimatedMinutes: Int
    let icon: String
    let accentColor: String
    let tags: [String]
    let sortOrder: Int
    let contentHash: String

    var deck: Deck {
        Deck(
            id: id,
            title: title,
            subtitle: subtitle,
            category: category,
            description: description,
            language: language,
            version: version,
            cardCount: cardCount,
            estimatedMinutes: estimatedMinutes,
            icon: icon,
            accentColor: accentColor,
            tags: tags,
            sortOrder: sortOrder,
            contentHash: contentHash
        )
    }
}

struct Deck: Codable, Hashable, Identifiable {
    let id: String
    let title: String
    let subtitle: String
    let category: String
    let description: String
    let language: String
    let version: String
    let cardCount: Int
    let estimatedMinutes: Int
    let icon: String
    let accentColor: String
    let tags: [String]
    let sortOrder: Int
    let contentHash: String
}
