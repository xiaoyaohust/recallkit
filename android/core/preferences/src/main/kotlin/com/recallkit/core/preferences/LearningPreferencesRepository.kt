package com.recallkit.core.preferences

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.recallKitSettingsDataStore by preferencesDataStore(name = "recallkit_settings")

data class LearningPreferences(
    val reminderEnabled: Boolean = false,
    val reminderMinutesAfterMidnight: Int = 9 * 60,
    val dailyNewCardLimit: Int = 10,
    val dailyReviewCardLimit: Int = 20,
    val languageCode: String = "en",
) {
    val reminderHour: Int
        get() = reminderMinutesAfterMidnight / 60

    val reminderMinute: Int
        get() = reminderMinutesAfterMidnight % 60

    val reminderTimeText: String
        get() = "%02d:%02d".format(reminderHour, reminderMinute)
}

class LearningPreferencesRepository(
    private val context: Context,
) {
    val preferences: Flow<LearningPreferences> = context.recallKitSettingsDataStore.data
        .map { storedPreferences ->
            LearningPreferences(
                reminderEnabled = storedPreferences[ReminderEnabledKey] ?: false,
                reminderMinutesAfterMidnight = storedPreferences[ReminderMinutesKey] ?: 9 * 60,
                dailyNewCardLimit = storedPreferences[DailyNewCardLimitKey] ?: 10,
                dailyReviewCardLimit = storedPreferences[DailyReviewCardLimitKey] ?: 20,
                languageCode = storedPreferences[LanguageCodeKey] ?: "en",
            )
        }

    suspend fun setReminderEnabled(enabled: Boolean) {
        context.recallKitSettingsDataStore.edit { preferences ->
            preferences[ReminderEnabledKey] = enabled
        }
    }

    suspend fun setReminderMinutesAfterMidnight(minutesAfterMidnight: Int) {
        context.recallKitSettingsDataStore.edit { preferences ->
            preferences[ReminderMinutesKey] = minutesAfterMidnight.floorMod(24 * 60)
        }
    }

    suspend fun setDailyNewCardLimit(limit: Int) {
        context.recallKitSettingsDataStore.edit { preferences ->
            preferences[DailyNewCardLimitKey] = limit.coerceIn(1, 50)
        }
    }

    suspend fun setDailyReviewCardLimit(limit: Int) {
        context.recallKitSettingsDataStore.edit { preferences ->
            preferences[DailyReviewCardLimitKey] = limit.coerceIn(1, 200)
        }
    }

    suspend fun setLanguageCode(languageCode: String) {
        context.recallKitSettingsDataStore.edit { preferences ->
            preferences[LanguageCodeKey] = languageCode
        }
    }

    private fun Int.floorMod(modulus: Int): Int {
        return ((this % modulus) + modulus) % modulus
    }
}

private val ReminderEnabledKey = booleanPreferencesKey("daily_reminder_enabled")
private val ReminderMinutesKey = intPreferencesKey("daily_reminder_minutes_after_midnight")
private val DailyNewCardLimitKey = intPreferencesKey("daily_new_card_limit")
private val DailyReviewCardLimitKey = intPreferencesKey("daily_review_card_limit")
private val LanguageCodeKey = stringPreferencesKey("language_code")
