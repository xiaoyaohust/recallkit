import Foundation

struct DeckImportPackage: Codable, Hashable {
    let deck: Deck
    let cards: CardCollection
}
