package com.recallkit.core.model

enum class AppLanguage(
    val code: String,
    val displayName: String,
) {
    ENGLISH("en", "English"),
    SIMPLIFIED_CHINESE("zh-Hans", "中文");

    companion object {
        fun fromCode(code: String?): AppLanguage {
            return entries.firstOrNull { it.code == code } ?: ENGLISH
        }
    }
}

fun localizedText(
    language: AppLanguage,
    english: String,
    simplifiedChinese: String,
): String {
    return when (language) {
        AppLanguage.ENGLISH -> english
        AppLanguage.SIMPLIFIED_CHINESE -> simplifiedChinese
    }
}

fun StudyFeedback.localizedLabel(language: AppLanguage): String {
    return when (this) {
        StudyFeedback.AGAIN -> localizedText(language, "Again", "不会")
        StudyFeedback.HARD -> localizedText(language, "Hard", "模糊")
        StudyFeedback.GOOD -> localizedText(language, "Good", "会了")
    }
}

fun DeckSummary.localizedStatusText(language: AppLanguage): String {
    if (dueCount > 0) {
        return localizedText(language, "$dueCount due now", "$dueCount 张待复习")
    }

    if (cardCount == 0) {
        return localizedText(language, "Empty deck", "空题库")
    }

    val introducedCount = maxOf(0, cardCount - newCount)
    if (introducedCount == 0) {
        return localizedText(language, "Ready to start", "可以开始")
    }

    if (newCount > 0) {
        return localizedText(language, "$introducedCount learned", "已学 $introducedCount 张")
    }

    return localizedText(language, "All cards introduced", "全部新卡已学完")
}

fun DeckContentState.localizedLabel(language: AppLanguage): String {
    return when (status) {
        DeckContentStatus.CURRENT -> localizedText(language, "Content current", "内容已是最新")
        DeckContentStatus.UPDATED -> localizedText(
            language,
            "Updated from ${previousVersion ?: "previous version"}",
            "已从 ${previousVersion ?: "上一版本"} 更新",
        )
    }
}

fun HomeDashboard.localizedHeadline(language: AppLanguage): String {
    return if (todayDueCount > 0) {
        localizedText(
            language,
            "Review $todayDueCount due cards, then continue learning.",
            "先复习 $todayDueCount 张到期卡片，再继续学习。",
        )
    } else {
        localizedText(
            language,
            "Start with $todayLearnCount new cards today.",
            "今天先学 $todayLearnCount 张新卡。",
        )
    }
}

fun HomeDashboard.localizedSupportingText(
    language: AppLanguage,
    recommendedDeckTitle: String?,
): String {
    return if (recommendedDeckTitle == null) {
        localizedText(
            language,
            "Everything is available offline. Pick a deck and keep the routine steady.",
            "所有内容都可离线使用。选择一个题库，保持稳定节奏。",
        )
    } else {
        localizedText(
            language,
            "Everything is available offline. Begin with $recommendedDeckTitle and keep the routine steady.",
            "所有内容都可离线使用。先从 $recommendedDeckTitle 开始，保持稳定节奏。",
        )
    }
}

fun cardCountText(language: AppLanguage, count: Int): String {
    return localizedText(language, "$count cards", "$count 张卡片")
}

fun newCountText(language: AppLanguage, count: Int): String {
    return localizedText(language, "New $count", "新卡 $count")
}

fun dueCountText(language: AppLanguage, count: Int): String {
    return localizedText(language, "Due $count", "待复习 $count")
}

fun minuteCountText(language: AppLanguage, count: Int): String {
    return localizedText(language, "$count min", "$count 分钟")
}

fun completedPercentText(language: AppLanguage, percentText: String): String {
    return localizedText(language, "$percentText completed", "已完成 $percentText")
}

fun introducedPercentText(language: AppLanguage, percentText: String): String {
    return localizedText(language, "$percentText introduced", "已学习 $percentText")
}

fun tagReviewSummaryText(
    language: AppLanguage,
    cardCount: Int,
    dueCount: Int,
): String {
    return localizedText(
        language,
        "$cardCount cards, $dueCount due",
        "$cardCount 张卡片，$dueCount 张待复习",
    )
}

fun weakTagSupportingText(
    language: AppLanguage,
    weakCount: Int,
    reviewedCount: Int,
): String {
    return localizedText(
        language,
        "$weakCount weak result${if (weakCount == 1) "" else "s"} across $reviewedCount reviewed card${if (reviewedCount == 1) "" else "s"}",
        "$reviewedCount 张已复习卡片中有 $weakCount 次薄弱反馈",
    )
}

fun deckProgressSupportingText(
    language: AppLanguage,
    dueCount: Int,
    newCount: Int,
    totalCount: Int,
): String {
    return localizedText(
        language,
        "$dueCount due, $newCount new, $totalCount total",
        "$dueCount 张待复习，$newCount 张新卡，共 $totalCount 张",
    )
}

fun mediaPlaceholderText(language: AppLanguage, assetCount: Int): String {
    return localizedText(
        language,
        "This card references $assetCount local media asset(s). Rendering images/audio is reserved for the next media-focused pass.",
        "这张卡片引用了 $assetCount 个本地媒体资源。图片/音频渲染会在下一轮媒体专项中接入。",
    )
}

fun mediaRefsText(language: AppLanguage, assetCount: Int): String {
    return localizedText(
        language,
        "Media refs: $assetCount. Rendering support is staged for the next media pass.",
        "媒体引用：$assetCount 个。渲染支持会在下一轮媒体功能中接入。",
    )
}
