package com.nackie.ownmusic.ui.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nackie.ownmusic.domain.Library
import com.nackie.ownmusic.domain.LibrarySource
import com.nackie.ownmusic.domain.MusicRepository
import com.nackie.ownmusic.domain.PlayerController
import com.nackie.ownmusic.domain.SettingsRepository
import com.nackie.ownmusic.domain.Track
import com.nackie.ownmusic.domain.TrackSort
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface LibraryState {
    data object Loading : LibraryState

    data object NeedsPermission : LibraryState

    data class Ready(
        val library: Library,
    ) : LibraryState
}

class LibraryViewModel(
    source: LibrarySource,
    private val music: MusicRepository,
    private val settings: SettingsRepository,
    private val player: PlayerController,
) : ViewModel() {
    /** Null until the screen has checked the permission. */
    private val permissionGranted = MutableStateFlow<Boolean?>(null)

    /** For the library tabs, which ask for the permission first. */
    @OptIn(ExperimentalCoroutinesApi::class)
    val state: StateFlow<LibraryState> =
        permissionGranted
            .flatMapLatest { granted ->
                when (granted) {
                    null -> flowOf(LibraryState.Loading)
                    false -> flowOf(LibraryState.NeedsPermission)
                    true -> source.library.map(LibraryState::Ready)
                }
            }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), LibraryState.Loading)

    /** For the screens behind the tabs; null while loading. */
    val library: StateFlow<Library?> =
        source.library.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    fun onPermissionChecked(granted: Boolean) {
        // Another screen may have read the files before the permission was there.
        if (granted && permissionGranted.value == false) music.refresh()
        permissionGranted.value = granted
    }

    /** Plays [tracks] starting from [track]. */
    fun play(
        tracks: List<Track>,
        track: Track,
    ) {
        val index = tracks.indexOf(track)
        if (index >= 0) player.play(tracks, index)
    }

    fun shuffle(tracks: List<Track>) = player.playShuffled(tracks)

    fun setSort(sort: TrackSort) {
        viewModelScope.launch { settings.setTrackSort(sort) }
    }

    fun hideFolder(path: String) {
        viewModelScope.launch { settings.hideFolder(path) }
    }

    fun showFolder(path: String) {
        viewModelScope.launch { settings.showFolder(path) }
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
