package com.nackie.ownmusic.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import com.nackie.ownmusic.domain.ThemeMode
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class DataStoreSettingsRepositoryTest {
    @get:Rule
    val folder = TemporaryFolder()

    private fun TestScope.dataStore() =
        PreferenceDataStoreFactory.create(scope = backgroundScope) {
            File(folder.root, "settings.preferences_pb")
        }

    @Test
    fun followsTheSystemThemeByDefault() =
        runTest {
            assertEquals(ThemeMode.SYSTEM, DataStoreSettingsRepository(dataStore()).themeMode.first())
        }

    @Test
    fun keepsTheChosenTheme() =
        runTest {
            val repository = DataStoreSettingsRepository(dataStore())

            repository.setThemeMode(ThemeMode.DARK)

            assertEquals(ThemeMode.DARK, repository.themeMode.first())
        }

    @Test
    fun ignoresAnUnknownTheme() =
        runTest {
            val dataStore = dataStore()
            dataStore.edit { it[DataStoreSettingsRepository.THEME_MODE] = "SEPIA" }

            assertEquals(ThemeMode.SYSTEM, DataStoreSettingsRepository(dataStore).themeMode.first())
        }
}
