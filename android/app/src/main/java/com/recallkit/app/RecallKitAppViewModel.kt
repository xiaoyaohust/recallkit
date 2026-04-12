package com.recallkit.app

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.recallkit.core.content.ContentVersionStore
import com.recallkit.core.content.DeckContentLoader
import com.recallkit.core.content.ImportedDeckStore
import com.recallkit.core.content.ManualCardDraft
import com.recallkit.core.content.ManualDeckDraft
import com.recallkit.core.database.RecallKitDatabase
import com.recallkit.core.database.model.toUserCardProgress
import com.recallkit.core.model.AppLanguage
import com.recallkit.core.model.DeckLibraryBuilder
import com.recallkit.core.model.DeckSummary
import com.recallkit.core.model.HomeDashboard
import com.recallkit.core.model.localizedText
import com.recallkit.core.preferences.LearningPreferencesRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json

data class RecallKitAppUiState(
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val statusMessage: String? = null,
    val deckSummaries: List<DeckSummary> = emptyList(),
    val homeDashboard: HomeDashboard = HomeDashboard.Empty,
    val language: AppLanguage = AppLanguage.ENGLISH,
)

class RecallKitAppViewModel(
    application: Application,
) : AndroidViewModel(application) {
    private val loader = DeckContentLoader(application)
    private val contentVersionStore = ContentVersionStore(application)
    private val progressDao = RecallKitDatabase.getInstance(application).cardProgressDao()
    private val preferencesRepository = LearningPreferencesRepository(application)
    private val json = Json {
        prettyPrint = true
        encodeDefaults = true
    }
    private val mutableUiState = MutableStateFlow(RecallKitAppUiState())

    val uiState: StateFlow<RecallKitAppUiState> = mutableUiState.asStateFlow()

    init {
        observePreferences()
        loadLibrary()
    }

    fun loadLibrary() {
        mutableUiState.update { current ->
            current.copy(isLoading = true, errorMessage = null)
        }

        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val loadedDecks = loader.loadLibrary()
                val contentStates = contentVersionStore.statesFor(loadedDecks)
                val progress = loadedDecks.flatMap { loadedDeck ->
                    progressDao.getByDeck(loadedDeck.deck.id).map { it.toUserCardProgress() }
                }
                val summaries = DeckLibraryBuilder.makeSummaries(
                    loadedDecks = loadedDecks,
                    progress = progress,
                    contentStates = contentStates,
                )
                val preferences = preferencesRepository.preferences.first()
                val dashboard = DeckLibraryBuilder.makeHomeDashboard(
                    summaries = summaries,
                    dailyNewCardLimit = preferences.dailyNewCardLimit,
                )
                contentVersionStore.markSeen(loadedDecks)
                Triple(summaries, dashboard, AppLanguage.fromCode(preferences.languageCode))
            }.onSuccess { (summaries, dashboard, language) ->
                val currentStatusMessage = mutableUiState.value.statusMessage
                mutableUiState.update {
                    RecallKitAppUiState(
                        isLoading = false,
                        errorMessage = null,
                        statusMessage = currentStatusMessage,
                        deckSummaries = summaries,
                        homeDashboard = dashboard,
                        language = language,
                    )
                }
            }.onFailure { throwable ->
                mutableUiState.update { current ->
                    RecallKitAppUiState(
                        isLoading = false,
                        errorMessage = throwable.localizedMessage ?: localizedText(current.language, "Unknown loading error", "未知加载错误"),
                        statusMessage = current.statusMessage,
                        language = current.language,
                    )
                }
            }
        }
    }

    fun importDeckPackage(uriString: String) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val uri = Uri.parse(uriString)
                val rawJson = getApplication<Application>().contentResolver.openInputStream(uri)
                    ?.bufferedReader()
                    ?.use { it.readText() }
                    ?: error(localizedText(mutableUiState.value.language, "Could not read the selected deck package.", "无法读取所选题库包。"))

                ImportedDeckStore.importAnyPackage(
                    context = getApplication(),
                    rawContent = rawJson,
                    sourceName = sourceName(uri),
                    languageCode = mutableUiState.value.language.code,
                    json = json,
                )
            }.onSuccess { importedDeck ->
                mutableUiState.update { current ->
                    current.copy(
                        statusMessage = localizedText(
                            current.language,
                            "Imported deck: ${importedDeck.deck.title}.",
                            "已导入题库：${importedDeck.deck.title}。"
                        )
                    )
                }
                loadLibrary()
            }.onFailure { throwable ->
                mutableUiState.update { current ->
                    current.copy(
                        statusMessage = throwable.localizedMessage
                            ?: localizedText(current.language, "Deck import failed.", "题库导入失败。")
                    )
                }
            }
        }
    }

    fun importBulkText(
        rawText: String,
        sourceName: String = "Pasted cards",
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                ImportedDeckStore.importBulkText(
                    context = getApplication(),
                    rawText = rawText,
                    sourceName = sourceName,
                    languageCode = mutableUiState.value.language.code,
                    json = json,
                )
            }.onSuccess { importedDeck ->
                mutableUiState.update { current ->
                    current.copy(
                        statusMessage = localizedText(
                            current.language,
                            "Imported deck: ${importedDeck.deck.title}.",
                            "已导入题库：${importedDeck.deck.title}。"
                        )
                    )
                }
                loadLibrary()
            }.onFailure { throwable ->
                mutableUiState.update { current ->
                    current.copy(
                        statusMessage = throwable.localizedMessage
                            ?: localizedText(current.language, "Text import failed.", "文本导入失败。")
                    )
                }
            }
        }
    }

    fun createManualDeck(
        title: String,
        description: String,
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val language = mutableUiState.value.language
                ImportedDeckStore.createManualDeck(
                    context = getApplication(),
                    draft = ManualDeckDraft(
                        title = title,
                        description = description,
                        languageCode = language.code,
                    ),
                    json = json,
                )
            }.onSuccess { deck ->
                mutableUiState.update { current ->
                    current.copy(
                        statusMessage = localizedText(
                            current.language,
                            "Created deck: ${deck.deck.title}. Open it to add cards.",
                            "已创建题库：${deck.deck.title}。打开它即可添加卡片。"
                        )
                    )
                }
                loadLibrary()
            }.onFailure { throwable ->
                mutableUiState.update { current ->
                    current.copy(
                        statusMessage = throwable.localizedMessage
                            ?: localizedText(current.language, "Could not create deck.", "无法创建题库。")
                    )
                }
            }
        }
    }

    fun addManualCard(
        deckId: String,
        front: String,
        back: String,
        hint: String,
        explanation: String,
        tagsText: String,
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                ImportedDeckStore.addManualCard(
                    context = getApplication(),
                    deckId = deckId,
                    draft = ManualCardDraft(
                        front = front,
                        back = back,
                        hint = hint,
                        explanation = explanation,
                        tags = parseTags(tagsText),
                    ),
                    json = json,
                )
            }.onSuccess { deck ->
                mutableUiState.update { current ->
                    current.copy(
                        statusMessage = localizedText(
                            current.language,
                            "Added a card to ${deck.deck.title}.",
                            "已向 ${deck.deck.title} 添加 1 张卡片。"
                        )
                    )
                }
                loadLibrary()
            }.onFailure { throwable ->
                mutableUiState.update { current ->
                    current.copy(
                        statusMessage = throwable.localizedMessage
                            ?: localizedText(current.language, "Could not add card.", "无法添加卡片。")
                    )
                }
            }
        }
    }

    private fun observePreferences() {
        viewModelScope.launch {
            preferencesRepository.preferences.collect { preferences ->
                mutableUiState.update { current ->
                    current.copy(language = AppLanguage.fromCode(preferences.languageCode))
                }
            }
        }
    }

    private fun parseTags(tagsText: String): List<String> {
        return tagsText
            .split(",", "，", ";", "；", " ")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
    }

    private fun sourceName(uri: Uri): String {
        return uri.lastPathSegment
            ?.substringAfterLast('/')
            ?.substringBeforeLast('.', missingDelimiterValue = uri.lastPathSegment ?: "Imported deck")
            ?.takeIf { it.isNotBlank() }
            ?: "Imported deck"
    }
}
