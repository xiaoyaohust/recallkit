import SwiftUI

enum AppLanguage: String, CaseIterable, Identifiable {
    case english = "en"
    case simplifiedChinese = "zh-Hans"

    var id: String { rawValue }

    var displayName: String {
        switch self {
        case .english:
            return "English"
        case .simplifiedChinese:
            return "中文"
        }
    }
}

struct RecallKitStrings {
    let language: AppLanguage

    init(_ language: AppLanguage) {
        self.language = language
    }

    func text(_ english: String, _ simplifiedChinese: String) -> String {
        switch language {
        case .english:
            return english
        case .simplifiedChinese:
            return simplifiedChinese
        }
    }

    func tabTitle(_ tab: RecallKitTab) -> String {
        switch tab {
        case .home:
            return text("Home", "首页")
        case .decks:
            return text("Decks", "题库")
        case .search:
            return text("Search", "搜索")
        case .stats:
            return text("Stats", "统计")
        case .settings:
            return text("Settings", "设置")
        }
    }

    func feedbackTitle(_ feedback: StudyFeedback) -> String {
        switch feedback {
        case .again:
            return text("Again", "不会")
        case .hard:
            return text("Hard", "模糊")
        case .good:
            return text("Good", "会了")
        }
    }

    func cardCount(_ count: Int) -> String {
        text("\(count) cards", "\(count) 张卡片")
    }

    func newCount(_ count: Int) -> String {
        text("New \(count)", "新卡 \(count)")
    }

    func dueCount(_ count: Int) -> String {
        text("Due \(count)", "待复习 \(count)")
    }

    func minuteCount(_ count: Int) -> String {
        text("\(count) min", "\(count) 分钟")
    }

    func completedPercent(_ percent: String) -> String {
        text("\(percent) completed", "已完成 \(percent)")
    }

    func introducedPercent(_ percent: String) -> String {
        text("\(percent) introduced", "已学习 \(percent)")
    }

    func deckStatus(_ summary: DeckSummary) -> String {
        if summary.dueCount > 0 {
            return text("\(summary.dueCount) due now", "\(summary.dueCount) 张待复习")
        }

        if summary.cardCount == 0 {
            return text("Empty deck", "空题库")
        }

        let introducedCount = max(0, summary.cardCount - summary.newCount)
        if introducedCount == 0 {
            return text("Ready to start", "可以开始")
        }

        if summary.newCount > 0 {
            return text("\(introducedCount) learned", "已学 \(introducedCount) 张")
        }

        return text("All cards introduced", "全部新卡已学完")
    }

    func contentStateLabel(_ state: DeckContentState) -> String {
        switch state {
        case .current:
            return text("Content current", "内容已是最新")
        case let .updated(previousVersion, _):
            return text("Updated from \(previousVersion)", "已从 \(previousVersion) 更新")
        }
    }

    func tagReviewSummary(cardCount: Int, dueCount: Int) -> String {
        text("\(cardCount) cards, \(dueCount) due", "\(cardCount) 张卡片，\(dueCount) 张待复习")
    }

    func homeHeadline(_ dashboard: HomeDashboard) -> String {
        if dashboard.todayDueCount > 0 {
            return text(
                "Review \(dashboard.todayDueCount) due cards, then continue learning.",
                "先复习 \(dashboard.todayDueCount) 张到期卡片，再继续学习。"
            )
        }

        return text(
            "Start with \(dashboard.todayLearnCount) new cards today.",
            "今天先学 \(dashboard.todayLearnCount) 张新卡。"
        )
    }

    func homeSupportingText(recommendedDeckTitle: String?) -> String {
        guard let recommendedDeckTitle else {
            return text(
                "Everything is available offline. Pick a deck and keep the routine steady.",
                "所有内容都可离线使用。选择一个题库，保持稳定节奏。"
            )
        }

        return text(
            "Everything is available offline. Begin with \(recommendedDeckTitle) and keep the routine steady.",
            "所有内容都可离线使用。先从 \(recommendedDeckTitle) 开始，保持稳定节奏。"
        )
    }

    func weakTagSupportingText(weakCount: Int, reviewedCount: Int) -> String {
        let weakWord = weakCount == 1 ? "result" : "results"
        let reviewedWord = reviewedCount == 1 ? "card" : "cards"
        return text(
            "\(weakCount) weak \(weakWord) across \(reviewedCount) reviewed \(reviewedWord)",
            "\(reviewedCount) 张已复习卡片中有 \(weakCount) 次薄弱反馈"
        )
    }

    func deckProgressSupportingText(dueCount: Int, newCount: Int, totalCount: Int) -> String {
        text(
            "\(dueCount) due, \(newCount) new, \(totalCount) total",
            "\(dueCount) 张待复习，\(newCount) 张新卡，共 \(totalCount) 张"
        )
    }

    func mediaPlaceholder(assetCount: Int) -> String {
        text(
            "This card references \(assetCount) local media asset(s). Rendering images/audio is reserved for the next media-focused pass.",
            "这张卡片引用了 \(assetCount) 个本地媒体资源。图片/音频渲染会在下一轮媒体专项中接入。"
        )
    }

    func mediaRefs(assetCount: Int) -> String {
        text(
            "Media refs: \(assetCount). Rendering support is staged for the next media pass.",
            "媒体引用：\(assetCount) 个。渲染支持会在下一轮媒体功能中接入。"
        )
    }
}

private struct RecallKitLanguageKey: EnvironmentKey {
    static let defaultValue: AppLanguage = .english
}

extension EnvironmentValues {
    var recallKitLanguage: AppLanguage {
        get { self[RecallKitLanguageKey.self] }
        set { self[RecallKitLanguageKey.self] = newValue }
    }
}
