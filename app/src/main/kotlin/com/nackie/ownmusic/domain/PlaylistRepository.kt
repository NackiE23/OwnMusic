package com.nackie.ownmusic.domain

import kotlinx.coroutines.flow.Flow

/** A playlist as it is kept: [paths] of files, some of which may be gone from the phone. */
data class SavedPlaylist(
    val id: Long,
    val name: String,
    val paths: List<String>,
)

interface PlaylistRepository {
    /** Oldest first. */
    val playlists: Flow<List<SavedPlaylist>>

    /** Paths, the latest addition first. */
    val favorites: Flow<List<String>>

    /** Paths, the most played first. */
    val mostPlayed: Flow<List<String>>

    suspend fun create(
        name: String,
        paths: List<String>,
    )

    suspend fun rename(
        id: Long,
        name: String,
    )

    suspend fun delete(id: Long)

    /** Leaves out files that are already there. */
    suspend fun add(
        id: Long,
        paths: List<String>,
    )

    suspend fun remove(
        id: Long,
        path: String,
    )

    suspend fun setFavorite(
        path: String,
        favorite: Boolean,
    )

    suspend fun countPlay(path: String)

    /** Clears everything about a deleted file. */
    suspend fun forget(path: String)
}
