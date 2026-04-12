package com.recallkit.core.model

import kotlinx.serialization.Serializable

@Serializable
data class DeckImportPackage(
    val deck: Deck,
    val cards: CardCollection,
)
