import Foundation

struct DeckContentSnapshot: Codable, Hashable {
    let version: String
    let contentHash: String
    let seenAt: Date
}

struct ContentVersionStore {
    private let userDefaults: UserDefaults
    private let storageKey = "recallkit.contentVersionSnapshots"

    init(userDefaults: UserDefaults = .standard) {
        self.userDefaults = userDefaults
    }

    func states(for loadedDecks: [LoadedDeck], now: Date = .now) -> [String: DeckContentState] {
        let snapshots = loadSnapshots()

        return Dictionary(
            uniqueKeysWithValues: loadedDecks.map { loadedDeck in
                let deck = loadedDeck.deck
                guard let previous = snapshots[deck.id] else {
                    return (deck.id, DeckContentState.current)
                }

                if previous.version != deck.version || previous.contentHash != deck.contentHash {
                    return (
                        deck.id,
                        DeckContentState.updated(
                            previousVersion: previous.version,
                            previousContentHash: previous.contentHash
                        )
                    )
                }

                return (deck.id, DeckContentState.current)
            }
        )
    }

    func markSeen(_ loadedDecks: [LoadedDeck], now: Date = .now) {
        var snapshots = loadSnapshots()

        for loadedDeck in loadedDecks {
            snapshots[loadedDeck.deck.id] = DeckContentSnapshot(
                version: loadedDeck.deck.version,
                contentHash: loadedDeck.deck.contentHash,
                seenAt: now
            )
        }

        saveSnapshots(snapshots)
    }

    private func loadSnapshots() -> [String: DeckContentSnapshot] {
        guard let data = userDefaults.data(forKey: storageKey) else {
            return [:]
        }

        return (try? JSONDecoder().decode([String: DeckContentSnapshot].self, from: data)) ?? [:]
    }

    private func saveSnapshots(_ snapshots: [String: DeckContentSnapshot]) {
        guard let data = try? JSONEncoder().encode(snapshots) else {
            return
        }

        userDefaults.set(data, forKey: storageKey)
    }
}
