package com.recallkit.feature.settings

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.recallkit.core.content.ImportedDeckStore
import com.recallkit.core.database.RecallKitDatabase
import com.recallkit.core.database.model.toStudySession
import com.recallkit.core.database.model.toUserCardProgress
import com.recallkit.core.model.AppLanguage
import com.recallkit.core.model.LearningDataBackup
import com.recallkit.core.model.localizedText
import com.recallkit.core.preferences.LearningPreferencesRepository
import java.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

data class SettingsUiState(
    val isLoading: Boolean = true,
    val reminderEnabled: Boolean = false,
    val reminderMinutesAfterMidnight: Int = 9 * 60,
    val dailyNewCardLimit: Int = 10,
    val dailyReviewCardLimit: Int = 20,
    val language: AppLanguage = AppLanguage.ENGLISH,
    val statusMessage: String? = null,
) {
    val reminderHour: Int
        get() = reminderMinutesAfterMidnight / 60

    val reminderMinute: Int
        get() = reminderMinutesAfterMidnight % 60

    val reminderTimeText: String
        get() = "%02d:%02d".format(reminderHour, reminderMinute)
}

class SettingsViewModel(
    private val application: Application,
) : AndroidViewModel(application) {
    private val database = RecallKitDatabase.getInstance(application)
    private val preferencesRepository = LearningPreferencesRepository(application)
    private val json = Json {
        prettyPrint = true
        encodeDefaults = true
    }
    private val mutableUiState = MutableStateFlow(SettingsUiState())

    val uiState: StateFlow<SettingsUiState> = mutableUiState.asStateFlow()

    init {
        viewModelScope.launch {
            preferencesRepository.preferences
                .collect { preferences ->
                    SettingsUiState(
                        isLoading = false,
                        reminderEnabled = preferences.reminderEnabled,
                        reminderMinutesAfterMidnight = preferences.reminderMinutesAfterMidnight,
                        dailyNewCardLimit = preferences.dailyNewCardLimit,
                        dailyReviewCardLimit = preferences.dailyReviewCardLimit,
                        language = AppLanguage.fromCode(preferences.languageCode),
                        statusMessage = mutableUiState.value.statusMessage,
                    )
                        .also { settings ->
                            mutableUiState.value = settings
                            syncReminder(settings)
                        }
                }
        }
    }

    fun setReminderEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setReminderEnabled(enabled)
            mutableUiState.update { current ->
                current.copy(
                    statusMessage = if (enabled) {
                        localizedText(current.language, "Daily reminder enabled.", "每日提醒已开启。")
                    } else {
                        localizedText(current.language, "Daily reminder disabled.", "每日提醒已关闭。")
                    }
                )
            }
        }
    }

    fun shiftReminderMinutes(deltaMinutes: Int) {
        val nextValue = (mutableUiState.value.reminderMinutesAfterMidnight + deltaMinutes)
            .floorMod(24 * 60)

        viewModelScope.launch {
            preferencesRepository.setReminderMinutesAfterMidnight(nextValue)
            mutableUiState.update { current ->
                current.copy(
                    statusMessage = localizedText(
                        current.language,
                        "Reminder time updated to ${current.copy(reminderMinutesAfterMidnight = nextValue).reminderTimeText}.",
                        "提醒时间已更新为 ${current.copy(reminderMinutesAfterMidnight = nextValue).reminderTimeText}。"
                    )
                )
            }
        }
    }

    fun setDailyNewCardLimit(limit: Int) {
        viewModelScope.launch {
            preferencesRepository.setDailyNewCardLimit(limit)
            mutableUiState.update { current ->
                current.copy(statusMessage = localizedText(current.language, "Daily new-card goal updated.", "每日新卡目标已更新。"))
            }
        }
    }

    fun setDailyReviewCardLimit(limit: Int) {
        viewModelScope.launch {
            preferencesRepository.setDailyReviewCardLimit(limit)
            mutableUiState.update { current ->
                current.copy(statusMessage = localizedText(current.language, "Daily review limit updated.", "每日复习上限已更新。"))
            }
        }
    }

    fun setLanguage(
        language: AppLanguage,
        onLanguageChanged: () -> Unit,
    ) {
        viewModelScope.launch {
            preferencesRepository.setLanguageCode(language.code)
            onLanguageChanged()
            mutableUiState.update { current ->
                current.copy(
                    language = language,
                    statusMessage = localizedText(language, "Language updated.", "界面语言已更新。")
                )
            }
        }
    }

    fun importDeckPackage(
        uriString: String,
        onImportedComplete: () -> Unit,
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val uri = Uri.parse(uriString)
                val rawJson = application.contentResolver.openInputStream(uri)
                    ?.bufferedReader()
                    ?.use { it.readText() }
                    ?: error("Could not read the selected deck package.")
                ImportedDeckStore.importAnyPackage(
                    context = application,
                    rawContent = rawJson,
                    sourceName = sourceName(uri),
                    languageCode = mutableUiState.value.language.code,
                    json = json,
                )
            }.onSuccess { importedDeck ->
                withContext(Dispatchers.Main) {
                    onImportedComplete()
                    mutableUiState.update { current ->
                        current.copy(statusMessage = localizedText(current.language, "Imported deck: ${importedDeck.deck.title}.", "已导入题库：${importedDeck.deck.title}。"))
                    }
                }
            }.onFailure { throwable ->
                mutableUiState.update { current ->
                    current.copy(statusMessage = throwable.localizedMessage ?: localizedText(current.language, "Deck import failed.", "题库导入失败。"))
                }
            }
        }
    }

    fun exportProgressBackup(uriString: String) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val backup = LearningDataBackup(
                    version = 1,
                    exportedAt = Instant.now().toString(),
                    progress = database.cardProgressDao().getAll().map { it.toUserCardProgress() },
                    sessions = database.studySessionDao().getAll().map { it.toStudySession() },
                )
                val rawJson = json.encodeToString(backup)
                val uri = Uri.parse(uriString)
                application.contentResolver.openOutputStream(uri)?.use { outputStream ->
                    outputStream.write(rawJson.toByteArray(Charsets.UTF_8))
                } ?: error("Could not write the selected backup file.")
            }.onSuccess {
                mutableUiState.update { current ->
                    current.copy(statusMessage = localizedText(current.language, "Progress backup exported.", "学习进度备份已导出。"))
                }
            }.onFailure { throwable ->
                mutableUiState.update { current ->
                    current.copy(statusMessage = throwable.localizedMessage ?: localizedText(current.language, "Progress export failed.", "学习进度导出失败。"))
                }
            }
        }
    }

    fun resetLocalProgress(onResetComplete: () -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                database.cardProgressDao().deleteAll()
                database.studySessionDao().deleteAll()
            }.onSuccess {
                withContext(Dispatchers.Main) {
                    onResetComplete()
                    mutableUiState.update { current ->
                        current.copy(statusMessage = localizedText(current.language, "Local progress has been reset.", "本地进度已重置。"))
                    }
                }
            }.onFailure { throwable ->
                mutableUiState.update { current ->
                    current.copy(statusMessage = throwable.localizedMessage ?: localizedText(current.language, "Reset failed.", "重置失败。"))
                }
            }
        }
    }

    fun showPermissionDeniedMessage() {
        mutableUiState.update { current ->
            current.copy(statusMessage = localizedText(current.language, "Notification permission was not granted.", "通知权限未授权。"))
        }
    }

    companion object {
        fun factory(application: Application) = viewModelFactory {
            initializer {
                SettingsViewModel(application = application)
            }
        }
    }

    private fun syncReminder(settings: SettingsUiState) {
        if (settings.reminderEnabled) {
            ReminderScheduler.scheduleDailyReminder(
                context = application,
                hour = settings.reminderHour,
                minute = settings.reminderMinute,
                language = settings.language,
            )
        } else {
            ReminderScheduler.cancelDailyReminder(application)
        }
    }

    private fun Int.floorMod(modulus: Int): Int {
        return ((this % modulus) + modulus) % modulus
    }

    private fun sourceName(uri: Uri): String {
        return uri.lastPathSegment
            ?.substringAfterLast('/')
            ?.substringBeforeLast('.', missingDelimiterValue = uri.lastPathSegment ?: "Imported deck")
            ?.takeIf { it.isNotBlank() }
            ?: "Imported deck"
    }
}
