package com.nackie.ownmusic.playback

/** Counts a track as played after [ENOUGH_MS] of listening, or half of a shorter one. */
internal class PlayCounter {
    private var listenedMs = 0L
    private var counted = false

    fun onTrackStarted() {
        listenedMs = 0
        counted = false
    }

    /** True once per start of a track. */
    fun onListened(
        ms: Long,
        durationMs: Long,
    ): Boolean {
        listenedMs += ms
        val enough = if (durationMs > 0) minOf(ENOUGH_MS, durationMs / 2) else ENOUGH_MS
        if (counted || listenedMs < enough) return false
        counted = true
        return true
    }

    private companion object {
        const val ENOUGH_MS = 30_000L
    }
}
