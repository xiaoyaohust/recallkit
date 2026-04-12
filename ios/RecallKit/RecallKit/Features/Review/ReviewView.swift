import SwiftUI
import SwiftData

struct ReviewView: View {
    @Environment(\.dismiss) private var dismiss
    @Environment(\.modelContext) private var modelContext
    @Environment(\.recallKitLanguage) private var language
    @StateObject private var viewModel: ReviewSessionViewModel

    init(
        deck: Deck?,
        tagFilter: String? = nil,
        favoriteOnly: Bool = false,
        loader: DeckLoading = BundleDeckLoader(),
        sessionCardLimit: Int = 20
    ) {
        _viewModel = StateObject(
            wrappedValue: ReviewSessionViewModel(
                deck: deck,
                tagFilter: tagFilter,
                favoriteOnly: favoriteOnly,
                loader: loader,
                sessionCardLimit: sessionCardLimit
            )
        )
    }

    private var strings: RecallKitStrings {
        RecallKitStrings(language)
    }

    var body: some View {
        VStack(alignment: .leading, spacing: RecallKitTheme.Spacing.large) {
            HStack(alignment: .top) {
                VStack(alignment: .leading, spacing: 6) {
                    Text(viewModel.deck?.title ?? strings.text("Review", "复习"))
                        .font(.system(size: 30, weight: .bold, design: .rounded))
                        .foregroundStyle(Color.rkTextPrimary)

                    Text(reviewSubtitle)
                        .font(.system(.body, design: .rounded))
                        .foregroundStyle(Color.rkTextSecondary)
                }

                Spacer()

                Text(viewModel.progressText)
                    .font(.system(.subheadline, design: .rounded).weight(.semibold))
                    .foregroundStyle(Color.rkTextSecondary)
                    .padding(.horizontal, 12)
                    .padding(.vertical, 10)
                    .background(Color.rkSurfaceSecondary)
                    .clipShape(Capsule())
            }

            switch viewModel.screenState {
            case .loading:
                loadingView
            case .empty:
                messageView(title: strings.text("No due cards", "暂无待复习卡片"), message: reviewEmptyMessage)
            case let .failed(message):
                messageView(title: strings.text("Unable to start review", "无法开始复习"), message: localizedReviewErrorMessage(message))
            case .completed:
                completionView
            case .active:
                activeReviewView
            }
        }
        .padding(RecallKitTheme.Spacing.large)
        .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .topLeading)
        .background(Color.rkBackground.ignoresSafeArea())
        .toolbar {
            ToolbarItem(placement: .topBarTrailing) {
                Button(strings.text("Done", "完成")) {
                    dismiss()
                }
            }
        }
        .task {
            viewModel.loadIfNeeded(context: modelContext)
        }
    }

    private var loadingView: some View {
        RecallKitPanel {
            ProgressView(strings.text("Preparing your review queue…", "正在准备复习队列…"))
                .tint(.rkPrimary)
        }
    }

    private var reviewSubtitle: String {
        if viewModel.favoriteOnly {
            return strings.text("Review cards you marked as important.", "复习你标记为重点的卡片。")
        }

        if let tagFilter = viewModel.tagFilter {
            return strings.text("Review due cards tagged \(tagFilter).", "复习标签为 \(tagFilter) 的到期卡片。")
        }

        return strings.text("Review cards that are due based on your local schedule.", "按本地间隔重复计划复习到期卡片。")
    }

    private var reviewEmptyMessage: String {
        if viewModel.favoriteOnly {
            return strings.text("No favorite cards are ready for review yet. Mark cards while studying, then come back here for a focused pass.", "还没有可复习的收藏卡片。学习时先标记重点，再回来做专项复习。")
        }

        if let tagFilter = viewModel.tagFilter {
            return strings.text("No cards tagged \(tagFilter) are due right now. Try another tag, or learn new cards to keep momentum.", "标签为 \(tagFilter) 的卡片现在还没到复习时间。可以换个标签，或学习新卡保持节奏。")
        }

        return strings.text("No cards are due for this deck right now. If you want to keep momentum, learn up to 10 new cards and they will return on schedule.", "这个题库现在没有到期卡片。如果想继续推进，可以先学 10 张以内的新卡，它们会按计划回来复习。")
    }

    private func localizedReviewErrorMessage(_ message: String) -> String {
        switch message {
        case "No deck selected for review.":
            return strings.text("No deck selected for review.", "没有选择要复习的题库。")
        default:
            return message
        }
    }

    private func messageView(title: String, message: String) -> some View {
        VStack(alignment: .leading, spacing: RecallKitTheme.Spacing.large) {
            RecallKitPanel {
                Text(title)
                    .font(.system(.headline, design: .rounded))
                    .foregroundStyle(Color.rkTextPrimary)

                Text(message)
                    .font(.system(.body, design: .rounded))
                    .foregroundStyle(Color.rkTextSecondary)
            }

            Button(strings.text("Close", "关闭")) {
                dismiss()
            }
            .buttonStyle(.borderedProminent)
            .tint(.rkPrimary)
        }
    }

    private var completionView: some View {
        VStack(alignment: .leading, spacing: RecallKitTheme.Spacing.large) {
            RecallKitPanel {
                Text(strings.text("Review complete", "本轮复习完成"))
                    .font(.system(.headline, design: .rounded))
                    .foregroundStyle(Color.rkTextPrimary)

                Text(strings.text("Your due cards for this round have been rescheduled locally.", "本轮到期卡片已经在本地重新排期。"))
                    .font(.system(.body, design: .rounded))
                    .foregroundStyle(Color.rkTextSecondary)

                if let summary = viewModel.sessionSummary {
                    HStack(spacing: RecallKitTheme.Spacing.small) {
                        summaryPill(strings.cardCount(summary.reviewedCount))
                        summaryPill("\(strings.feedbackTitle(.again)) \(summary.againCount)")
                        summaryPill("\(strings.feedbackTitle(.hard)) \(summary.hardCount)")
                        summaryPill("\(strings.feedbackTitle(.good)) \(summary.goodCount)")
                    }
                }
            }

            Button(strings.text("Close", "关闭")) {
                dismiss()
            }
            .buttonStyle(.borderedProminent)
            .tint(.rkPrimary)
        }
    }

    private var activeReviewView: some View {
        VStack(alignment: .leading, spacing: RecallKitTheme.Spacing.large) {
            if let currentCard = viewModel.currentCard {
                RecallKitPanel {
                    VStack(alignment: .leading, spacing: RecallKitTheme.Spacing.medium) {
                        HStack {
                            Text(viewModel.isAnswerRevealed ? strings.text("Back", "背面") : strings.text("Front", "正面"))
                                .font(.system(.caption, design: .rounded).weight(.bold))
                                .foregroundStyle(Color.rkAccent)

                            Spacer()

                            Button {
                                viewModel.toggleFavorite(context: modelContext)
                            } label: {
                                Label(
                                    viewModel.currentCardIsFavorite ? strings.text("Favorited", "已收藏") : strings.text("Favorite", "收藏"),
                                    systemImage: viewModel.currentCardIsFavorite ? "star.fill" : "star"
                                )
                                .labelStyle(.iconOnly)
                            }
                            .buttonStyle(.bordered)
                            .tint(.rkAccent)
                        }

                        Text(currentCard.front)
                            .font(.system(size: 28, weight: .bold, design: .rounded))
                            .foregroundStyle(Color.rkTextPrimary)
                            .frame(maxWidth: .infinity, alignment: .leading)

                        if !viewModel.isAnswerRevealed {
                            if let hint = currentCard.hint, !hint.isEmpty {
                                Text(hint)
                                    .font(.system(.body, design: .rounded))
                                    .foregroundStyle(Color.rkTextSecondary)
                            }

                            Text(strings.text("Tap to reveal the answer", "点击查看答案"))
                                .font(.system(.footnote, design: .rounded).weight(.semibold))
                                .foregroundStyle(Color.rkAccent)
                        } else {
                            Divider()

                            Text(currentCard.back)
                                .font(.system(.title3, design: .rounded).weight(.semibold))
                                .foregroundStyle(Color.rkTextPrimary)

                            if let explanation = currentCard.explanation, !explanation.isEmpty {
                                detailBlock(title: strings.text("Explanation", "解释"), content: explanation)
                            }

                            if !currentCard.examples.isEmpty {
                                detailBlock(title: strings.text("Example", "例句"), content: currentCard.examples[0])
                            }

                            if let mnemonic = currentCard.mnemonic, !mnemonic.isEmpty {
                                detailBlock(title: strings.text("Memory hook", "记忆点"), content: mnemonic)
                            }

                            if !currentCard.tags.isEmpty {
                                HStack(spacing: RecallKitTheme.Spacing.small) {
                                    ForEach(currentCard.tags, id: \.self) { tag in
                                        summaryPill(tag)
                                    }
                                }
                            }

                            mediaPlaceholder(for: currentCard)
                        }
                    }
                }
                .contentShape(Rectangle())
                .onTapGesture {
                    viewModel.toggleReveal()
                }
            }

            if viewModel.isAnswerRevealed {
                HStack(spacing: RecallKitTheme.Spacing.small) {
                    feedbackButton(.again, tint: .rkAccent)
                    feedbackButton(.hard, tint: .orange)
                    feedbackButton(.good, tint: .rkPrimary)
                }
            } else {
                Text(strings.text("Reveal the answer before grading the review.", "先查看答案，再评价这张复习卡。"))
                    .font(.system(.footnote, design: .rounded))
                    .foregroundStyle(Color.rkTextSecondary)
            }
        }
    }

    private func detailBlock(title: String, content: String) -> some View {
        VStack(alignment: .leading, spacing: 6) {
            Text(title)
                .font(.system(.caption, design: .rounded).weight(.bold))
                .foregroundStyle(Color.rkTextSecondary)

            Text(content)
                .font(.system(.body, design: .rounded))
                .foregroundStyle(Color.rkTextPrimary)
        }
    }

    @ViewBuilder
    private func mediaPlaceholder(for card: Card) -> some View {
        if card.contentType != "text" || !card.mediaRefs.isEmpty {
            detailBlock(
                title: strings.text("Media", "媒体"),
                content: strings.mediaPlaceholder(assetCount: card.mediaRefs.count)
            )
        }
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

    private func feedbackButton(_ feedback: StudyFeedback, tint: Color) -> some View {
        Button(strings.feedbackTitle(feedback)) {
            viewModel.submit(feedback, context: modelContext)
        }
        .buttonStyle(.borderedProminent)
        .tint(tint)
        .frame(maxWidth: .infinity)
    }
}

#Preview {
    NavigationStack {
        ReviewView(
            deck: PreviewContent.decks.first,
            loader: PreviewDeckLoader()
        )
    }
    .modelContainer(for: [CardProgressRecord.self, StudySessionRecord.self], inMemory: true)
}
