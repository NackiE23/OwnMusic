package com.nackie.ownmusic.domain

import kotlinx.coroutines.flow.Flow

interface SettingsRepository {
    val themeMode: Flow<ThemeMode>

    /** Pause when wired or Bluetooth headphones disconnect. */
    val pauseOnDisconnect: Flow<Boolean>

    val trackSort: Flow<TrackSort>

    /** Shorter files stay out of the library; 0 shows everything. */
    val minDurationSeconds: Flow<Int>
    val folderRules: Flow<FolderRules>

    suspend fun setThemeMode(mode: ThemeMode)

    suspend fun setPauseOnDisconnect(enabled: Boolean)

    suspend fun setTrackSort(sort: TrackSort)

    suspend fun setMinDurationSeconds(seconds: Int)

    suspend fun hideFolder(path: String)

    suspend fun showFolder(path: String)
}
