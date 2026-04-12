package com.recallkit.core.model

import java.io.File
import java.time.Instant
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test

class SpacedRepetitionSchedulerTest {
    private val json = Json {
        ignoreUnknownKeys = false
    }

    @Test
    fun schedulerCasesMatchSharedSpec() {
        val sharedContentDir = File(System.getProperty("recallkit.sharedContentDir"))
        val casesFile = sharedContentDir.resolve("rules/scheduler-cases.json")
        val document = json.decodeFromString<SchedulerCasesDocument>(casesFile.readText())
        val now = Instant.parse("2026-04-10T12:00:00Z")

        document.cases.forEach { testCase ->
            val scheduledProgress = SpacedRepetitionScheduler.schedule(
                cardId = "test-card",
                deckId = "test-deck",
                existingProgress = testCase.input.toUserCardProgress(),
                feedback = StudyFeedback.valueOf(testCase.rating.uppercase()),
                mode = StudyMode.valueOf(testCase.mode.uppercase()),
                now = now,
            )

            assertEquals(testCase.id, testCase.expected.status.uppercase(), scheduledProgress.status.name)
            assertEquals(testCase.id, testCase.expected.easinessFactor, scheduledProgress.easinessFactor, 0.0001)
            assertEquals(testCase.id, testCase.expected.intervalDays, scheduledProgress.intervalDays)
            assertEquals(testCase.id, testCase.expected.repetitionCount, scheduledProgress.repetitionCount)
            assertEquals(testCase.id, testCase.expected.lapseCount, scheduledProgress.lapseCount)
            assertEquals(testCase.id, testCase.expected.lastResult?.uppercase(), scheduledProgress.lastResult?.name)
        }
    }

    private fun SchedulerProgress.toUserCardProgress(): UserCardProgress {
        return UserCardProgress(
            cardId = "test-card",
            deckId = "test-deck",
            status = CardProgressStatus.valueOf(status.uppercase()),
            easinessFactor = easinessFactor,
            intervalDays = intervalDays,
            repetitionCount = repetitionCount,
            lapseCount = lapseCount,
            lastReviewedAt = null,
            nextReviewAt = null,
            lastResult = lastResult?.let { StudyFeedback.valueOf(it.uppercase()) },
            firstLearnedAt = null,
            updatedAt = "2026-04-10T12:00:00Z",
        )
    }
}

@Serializable
private data class SchedulerCasesDocument(
    val version: String,
    val cases: List<SchedulerCase>,
)

@Serializable
private data class SchedulerCase(
    val id: String,
    val mode: String,
    val rating: String,
    val input: SchedulerProgress,
    val expected: SchedulerProgress,
)

@Serializable
private data class SchedulerProgress(
    val status: String,
    val easinessFactor: Double,
    val intervalDays: Int,
    val repetitionCount: Int,
    val lapseCount: Int,
    val lastResult: String?,
)
