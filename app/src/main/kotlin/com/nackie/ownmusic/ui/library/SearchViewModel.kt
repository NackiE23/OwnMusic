package com.nackie.ownmusic.ui.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nackie.ownmusic.domain.LibrarySource
import com.nackie.ownmusic.domain.PlayerController
import com.nackie.ownmusic.domain.SearchResults
import com.nackie.ownmusic.domain.Track
import com.nackie.ownmusic.domain.search
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn

class SearchViewModel(
    source: LibrarySource,
    private val player: PlayerController,
) : ViewModel() {
    private val mutableQuery = MutableStateFlow("")
    val query: StateFlow<String> = mutableQuery.asStateFlow()

    /** Null until the first search is done. */
    val results: StateFlow<SearchResults?> =
        combine(source.library, mutableQuery) { library, query -> library.search(query) }
            .flowOn(Dispatchers.Default)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    fun setQuery(query: String) {
        mutableQuery.value = query
    }

    fun play(
        tracks: List<Track>,
        track: Track,
    ) {
        val index = tracks.indexOf(track)
        if (index >= 0) player.play(tracks, index)
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
