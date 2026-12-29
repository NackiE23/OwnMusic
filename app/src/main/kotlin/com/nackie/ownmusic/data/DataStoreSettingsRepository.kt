package com.nackie.ownmusic.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.nackie.ownmusic.domain.FolderRules
import com.nackie.ownmusic.domain.SettingsRepository
import com.nackie.ownmusic.domain.ThemeMode
import com.nackie.ownmusic.domain.TrackSort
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

    override val trackSort: Flow<TrackSort> =
        dataStore.data.map { preferences ->
            TrackSort.entries.find { it.name == preferences[TRACK_SORT] } ?: TrackSort.NEWEST
        }

    override val minDurationSeconds: Flow<Int> =
        dataStore.data.map { it[MIN_DURATION_SECONDS] ?: DEFAULT_MIN_DURATION_SECONDS }

    override val folderRules: Flow<FolderRules> = dataStore.data.map { it.folderRules() }

    override suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { it[THEME_MODE] = mode.name }
    }

    override suspend fun setPauseOnDisconnect(enabled: Boolean) {
        dataStore.edit { it[PAUSE_ON_DISCONNECT] = enabled }
    }

    override suspend fun setTrackSort(sort: TrackSort) {
        dataStore.edit { it[TRACK_SORT] = sort.name }
    }

    override suspend fun setMinDurationSeconds(seconds: Int) {
        dataStore.edit { it[MIN_DURATION_SECONDS] = seconds }
    }

    override suspend fun hideFolder(path: String) = editFolderRules { it.hide(path) }

    override suspend fun showFolder(path: String) = editFolderRules { it.show(path) }

    private suspend fun editFolderRules(change: (FolderRules) -> FolderRules) {
        dataStore.edit { preferences ->
            val rules = change(preferences.folderRules())
            preferences[HIDDEN_FOLDERS] = rules.hidden
            preferences[SHOWN_FOLDERS] = rules.shown
        }
    }

    private fun Preferences.folderRules() =
        FolderRules(hidden = this[HIDDEN_FOLDERS].orEmpty(), shown = this[SHOWN_FOLDERS].orEmpty())

    internal companion object {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        private val PAUSE_ON_DISCONNECT = booleanPreferencesKey("pause_on_disconnect")
        private val TRACK_SORT = stringPreferencesKey("track_sort")
        private val MIN_DURATION_SECONDS = intPreferencesKey("min_duration_seconds")
        private val HIDDEN_FOLDERS = stringSetPreferencesKey("hidden_folders")
        private val SHOWN_FOLDERS = stringSetPreferencesKey("shown_folders")
        private const val DEFAULT_MIN_DURATION_SECONDS = 30
    }
}
