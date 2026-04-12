package com.recallkit.core.model

import java.time.Instant

data class LoadedDeck(
    val deck: Deck,
    val cards: List<Card>,
)

data class DeckSummary(
    val deck: Deck,
    val cardCount: Int,
    val newCount: Int,
    val dueCount: Int,
    val favoriteCount: Int,
    val mediaCardCount: Int,
    val completionRate: Float,
    val contentState: DeckContentState,
    val tagSummaries: List<DeckTagSummary>,
    val statusText: String,
    val actionText: String,
) {
    val completionPercentText: String
        get() = "${(completionRate * 100).toInt()}%"
}

data class DeckTagSummary(
    val tag: String,
    val cardCount: Int,
    val dueCount: Int,
)

enum class DeckContentStatus {
    CURRENT,
    UPDATED,
}

data class DeckContentState(
    val status: DeckContentStatus = DeckContentStatus.CURRENT,
    val previousVersion: String? = null,
    val previousContentHash: String? = null,
) {
    val label: String
        get() = when (status) {
            DeckContentStatus.CURRENT -> "Content current"
            DeckContentStatus.UPDATED -> "Updated from ${previousVersion ?: "previous version"}"
        }
}

data class HomeDashboard(
    val headline: String,
    val supportingText: String,
    val todayDueCount: Int,
    val todayLearnCount: Int,
    val streakDays: Int,
    val totalDeckCount: Int,
    val totalCardCount: Int,
) {
    companion object {
        val Empty = HomeDashboard(
            headline = "Preparing your offline library.",
            supportingText = "Deck metadata and starter content are loading from local assets.",
            todayDueCount = 0,
            todayLearnCount = 0,
            streakDays = 0,
            totalDeckCount = 0,
            totalCardCount = 0,
        )
    }
}

object DeckLibraryBuilder {
    fun makeSummaries(
        loadedDecks: List<LoadedDeck>,
        progress: List<UserCardProgress> = emptyList(),
        contentStates: Map<String, DeckContentState> = emptyMap(),
        now: Instant = Instant.now(),
    ): List<DeckSummary> {
        val progressByDeck = progress.groupBy { it.deckId }

        return loadedDecks
            .sortedBy { it.deck.sortOrder }
            .map { loadedDeck ->
                val cardCount = loadedDeck.cards.size
                val deckCardIds = loadedDeck.cards.map { it.id }.toSet()
                val deckProgress = progressByDeck[loadedDeck.deck.id].orEmpty()
                    .filter { deckCardIds.contains(it.cardId) }
                val introducedCount = deckProgress
                    .filter { it.status != CardProgressStatus.NEW }
                    .map { it.cardId }
                    .distinct()
                    .size
                val favoriteCount = deckProgress
                    .filter { it.isFavorite }
                    .map { it.cardId }
                    .distinct()
                    .size
                val mediaCardCount = loadedDeck.cards
                    .count { it.contentType != "text" || it.mediaRefs.isNotEmpty() }
                val newCount = maxOf(0, cardCount - introducedCount)
                val dueCount = deckProgress.count { SpacedRepetitionScheduler.isDue(it, now) }
                val dueCardIds = deckProgress
                    .filter { SpacedRepetitionScheduler.isDue(it, now) }
                    .map { it.cardId }
                    .toSet()
                val tagSummaries = makeTagSummaries(loadedDeck.cards, dueCardIds)
                val completionRate = if (cardCount > 0) {
                    introducedCount.toFloat() / cardCount.toFloat()
                } else {
                    0f
                }
                val statusText: String
                val actionText: String

                when {
                    dueCount > 0 -> {
                        statusText = "$dueCount due now"
                        actionText = "Review due cards"
                    }
                    introducedCount == 0 -> {
                        statusText = if (cardCount > 0) "Ready to start" else "Empty deck"
                        actionText = if (cardCount > 0) "Learn new cards" else "No cards available"
                    }
                    newCount > 0 -> {
                        statusText = "$introducedCount learned"
                        actionText = "Continue learning"
                    }
                    else -> {
                        statusText = "All cards introduced"
                        actionText = "Review when due"
                    }
                }

                DeckSummary(
                    deck = loadedDeck.deck,
                    cardCount = cardCount,
                    newCount = newCount,
                    dueCount = dueCount,
                    favoriteCount = favoriteCount,
                    mediaCardCount = mediaCardCount,
                    completionRate = completionRate,
                    contentState = contentStates[loadedDeck.deck.id] ?: DeckContentState(),
                    tagSummaries = tagSummaries,
                    statusText = statusText,
                    actionText = actionText,
                )
            }
    }

    private fun makeTagSummaries(
        cards: List<Card>,
        dueCardIds: Set<String>,
    ): List<DeckTagSummary> {
        return cards
            .flatMap { it.tags }
            .distinct()
            .sorted()
            .map { tag ->
                val taggedCards = cards.filter { it.tags.contains(tag) }
                DeckTagSummary(
                    tag = tag,
                    cardCount = taggedCards.size,
                    dueCount = taggedCards.count { dueCardIds.contains(it.id) },
                )
            }
    }

    fun makeHomeDashboard(
        summaries: List<DeckSummary>,
        dailyNewCardLimit: Int = 10,
    ): HomeDashboard {
        val recommendedDeck = summaries.firstOrNull() ?: return HomeDashboard.Empty
        val dueCount = summaries.sumOf { it.dueCount }
        val learnCount = minOf(maxOf(1, dailyNewCardLimit), recommendedDeck.newCount)
        val totalCardCount = summaries.sumOf { it.cardCount }
        val headline = if (dueCount > 0) {
            "Review $dueCount due cards, then continue learning."
        } else {
            "Start with $learnCount new cards today."
        }

        return HomeDashboard(
            headline = headline,
            supportingText = "Everything is available offline. Begin with ${recommendedDeck.deck.title} and keep the routine steady.",
            todayDueCount = dueCount,
            todayLearnCount = learnCount,
            streakDays = 0,
            totalDeckCount = summaries.size,
            totalCardCount = totalCardCount,
        )
    }
}
