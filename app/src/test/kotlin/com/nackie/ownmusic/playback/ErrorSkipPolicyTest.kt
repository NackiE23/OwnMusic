package com.nackie.ownmusic.playback

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ErrorSkipPolicyTest {
    private val policy = ErrorSkipPolicy()

    @Test
    fun skipsOneBrokenFile() {
        assertTrue(policy.shouldSkip(queueSize = 3, hasNext = true))
    }

    @Test
    fun stopsAtTheEndOfTheQueue() {
        assertFalse(policy.shouldSkip(queueSize = 3, hasNext = false))
    }

    @Test
    fun stopsWhenTheWholeRepeatedQueueIsBroken() {
        assertTrue(policy.shouldSkip(queueSize = 3, hasNext = true))
        assertTrue(policy.shouldSkip(queueSize = 3, hasNext = true))
        assertFalse(policy.shouldSkip(queueSize = 3, hasNext = true))
    }

    @Test
    fun startsCountingAnewAfterAPlayedFile() {
        policy.shouldSkip(queueSize = 2, hasNext = true)
        policy.onPlayed()

        assertTrue(policy.shouldSkip(queueSize = 2, hasNext = true))
    }
}
