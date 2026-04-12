package com.recallkit.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.recallkit.core.database.model.StudySessionEntity

@Dao
interface StudySessionDao {
    @Query("SELECT * FROM study_sessions ORDER BY startedAt DESC")
    suspend fun getAll(): List<StudySessionEntity>

    @Insert
    suspend fun insert(entity: StudySessionEntity)

    @Query("DELETE FROM study_sessions")
    suspend fun deleteAll()
}
