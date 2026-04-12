package com.recallkit.core.content

object SharedContentPaths {
    const val DeckCatalog = "catalog/deck-catalog.json"

    fun deckMetadata(path: String): String = "$path/deck.json"

    fun deckCards(path: String): String = "$path/cards.json"
}
