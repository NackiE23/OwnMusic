package com.nackie.ownmusic.data

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Relation
import androidx.room.RoomDatabase
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "playlist")
data class PlaylistEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
)

@Entity(
    tableName = "playlist_track",
    primaryKeys = ["playlist_id", "path"],
    foreignKeys = [
        ForeignKey(
            entity = PlaylistEntity::class,
            parentColumns = ["id"],
            childColumns = ["playlist_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
data class PlaylistTrackEntity(
    @ColumnInfo(name = "playlist_id") val playlistId: Long,
    val path: String,
    val position: Int,
)

@Entity(tableName = "favorite")
data class FavoriteEntity(
    @PrimaryKey val path: String,
    @ColumnInfo(name = "added_at") val addedAt: Long,
)

@Entity(tableName = "play_count")
data class PlayCountEntity(
    @PrimaryKey val path: String,
    val count: Int,
    @ColumnInfo(name = "last_played_at") val lastPlayedAt: Long,
)

data class PlaylistWithTracks(
    @Embedded val playlist: PlaylistEntity,
    @Relation(parentColumn = "id", entityColumn = "playlist_id") val tracks: List<PlaylistTrackEntity>,
)

@Dao
interface PlaylistDao {
    @Transaction
    @Query("SELECT * FROM playlist ORDER BY id")
    fun playlists(): Flow<List<PlaylistWithTracks>>

    @Query("SELECT path FROM favorite ORDER BY added_at DESC")
    fun favorites(): Flow<List<String>>

    @Query("SELECT path FROM play_count ORDER BY count DESC, last_played_at DESC")
    fun mostPlayed(): Flow<List<String>>

    @Insert
    suspend fun insert(playlist: PlaylistEntity): Long

    @Query("UPDATE playlist SET name = :name WHERE id = :id")
    suspend fun rename(
        id: Long,
        name: String,
    )

    @Query("DELETE FROM playlist WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("SELECT COALESCE(MAX(position), -1) + 1 FROM playlist_track WHERE playlist_id = :id")
    suspend fun nextPosition(id: Long): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertTracks(tracks: List<PlaylistTrackEntity>)

    @Query("DELETE FROM playlist_track WHERE playlist_id = :id AND path = :path")
    suspend fun removeTrack(
        id: Long,
        path: String,
    )

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertFavorite(favorite: FavoriteEntity)

    @Query("DELETE FROM favorite WHERE path = :path")
    suspend fun deleteFavorite(path: String)

    @Query("DELETE FROM playlist_track WHERE path = :path")
    suspend fun removeTrackEverywhere(path: String)

    @Query("DELETE FROM play_count WHERE path = :path")
    suspend fun deletePlayCount(path: String)

    @Transaction
    suspend fun forget(path: String) {
        removeTrackEverywhere(path)
        deleteFavorite(path)
        deletePlayCount(path)
    }

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertPlayCount(playCount: PlayCountEntity)

    @Query("UPDATE play_count SET count = count + 1, last_played_at = :now WHERE path = :path")
    suspend fun increasePlayCount(
        path: String,
        now: Long,
    )

    @Transaction
    suspend fun create(
        name: String,
        paths: List<String>,
    ) = addTracks(insert(PlaylistEntity(name = name)), paths)

    @Transaction
    suspend fun addTracks(
        id: Long,
        paths: List<String>,
    ) {
        val start = nextPosition(id)
        insertTracks(paths.mapIndexed { i, path -> PlaylistTrackEntity(id, path, start + i) })
    }

    @Transaction
    suspend fun countPlay(
        path: String,
        now: Long,
    ) {
        insertPlayCount(PlayCountEntity(path, count = 0, lastPlayedAt = now))
        increasePlayCount(path, now)
    }
}

@Database(
    entities = [PlaylistEntity::class, PlaylistTrackEntity::class, FavoriteEntity::class, PlayCountEntity::class],
    version = 1,
)
abstract class PlaylistDatabase : RoomDatabase() {
    abstract fun playlistDao(): PlaylistDao
}
