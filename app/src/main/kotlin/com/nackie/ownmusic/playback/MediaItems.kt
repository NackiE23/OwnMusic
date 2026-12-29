package com.nackie.ownmusic.playback

import android.os.Bundle
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import com.nackie.ownmusic.data.trackUri
import com.nackie.ownmusic.domain.RepeatMode
import com.nackie.ownmusic.domain.Track
import java.util.concurrent.atomic.AtomicLong

/** Media ids are unique in the queue: the track id and a serial number. */
internal fun Track.toMediaItem(): MediaItem =
    MediaItem
        .Builder()
        .setMediaId("$id:${serial.incrementAndGet()}")
        .setUri(trackUri(id))
        // No artwork here: the player then takes the cover embedded in the file.
        .setMediaMetadata(
            MediaMetadata
                .Builder()
                .setTitle(title)
                .setArtist(artist)
                .setAlbumTitle(album)
                .setExtras(
                    Bundle().apply {
                        putLong(EXTRA_DURATION_MS, durationMs)
                        putLong(EXTRA_ALBUM_ID, albumId)
                        putString(EXTRA_PATH, path)
                    },
                ).build(),
        ).build()

internal val MediaItem.trackId: Long? get() = mediaId.substringBefore(':').toLongOrNull()

internal val MediaItem.path: String get() = mediaMetadata.extras?.getString(EXTRA_PATH).orEmpty()

internal fun MediaItem.toTrack(): Track? =
    trackId?.let { id ->
        val extras = mediaMetadata.extras
        Track(
            id = id,
            title = mediaMetadata.title?.toString().orEmpty(),
            artist = mediaMetadata.artist?.toString(),
            album = mediaMetadata.albumTitle?.toString(),
            durationMs = extras?.getLong(EXTRA_DURATION_MS) ?: 0,
            albumId = extras?.getLong(EXTRA_ALBUM_ID) ?: 0,
            path = path,
        )
    }

internal fun Int.toRepeatMode(): RepeatMode =
    when (this) {
        Player.REPEAT_MODE_ALL -> RepeatMode.ALL
        Player.REPEAT_MODE_ONE -> RepeatMode.ONE
        else -> RepeatMode.OFF
    }

internal fun RepeatMode.toPlayerMode(): Int =
    when (this) {
        RepeatMode.OFF -> Player.REPEAT_MODE_OFF
        RepeatMode.ALL -> Player.REPEAT_MODE_ALL
        RepeatMode.ONE -> Player.REPEAT_MODE_ONE
    }

private val serial = AtomicLong()
private const val EXTRA_DURATION_MS = "com.nackie.ownmusic.DURATION_MS"
private const val EXTRA_ALBUM_ID = "com.nackie.ownmusic.ALBUM_ID"
private const val EXTRA_PATH = "com.nackie.ownmusic.PATH"
