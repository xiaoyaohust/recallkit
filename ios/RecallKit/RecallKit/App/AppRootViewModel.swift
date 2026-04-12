import Foundation
import SwiftData

@MainActor
final class AppRootViewModel: ObservableObject {
    @Published private(set) var loadState: ContentLoadState = .idle
    @Published private(set) var deckSummaries: [DeckSummary] = []

    private let loader: DeckLoading
    private let contentVersionStore: ContentVersionStore

    init(
        loader: DeckLoading = BundleDeckLoader(),
        contentVersionStore: ContentVersionStore = ContentVersionStore()
    ) {
        self.loader = loader
        self.contentVersionStore = contentVersionStore
    }

    var dashboard: HomeDashboard {
        DeckLibraryBuilder.makeHomeDashboard(from: deckSummaries)
    }

    func makeDashboard(dailyNewCardLimit: Int) -> HomeDashboard {
        DeckLibraryBuilder.makeHomeDashboard(
            from: deckSummaries,
            dailyNewCardLimit: dailyNewCardLimit
        )
    }

    var recommendedDeckSummary: DeckSummary? {
        deckSummaries.first
    }

    func loadIfNeeded(context: ModelContext? = nil) {
        guard loadState == .idle || loadState.isFailed else {
            return
        }

        reload(context: context)
    }

    func reload(context: ModelContext? = nil) {
        loadState = .loading

        do {
            let loadedDecks = try loader.loadLibrary()
            let contentStates = contentVersionStore.states(for: loadedDecks)
            let progress: [UserCardProgress]
            if let context {
                progress = try CardProgressStore(context: context).allProgress()
            } else {
                progress = []
            }
            deckSummaries = DeckLibraryBuilder.makeSummaries(
                from: loadedDecks,
                progress: progress,
                contentStates: contentStates
            )
            contentVersionStore.markSeen(loadedDecks)
            loadState = .loaded
        } catch {
            deckSummaries = []
            loadState = .failed(error.localizedDescription)
        }
    }
}
