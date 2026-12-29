package com.nackie.ownmusic.playback

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayCounterTest {
    private val counter = PlayCounter()

    @Test
    fun countsOncePerStart() {
        assertFalse(counter.onListened(25_000, durationMs = 200_000))
        assertTrue(counter.onListened(5_000, durationMs = 200_000))
        assertFalse(counter.onListened(60_000, durationMs = 200_000))

        counter.onTrackStarted()
        assertTrue(counter.onListened(30_000, durationMs = 200_000))
    }

    @Test
    fun halfOfAShortTrackIsEnough() {
        assertTrue(counter.onListened(20_000, durationMs = 40_000))
    }

    @Test
    fun skippedTracksDoNotAddUp() {
        assertFalse(counter.onListened(20_000, durationMs = 200_000))
        counter.onTrackStarted()
        assertFalse(counter.onListened(20_000, durationMs = 200_000))
    }
}
