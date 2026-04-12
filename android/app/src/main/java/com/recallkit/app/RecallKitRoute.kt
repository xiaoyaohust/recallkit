package com.recallkit.app

import android.net.Uri
import com.recallkit.core.model.AppLanguage
import com.recallkit.core.model.localizedText

enum class RecallKitRoute(val route: String) {
    Home("home"),
    Decks("decks"),
    Progress("progress"),
    Settings("settings"),
    Study("study/{deckId}"),
    Search("search"),
    Review("review/{deckId}?tag={tag}&favorites={favorites}"),
}

fun RecallKitRoute.label(language: AppLanguage): String {
    return when (this) {
        RecallKitRoute.Home -> localizedText(language, "Home", "首页")
        RecallKitRoute.Decks -> localizedText(language, "Decks", "题库")
        RecallKitRoute.Progress -> localizedText(language, "Stats", "统计")
        RecallKitRoute.Settings -> localizedText(language, "Settings", "设置")
        RecallKitRoute.Study -> localizedText(language, "Study", "学习")
        RecallKitRoute.Search -> localizedText(language, "Search", "搜索")
        RecallKitRoute.Review -> localizedText(language, "Review", "复习")
    }
}

fun RecallKitRoute.withDeckId(
    deckId: String,
    tag: String? = null,
    favoriteOnly: Boolean = false,
): String {
    return when (this) {
        RecallKitRoute.Study -> "study/$deckId"
        RecallKitRoute.Review -> {
            val encodedTag = tag?.let(Uri::encode)
            val queryItems = buildList {
                encodedTag?.let { add("tag=$it") }
                if (favoriteOnly) add("favorites=true")
            }
            if (queryItems.isEmpty()) "review/$deckId" else "review/$deckId?${queryItems.joinToString("&")}"
        }
        else -> route
    }
}
