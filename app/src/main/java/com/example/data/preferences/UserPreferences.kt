package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AppPreferences
import com.example.data.model.ReviewDirection
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.userPreferencesStore: DataStore<Preferences> by preferencesDataStore(
    name = "organic_user_prefs"
)

class UserPreferences(private val context: Context) {
    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DAILY_NEW_GOAL = intPreferencesKey("daily_new_goal")
        val DEFAULT_DIRECTION = stringPreferencesKey("default_direction")
        val SEED_VERSION = intPreferencesKey("seed_version")
        val STREAK_DAYS = intPreferencesKey("streak_days")
        val LAST_STUDY_DATE = stringPreferencesKey("last_study_date")
    }

    val preferencesFlow: Flow<AppPreferences> = context.userPreferencesStore.data.map { prefs ->
        AppPreferences(
            themeModeName = prefs[Keys.THEME_MODE] ?: "SYSTEM",
            dailyNewGoal = prefs[Keys.DAILY_NEW_GOAL] ?: 15,
            defaultDirectionName = prefs[Keys.DEFAULT_DIRECTION]
                ?: ReviewDirection.NAME_TO_FORMULA.name,
            seedVersion = prefs[Keys.SEED_VERSION] ?: 0,
            streakDays = prefs[Keys.STREAK_DAYS] ?: 0,
            lastStudyDate = prefs[Keys.LAST_STUDY_DATE] ?: "",
        )
    }

    suspend fun setThemeMode(modeName: String) {
        context.userPreferencesStore.edit { it[Keys.THEME_MODE] = modeName }
    }

    suspend fun setDailyNewGoal(goal: Int) {
        context.userPreferencesStore.edit { it[Keys.DAILY_NEW_GOAL] = goal.coerceIn(5, 50) }
    }

    suspend fun setDefaultDirection(directionName: String) {
        context.userPreferencesStore.edit { it[Keys.DEFAULT_DIRECTION] = directionName }
    }

    suspend fun setSeedVersion(version: Int) {
        context.userPreferencesStore.edit { it[Keys.SEED_VERSION] = version }
    }

    suspend fun updateStreak(todayKey: String, yesterdayKey: String) {
        context.userPreferencesStore.edit { prefs ->
            val last = prefs[Keys.LAST_STUDY_DATE] ?: ""
            val currentStreak = prefs[Keys.STREAK_DAYS] ?: 0
            if (last == todayKey) {
                return@edit
            }
            val nextStreak = if (last == yesterdayKey) currentStreak + 1 else 1
            prefs[Keys.STREAK_DAYS] = nextStreak
            prefs[Keys.LAST_STUDY_DATE] = todayKey
        }
    }

    suspend fun resetStudyStats() {
        context.userPreferencesStore.edit { prefs ->
            prefs[Keys.STREAK_DAYS] = 0
            prefs[Keys.LAST_STUDY_DATE] = ""
        }
    }
}
