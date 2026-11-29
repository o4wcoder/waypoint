package com.fourthwardai.waypoint.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import com.fourthwardai.waypoint.domain.ThemePreference
import com.fourthwardai.waypoint.domain.UserPreferencesRepository
import java.io.IOException
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import timber.log.Timber

class DataStoreUserPreferencesRepository @Inject constructor(
    private val preferencesDataStore: DataStore<Preferences>,
) : UserPreferencesRepository {
    override fun observeThemePreference(): Flow<ThemePreference> = preferencesDataStore.data
        .catch { exception ->
            if (exception !is IOException) throw exception
            Timber.w(exception, "Reading preferences failed, using defaults")
            emit(emptyPreferences())
        }
        .map { preferences -> themePreferenceFromStoredValue(preferences[THEME_PREFERENCE_KEY]) }
        .distinctUntilChanged()

    override suspend fun setThemePreference(themePreference: ThemePreference) {
        preferencesDataStore.edit { preferences ->
            preferences[THEME_PREFERENCE_KEY] = themePreference.storedValue
        }
    }

    private companion object {
        val THEME_PREFERENCE_KEY = stringPreferencesKey("theme_preference")

        // Stored values are part of the on-disk format: never change them when renaming the enum.
        val ThemePreference.storedValue: String
            get() = when (this) {
                ThemePreference.System -> "system"
                ThemePreference.Light -> "light"
                ThemePreference.Dark -> "dark"
            }

        fun themePreferenceFromStoredValue(storedValue: String?): ThemePreference =
            ThemePreference.entries.find { it.storedValue == storedValue } ?: ThemePreference.System
    }
}
