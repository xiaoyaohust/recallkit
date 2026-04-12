package com.recallkit.core.database.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.recallkit.core.model.StudyMode
import com.recallkit.core.model.StudySession

@Entity(tableName = "study_sessions")
data class StudySessionEntity(
    @PrimaryKey val sessionId: String,
    val deckId: String?,
    val startedAt: String,
    val endedAt: String?,
    val mode: String,
    val reviewedCount: Int,
    val againCount: Int,
    val hardCount: Int,
    val goodCount: Int,
)

fun StudySessionEntity.toStudySession(): StudySession {
    return StudySession(
        sessionId = sessionId,
        deckId = deckId,
        startedAt = startedAt,
        endedAt = endedAt,
        mode = runCatching { StudyMode.valueOf(mode) }.getOrDefault(StudyMode.LEARN),
        reviewedCount = reviewedCount,
        againCount = againCount,
        hardCount = hardCount,
        goodCount = goodCount,
    )
}
