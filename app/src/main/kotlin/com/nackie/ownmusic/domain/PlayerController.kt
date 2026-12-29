package com.nackie.ownmusic.domain

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

enum class RepeatMode {
    OFF,
    ALL,
    ONE,
    ;

    fun next(): RepeatMode = entries[(ordinal + 1) % entries.size]
}

data class PlayerState(
    /** The track being played or paused; null when the queue is empty. */
    val track: Track? = null,
    /** Its place in the queue. */
    val index: Int = 0,
    val isPlaying: Boolean = false,
    val shuffle: Boolean = false,
    val repeatMode: RepeatMode = RepeatMode.OFF,
    /** Nothing in the queue could be played. */
    val failed: Boolean = false,
)

data class QueueItem(
    /** Unique in the queue, which may hold a track twice. */
    val key: String,
    val track: Track,
)

/** Controls playback, which lives in a service and outlasts the screens. Call on the main thread. */
interface PlayerController {
    val state: StateFlow<PlayerState>

    /** In playback order, also when shuffled. */
    val queue: StateFlow<List<QueueItem>>

    /** Position in the current track, updated while collected. */
    val positionMs: Flow<Long>

    fun connect()

    fun release()

    fun play(
        tracks: List<Track>,
        startIndex: Int,
    )

    fun playShuffled(tracks: List<Track>)

    /** Puts [tracks] right after the current one; starts them when the queue is empty. */
    fun playNext(tracks: List<Track>)

    /** Puts [tracks] at the end of the queue; starts them when it is empty. */
    fun addToQueue(tracks: List<Track>)

    fun playQueueItem(key: String)

    fun removeFromQueue(key: String)

    /** Takes the track out wherever it is in the queue; if it is playing, the next one starts. */
    fun removeTrack(trackId: Long)

    /** Moves an item to right after [afterKey]. */
    fun moveInQueue(
        key: String,
        afterKey: String,
    )

    /** Leaves only the tracks up to the current one. */
    fun clearUpcoming()

    fun togglePlayPause()

    fun next()

    fun previous()

    fun seekTo(positionMs: Long)

    fun toggleShuffle()

    fun cycleRepeatMode()
}
