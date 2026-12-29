package com.nackie.ownmusic.playback

import android.content.ComponentName
import android.content.Context
import androidx.core.content.ContextCompat
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import com.nackie.ownmusic.domain.PlayerController
import com.nackie.ownmusic.domain.PlayerState
import com.nackie.ownmusic.domain.QueueItem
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

    private val mutableQueue = MutableStateFlow<List<QueueItem>>(emptyList())
    override val queue = mutableQueue.asStateFlow()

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
                if (events.contains(Player.EVENT_TIMELINE_CHANGED)) mutableQueue.value = player.toQueue()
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
        mutableQueue.value = connected.toQueue()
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
        if (shuffleModeEnabled) {
            // The service shuffles the queue when the mode turns on.
            shuffleModeEnabled = false
            shuffleModeEnabled = true
        }
        prepare()
        play()
    }

    override fun playNext(tracks: List<Track>) =
        command {
            if (it.mediaItemCount == 0) {
                it.start(tracks, 0)
            } else {
                it.addMediaItems(it.currentMediaItemIndex + 1, tracks.map { track -> track.toMediaItem() })
            }
        }

    override fun addToQueue(tracks: List<Track>) =
        command {
            if (it.mediaItemCount == 0) {
                it.start(tracks, 0)
            } else {
                it.addMediaItems(tracks.map { track -> track.toMediaItem() })
            }
        }

    override fun playQueueItem(key: String) =
        command {
            val index = it.indexOf(key) ?: return@command
            it.seekToDefaultPosition(index)
            it.prepare()
            it.play()
        }

    override fun removeFromQueue(key: String) = command { it.indexOf(key)?.let(it::removeMediaItem) }

    override fun removeTrack(trackId: Long) =
        command {
            for (index in it.mediaItemCount - 1 downTo 0) {
                if (it.getMediaItemAt(index).trackId == trackId) it.removeMediaItem(index)
            }
        }

    override fun moveInQueue(
        key: String,
        afterKey: String,
    ) = command {
        val from = it.indexOf(key) ?: return@command
        val after = it.indexOf(afterKey) ?: return@command
        it.moveMediaItem(from, if (from <= after) after else after + 1)
    }

    override fun clearUpcoming() = command { it.removeMediaItems(it.currentMediaItemIndex + 1, it.mediaItemCount) }

    private fun Player.indexOf(key: String): Int? =
        (0 until mediaItemCount).firstOrNull { getMediaItemAt(it).mediaId == key }

    private fun Player.toQueue(): List<QueueItem> =
        items().mapNotNull { item -> item.toTrack()?.let { QueueItem(item.mediaId, it) } }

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

private fun Player.toState() =
    PlayerState(
        track =
            currentMediaItem?.toTrack()?.let { track ->
                // The library's length; the player's own estimate, for files without one, may differ by a second.
                if (track.durationMs > 0 || duration == C.TIME_UNSET) track else track.copy(durationMs = duration)
            },
        index = currentMediaItemIndex,
        // Also true while buffering, so that the button does not blink between tracks.
        isPlaying = playWhenReady && playbackState != Player.STATE_ENDED && playbackState != Player.STATE_IDLE,
        shuffle = shuffleModeEnabled,
        repeatMode = repeatMode.toRepeatMode(),
        failed = playerError != null,
    )
