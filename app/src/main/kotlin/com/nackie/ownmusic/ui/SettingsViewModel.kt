package com.nackie.ownmusic.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nackie.ownmusic.domain.SettingsRepository
import com.nackie.ownmusic.domain.ThemeMode
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val settings: SettingsRepository,
) : ViewModel() {
    val themeMode: StateFlow<ThemeMode> =
        settings.themeMode.stateIn(viewModelScope, SharingStarted.Eagerly, ThemeMode.SYSTEM)

    val pauseOnDisconnect: StateFlow<Boolean> =
        settings.pauseOnDisconnect.stateIn(viewModelScope, SharingStarted.Eagerly, true)

    /** Null until read, so that the screen does not show a wrong number first. */
    val minDurationSeconds: StateFlow<Int?> =
        settings.minDurationSeconds.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    fun setMinDurationSeconds(seconds: Int) {
        viewModelScope.launch { settings.setMinDurationSeconds(seconds) }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { settings.setThemeMode(mode) }
    }

    fun setPauseOnDisconnect(enabled: Boolean) {
        viewModelScope.launch { settings.setPauseOnDisconnect(enabled) }
    }
}
