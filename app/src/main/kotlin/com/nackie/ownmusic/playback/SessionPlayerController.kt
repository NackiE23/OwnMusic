package com.nackie.ownmusic.playback

import android.content.ComponentName
import android.content.Context
import android.os.Bundle
import androidx.core.content.ContextCompat
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import com.nackie.ownmusic.data.trackUri
import com.nackie.ownmusic.domain.PlayerController
import com.nackie.ownmusic.domain.PlayerState
import com.nackie.ownmusic.domain.RepeatMode
import com.nackie.ownmusic.domain.Track
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import java.util.concurrent.ExecutionException

/** Talks to [PlaybackService] through its media session. */
class SessionPlayerController(
    private val context: Context,
) : PlayerController {
    private var connection: ListenableFuture<MediaController>? = null
    private var controller: MediaController? = null

    /** The last command given before the connection was ready. */
    private var pendingCommand: ((MediaController) -> Unit)? = null

    private val mutableState = MutableStateFlow(PlayerState())
    override val state = mutableState.asStateFlow()

    override val positionMs: Flow<Long> =
        flow {
            while (true) {
                emit(controller?.currentPosition ?: 0L)
                delay(POSITION_UPDATE_MS)
            }
        }.distinctUntilChanged()

    private val listener =
        object : Player.Listener {
            override fun onEvents(
                player: Player,
                events: Player.Events,
            ) {
                mutableState.value = player.toState()
            }
        }

    override fun connect() {
        if (connection != null) return
        val token = SessionToken(context, ComponentName(context, PlaybackService::class.java))
        val future = MediaController.Builder(context, token).buildAsync()
        connection = future
        future.addListener({ onConnected(future) }, ContextCompat.getMainExecutor(context))
    }

    private fun onConnected(future: ListenableFuture<MediaController>) {
        // Released, and maybe connected anew, while this connection was on its way.
        if (future !== connection) return
        val connected =
            try {
                future.get()
            } catch (_: ExecutionException) {
                connection = null
                return
            }
        controller = connected
        connected.addListener(listener)
        mutableState.value = connected.toState()
        pendingCommand?.invoke(connected)
        pendingCommand = null
    }

    override fun release() {
        connection?.let(MediaController::releaseFuture)
        connection = null
        controller = null
        pendingCommand = null
    }

    override fun play(
        tracks: List<Track>,
        startIndex: Int,
    ) = command { it.start(tracks, startIndex) }

    override fun playShuffled(tracks: List<Track>) {
        if (tracks.isEmpty()) return
        command {
            it.shuffleModeEnabled = true
            it.start(tracks, tracks.indices.random())
        }
    }

    private fun MediaController.start(
        tracks: List<Track>,
        startIndex: Int,
    ) {
        setMediaItems(tracks.map { it.toMediaItem() }, startIndex, C.TIME_UNSET)
        prepare()
        play()
    }

    override fun togglePlayPause() =
        command {
            if (it.playWhenReady && it.playbackState != Player.STATE_ENDED && it.playbackState != Player.STATE_IDLE) {
                it.pause()
            } else {
                // After an error the player needs preparing; after the last track, a rewind.
                if (it.playbackState == Player.STATE_IDLE) it.prepare()
                if (it.playbackState == Player.STATE_ENDED) it.seekToDefaultPosition()
                it.play()
            }
        }

    override fun next() = command { it.seekToNext() }

    override fun previous() = command { it.seekToPrevious() }

    override fun seekTo(positionMs: Long) = command { it.seekTo(positionMs) }

    override fun toggleShuffle() = command { it.shuffleModeEnabled = !it.shuffleModeEnabled }

    override fun cycleRepeatMode() =
        command {
            it.repeatMode =
                it
                    .toState()
                    .repeatMode
                    .next()
                    .toPlayerMode()
        }

    private fun command(action: (MediaController) -> Unit) {
        val current = controller
        if (current != null) action(current) else pendingCommand = action
    }

    private companion object {
        const val POSITION_UPDATE_MS = 500L
    }
}

private fun Track.toMediaItem(): MediaItem =
    MediaItem
        .Builder()
        .setMediaId(id.toString())
        .setUri(trackUri(id))
        // No artwork here: the player then takes the cover embedded in the file.
        .setMediaMetadata(
            MediaMetadata
                .Builder()
                .setTitle(title)
                .setArtist(artist)
                .setAlbumTitle(album)
                .setExtras(Bundle().apply { putLong(EXTRA_DURATION_MS, durationMs) })
                .build(),
        ).build()

/** As the library shows it. The player's own estimate may differ by a second; it is for files without one. */
private fun Player.trackDurationMs(item: MediaItem): Long =
    item.mediaMetadata.extras
        ?.getLong(EXTRA_DURATION_MS)
        ?.takeIf { it > 0 }
        ?: duration.takeIf { it != C.TIME_UNSET }
        ?: 0L

private const val EXTRA_DURATION_MS = "com.nackie.ownmusic.DURATION_MS"

private fun Player.toState(): PlayerState {
    val item = currentMediaItem
    return PlayerState(
        track =
            item?.mediaId?.toLongOrNull()?.let { id ->
                Track(
                    id = id,
                    title =
                        item.mediaMetadata.title
                            ?.toString()
                            .orEmpty(),
                    artist = item.mediaMetadata.artist?.toString(),
                    album = item.mediaMetadata.albumTitle?.toString(),
                    durationMs = trackDurationMs(item),
                )
            },
        // Also true while buffering, so that the button does not blink between tracks.
        isPlaying = playWhenReady && playbackState != Player.STATE_ENDED && playbackState != Player.STATE_IDLE,
        shuffle = shuffleModeEnabled,
        repeatMode =
            when (repeatMode) {
                Player.REPEAT_MODE_ALL -> RepeatMode.ALL
                Player.REPEAT_MODE_ONE -> RepeatMode.ONE
                else -> RepeatMode.OFF
            },
        failed = playerError != null,
    )
}

private fun RepeatMode.toPlayerMode(): Int =
    when (this) {
        RepeatMode.OFF -> Player.REPEAT_MODE_OFF
        RepeatMode.ALL -> Player.REPEAT_MODE_ALL
        RepeatMode.ONE -> Player.REPEAT_MODE_ONE
    }
