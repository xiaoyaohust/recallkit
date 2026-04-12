import SwiftUI

struct DeckDetailView: View {
    @Environment(\.recallKitLanguage) private var language

    let deck: DeckSummary
    let onStartLearning: () -> Void
    let onStartReview: () -> Void
    let onStartTagReview: (String) -> Void
    let onStartFavoriteReview: () -> Void
    let onAddManualCard: (() -> Void)?

    private var strings: RecallKitStrings {
        RecallKitStrings(language)
    }

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: RecallKitTheme.Spacing.large) {
                RecallKitPanel {
                    Label(deck.deck.title, systemImage: deck.deck.icon)
                        .font(.system(.title2, design: .rounded).weight(.bold))
                        .foregroundStyle(Color.rkTextPrimary)

                    Text(deck.deck.description)
                        .font(.system(.body, design: .rounded))
                        .foregroundStyle(Color.rkTextSecondary)

                    HStack(spacing: RecallKitTheme.Spacing.small) {
                        metricPill(deck.deck.category)
                        metricPill(deck.deck.language.uppercased())
                        metricPill(strings.minuteCount(deck.deck.estimatedMinutes))
                        metricPill("v\(deck.deck.version)")
                    }

                    Text(strings.contentStateLabel(deck.contentState))
                        .font(.system(.footnote, design: .rounded).weight(.medium))
                        .foregroundStyle(contentStateColor)
                }

                RecallKitPanel {
                    Text(strings.text("Progress", "学习进度"))
                        .font(.system(.headline, design: .rounded))
                        .foregroundStyle(Color.rkTextPrimary)

                    ProgressView(value: deck.completionRate)
                        .tint(.rkPrimary)

                    HStack(spacing: RecallKitTheme.Spacing.medium) {
                        statBlock(title: strings.text("Cards", "卡片"), value: "\(deck.cardCount)")
                        statBlock(title: strings.text("New", "新卡"), value: "\(deck.newCount)")
                        statBlock(title: strings.text("Due", "待复习"), value: "\(deck.dueCount)")
                    }

                    HStack(spacing: RecallKitTheme.Spacing.medium) {
                        statBlock(title: strings.text("Favorites", "收藏"), value: "\(deck.favoriteCount)")
                        statBlock(title: strings.text("Media cards", "媒体卡片"), value: "\(deck.mediaCardCount)")
                    }

                    HStack(spacing: RecallKitTheme.Spacing.small) {
                        Button(deck.newCount > 0 ? strings.text("Learn new cards", "学习新卡") : strings.text("All cards introduced", "新卡已学完")) {
                            onStartLearning()
                        }
                        .buttonStyle(.borderedProminent)
                        .tint(.rkPrimary)
                        .disabled(deck.newCount == 0)

                        Button(deck.dueCount > 0 ? strings.text("Review due cards", "复习到期卡片") : strings.text("No due cards", "暂无待复习")) {
                            onStartReview()
                        }
                        .buttonStyle(.bordered)
                        .tint(.rkAccent)
                        .disabled(deck.dueCount == 0)
                    }

                    Button(deck.favoriteCount > 0 ? strings.text("Review favorite cards", "复习收藏卡片") : strings.text("No favorite cards yet", "还没有收藏卡片")) {
                        onStartFavoriteReview()
                    }
                    .buttonStyle(.bordered)
                    .tint(.rkPrimary)
                    .disabled(deck.favoriteCount == 0)
                }

                if ImportedDeckStore.isManualDeckID(deck.deck.id) {
                    RecallKitPanel {
                        Text(strings.text("Custom deck tools", "自定义题库工具"))
                            .font(.system(.headline, design: .rounded))
                            .foregroundStyle(Color.rkTextPrimary)

                        Text(strings.text(
                            "Add your own text cards. They will be saved locally and included in Learn, Review, Search, and Stats.",
                            "添加你自己的文本卡片。它们会保存在本机，并自动进入学习、复习、搜索和统计。"
                        ))
                        .font(.system(.body, design: .rounded))
                        .foregroundStyle(Color.rkTextSecondary)

                        Button {
                            onAddManualCard?()
                        } label: {
                            Label(strings.text("Add card", "添加卡片"), systemImage: "plus.rectangle.on.rectangle")
                        }
                        .buttonStyle(.borderedProminent)
                        .tint(.rkPrimary)
                    }
                }

                RecallKitPanel {
                    Text(strings.text("Review by tag", "按标签复习"))
                        .font(.system(.headline, design: .rounded))
                        .foregroundStyle(Color.rkTextPrimary)

                    if deck.tagSummaries.isEmpty {
                        Text(strings.text("No tags are available for this deck yet.", "这个题库暂时没有可用标签。"))
                            .font(.system(.body, design: .rounded))
                            .foregroundStyle(Color.rkTextSecondary)
                    } else {
                        VStack(alignment: .leading, spacing: RecallKitTheme.Spacing.small) {
                            ForEach(deck.tagSummaries) { tagSummary in
                                Button {
                                    onStartTagReview(tagSummary.tag)
                                } label: {
                                    HStack {
                                        VStack(alignment: .leading, spacing: 2) {
                                            Text(tagSummary.tag)
                                                .font(.system(.body, design: .rounded).weight(.semibold))
                                                .foregroundStyle(Color.rkTextPrimary)

                                            Text(strings.tagReviewSummary(cardCount: tagSummary.cardCount, dueCount: tagSummary.dueCount))
                                                .font(.system(.caption, design: .rounded))
                                                .foregroundStyle(Color.rkTextSecondary)
                                        }

                                        Spacer()

                                        Image(systemName: "chevron.right")
                                            .font(.footnote.weight(.bold))
                                            .foregroundStyle(Color.rkTextSecondary)
                                    }
                                    .padding()
                                    .background(Color.rkSurfaceSecondary)
                                    .clipShape(RoundedRectangle(cornerRadius: RecallKitTheme.CornerRadius.medium, style: .continuous))
                                }
                                .buttonStyle(.plain)
                                .disabled(tagSummary.dueCount == 0)
                                .opacity(tagSummary.dueCount == 0 ? 0.55 : 1)
                            }
                        }
                    }
                }
            }
            .padding(RecallKitTheme.Spacing.large)
        }
        .background(Color.rkBackground.ignoresSafeArea())
        .navigationTitle(deck.deck.title)
        .navigationBarTitleDisplayMode(.inline)
    }

    private func statBlock(title: String, value: String) -> some View {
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

    private func metricPill(_ text: String) -> some View {
        Text(text)
            .font(.system(.caption, design: .rounded).weight(.medium))
            .foregroundStyle(Color.rkTextPrimary)
            .padding(.horizontal, 10)
            .padding(.vertical, 8)
            .background(Color.rkSurfaceSecondary)
            .clipShape(Capsule())
    }

    private var contentStateColor: Color {
        switch deck.contentState {
        case .current:
            return .rkTextSecondary
        case .updated:
            return .rkAccent
        }
    }
}

#Preview {
    NavigationStack {
        DeckDetailView(
            deck: PreviewContent.deckSummaries[0],
            onStartLearning: {},
            onStartReview: {},
            onStartTagReview: { _ in },
            onStartFavoriteReview: {},
            onAddManualCard: {}
        )
    }
}
