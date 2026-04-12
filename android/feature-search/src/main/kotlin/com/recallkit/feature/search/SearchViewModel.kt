package com.recallkit.feature.search

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.recallkit.core.content.DeckContentLoader
import com.recallkit.core.database.RecallKitDatabase
import com.recallkit.core.database.model.toEntity
import com.recallkit.core.database.model.toUserCardProgress
import com.recallkit.core.model.Card
import com.recallkit.core.model.CardProgressStatus
import com.recallkit.core.model.Deck
import com.recallkit.core.model.SpacedRepetitionScheduler
import com.recallkit.core.model.UserCardProgress
import java.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CardSearchResult(
    val card: Card,
    val deck: Deck,
    val isFavorite: Boolean,
)

data class SearchUiState(
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val query: String = "",
    val results: List<CardSearchResult> = emptyList(),
)

class SearchViewModel(
    application: Application,
) : AndroidViewModel(application) {
    private val loader = DeckContentLoader(application)
    private val progressDao = RecallKitDatabase.getInstance(application).cardProgressDao()
    private val mutableUiState = MutableStateFlow(SearchUiState())

    private var allResults: List<CardSearchResult> = emptyList()
    private var favoriteCardIds = mutableSetOf<String>()

    val uiState: StateFlow<SearchUiState> = mutableUiState.asStateFlow()

    init {
        load()
    }

    fun load() {
        mutableUiState.update { it.copy(isLoading = true, errorMessage = null) }

        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val loadedDecks = loader.loadLibrary()
                favoriteCardIds = progressDao.getFavorites()
                    .map { it.cardId }
                    .toMutableSet()
                allResults = loadedDecks.flatMap { loadedDeck ->
                    loadedDeck.cards.map { card ->
                        CardSearchResult(
                            card = card,
                            deck = loadedDeck.deck,
                            isFavorite = favoriteCardIds.contains(card.id),
                        )
                    }
                }

                filterResults(mutableUiState.value.query)
            }.onSuccess { filteredResults ->
                mutableUiState.update { current ->
                    current.copy(
                        isLoading = false,
                        errorMessage = null,
                        results = filteredResults,
                    )
                }
            }.onFailure { throwable ->
                mutableUiState.update { current ->
                    current.copy(
                        isLoading = false,
                        errorMessage = throwable.localizedMessage ?: "Failed to load local card index.",
                    )
                }
            }
        }
    }

    fun updateQuery(query: String) {
        mutableUiState.update { current ->
            current.copy(query = query, results = filterResults(query))
        }
    }

    fun toggleFavorite(card: Card) {
        val nextValue = !favoriteCardIds.contains(card.id)

        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val now = Instant.now().toString()
                val existing = progressDao.getByCardId(card.id)?.toUserCardProgress()
                val progress = existing?.copy(
                    isFavorite = nextValue,
                    updatedAt = now,
                ) ?: UserCardProgress(
                    cardId = card.id,
                    deckId = card.deckId,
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
                    favoriteCardIds.add(card.id)
                } else {
                    favoriteCardIds.remove(card.id)
                }

                allResults = allResults.map { result ->
                    if (result.card.id == card.id) {
                        result.copy(isFavorite = nextValue)
                    } else {
                        result
                    }
                }

                mutableUiState.update { current ->
                    current.copy(results = filterResults(current.query))
                }
            }.onFailure { throwable ->
                mutableUiState.update { current ->
                    current.copy(errorMessage = throwable.localizedMessage ?: "Failed to update favorite state.")
                }
            }
        }
    }

    companion object {
        fun factory(application: Application) = viewModelFactory {
            initializer {
                SearchViewModel(application = application)
            }
        }
    }

    private fun filterResults(query: String): List<CardSearchResult> {
        val normalizedQuery = query.trim().lowercase()

        return allResults
            .filter { result ->
                normalizedQuery.isEmpty() || searchableText(result).contains(normalizedQuery)
            }
            .sortedWith(compareBy<CardSearchResult> { it.deck.sortOrder }.thenBy { it.card.order })
            .take(80)
    }

    private fun searchableText(result: CardSearchResult): String {
        return listOfNotNull(
            result.deck.title,
            result.deck.category,
            result.card.front,
            result.card.back,
            result.card.hint,
            result.card.explanation,
            result.card.mnemonic,
            result.card.tags.joinToString(" "),
            result.card.examples.joinToString(" "),
        ).joinToString(" ").lowercase()
    }
}
