package com.nackie.ownmusic.domain

import kotlinx.coroutines.flow.Flow

interface SettingsRepository {
    val themeMode: Flow<ThemeMode>

    /** Pause when wired or Bluetooth headphones disconnect. */
    val pauseOnDisconnect: Flow<Boolean>

    suspend fun setThemeMode(mode: ThemeMode)

    suspend fun setPauseOnDisconnect(enabled: Boolean)
}
