import Foundation
import SwiftData

enum StatsScreenState: Equatable {
    case loading
    case loaded
    case failed(String)
}

struct DeckProgressStat: Identifiable, Equatable {
    let id: String
    let title: String
    let subtitle: String
    let completionRate: Double
    let progressText: String
    let dueCount: Int
    let newCount: Int
    let totalCount: Int
}

struct WeakTagStat: Identifiable, Equatable {
    let id: String
    let tag: String
    let weakCount: Int
    let reviewedCount: Int
}

struct StatsDashboard: Equatable {
    let todayLearnCount: Int
    let todayReviewCount: Int
    let totalLearnedCardCount: Int
    let streakDays: Int
    let weakTagStats: [WeakTagStat]
    let deckStats: [DeckProgressStat]

    static let empty = StatsDashboard(
        todayLearnCount: 0,
        todayReviewCount: 0,
        totalLearnedCardCount: 0,
        streakDays: 0,
        weakTagStats: [],
        deckStats: []
    )
}

@MainActor
final class StatsViewModel: ObservableObject {
    @Published private(set) var screenState: StatsScreenState = .loading
    @Published private(set) var dashboard: StatsDashboard = .empty

    private let loader: DeckLoading

    init(loader: DeckLoading = BundleDeckLoader()) {
        self.loader = loader
    }

    func load(context: ModelContext) {
        screenState = .loading

        do {
            let loadedDecks = try loader.loadLibrary()
            let progress = try CardProgressStore(context: context).allProgress()
            let sessions = try StudySessionStore(context: context).allSessions()
            let summaries = DeckLibraryBuilder.makeSummaries(from: loadedDecks, progress: progress)

            dashboard = makeDashboard(
                progress: progress,
                sessions: sessions,
                loadedDecks: loadedDecks,
                summaries: summaries
            )
            screenState = .loaded
        } catch {
            dashboard = .empty
            screenState = .failed(error.localizedDescription)
        }
    }

    private func makeDashboard(
        progress: [UserCardProgress],
        sessions: [StudySession],
        loadedDecks: [LoadedDeck],
        summaries: [DeckSummary],
        now: Date = .now,
        calendar: Calendar = .current
    ) -> StatsDashboard {
        let todaySessions = sessions.filter {
            calendar.isDate($0.startedAt, inSameDayAs: now)
        }
        let todayLearnCount = todaySessions
            .filter { $0.mode == .learn }
            .reduce(0) { $0 + $1.reviewedCount }
        let todayReviewCount = todaySessions
            .filter { $0.mode == .review }
            .reduce(0) { $0 + $1.reviewedCount }
        let totalLearnedCardCount = progress
            .filter { $0.status != .new }
            .map(\.cardId)
        let uniqueLearnedCardCount = Set(totalLearnedCardCount).count

        return StatsDashboard(
            todayLearnCount: todayLearnCount,
            todayReviewCount: todayReviewCount,
            totalLearnedCardCount: uniqueLearnedCardCount,
            streakDays: makeStreakDays(from: sessions, now: now, calendar: calendar),
            weakTagStats: makeWeakTagStats(progress: progress, loadedDecks: loadedDecks),
            deckStats: summaries.map { summary in
                DeckProgressStat(
                    id: summary.id,
                    title: summary.deck.title,
                    subtitle: summary.deck.subtitle,
                    completionRate: summary.completionRate,
                    progressText: "\(summary.completionPercentText) introduced",
                    dueCount: summary.dueCount,
                    newCount: summary.newCount,
                    totalCount: summary.cardCount
                )
            }
        )
    }

    private func makeWeakTagStats(
        progress: [UserCardProgress],
        loadedDecks: [LoadedDeck]
    ) -> [WeakTagStat] {
        var cardsByID: [String: Card] = [:]
        for loadedDeck in loadedDecks {
            for card in loadedDeck.cards {
                cardsByID[card.id] = card
            }
        }
        var weakCounts: [String: Int] = [:]
        var reviewedCounts: [String: Int] = [:]

        for item in progress {
            guard let card = cardsByID[item.cardId], let result = item.lastResult else {
                continue
            }

            for tag in card.tags {
                reviewedCounts[tag, default: 0] += 1
                if result == .again || result == .hard {
                    weakCounts[tag, default: 0] += 1
                }
            }
        }

        return weakCounts
            .filter { $0.value > 0 }
            .sorted { lhs, rhs in
                if lhs.value == rhs.value {
                    return lhs.key < rhs.key
                }
                return lhs.value > rhs.value
            }
            .prefix(5)
            .map { tag, weakCount in
                let reviewedCount = reviewedCounts[tag, default: weakCount]
                return WeakTagStat(
                    id: tag,
                    tag: tag,
                    weakCount: weakCount,
                    reviewedCount: reviewedCount
                )
            }
    }

    private func makeStreakDays(
        from sessions: [StudySession],
        now: Date,
        calendar: Calendar
    ) -> Int {
        guard !sessions.isEmpty else {
            return 0
        }

        let activeDays = Set(sessions.map { calendar.startOfDay(for: $0.startedAt) })
        var cursor = calendar.startOfDay(for: now)

        if !activeDays.contains(cursor) {
            guard let yesterday = calendar.date(byAdding: .day, value: -1, to: cursor) else {
                return 0
            }
            cursor = yesterday
        }

        var streakDays = 0
        while activeDays.contains(cursor) {
            streakDays += 1
            guard let previousDay = calendar.date(byAdding: .day, value: -1, to: cursor) else {
                break
            }
            cursor = previousDay
        }

        return streakDays
    }
}
