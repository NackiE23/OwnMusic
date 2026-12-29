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
    val isPlaying: Boolean = false,
    val shuffle: Boolean = false,
    val repeatMode: RepeatMode = RepeatMode.OFF,
    /** Nothing in the queue could be played. */
    val failed: Boolean = false,
)

/** Controls playback, which lives in a service and outlasts the screens. Call on the main thread. */
interface PlayerController {
    val state: StateFlow<PlayerState>

    /** Position in the current track, updated while collected. */
    val positionMs: Flow<Long>

    fun connect()

    fun release()

    fun play(
        tracks: List<Track>,
        startIndex: Int,
    )

    fun playShuffled(tracks: List<Track>)

    fun togglePlayPause()

    fun next()

    fun previous()

    fun seekTo(positionMs: Long)

    fun toggleShuffle()

    fun cycleRepeatMode()
}
