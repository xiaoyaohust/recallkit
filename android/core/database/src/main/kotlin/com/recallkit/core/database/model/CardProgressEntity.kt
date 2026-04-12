package com.recallkit.core.database.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "card_progress")
data class CardProgressEntity(
    @PrimaryKey val cardId: String,
    val deckId: String,
    val status: String,
    val easinessFactor: Double,
    val intervalDays: Int,
    val repetitionCount: Int,
    val lapseCount: Int,
    val lastReviewedAt: String?,
    val nextReviewAt: String?,
    val lastResult: String?,
    val firstLearnedAt: String?,
    val isFavorite: Boolean,
    val updatedAt: String,
)
