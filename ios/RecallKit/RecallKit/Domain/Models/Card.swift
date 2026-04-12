import Foundation

struct CardCollection: Codable, Hashable {
    let deckId: String
    let version: String
    let cards: [Card]
}

struct Card: Codable, Hashable, Identifiable {
    let id: String
    let deckId: String
    let front: String
    let back: String
    let hint: String?
    let explanation: String?
    let tags: [String]
    let difficulty: Int
    let examples: [String]
    let mnemonic: String?
    let order: Int
    let contentType: String
    let mediaRefs: [String]
    let knowledgePointId: String
    let sourceRef: String
}
