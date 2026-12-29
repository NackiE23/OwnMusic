package com.nackie.ownmusic.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SleepTimerTest {
    private var now = 1_000L
    private val timer = SleepTimer { now }

    @Test
    fun countsDownToZero() {
        timer.start(minutes = 15, finishTrack = false)
        val state = timer.state.value!!

        now += 60_000
        assertEquals(14 * 60_000L, timer.remainingMs(state))
        now += 60 * 60_000
        assertEquals(0, timer.remainingMs(state))
    }

    @Test
    fun zeroMinutesWaitForTheEndOfTheTrack() {
        timer.start(minutes = 0, finishTrack = false)

        assertTrue(timer.state.value!!.finishTrack)
    }

    @Test
    fun changesHowItEndsWithoutStartingOver() {
        timer.start(minutes = 15, finishTrack = false)
        now += 60_000
        timer.setFinishTrack(true)

        assertTrue(timer.state.value!!.finishTrack)
        assertEquals(14 * 60_000L, timer.remainingMs(timer.state.value!!))
    }

    @Test
    fun canBeTurnedOff() {
        timer.start(minutes = 15, finishTrack = true)
        timer.cancel()

        assertNull(timer.state.value)
    }
}
