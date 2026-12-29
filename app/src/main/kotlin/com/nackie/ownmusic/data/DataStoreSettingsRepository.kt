package com.nackie.ownmusic.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.nackie.ownmusic.domain.SettingsRepository
import com.nackie.ownmusic.domain.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class DataStoreSettingsRepository(
    private val dataStore: DataStore<Preferences>,
) : SettingsRepository {
    override val themeMode: Flow<ThemeMode> =
        dataStore.data.map { preferences ->
            // An unknown name (written by a newer version) falls back to the default.
            ThemeMode.entries.find { it.name == preferences[THEME_MODE] } ?: ThemeMode.SYSTEM
        }

    override val pauseOnDisconnect: Flow<Boolean> = dataStore.data.map { it[PAUSE_ON_DISCONNECT] ?: true }

    override suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { it[THEME_MODE] = mode.name }
    }

    override suspend fun setPauseOnDisconnect(enabled: Boolean) {
        dataStore.edit { it[PAUSE_ON_DISCONNECT] = enabled }
    }

    internal companion object {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        private val PAUSE_ON_DISCONNECT = booleanPreferencesKey("pause_on_disconnect")
    }
}
