import SwiftUI
import SwiftData
import UIKit
import UniformTypeIdentifiers

struct AppRootView: View {
    @Environment(\.modelContext) private var modelContext
    @AppStorage("recallkit.language") private var languageRawValue = AppLanguage.english.rawValue
    @AppStorage("recallkit.goal.dailyNewCards") private var dailyNewCardLimit = 10
    @AppStorage("recallkit.goal.dailyReviewCards") private var dailyReviewCardLimit = 20
    @State private var selectedTab: RecallKitTab = .home
    @State private var focusRoute: FocusRoute?
    @State private var deckImporterIsPresented = false
    @State private var manualDeckCreatorIsPresented = false
    @State private var manualCardTargetDeck: DeckSummary?
    @State private var deckImportStatusMessage: String?
    @StateObject private var viewModel = AppRootViewModel()

    private var language: AppLanguage {
        AppLanguage(rawValue: languageRawValue) ?? .english
    }

    var body: some View {
        TabView(selection: $selectedTab) {
            NavigationStack {
                HomeView(
                    dashboard: viewModel.makeDashboard(dailyNewCardLimit: dailyNewCardLimit),
                    recommendedDeck: viewModel.recommendedDeckSummary,
                    loadState: viewModel.loadState,
                    onContinueLearning: {
                        if let deck = viewModel.recommendedDeckSummary?.deck {
                            focusRoute = FocusRoute(mode: .learn, deck: deck)
                        }
                    },
                    onStartReview: {
                        if let deck = viewModel.recommendedDeckSummary?.deck {
                            focusRoute = FocusRoute(mode: .review, deck: deck)
                        }
                    },
                    onOpenDecks: { selectedTab = .decks },
                    onOpenStats: { selectedTab = .stats },
                    onOpenSettings: { selectedTab = .settings },
                    onRetry: { viewModel.reload(context: modelContext) }
                )
            }
            .tabItem {
                Label(RecallKitTab.home.title(language: language), systemImage: RecallKitTab.home.systemImage)
            }
            .tag(RecallKitTab.home)

            NavigationStack {
                DeckListView(
                    decks: viewModel.deckSummaries,
                    loadState: viewModel.loadState,
                    onStartLearning: { deck in
                        focusRoute = FocusRoute(mode: .learn, deck: deck.deck)
                    },
                    onStartReview: { deck in
                        focusRoute = FocusRoute(mode: .review, deck: deck.deck)
                    },
                    onStartTagReview: { deck, tag in
                        focusRoute = FocusRoute(mode: .review, deck: deck.deck, tagFilter: tag)
                    },
                    onStartFavoriteReview: { deck in
                        focusRoute = FocusRoute(mode: .review, deck: deck.deck, favoriteOnly: true)
                    },
                    onImportDeck: {
                        deckImporterIsPresented = true
                    },
                    onCreateManualDeck: {
                        manualDeckCreatorIsPresented = true
                    },
                    onAddManualCard: { deck in
                        manualCardTargetDeck = deck
                    },
                    onPasteBulkText: {
                        importBulkTextFromPasteboard()
                    },
                    onRetry: { viewModel.reload(context: modelContext) },
                    importStatusMessage: deckImportStatusMessage
                )
            }
            .tabItem {
                Label(RecallKitTab.decks.title(language: language), systemImage: RecallKitTab.decks.systemImage)
            }
            .tag(RecallKitTab.decks)

            NavigationStack {
                CardSearchView()
            }
            .tabItem {
                Label(RecallKitTab.search.title(language: language), systemImage: RecallKitTab.search.systemImage)
            }
            .tag(RecallKitTab.search)

            NavigationStack {
                StatsView()
            }
            .tabItem {
                Label(RecallKitTab.stats.title(language: language), systemImage: RecallKitTab.stats.systemImage)
            }
            .tag(RecallKitTab.stats)

            NavigationStack {
                SettingsView {
                    viewModel.reload(context: modelContext)
                }
            }
            .tabItem {
                Label(RecallKitTab.settings.title(language: language), systemImage: RecallKitTab.settings.systemImage)
            }
            .tag(RecallKitTab.settings)
        }
        .environment(\.recallKitLanguage, language)
        .tint(.rkPrimary)
        .fullScreenCover(item: $focusRoute, onDismiss: {
            viewModel.reload(context: modelContext)
        }) { route in
            NavigationStack {
                switch route.mode {
                case .learn:
                    StudyView(deck: route.deck, sessionCardLimit: dailyNewCardLimit)
                case .review:
                    ReviewView(
                        deck: route.deck,
                        tagFilter: route.tagFilter,
                        favoriteOnly: route.favoriteOnly,
                        sessionCardLimit: dailyReviewCardLimit
                    )
                }
            }
            .environment(\.recallKitLanguage, language)
        }
        .task {
            viewModel.loadIfNeeded(context: modelContext)
        }
        .fileImporter(
            isPresented: $deckImporterIsPresented,
            allowedContentTypes: deckImporterContentTypes,
            allowsMultipleSelection: false,
            onCompletion: handleDeckImport
        )
        .sheet(isPresented: $manualDeckCreatorIsPresented) {
            ManualDeckEditorView { draft in
                createManualDeck(draft)
            }
            .environment(\.recallKitLanguage, language)
        }
        .sheet(item: $manualCardTargetDeck) { deck in
            ManualCardEditorView(deckTitle: deck.deck.title) { draft in
                addManualCard(to: deck.deck.id, draft: draft)
            }
            .environment(\.recallKitLanguage, language)
        }
    }

    private var deckImporterContentTypes: [UTType] {
        var types: [UTType] = [.json, .plainText, .text]
        if let csvType = UTType(filenameExtension: "csv") {
            types.append(csvType)
        }
        if let tsvType = UTType(filenameExtension: "tsv") {
            types.append(tsvType)
        }
        return types
    }

    private func handleDeckImport(_ result: Result<[URL], Error>) {
        let strings = RecallKitStrings(language)

        do {
            guard let sourceURL = try result.get().first else {
                deckImportStatusMessage = strings.text("No deck package was selected.", "没有选择题库包。")
                return
            }

            let isSecurityScoped = sourceURL.startAccessingSecurityScopedResource()
            defer {
                if isSecurityScoped {
                    sourceURL.stopAccessingSecurityScopedResource()
                }
            }

            let importedDeck = try ImportedDeckStore.importAnyPackage(
                from: sourceURL,
                languageCode: language.rawValue
            )
            viewModel.reload(context: modelContext)
            selectedTab = .decks
            deckImportStatusMessage = strings.text("Imported deck: \(importedDeck.deck.title).", "已导入题库：\(importedDeck.deck.title)。")
        } catch {
            deckImportStatusMessage = strings.text("Import failed: \(error.localizedDescription)", "导入失败：\(error.localizedDescription)")
        }
    }

    private func createManualDeck(_ draft: ManualDeckDraft) {
        let strings = RecallKitStrings(language)

        do {
            let deck = try ImportedDeckStore.createManualDeck(draft: draft)
            viewModel.reload(context: modelContext)
            selectedTab = .decks
            deckImportStatusMessage = strings.text(
                "Created deck: \(deck.deck.title). Open it to add cards.",
                "已创建题库：\(deck.deck.title)。打开它即可添加卡片。"
            )
        } catch {
            deckImportStatusMessage = strings.text(
                "Could not create deck: \(error.localizedDescription)",
                "无法创建题库：\(error.localizedDescription)"
            )
        }
    }

    private func addManualCard(to deckID: String, draft: ManualCardDraft) {
        let strings = RecallKitStrings(language)

        do {
            let deck = try ImportedDeckStore.addManualCard(to: deckID, draft: draft)
            viewModel.reload(context: modelContext)
            selectedTab = .decks
            deckImportStatusMessage = strings.text(
                "Added a card to \(deck.deck.title).",
                "已向 \(deck.deck.title) 添加 1 张卡片。"
            )
        } catch {
            deckImportStatusMessage = strings.text(
                "Could not add card: \(error.localizedDescription)",
                "无法添加卡片：\(error.localizedDescription)"
            )
        }
    }

    private func importBulkTextFromPasteboard() {
        let strings = RecallKitStrings(language)
        guard let rawText = UIPasteboard.general.string,
              !rawText.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty else {
            deckImportStatusMessage = strings.text("Clipboard is empty.", "剪贴板为空。")
            return
        }

        do {
            let deck = try ImportedDeckStore.importBulkText(
                rawText,
                title: strings.text("Pasted Cards", "粘贴导入的卡片"),
                languageCode: language.rawValue
            )
            viewModel.reload(context: modelContext)
            selectedTab = .decks
            deckImportStatusMessage = strings.text(
                "Imported deck: \(deck.deck.title).",
                "已导入题库：\(deck.deck.title)。"
            )
        } catch {
            deckImportStatusMessage = strings.text(
                "Paste import failed: \(error.localizedDescription)",
                "粘贴导入失败：\(error.localizedDescription)"
            )
        }
    }
}

#Preview {
    AppRootView()
        .modelContainer(for: [CardProgressRecord.self, StudySessionRecord.self], inMemory: true)
}
