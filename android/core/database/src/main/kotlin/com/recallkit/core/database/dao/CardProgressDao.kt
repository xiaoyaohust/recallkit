package com.recallkit.core.database.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.recallkit.core.database.model.CardProgressEntity

@Dao
interface CardProgressDao {
    @Query("SELECT * FROM card_progress ORDER BY deckId, cardId")
    suspend fun getAll(): List<CardProgressEntity>

    @Query("SELECT * FROM card_progress WHERE deckId = :deckId")
    suspend fun getByDeck(deckId: String): List<CardProgressEntity>

    @Query("SELECT * FROM card_progress WHERE isFavorite = 1 ORDER BY deckId, cardId")
    suspend fun getFavorites(): List<CardProgressEntity>

    @Query("SELECT * FROM card_progress WHERE cardId = :cardId LIMIT 1")
    suspend fun getByCardId(cardId: String): CardProgressEntity?

    @Upsert
    suspend fun upsert(entity: CardProgressEntity)

    @Query("DELETE FROM card_progress")
    suspend fun deleteAll()
}
