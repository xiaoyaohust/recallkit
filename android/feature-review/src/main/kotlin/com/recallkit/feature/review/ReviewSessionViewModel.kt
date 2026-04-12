package com.recallkit.feature.review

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

enum class ReviewScreenState {
    LOADING,
    ACTIVE,
    EMPTY,
    COMPLETED,
    ERROR,
}

data class ReviewSessionSummary(
    val reviewedCount: Int,
    val againCount: Int,
    val hardCount: Int,
    val goodCount: Int,
)

data class ReviewUiState(
    val deckTitle: String = "Review",
    val tagFilter: String? = null,
    val favoriteOnly: Boolean = false,
    val progressText: String = "0 / 0",
    val screenState: ReviewScreenState = ReviewScreenState.LOADING,
    val currentCard: Card? = null,
    val isCurrentCardFavorite: Boolean = false,
    val isAnswerRevealed: Boolean = false,
    val message: String? = null,
    val summary: ReviewSessionSummary? = null,
)

class ReviewSessionViewModel(
    application: Application,
    private val deck: Deck?,
    private val tagFilter: String?,
    private val favoriteOnly: Boolean,
) : AndroidViewModel(application) {
    private val loader = DeckContentLoader(application)
    private val progressDao = RecallKitDatabase.getInstance(application).cardProgressDao()
    private val studySessionDao = RecallKitDatabase.getInstance(application).studySessionDao()
    private val preferencesRepository = LearningPreferencesRepository(application)
    private val mutableUiState = MutableStateFlow(
        ReviewUiState(deckTitle = deck?.title ?: "Review", tagFilter = tagFilter, favoriteOnly = favoriteOnly)
    )
    private val sessionStartedAt = Instant.now()

    private var cards: MutableList<Card> = mutableListOf()
    private var favoriteCardIds = mutableSetOf<String>()
    private var requeuedAgainCardIds = mutableSetOf<String>()
    private var currentIndex = 0
    private var againCount = 0
    private var hardCount = 0
    private var goodCount = 0

    val uiState: StateFlow<ReviewUiState> = mutableUiState.asStateFlow()

    init {
        loadSession()
    }

    fun toggleReveal() {
        mutableUiState.update { current ->
            if (current.screenState != ReviewScreenState.ACTIVE) {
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
                saveReviewResult(card = currentCard, feedback = feedback)
            }.onSuccess {
                when (feedback) {
                    StudyFeedback.AGAIN -> againCount += 1
                    StudyFeedback.HARD -> hardCount += 1
                    StudyFeedback.GOOD -> goodCount += 1
                }
                requeueAgainCardIfNeeded(currentCard, feedback)

                advance()
            }.onFailure { throwable ->
                mutableUiState.update { current ->
                    current.copy(
                        screenState = ReviewScreenState.ERROR,
                        message = throwable.localizedMessage ?: "Failed to save review progress.",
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
                        screenState = ReviewScreenState.ERROR,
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
            tagFilter: String?,
            favoriteOnly: Boolean,
        ) = viewModelFactory {
            initializer {
                ReviewSessionViewModel(
                    application = application,
                    deck = deck,
                    tagFilter = tagFilter,
                    favoriteOnly = favoriteOnly,
                )
            }
        }
    }

    private fun loadSession() {
        val targetDeck = deck
        if (targetDeck == null) {
            mutableUiState.update { current ->
                current.copy(
                    screenState = ReviewScreenState.ERROR,
                    message = "No deck selected for review.",
                )
            }
            return
        }

        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val loadedDeck = loader.loadDeck(targetDeck.id)
                val sessionCardLimit = preferencesRepository.preferences.first().dailyReviewCardLimit
                val now = Instant.now()
                val progressByCardId = progressDao.getByDeck(targetDeck.id)
                    .map { it.toUserCardProgress() }
                    .associateBy { it.cardId }
                favoriteCardIds = progressByCardId.values
                    .filter { it.isFavorite }
                    .map { it.cardId }
                    .toMutableSet()
                val dueProgressByCardId = progressByCardId.values
                    .filter { SpacedRepetitionScheduler.isDue(it, now) }
                    .associateBy { it.cardId }

                loadedDeck.cards
                    .filter { card ->
                        if (favoriteOnly) {
                            val progress = progressByCardId[card.id] ?: return@filter false
                            progress.isFavorite
                        } else {
                            dueProgressByCardId[card.id] != null
                        }
                    }
                    .filter { card -> tagFilter?.let { card.tags.contains(it) } ?: true }
                    .sortedWith(
                        compareBy<Card> { progressByCardId[it.id]?.nextReviewAt ?: Instant.MAX.toString() }
                            .thenBy { it.order }
                    )
                    .take(sessionCardLimit)
            }.onSuccess { queue ->
                cards = queue.toMutableList()
                currentIndex = 0
                againCount = 0
                hardCount = 0
                goodCount = 0
                requeuedAgainCardIds = mutableSetOf()

                if (queue.isEmpty()) {
                    mutableUiState.update { current ->
                        current.copy(
                            progressText = "0 / 0",
                            screenState = ReviewScreenState.EMPTY,
                            message = when {
                                favoriteOnly -> "No favorite cards are ready for review yet. Mark cards while studying, then come back here for a focused pass."
                                tagFilter != null -> "No cards tagged $tagFilter are due right now. Try another tag, or learn new cards to keep momentum."
                                else -> "No cards are due for this deck right now. If you want to keep momentum, learn up to 10 new cards and they will return on schedule."
                            },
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
                            screenState = ReviewScreenState.ACTIVE,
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
                        screenState = ReviewScreenState.ERROR,
                        message = throwable.localizedMessage ?: "Failed to prepare the review queue.",
                    )
                }
            }
        }
    }

    private suspend fun saveReviewResult(
        card: Card,
        feedback: StudyFeedback,
    ) {
        val existing = progressDao.getByCardId(card.id)?.toUserCardProgress()
        val scheduledProgress = SpacedRepetitionScheduler.schedule(
            cardId = card.id,
            deckId = card.deckId,
            existingProgress = existing,
            feedback = feedback,
            mode = StudyMode.REVIEW,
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
                    screenState = ReviewScreenState.COMPLETED,
                    currentCard = null,
                    isCurrentCardFavorite = false,
                    isAnswerRevealed = false,
                    message = null,
                    summary = ReviewSessionSummary(
                        reviewedCount = cards.size,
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
                    screenState = ReviewScreenState.ACTIVE,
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

    private fun requeueAgainCardIfNeeded(
        card: Card,
        feedback: StudyFeedback,
    ) {
        if (feedback != StudyFeedback.AGAIN || requeuedAgainCardIds.contains(card.id)) {
            return
        }

        requeuedAgainCardIds.add(card.id)
        val targetIndex = minOf(currentIndex + 3, cards.size)
        cards.add(targetIndex, card)
    }

    private suspend fun saveSession() {
        studySessionDao.insert(
            StudySessionEntity(
                sessionId = UUID.randomUUID().toString(),
                deckId = deck?.id,
                startedAt = sessionStartedAt.toString(),
                endedAt = Instant.now().toString(),
                mode = StudyMode.REVIEW.name,
                reviewedCount = cards.size,
                againCount = againCount,
                hardCount = hardCount,
                goodCount = goodCount,
            )
        )
    }
}
