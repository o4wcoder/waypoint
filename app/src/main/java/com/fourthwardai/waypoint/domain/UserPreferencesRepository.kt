package com.fourthwardai.waypoint.domain

import kotlinx.coroutines.flow.Flow

interface UserPreferencesRepository {
    fun observeThemePreference(): Flow<ThemePreference>

    suspend fun setThemePreference(themePreference: ThemePreference)
}
