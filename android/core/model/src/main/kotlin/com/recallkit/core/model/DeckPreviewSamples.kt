package com.recallkit.core.model

object DeckPreviewSamples {
    val items: List<Deck> = listOf(
        Deck(
            id = "starter-basic-english",
            title = "Basic English Starter",
            subtitle = "30 everyday words",
            category = "language",
            description = "A calm starter deck used to validate the study flow and offline storage model.",
            language = "en",
            version = "1.0.0",
            cardCount = 30,
            estimatedMinutes = 12,
            icon = "book",
            accentColor = "#2F6B5F",
            tags = listOf("starter", "language", "mvp"),
            sortOrder = 10,
            contentHash = "starter-basic-english-v1",
        )
    )

    val deckSummaries: List<DeckSummary> = listOf(
        DeckSummary(
            deck = items[0],
            cardCount = 30,
            newCount = 30,
            dueCount = 0,
            favoriteCount = 0,
            mediaCardCount = 0,
            completionRate = 0f,
            contentState = DeckContentState(),
            tagSummaries = listOf(
                DeckTagSummary(tag = "starter", cardCount = 30, dueCount = 0),
                DeckTagSummary(tag = "verb", cardCount = 12, dueCount = 0),
            ),
            statusText = "Ready to start",
            actionText = "Learn new cards",
        )
    )

    val homeDashboard: HomeDashboard = DeckLibraryBuilder.makeHomeDashboard(deckSummaries)
}
