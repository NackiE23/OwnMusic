package com.nackie.ownmusic.ui.playlists

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nackie.ownmusic.domain.PlayerController
import com.nackie.ownmusic.domain.Playlist
import com.nackie.ownmusic.domain.PlaylistRepository
import com.nackie.ownmusic.domain.PlaylistSource
import com.nackie.ownmusic.domain.Track
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class PlaylistsViewModel(
    source: PlaylistSource,
    private val repository: PlaylistRepository,
    private val player: PlayerController,
) : ViewModel() {
    /** Null while loading. */
    val playlists: StateFlow<List<Playlist>?> =
        source.playlists.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    fun play(
        tracks: List<Track>,
        track: Track,
    ) {
        val index = tracks.indexOf(track)
        if (index >= 0) player.play(tracks, index)
    }

    fun shuffle(tracks: List<Track>) = player.playShuffled(tracks)

    fun create(name: String) {
        viewModelScope.launch { repository.create(name.trim(), emptyList()) }
    }

    fun rename(
        id: Long,
        name: String,
    ) {
        viewModelScope.launch { repository.rename(id, name.trim()) }
    }

    fun delete(id: Long) {
        viewModelScope.launch { repository.delete(id) }
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
