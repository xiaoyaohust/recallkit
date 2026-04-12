import SwiftUI
import SwiftData

struct StatsView: View {
    @Environment(\.modelContext) private var modelContext
    @Environment(\.recallKitLanguage) private var language
    @StateObject private var viewModel: StatsViewModel

    init(loader: DeckLoading = BundleDeckLoader()) {
        _viewModel = StateObject(wrappedValue: StatsViewModel(loader: loader))
    }

    private var strings: RecallKitStrings {
        RecallKitStrings(language)
    }

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: RecallKitTheme.Spacing.large) {
                switch viewModel.screenState {
                case .loading:
                    RecallKitPanel {
                        ProgressView(strings.text("Loading local stats…", "正在加载本地统计…"))
                            .tint(.rkPrimary)
                    }
                case let .failed(message):
                    RecallKitPanel {
                        Text(strings.text("Unable to load stats", "无法加载统计"))
                            .font(.system(.headline, design: .rounded))
                            .foregroundStyle(Color.rkTextPrimary)

                        Text(message)
                            .font(.system(.body, design: .rounded))
                            .foregroundStyle(Color.rkTextSecondary)

                        Button(strings.text("Retry", "重试")) {
                            viewModel.load(context: modelContext)
                        }
                        .buttonStyle(.borderedProminent)
                        .tint(.rkPrimary)
                    }
                case .loaded:
                    statsContent
                }
            }
            .padding(RecallKitTheme.Spacing.large)
        }
        .background(Color.rkBackground.ignoresSafeArea())
        .navigationTitle(strings.text("Stats", "统计"))
        .task {
            viewModel.load(context: modelContext)
        }
    }

    private var statsContent: some View {
        VStack(alignment: .leading, spacing: RecallKitTheme.Spacing.large) {
            RecallKitPanel {
                Text(strings.text("Today", "今天"))
                    .font(.system(.headline, design: .rounded))
                    .foregroundStyle(Color.rkTextPrimary)

                HStack(spacing: RecallKitTheme.Spacing.medium) {
                    metric(title: strings.text("Learned", "已学习"), value: "\(viewModel.dashboard.todayLearnCount)")
                    metric(title: strings.text("Reviewed", "已复习"), value: "\(viewModel.dashboard.todayReviewCount)")
                    metric(title: strings.text("Streak", "连续"), value: "\(viewModel.dashboard.streakDays)d")
                }
            }

            RecallKitPanel {
                Text(strings.text("Library", "题库"))
                    .font(.system(.headline, design: .rounded))
                    .foregroundStyle(Color.rkTextPrimary)

                HStack(spacing: RecallKitTheme.Spacing.medium) {
                    metric(title: strings.text("Introduced", "已引入"), value: "\(viewModel.dashboard.totalLearnedCardCount)")
                    metric(title: strings.text("Decks", "题库"), value: "\(viewModel.dashboard.deckStats.count)")
                }
            }

            RecallKitPanel {
                Text(strings.text("Weak tags", "薄弱标签"))
                    .font(.system(.headline, design: .rounded))
                    .foregroundStyle(Color.rkTextPrimary)

                if viewModel.dashboard.weakTagStats.isEmpty {
                    Text(strings.text("No weak tags yet. Once you mark cards as Again or Hard, RecallKit will surface the patterns here.", "暂时没有薄弱标签。当你把卡片标为“不会”或“模糊”后，RecallKit 会在这里展示模式。"))
                        .font(.system(.body, design: .rounded))
                        .foregroundStyle(Color.rkTextSecondary)
                } else {
                    VStack(alignment: .leading, spacing: RecallKitTheme.Spacing.medium) {
                        ForEach(viewModel.dashboard.weakTagStats) { tag in
                            weakTagRow(tag)
                        }
                    }
                }
            }

            RecallKitPanel {
                Text(strings.text("Deck progress", "题库进度"))
                    .font(.system(.headline, design: .rounded))
                    .foregroundStyle(Color.rkTextPrimary)

                if viewModel.dashboard.deckStats.isEmpty {
                    Text(strings.text("No local decks are available yet.", "暂时没有可用的本地题库。"))
                        .font(.system(.body, design: .rounded))
                        .foregroundStyle(Color.rkTextSecondary)
                } else {
                    VStack(alignment: .leading, spacing: RecallKitTheme.Spacing.medium) {
                        ForEach(viewModel.dashboard.deckStats) { deck in
                            deckProgressRow(deck)
                        }
                    }
                }
            }
        }
    }

    private func deckProgressRow(_ deck: DeckProgressStat) -> some View {
        VStack(alignment: .leading, spacing: RecallKitTheme.Spacing.xSmall) {
            HStack {
                VStack(alignment: .leading, spacing: 2) {
                    Text(deck.title)
                        .font(.system(.subheadline, design: .rounded).weight(.semibold))
                        .foregroundStyle(Color.rkTextPrimary)

                    Text(deck.subtitle)
                        .font(.system(.caption, design: .rounded))
                        .foregroundStyle(Color.rkTextSecondary)
                }

                Spacer()

                Text(strings.introducedPercent("\(Int(deck.completionRate * 100))%"))
                    .font(.system(.caption, design: .rounded).weight(.semibold))
                    .foregroundStyle(Color.rkPrimary)
            }

            ProgressView(value: deck.completionRate)
                .tint(.rkPrimary)

            Text(strings.deckProgressSupportingText(dueCount: deck.dueCount, newCount: deck.newCount, totalCount: deck.totalCount))
                .font(.system(.footnote, design: .rounded))
                .foregroundStyle(Color.rkTextSecondary)
        }
        .padding(.vertical, 4)
    }

    private func weakTagRow(_ tag: WeakTagStat) -> some View {
        HStack {
            VStack(alignment: .leading, spacing: 2) {
                Text(tag.tag)
                    .font(.system(.subheadline, design: .rounded).weight(.semibold))
                    .foregroundStyle(Color.rkTextPrimary)

                Text(strings.weakTagSupportingText(weakCount: tag.weakCount, reviewedCount: tag.reviewedCount))
                    .font(.system(.caption, design: .rounded))
                    .foregroundStyle(Color.rkTextSecondary)
            }

            Spacer()

            Text("\(tag.weakCount)")
                .font(.system(.headline, design: .rounded).weight(.bold))
                .foregroundStyle(Color.rkPrimary)
        }
        .padding(.vertical, 4)
    }

    private func metric(title: String, value: String) -> some View {
        VStack(alignment: .leading, spacing: 4) {
            Text(value)
                .font(.system(.title2, design: .rounded).weight(.bold))
                .foregroundStyle(Color.rkPrimary)

            Text(title)
                .font(.system(.caption, design: .rounded))
                .foregroundStyle(Color.rkTextSecondary)
        }
        .frame(maxWidth: .infinity, alignment: .leading)
    }
}

#Preview {
    NavigationStack {
        StatsView(loader: PreviewDeckLoader())
    }
    .modelContainer(for: [CardProgressRecord.self, StudySessionRecord.self], inMemory: true)
}
