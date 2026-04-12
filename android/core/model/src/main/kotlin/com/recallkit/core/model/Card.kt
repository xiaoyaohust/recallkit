package com.recallkit.core.model

import kotlinx.serialization.Serializable

@Serializable
data class Card(
    val id: String,
    val deckId: String,
    val front: String,
    val back: String,
    val hint: String?,
    val explanation: String?,
    val tags: List<String>,
    val difficulty: Int,
    val examples: List<String>,
    val mnemonic: String?,
    val order: Int,
    val contentType: String,
    val mediaRefs: List<String>,
    val knowledgePointId: String,
    val sourceRef: String,
)

@Serializable
data class CardCollection(
    val deckId: String,
    val version: String,
    val cards: List<Card>,
)
