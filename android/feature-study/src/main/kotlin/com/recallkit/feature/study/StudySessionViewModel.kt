package com.recallkit.feature.study

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.recallkit.core.content.DeckContentLoader
import com.recallkit.core.database.RecallKitDatabase
import com.recallkit.core.database.model.StudySessionEntity
import com.recallkit.core.database.model.toEntity
import com.recallkit.core.database.model.toUserCardProgress
import com.recallkit.core.model.Card
import com.recallkit.core.model.CardProgressStatus
import com.recallkit.core.model.Deck
import com.recallkit.core.model.SpacedRepetitionScheduler
import com.recallkit.core.model.StudyFeedback
import com.recallkit.core.model.StudyMode
import com.recallkit.core.preferences.LearningPreferencesRepository
import java.time.Instant
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class StudyScreenState {
    LOADING,
    ACTIVE,
    EMPTY,
    COMPLETED,
    ERROR,
}

data class LearnSessionSummary(
    val studiedCount: Int,
    val againCount: Int,
    val hardCount: Int,
    val goodCount: Int,
)

data class StudyUiState(
    val deckTitle: String = "Study",
    val progressText: String = "0 / 0",
    val screenState: StudyScreenState = StudyScreenState.LOADING,
    val currentCard: Card? = null,
    val isCurrentCardFavorite: Boolean = false,
    val isAnswerRevealed: Boolean = false,
    val message: String? = null,
    val summary: LearnSessionSummary? = null,
)

class StudySessionViewModel(
    application: Application,
    private val deck: Deck?,
) : AndroidViewModel(application) {
    private val loader = DeckContentLoader(application)
    private val progressDao = RecallKitDatabase.getInstance(application).cardProgressDao()
    private val studySessionDao = RecallKitDatabase.getInstance(application).studySessionDao()
    private val preferencesRepository = LearningPreferencesRepository(application)
    private val mutableUiState = MutableStateFlow(
        StudyUiState(deckTitle = deck?.title ?: "Study")
    )
    private val sessionStartedAt = Instant.now()

    private var cards: List<Card> = emptyList()
    private var favoriteCardIds = mutableSetOf<String>()
    private var currentIndex = 0
    private var againCount = 0
    private var hardCount = 0
    private var goodCount = 0

    val uiState: StateFlow<StudyUiState> = mutableUiState.asStateFlow()

    init {
        loadSession()
    }

    fun toggleReveal() {
        mutableUiState.update { current ->
            if (current.screenState != StudyScreenState.ACTIVE) {
                current
            } else {
                current.copy(isAnswerRevealed = !current.isAnswerRevealed)
            }
        }
    }

    fun submitFeedback(feedback: StudyFeedback) {
        val currentCard = cards.getOrNull(currentIndex) ?: return

        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                saveLearnResult(card = currentCard, feedback = feedback)
            }.onSuccess {
                when (feedback) {
                    StudyFeedback.AGAIN -> againCount += 1
                    StudyFeedback.HARD -> hardCount += 1
                    StudyFeedback.GOOD -> goodCount += 1
                }

                advance()
            }.onFailure { throwable ->
                mutableUiState.update { current ->
                    current.copy(
                        screenState = StudyScreenState.ERROR,
                        message = throwable.localizedMessage ?: "Failed to save learning progress.",
                    )
                }
            }
        }
    }

    fun toggleFavorite() {
        val currentCard = cards.getOrNull(currentIndex) ?: return
        val nextValue = !favoriteCardIds.contains(currentCard.id)

        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val now = Instant.now().toString()
                val existing = progressDao.getByCardId(currentCard.id)?.toUserCardProgress()
                val progress = existing?.copy(
                    isFavorite = nextValue,
                    updatedAt = now,
                ) ?: com.recallkit.core.model.UserCardProgress(
                    cardId = currentCard.id,
                    deckId = currentCard.deckId,
                    status = CardProgressStatus.NEW,
                    easinessFactor = SpacedRepetitionScheduler.StartingEasinessFactor,
                    intervalDays = 0,
                    repetitionCount = 0,
                    lapseCount = 0,
                    lastReviewedAt = null,
                    nextReviewAt = null,
                    lastResult = null,
                    firstLearnedAt = null,
                    isFavorite = nextValue,
                    updatedAt = now,
                )

                progressDao.upsert(progress.toEntity())
            }.onSuccess {
                if (nextValue) {
                    favoriteCardIds.add(currentCard.id)
                } else {
                    favoriteCardIds.remove(currentCard.id)
                }
                mutableUiState.update { current ->
                    current.copy(isCurrentCardFavorite = nextValue)
                }
            }.onFailure { throwable ->
                mutableUiState.update { current ->
                    current.copy(
                        screenState = StudyScreenState.ERROR,
                        message = throwable.localizedMessage ?: "Failed to update favorite state.",
                    )
                }
            }
        }
    }

    companion object {
        fun factory(
            application: Application,
            deck: Deck?,
        ) = viewModelFactory {
            initializer {
                StudySessionViewModel(
                    application = application,
                    deck = deck,
                )
            }
        }
    }

    private fun loadSession() {
        val targetDeck = deck
        if (targetDeck == null) {
            mutableUiState.update { current ->
                current.copy(
                    screenState = StudyScreenState.ERROR,
                    message = "No deck selected for learning.",
                )
            }
            return
        }

        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val loadedDeck = loader.loadDeck(targetDeck.id)
                val sessionCardLimit = preferencesRepository.preferences.first().dailyNewCardLimit
                val deckProgress = progressDao.getByDeck(targetDeck.id)
                    .map { it.toUserCardProgress() }
                favoriteCardIds = deckProgress
                    .filter { it.isFavorite }
                    .map { it.cardId }
                    .toMutableSet()
                val learnedIds = deckProgress
                    .filter { it.status != CardProgressStatus.NEW }
                    .map { it.cardId }
                    .toSet()

                loadedDeck.cards
                    .filter { !learnedIds.contains(it.id) }
                    .take(sessionCardLimit)
            }.onSuccess { queue ->
                cards = queue
                currentIndex = 0
                againCount = 0
                hardCount = 0
                goodCount = 0

                if (queue.isEmpty()) {
                    mutableUiState.update { current ->
                        current.copy(
                            progressText = "0 / 0",
                            screenState = StudyScreenState.EMPTY,
                            message = "This deck has no new cards left. You're caught up on introductions; come back for review when cards are due.",
                            currentCard = null,
                            isCurrentCardFavorite = false,
                            isAnswerRevealed = false,
                            summary = null,
                        )
                    }
                } else {
                    mutableUiState.update { current ->
                        current.copy(
                            progressText = buildProgressText(1, queue.size),
                            screenState = StudyScreenState.ACTIVE,
                            currentCard = queue.first(),
                            isCurrentCardFavorite = favoriteCardIds.contains(queue.first().id),
                            isAnswerRevealed = false,
                            message = null,
                            summary = null,
                        )
                    }
                }
            }.onFailure { throwable ->
                mutableUiState.update { current ->
                    current.copy(
                        screenState = StudyScreenState.ERROR,
                        message = throwable.localizedMessage ?: "Failed to prepare the learn session.",
                    )
                }
            }
        }
    }

    private suspend fun saveLearnResult(
        card: Card,
        feedback: StudyFeedback,
    ) {
        val existing = progressDao.getByCardId(card.id)?.toUserCardProgress()
        val scheduledProgress = SpacedRepetitionScheduler.schedule(
            cardId = card.id,
            deckId = card.deckId,
            existingProgress = existing,
            feedback = feedback,
            mode = StudyMode.LEARN,
        )

        progressDao.upsert(scheduledProgress.toEntity())
    }

    private suspend fun advance() {
        currentIndex += 1

        if (currentIndex >= cards.size) {
            saveSession()
            mutableUiState.update { current ->
                current.copy(
                    progressText = "${cards.size} / ${cards.size}",
                    screenState = StudyScreenState.COMPLETED,
                    currentCard = null,
                    isCurrentCardFavorite = false,
                    isAnswerRevealed = false,
                    message = null,
                    summary = LearnSessionSummary(
                        studiedCount = cards.size,
                        againCount = againCount,
                        hardCount = hardCount,
                        goodCount = goodCount,
                    ),
                )
            }
        } else {
            val nextCard = cards[currentIndex]
            mutableUiState.update { current ->
                current.copy(
                    progressText = buildProgressText(currentIndex + 1, cards.size),
                    screenState = StudyScreenState.ACTIVE,
                    currentCard = nextCard,
                    isCurrentCardFavorite = favoriteCardIds.contains(nextCard.id),
                    isAnswerRevealed = false,
                    message = null,
                )
            }
        }
    }

    private fun buildProgressText(position: Int, total: Int): String {
        return "$position / $total"
    }

    private suspend fun saveSession() {
        studySessionDao.insert(
            StudySessionEntity(
                sessionId = UUID.randomUUID().toString(),
                deckId = deck?.id,
                startedAt = sessionStartedAt.toString(),
                endedAt = Instant.now().toString(),
                mode = StudyMode.LEARN.name,
                reviewedCount = cards.size,
                againCount = againCount,
                hardCount = hardCount,
                goodCount = goodCount,
            )
        )
    }
}
