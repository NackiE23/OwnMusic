package com.nackie.ownmusic.domain

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn

enum class PlaylistKind { FAVORITES, RECENT, MOST_PLAYED, OWN }

data class Playlist(
    /** Negative for the automatic ones. */
    val id: Long,
    val kind: PlaylistKind,
    /** Empty for the automatic ones: their names depend on the language. */
    val name: String,
    val tracks: List<Track>,
)

/** Playlists with the tracks that are on the phone now: first the automatic ones, then the user's. */
class PlaylistSource(
    source: LibrarySource,
    repository: PlaylistRepository,
    nowMs: () -> Long = System::currentTimeMillis,
) {
    val playlists: Flow<List<Playlist>> =
        combine(
            source.allTracks,
            source.library,
            repository.playlists,
            repository.favorites,
            repository.mostPlayed,
        ) { all, library, saved, favorites, mostPlayed ->
            buildPlaylists(all, library.tracks, saved, favorites, mostPlayed, nowMs() / 1000)
        }.flowOn(Dispatchers.Default)
}

/** What the user picked by hand may come from a hidden folder ([all]); the rest is from [visible] only. */
internal fun buildPlaylists(
    all: List<Track>,
    visible: List<Track>,
    saved: List<SavedPlaylist>,
    favorites: List<String>,
    mostPlayed: List<String>,
    nowSeconds: Long,
): List<Playlist> {
    val allByPath = all.associateBy { it.path }
    val visibleByPath = visible.associateBy { it.path }
    val recent =
        visible
            .filter { it.addedAtSeconds >= nowSeconds - RECENT_SECONDS }
            .sortedWith(compareByDescending<Track> { it.addedAtSeconds }.thenByDescending { it.id })

    fun automatic(
        kind: PlaylistKind,
        tracks: List<Track>,
    ) = Playlist(id = -1L - kind.ordinal, kind = kind, name = "", tracks = tracks)
    return listOf(
        automatic(PlaylistKind.FAVORITES, favorites.mapNotNull(allByPath::get)),
        automatic(PlaylistKind.RECENT, recent),
        automatic(PlaylistKind.MOST_PLAYED, mostPlayed.mapNotNull(visibleByPath::get).take(MOST_PLAYED_COUNT)),
    ) + saved.map { Playlist(it.id, PlaylistKind.OWN, it.name, it.paths.mapNotNull(allByPath::get)) }
}

private const val RECENT_SECONDS = 30L * 24 * 60 * 60
private const val MOST_PLAYED_COUNT = 50
