import SwiftUI

struct DeckListView: View {
    @Environment(\.recallKitLanguage) private var language

    let decks: [DeckSummary]
    let loadState: ContentLoadState
    let onStartLearning: (DeckSummary) -> Void
    let onStartReview: (DeckSummary) -> Void
    let onStartTagReview: (DeckSummary, String) -> Void
    let onStartFavoriteReview: (DeckSummary) -> Void
    let onImportDeck: () -> Void
    let onCreateManualDeck: () -> Void
    let onAddManualCard: (DeckSummary) -> Void
    let onPasteBulkText: () -> Void
    let onRetry: () -> Void
    let importStatusMessage: String?

    private var strings: RecallKitStrings {
        RecallKitStrings(language)
    }

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: RecallKitTheme.Spacing.large) {
                Text(strings.text("Choose a deck and keep the path simple.", "选择一个题库，保持路径清晰。"))
                    .font(.system(.body, design: .rounded))
                    .foregroundStyle(Color.rkTextSecondary)

                importDeckPanel

                switch loadState {
                case .idle, .loading:
                    RecallKitPanel {
                        ProgressView(strings.text("Loading local decks…", "正在加载本地题库…"))
                            .tint(.rkPrimary)
                    }
                case let .failed(message):
                    RecallKitPanel {
                        Text(strings.text("Unable to load deck library", "无法加载题库列表"))
                            .font(.system(.headline, design: .rounded))
                            .foregroundStyle(Color.rkTextPrimary)

                        Text(message)
                            .font(.system(.body, design: .rounded))
                            .foregroundStyle(Color.rkTextSecondary)

                        Button(strings.text("Retry", "重试"), action: onRetry)
                            .buttonStyle(.borderedProminent)
                            .tint(.rkPrimary)
                    }
                case .loaded:
                    ForEach(decks) { deck in
                        NavigationLink {
                            DeckDetailView(
                                deck: deck,
                                onStartLearning: { onStartLearning(deck) },
                                onStartReview: { onStartReview(deck) },
                                onStartTagReview: { tag in onStartTagReview(deck, tag) },
                                onStartFavoriteReview: { onStartFavoriteReview(deck) },
                                onAddManualCard: ImportedDeckStore.isManualDeckID(deck.deck.id) ? {
                                    onAddManualCard(deck)
                                } : nil
                            )
                        } label: {
                            deckRow(deck)
                        }
                        .buttonStyle(.plain)
                    }
                }
            }
            .padding(RecallKitTheme.Spacing.large)
        }
        .background(Color.rkBackground.ignoresSafeArea())
        .navigationTitle(strings.text("Decks", "题库"))
    }

    private func deckRow(_ deck: DeckSummary) -> some View {
        RecallKitPanel {
            HStack(alignment: .top, spacing: RecallKitTheme.Spacing.medium) {
                Image(systemName: deck.deck.icon)
                    .font(.title2)
                    .foregroundStyle(Color.rkPrimary)
                    .frame(width: 44, height: 44)
                    .background(Color.rkPrimarySoft)
                    .clipShape(RoundedRectangle(cornerRadius: 14, style: .continuous))

                VStack(alignment: .leading, spacing: RecallKitTheme.Spacing.xSmall) {
                    HStack {
                        Text(deck.deck.title)
                            .font(.system(.title3, design: .rounded).weight(.semibold))
                            .foregroundStyle(Color.rkTextPrimary)

                        Spacer()

                        Image(systemName: "chevron.right")
                            .font(.footnote.weight(.bold))
                            .foregroundStyle(Color.rkTextSecondary)
                    }

                    Text(deck.deck.description)
                        .font(.system(.subheadline, design: .rounded))
                        .foregroundStyle(Color.rkTextSecondary)

                    HStack(spacing: RecallKitTheme.Spacing.small) {
                        metricPill(strings.cardCount(deck.cardCount))
                        metricPill(strings.newCount(deck.newCount))
                        metricPill(strings.dueCount(deck.dueCount))
                    }

                    HStack(spacing: RecallKitTheme.Spacing.small) {
                        metricPill(strings.deckStatus(deck))
                        metricPill(strings.completedPercent(deck.completionPercentText))
                    }
                }
            }
        }
    }

    private var importDeckPanel: some View {
        RecallKitPanel {
            HStack(alignment: .top, spacing: RecallKitTheme.Spacing.medium) {
                Image(systemName: "square.and.arrow.down")
                    .font(.title2)
                    .foregroundStyle(Color.rkPrimary)
                    .frame(width: 44, height: 44)
                    .background(Color.rkPrimarySoft)
                    .clipShape(RoundedRectangle(cornerRadius: 14, style: .continuous))

                VStack(alignment: .leading, spacing: RecallKitTheme.Spacing.small) {
                    Text(strings.text("Have your own deck?", "有自己的题库吗？"))
                        .font(.system(.headline, design: .rounded))
                        .foregroundStyle(Color.rkTextPrimary)

                    Text(strings.text("Create cards directly in RecallKit, or import a RecallKit deck package JSON for offline study.", "可以直接在 RecallKit 里制作卡片，也可以导入 RecallKit 题库 JSON 包离线学习。"))
                        .font(.system(.subheadline, design: .rounded))
                        .foregroundStyle(Color.rkTextSecondary)

                    HStack {
                        Button(action: onCreateManualDeck) {
                            Label(strings.text("Create custom deck", "新建自定义题库"), systemImage: "plus.rectangle")
                        }
                        .buttonStyle(.borderedProminent)
                        .tint(.rkPrimary)

                        Button(action: onImportDeck) {
                            Label(strings.text("Import file", "导入文件"), systemImage: "doc.badge.plus")
                        }
                        .buttonStyle(.bordered)
                        .tint(.rkPrimary)
                    }

                    Button(action: onPasteBulkText) {
                        Label(strings.text("Paste CSV / TSV / text list", "粘贴 CSV / TSV / 文本词表"), systemImage: "doc.on.clipboard")
                    }
                    .buttonStyle(.bordered)
                    .tint(.rkPrimary)

                    if let importStatusMessage {
                        Text(importStatusMessage)
                            .font(.system(.footnote, design: .rounded))
                            .foregroundStyle(Color.rkTextSecondary)
                    }
                }
            }
        }
    }

    private func metricPill(_ text: String) -> some View {
        Text(text)
            .font(.system(.caption, design: .rounded).weight(.medium))
            .foregroundStyle(Color.rkTextPrimary)
            .padding(.horizontal, 10)
            .padding(.vertical, 8)
            .background(Color.rkSurfaceSecondary)
            .clipShape(Capsule())
    }
}

#Preview {
    NavigationStack {
        DeckListView(
            decks: PreviewContent.deckSummaries,
            loadState: .loaded,
            onStartLearning: { _ in },
            onStartReview: { _ in },
            onStartTagReview: { _, _ in },
            onStartFavoriteReview: { _ in },
            onImportDeck: {},
            onCreateManualDeck: {},
            onAddManualCard: { _ in },
            onPasteBulkText: {},
            onRetry: {},
            importStatusMessage: nil
        )
    }
}
