package com.nackie.ownmusic.ui.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nackie.ownmusic.domain.MusicRepository
import com.nackie.ownmusic.domain.PlayerController
import com.nackie.ownmusic.domain.Track
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

sealed interface LibraryState {
    data object Loading : LibraryState

    data object NeedsPermission : LibraryState

    data class Ready(
        val tracks: List<Track>,
    ) : LibraryState
}

class LibraryViewModel(
    repository: MusicRepository,
    private val player: PlayerController,
) : ViewModel() {
    /** Null until the screen has checked the permission. */
    private val permissionGranted = MutableStateFlow<Boolean?>(null)

    @OptIn(ExperimentalCoroutinesApi::class)
    val state: StateFlow<LibraryState> =
        permissionGranted
            .flatMapLatest { granted ->
                when (granted) {
                    null -> flowOf(LibraryState.Loading)
                    false -> flowOf(LibraryState.NeedsPermission)
                    true -> repository.tracks.map(LibraryState::Ready)
                }
            }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), LibraryState.Loading)

    fun onPermissionChecked(granted: Boolean) {
        permissionGranted.value = granted
    }

    fun play(track: Track) {
        val tracks = (state.value as? LibraryState.Ready)?.tracks ?: return
        val index = tracks.indexOf(track)
        if (index >= 0) player.play(tracks, index)
    }

    fun shuffleAll() {
        val tracks = (state.value as? LibraryState.Ready)?.tracks ?: return
        player.playShuffled(tracks)
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
