package com.nackie.ownmusic.data

import com.nackie.ownmusic.domain.PlaylistRepository
import com.nackie.ownmusic.domain.SavedPlaylist
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class RoomPlaylistRepository(
    private val dao: PlaylistDao,
) : PlaylistRepository {
    override val playlists: Flow<List<SavedPlaylist>> =
        dao.playlists().map { playlists ->
            playlists.map { (playlist, tracks) ->
                SavedPlaylist(playlist.id, playlist.name, tracks.sortedBy { it.position }.map { it.path })
            }
        }

    override val favorites: Flow<List<String>> = dao.favorites()

    override val mostPlayed: Flow<List<String>> = dao.mostPlayed()

    override suspend fun create(
        name: String,
        paths: List<String>,
    ) = dao.create(name, paths)

    override suspend fun rename(
        id: Long,
        name: String,
    ) = dao.rename(id, name)

    override suspend fun delete(id: Long) = dao.delete(id)

    override suspend fun add(
        id: Long,
        paths: List<String>,
    ) = dao.addTracks(id, paths)

    override suspend fun remove(
        id: Long,
        path: String,
    ) = dao.removeTrack(id, path)

    override suspend fun setFavorite(
        path: String,
        favorite: Boolean,
    ) = if (favorite) {
        dao.insertFavorite(FavoriteEntity(path, System.currentTimeMillis()))
    } else {
        dao.deleteFavorite(path)
    }

    override suspend fun countPlay(path: String) = dao.countPlay(path, System.currentTimeMillis())

    override suspend fun forget(path: String) = dao.forget(path)
}
