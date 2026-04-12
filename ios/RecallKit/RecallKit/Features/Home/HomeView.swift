import SwiftUI

struct HomeView: View {
    @Environment(\.recallKitLanguage) private var language

    let dashboard: HomeDashboard
    let recommendedDeck: DeckSummary?
    let loadState: ContentLoadState
    let onContinueLearning: () -> Void
    let onStartReview: () -> Void
    let onOpenDecks: () -> Void
    let onOpenStats: () -> Void
    let onOpenSettings: () -> Void
    let onRetry: () -> Void

    private var strings: RecallKitStrings {
        RecallKitStrings(language)
    }

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: RecallKitTheme.Spacing.large) {
                VStack(alignment: .leading, spacing: RecallKitTheme.Spacing.small) {
                    Text("RecallKit")
                        .font(.system(size: 34, weight: .bold, design: .rounded))
                        .foregroundStyle(Color.rkTextPrimary)

                    Text(strings.text("Open the app and know exactly what to do today.", "打开 App，就知道今天该做什么。"))
                        .font(.system(.body, design: .rounded))
                        .foregroundStyle(Color.rkTextSecondary)
                }

                RecallKitPanel {
                    switch loadState {
                    case .idle, .loading:
                        ProgressView(strings.text("Loading local decks…", "正在加载本地题库…"))
                            .tint(.rkPrimary)
                    case let .failed(message):
                        VStack(alignment: .leading, spacing: RecallKitTheme.Spacing.small) {
                            Text(strings.text("Unable to load local content", "无法加载本地内容"))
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
                        Text(strings.text("Today's focus", "今日重点"))
                            .font(.system(.headline, design: .rounded))
                            .foregroundStyle(Color.rkTextPrimary)

                        Text(strings.homeHeadline(dashboard))
                            .font(.system(.title3, design: .rounded).weight(.semibold))
                            .foregroundStyle(Color.rkTextPrimary)

                        Text(strings.homeSupportingText(recommendedDeckTitle: recommendedDeck?.deck.title))
                            .font(.system(.body, design: .rounded))
                            .foregroundStyle(Color.rkTextSecondary)

                        HStack(spacing: RecallKitTheme.Spacing.small) {
                            Button(strings.text("Start learning", "开始学习"), action: onContinueLearning)
                                .buttonStyle(.borderedProminent)
                                .tint(.rkPrimary)
                                .disabled(recommendedDeck == nil)

                            Button(strings.text("Start review", "开始复习"), action: onStartReview)
                                .buttonStyle(.bordered)
                                .tint(.rkAccent)
                                .disabled(dashboard.todayDueCount == 0)
                        }
                    }
                }

                RecallKitPanel {
                    Text(strings.text("Today", "今天"))
                        .font(.system(.headline, design: .rounded))
                        .foregroundStyle(Color.rkTextPrimary)

                    HStack(spacing: RecallKitTheme.Spacing.medium) {
                        statBlock(title: strings.text("Due", "待复习"), value: "\(dashboard.todayDueCount)")
                        statBlock(title: strings.text("Learn", "学习"), value: "\(dashboard.todayLearnCount)")
                        statBlock(title: strings.text("Streak", "连续"), value: "\(dashboard.streakDays)d")
                    }
                }

                if let recommendedDeck {
                    RecallKitPanel {
                        Text(strings.text("Continue with", "继续学习"))
                            .font(.system(.headline, design: .rounded))
                            .foregroundStyle(Color.rkTextPrimary)

                        Label(recommendedDeck.deck.title, systemImage: recommendedDeck.deck.icon)
                            .font(.system(.title3, design: .rounded).weight(.semibold))
                            .foregroundStyle(Color.rkTextPrimary)

                        Text(recommendedDeck.deck.subtitle)
                            .font(.system(.body, design: .rounded))
                            .foregroundStyle(Color.rkTextSecondary)

                        HStack(spacing: RecallKitTheme.Spacing.small) {
                            summaryPill(strings.cardCount(recommendedDeck.cardCount))
                            summaryPill(strings.deckStatus(recommendedDeck))
                        }
                    }
                }

                RecallKitPanel {
                    Text(strings.text("Quick access", "快捷入口"))
                        .font(.system(.headline, design: .rounded))
                        .foregroundStyle(Color.rkTextPrimary)

                    VStack(spacing: RecallKitTheme.Spacing.small) {
                        quickAccessButton(title: strings.text("Browse decks", "浏览题库"), systemImage: "square.stack.3d.up", action: onOpenDecks)
                        quickAccessButton(title: strings.text("View stats", "查看统计"), systemImage: "chart.bar", action: onOpenStats)
                        quickAccessButton(title: strings.text("Open settings", "打开设置"), systemImage: "gearshape", action: onOpenSettings)
                    }
                }
            }
            .padding(RecallKitTheme.Spacing.large)
        }
        .background(Color.rkBackground.ignoresSafeArea())
        .navigationTitle(strings.text("Home", "首页"))
    }

    private func statBlock(title: String, value: String) -> some View {
        VStack(alignment: .leading, spacing: 4) {
            Text(value)
                .font(.system(size: 28, weight: .bold, design: .rounded))
                .foregroundStyle(Color.rkPrimary)

            Text(title)
                .font(.system(.subheadline, design: .rounded))
                .foregroundStyle(Color.rkTextSecondary)
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .padding()
        .background(Color.rkPrimarySoft)
        .clipShape(RoundedRectangle(cornerRadius: RecallKitTheme.CornerRadius.medium, style: .continuous))
    }

    private func summaryPill(_ text: String) -> some View {
        Text(text)
            .font(.system(.caption, design: .rounded).weight(.medium))
            .foregroundStyle(Color.rkTextPrimary)
            .padding(.horizontal, 10)
            .padding(.vertical, 8)
            .background(Color.rkSurfaceSecondary)
            .clipShape(Capsule())
    }

    private func quickAccessButton(title: String, systemImage: String, action: @escaping () -> Void) -> some View {
        Button(action: action) {
            HStack {
                Label(title, systemImage: systemImage)
                    .font(.system(.body, design: .rounded).weight(.medium))
                Spacer()
                Image(systemName: "chevron.right")
                    .font(.footnote.weight(.bold))
            }
            .foregroundStyle(Color.rkTextPrimary)
            .padding()
            .background(Color.rkSurfaceSecondary)
            .clipShape(RoundedRectangle(cornerRadius: RecallKitTheme.CornerRadius.medium, style: .continuous))
        }
        .buttonStyle(.plain)
    }
}

#Preview {
    NavigationStack {
        HomeView(
            dashboard: PreviewContent.homeDashboard,
            recommendedDeck: PreviewContent.deckSummaries.first,
            loadState: .loaded,
            onContinueLearning: {},
            onStartReview: {},
            onOpenDecks: {},
            onOpenStats: {},
            onOpenSettings: {},
            onRetry: {}
        )
    }
}
