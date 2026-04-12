import SwiftUI
import SwiftData

struct StudyView: View {
    @Environment(\.dismiss) private var dismiss
    @Environment(\.modelContext) private var modelContext
    @Environment(\.recallKitLanguage) private var language
    @StateObject private var viewModel: LearnSessionViewModel

    init(deck: Deck?, loader: DeckLoading = BundleDeckLoader(), sessionCardLimit: Int = 10) {
        _viewModel = StateObject(
            wrappedValue: LearnSessionViewModel(
                deck: deck,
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
                    Text(viewModel.deck?.title ?? strings.text("Study", "学习"))
                        .font(.system(size: 30, weight: .bold, design: .rounded))
                        .foregroundStyle(Color.rkTextPrimary)

                    Text(strings.text("Learn new cards with a calm, focused flow.", "用安静、专注的流程学习新卡。"))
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
                messageView(title: strings.text("No new cards left", "没有新卡了"), message: strings.text("This deck has no new cards left. You're caught up on introductions; come back for review when cards are due.", "这个题库的新卡已经学完。等卡片到期后，再回来复习即可。"))
            case let .failed(message):
                messageView(title: strings.text("Unable to start learning", "无法开始学习"), message: localizedStudyErrorMessage(message))
            case .completed:
                completionView
            case .active:
                activeStudyView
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
            ProgressView(strings.text("Preparing your learn session…", "正在准备学习卡片…"))
                .tint(.rkPrimary)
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

    private func localizedStudyErrorMessage(_ message: String) -> String {
        switch message {
        case "No deck selected for learning.":
            return strings.text("No deck selected for learning.", "没有选择要学习的题库。")
        default:
            return message
        }
    }

    private var completionView: some View {
        VStack(alignment: .leading, spacing: RecallKitTheme.Spacing.large) {
            RecallKitPanel {
                Text(strings.text("Session complete", "本轮学习完成"))
                    .font(.system(.headline, design: .rounded))
                    .foregroundStyle(Color.rkTextPrimary)

                Text(strings.text("You finished today's new-card batch for this deck.", "你已经完成这个题库今天的新卡批次。"))
                    .font(.system(.body, design: .rounded))
                    .foregroundStyle(Color.rkTextSecondary)

                if let summary = viewModel.sessionSummary {
                    HStack(spacing: RecallKitTheme.Spacing.small) {
                        summaryPill(strings.cardCount(summary.studiedCount))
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

    private var activeStudyView: some View {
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
                Text(strings.text("Reveal the answer before grading the card.", "先查看答案，再评价这张卡。"))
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
        StudyView(
            deck: PreviewContent.decks.first,
            loader: PreviewDeckLoader()
        )
    }
    .modelContainer(for: [CardProgressRecord.self, StudySessionRecord.self], inMemory: true)
}
