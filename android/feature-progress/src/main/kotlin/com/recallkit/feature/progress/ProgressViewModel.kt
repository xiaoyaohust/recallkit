package com.recallkit.feature.progress

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.recallkit.core.content.DeckContentLoader
import com.recallkit.core.database.RecallKitDatabase
import com.recallkit.core.database.model.toStudySession
import com.recallkit.core.database.model.toUserCardProgress
import com.recallkit.core.model.CardProgressStatus
import com.recallkit.core.model.DeckLibraryBuilder
import com.recallkit.core.model.DeckSummary
import com.recallkit.core.model.LoadedDeck
import com.recallkit.core.model.StudyFeedback
import com.recallkit.core.model.StudyMode
import com.recallkit.core.model.StudySession
import com.recallkit.core.model.UserCardProgress
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DeckProgressStat(
    val id: String,
    val title: String,
    val subtitle: String,
    val completionRate: Float,
    val progressText: String,
    val dueCount: Int,
    val newCount: Int,
    val totalCount: Int,
)

data class WeakTagStat(
    val tag: String,
    val weakCount: Int,
    val reviewedCount: Int,
)

data class ProgressDashboard(
    val todayLearnCount: Int = 0,
    val todayReviewCount: Int = 0,
    val totalLearnedCardCount: Int = 0,
    val streakDays: Int = 0,
    val weakTagStats: List<WeakTagStat> = emptyList(),
    val deckStats: List<DeckProgressStat> = emptyList(),
)

data class ProgressUiState(
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val dashboard: ProgressDashboard = ProgressDashboard(),
)

class ProgressViewModel(
    application: Application,
) : AndroidViewModel(application) {
    private val loader = DeckContentLoader(application)
    private val database = RecallKitDatabase.getInstance(application)
    private val mutableUiState = MutableStateFlow(ProgressUiState())

    val uiState: StateFlow<ProgressUiState> = mutableUiState.asStateFlow()

    init {
        load()
    }

    fun load() {
        mutableUiState.update { current ->
            current.copy(isLoading = true, errorMessage = null)
        }

        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val loadedDecks = loader.loadLibrary()
                val progress = loadedDecks.flatMap { loadedDeck ->
                    database.cardProgressDao().getByDeck(loadedDeck.deck.id).map { it.toUserCardProgress() }
                }
                val sessions = database.studySessionDao().getAll().map { it.toStudySession() }
                val summaries = DeckLibraryBuilder.makeSummaries(loadedDecks, progress)

                makeDashboard(
                    progress = progress,
                    sessions = sessions,
                    loadedDecks = loadedDecks,
                    summaries = summaries,
                )
            }.onSuccess { dashboard ->
                mutableUiState.update {
                    ProgressUiState(
                        isLoading = false,
                        errorMessage = null,
                        dashboard = dashboard,
                    )
                }
            }.onFailure { throwable ->
                mutableUiState.update {
                    ProgressUiState(
                        isLoading = false,
                        errorMessage = throwable.localizedMessage ?: "Failed to load local stats.",
                    )
                }
            }
        }
    }

    companion object {
        fun factory(application: Application) = viewModelFactory {
            initializer {
                ProgressViewModel(application = application)
            }
        }
    }

    private fun makeDashboard(
        progress: List<UserCardProgress>,
        sessions: List<StudySession>,
        loadedDecks: List<LoadedDeck>,
        summaries: List<DeckSummary>,
        now: Instant = Instant.now(),
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): ProgressDashboard {
        val today = LocalDate.ofInstant(now, zoneId)
        val todaySessions = sessions.filter { session ->
            runCatching {
                LocalDate.ofInstant(Instant.parse(session.startedAt), zoneId) == today
            }.getOrDefault(false)
        }
        val todayLearnCount = todaySessions
            .filter { it.mode == StudyMode.LEARN }
            .sumOf { it.reviewedCount }
        val todayReviewCount = todaySessions
            .filter { it.mode == StudyMode.REVIEW }
            .sumOf { it.reviewedCount }
        val totalLearnedCardCount = progress
            .filter { it.status != CardProgressStatus.NEW }
            .map { it.cardId }
            .distinct()
            .size

        return ProgressDashboard(
            todayLearnCount = todayLearnCount,
            todayReviewCount = todayReviewCount,
            totalLearnedCardCount = totalLearnedCardCount,
            streakDays = makeStreakDays(
                sessions = sessions,
                today = today,
                zoneId = zoneId,
            ),
            weakTagStats = makeWeakTagStats(
                progress = progress,
                loadedDecks = loadedDecks,
            ),
            deckStats = summaries.map { summary ->
                DeckProgressStat(
                    id = summary.deck.id,
                    title = summary.deck.title,
                    subtitle = summary.deck.subtitle,
                    completionRate = summary.completionRate,
                    progressText = summary.completionPercentText + " introduced",
                    dueCount = summary.dueCount,
                    newCount = summary.newCount,
                    totalCount = summary.cardCount,
                )
            },
        )
    }

    private fun makeWeakTagStats(
        progress: List<UserCardProgress>,
        loadedDecks: List<LoadedDeck>,
    ): List<WeakTagStat> {
        val cardsById = loadedDecks
            .flatMap { it.cards }
            .associateBy { it.id }
        val weakCounts = mutableMapOf<String, Int>()
        val reviewedCounts = mutableMapOf<String, Int>()

        progress.forEach { item ->
            val card = cardsById[item.cardId] ?: return@forEach
            val result = item.lastResult ?: return@forEach

            card.tags.forEach { tag ->
                reviewedCounts[tag] = reviewedCounts.getOrDefault(tag, 0) + 1
                if (result == StudyFeedback.AGAIN || result == StudyFeedback.HARD) {
                    weakCounts[tag] = weakCounts.getOrDefault(tag, 0) + 1
                }
            }
        }

        return weakCounts
            .filterValues { it > 0 }
            .toList()
            .sortedWith(compareByDescending<Pair<String, Int>> { it.second }.thenBy { it.first })
            .take(5)
            .map { (tag, weakCount) ->
                val reviewedCount = reviewedCounts.getOrDefault(tag, weakCount)
                WeakTagStat(
                    tag = tag,
                    weakCount = weakCount,
                    reviewedCount = reviewedCount,
                )
            }
    }

    private fun makeStreakDays(
        sessions: List<StudySession>,
        today: LocalDate,
        zoneId: ZoneId,
    ): Int {
        if (sessions.isEmpty()) {
            return 0
        }

        val activeDays = sessions.mapNotNull { session ->
            runCatching {
                LocalDate.ofInstant(Instant.parse(session.startedAt), zoneId)
            }.getOrNull()
        }.toSet()
        var cursor = if (activeDays.contains(today)) today else today.minusDays(1)
        var streakDays = 0

        while (activeDays.contains(cursor)) {
            streakDays += 1
            cursor = cursor.minusDays(1)
        }

        return streakDays
    }
}
