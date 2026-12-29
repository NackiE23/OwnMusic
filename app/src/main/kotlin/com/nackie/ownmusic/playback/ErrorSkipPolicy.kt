package com.nackie.ownmusic.playback

/**
 * Decides whether to skip a file that cannot be played. Stops after a whole queue of failures in a
 * row: with repeat on, a queue of broken or deleted files would otherwise spin forever.
 */
internal class ErrorSkipPolicy {
    private var failuresInARow = 0

    fun onPlayed() {
        failuresInARow = 0
    }

    fun shouldSkip(
        queueSize: Int,
        hasNext: Boolean,
    ): Boolean {
        failuresInARow++
        return hasNext && failuresInARow < queueSize
    }
}
