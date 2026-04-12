package com.recallkit.core.model

import kotlinx.serialization.Serializable

@Serializable
data class LearningDataBackup(
    val version: Int,
    val exportedAt: String,
    val progress: List<UserCardProgress>,
    val sessions: List<StudySession>,
)
