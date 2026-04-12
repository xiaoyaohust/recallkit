import SwiftUI
import SwiftData

struct CardSearchView: View {
    @Environment(\.modelContext) private var modelContext
    @Environment(\.recallKitLanguage) private var language
    @StateObject private var viewModel: CardSearchViewModel

    init(loader: DeckLoading = BundleDeckLoader()) {
        _viewModel = StateObject(wrappedValue: CardSearchViewModel(loader: loader))
    }

    private var strings: RecallKitStrings {
        RecallKitStrings(language)
    }

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: RecallKitTheme.Spacing.large) {
                Text(strings.text("Search across local cards. Useful once a vertical deck grows beyond a few hundred items.", "在本地卡片中搜索。垂直题库超过几百张后会非常实用。"))
                    .font(.system(.body, design: .rounded))
                    .foregroundStyle(Color.rkTextSecondary)

                TextField(strings.text("Search cards, answers, tags…", "搜索卡片、答案、标签…"), text: queryBinding)
                    .textFieldStyle(.roundedBorder)
                    .textInputAutocapitalization(.never)

                switch viewModel.loadState {
                case .idle, .loading:
                    RecallKitPanel {
                        ProgressView(strings.text("Loading local card index…", "正在加载本地卡片索引…"))
                            .tint(.rkPrimary)
                    }
                case let .failed(message):
                    RecallKitPanel {
                        Text(strings.text("Unable to search cards", "无法搜索卡片"))
                            .font(.system(.headline, design: .rounded))
                            .foregroundStyle(Color.rkTextPrimary)

                        Text(message)
                            .font(.system(.body, design: .rounded))
                            .foregroundStyle(Color.rkTextSecondary)

                        Button(strings.text("Retry", "重试")) {
                            viewModel.reload(context: modelContext)
                        }
                        .buttonStyle(.borderedProminent)
                        .tint(.rkPrimary)
                    }
                case .loaded:
                    if viewModel.results.isEmpty {
                        RecallKitPanel {
                            Text(strings.text("No matching cards", "没有匹配卡片"))
                                .font(.system(.headline, design: .rounded))
                                .foregroundStyle(Color.rkTextPrimary)

                            Text(strings.text("Try a shorter keyword or search by tag.", "试试更短的关键词，或按标签搜索。"))
                                .font(.system(.body, design: .rounded))
                                .foregroundStyle(Color.rkTextSecondary)
                        }
                    } else {
                        VStack(alignment: .leading, spacing: RecallKitTheme.Spacing.medium) {
                            ForEach(viewModel.results) { result in
                                searchResultRow(result)
                            }
                        }
                    }
                }
            }
            .padding(RecallKitTheme.Spacing.large)
        }
        .background(Color.rkBackground.ignoresSafeArea())
        .navigationTitle(strings.text("Search", "搜索"))
        .task {
            viewModel.loadIfNeeded(context: modelContext)
        }
    }

    private var queryBinding: Binding<String> {
        Binding {
            viewModel.query
        } set: { newValue in
            viewModel.updateQuery(newValue)
        }
    }

    private func searchResultRow(_ result: CardSearchResult) -> some View {
        RecallKitPanel {
            HStack(alignment: .top, spacing: RecallKitTheme.Spacing.medium) {
                VStack(alignment: .leading, spacing: RecallKitTheme.Spacing.xSmall) {
                    Text(result.card.front)
                        .font(.system(.headline, design: .rounded))
                        .foregroundStyle(Color.rkTextPrimary)

                    Text(result.card.back)
                        .font(.system(.body, design: .rounded))
                        .foregroundStyle(Color.rkTextSecondary)

                    HStack(spacing: RecallKitTheme.Spacing.small) {
                        metricPill(result.deck.title)
                        ForEach(result.card.tags.prefix(3), id: \.self) { tag in
                            metricPill(tag)
                        }
                    }

                    if result.card.contentType != "text" || !result.card.mediaRefs.isEmpty {
                        Text(strings.mediaRefs(assetCount: result.card.mediaRefs.count))
                            .font(.system(.footnote, design: .rounded))
                            .foregroundStyle(Color.rkTextSecondary)
                    }
                }

                Spacer()

                Button {
                    viewModel.toggleFavorite(card: result.card, context: modelContext)
                } label: {
                    Image(systemName: result.isFavorite ? "star.fill" : "star")
                }
                .buttonStyle(.bordered)
                .tint(.rkAccent)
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
        CardSearchView(loader: PreviewDeckLoader())
    }
    .modelContainer(for: [CardProgressRecord.self, StudySessionRecord.self], inMemory: true)
}
