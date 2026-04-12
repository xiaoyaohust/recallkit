package com.recallkit.core.model

import kotlinx.serialization.Serializable

@Serializable
data class Deck(
    val id: String,
    val title: String,
    val subtitle: String,
    val category: String,
    val description: String,
    val language: String,
    val version: String,
    val cardCount: Int,
    val estimatedMinutes: Int,
    val icon: String,
    val accentColor: String,
    val tags: List<String>,
    val sortOrder: Int,
    val contentHash: String,
)

@Serializable
data class DeckCatalogEntry(
    val id: String,
    val path: String,
    val title: String,
    val subtitle: String,
    val category: String,
    val description: String,
    val language: String,
    val version: String,
    val cardCount: Int,
    val estimatedMinutes: Int,
    val icon: String,
    val accentColor: String,
    val tags: List<String>,
    val sortOrder: Int,
    val contentHash: String,
) {
    fun asDeck(): Deck = Deck(
        id = id,
        title = title,
        subtitle = subtitle,
        category = category,
        description = description,
        language = language,
        version = version,
        cardCount = cardCount,
        estimatedMinutes = estimatedMinutes,
        icon = icon,
        accentColor = accentColor,
        tags = tags,
        sortOrder = sortOrder,
        contentHash = contentHash,
    )
}

@Serializable
data class DeckCatalog(
    val version: String,
    val generatedAt: String,
    val decks: List<DeckCatalogEntry>,
)
