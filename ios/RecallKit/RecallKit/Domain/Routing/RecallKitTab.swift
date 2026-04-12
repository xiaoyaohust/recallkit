import Foundation

enum RecallKitTab: String, CaseIterable, Identifiable {
    case home
    case decks
    case search
    case stats
    case settings

    var id: String { rawValue }

    func title(language: AppLanguage) -> String {
        RecallKitStrings(language).tabTitle(self)
    }

    var systemImage: String {
        switch self {
        case .home:
            return "house"
        case .decks:
            return "square.stack.3d.up"
        case .search:
            return "magnifyingglass"
        case .stats:
            return "chart.bar"
        case .settings:
            return "gearshape"
        }
    }
}

struct FocusRoute: Identifiable {
    let mode: StudyMode
    let deck: Deck
    let tagFilter: String?
    let favoriteOnly: Bool

    init(mode: StudyMode, deck: Deck, tagFilter: String? = nil, favoriteOnly: Bool = false) {
        self.mode = mode
        self.deck = deck
        self.tagFilter = tagFilter
        self.favoriteOnly = favoriteOnly
    }

    var id: String {
        "\(mode.rawValue)-\(deck.id)-\(tagFilter ?? "all")-\(favoriteOnly ? "favorites" : "scheduled")"
    }
}
