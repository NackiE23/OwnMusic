package com.nackie.ownmusic.ui.trackmenu

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nackie.ownmusic.domain.LibrarySource
import com.nackie.ownmusic.domain.PlayerController
import com.nackie.ownmusic.domain.Playlist
import com.nackie.ownmusic.domain.PlaylistKind
import com.nackie.ownmusic.domain.PlaylistRepository
import com.nackie.ownmusic.domain.PlaylistSource
import com.nackie.ownmusic.domain.Track
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class TrackMenuState(
    val favorites: Set<String> = emptySet(),
    val playlists: List<Playlist> = emptyList(),
    /** What the album and artist screens can show; a track from a hidden folder may lack both. */
    val albumIds: Set<Long> = emptySet(),
    val artists: Set<String?> = emptySet(),
)

class TrackMenuViewModel(
    source: PlaylistSource,
    library: LibrarySource,
    private val repository: PlaylistRepository,
    private val player: PlayerController,
) : ViewModel() {
    val state: StateFlow<TrackMenuState> =
        combine(source.playlists, library.library, repository.favorites) { playlists, visible, favorites ->
            TrackMenuState(
                favorites = favorites.toSet(),
                playlists = playlists.filter { it.kind == PlaylistKind.OWN },
                albumIds = visible.albums.mapTo(mutableSetOf()) { it.id },
                artists = visible.artists.mapTo(mutableSetOf()) { it.name },
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), TrackMenuState())

    fun playNext(track: Track) = player.playNext(listOf(track))

    fun addToQueue(track: Track) = player.addToQueue(listOf(track))

    fun setFavorite(
        track: Track,
        favorite: Boolean,
    ) {
        viewModelScope.launch { repository.setFavorite(track.path, favorite) }
    }

    fun addToPlaylist(
        id: Long,
        tracks: List<Track>,
    ) {
        viewModelScope.launch { repository.add(id, tracks.map { it.path }) }
    }

    fun createPlaylist(
        name: String,
        tracks: List<Track>,
    ) {
        viewModelScope.launch { repository.create(name.trim(), tracks.map { it.path }) }
    }

    fun removeFromPlaylist(
        id: Long,
        track: Track,
    ) {
        viewModelScope.launch { repository.remove(id, track.path) }
    }

    /** The library notices by itself that the file is gone. */
    fun onDeleted(track: Track) {
        player.removeTrack(track.id)
        viewModelScope.launch { repository.forget(track.path) }
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
