package com.fourthwardai.waypoint.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import app.cash.turbine.test
import assertk.assertThat
import assertk.assertions.isEqualTo
import com.fourthwardai.waypoint.domain.ThemePreference
import java.io.File
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class DataStoreUserPreferencesRepositoryTest {
    @get:Rule
    val temporaryFolder = TemporaryFolder()

    private fun TestScope.newDataStore(file: File = temporaryFolder.newFile("user_preferences.preferences_pb")) =
        PreferenceDataStoreFactory.create(scope = backgroundScope, produceFile = { file })

    @Test
    fun `theme preference defaults to system`() = runTest {
        val repository = DataStoreUserPreferencesRepository(newDataStore())

        assertThat(repository.observeThemePreference().first()).isEqualTo(ThemePreference.System)
    }

    @Test
    fun `saved theme preference is emitted to observers`() = runTest {
        val repository = DataStoreUserPreferencesRepository(newDataStore())

        repository.observeThemePreference().test {
            assertThat(awaitItem()).isEqualTo(ThemePreference.System)
            repository.setThemePreference(ThemePreference.Dark)
            assertThat(awaitItem()).isEqualTo(ThemePreference.Dark)
        }
    }

    @Test
    fun `unknown stored value falls back to system`() = runTest {
        val dataStore = newDataStore()
        dataStore.edit { it[stringPreferencesKey("theme_preference")] = "sepia" }

        val repository = DataStoreUserPreferencesRepository(dataStore)

        assertThat(repository.observeThemePreference().first()).isEqualTo(ThemePreference.System)
    }

    @Test
    fun `theme preference is stored under stable values`() = runTest {
        val dataStore = newDataStore()
        val repository = DataStoreUserPreferencesRepository(dataStore)

        repository.setThemePreference(ThemePreference.Light)

        assertThat(dataStore.data.first()[stringPreferencesKey("theme_preference")]).isEqualTo("light")
    }
}
