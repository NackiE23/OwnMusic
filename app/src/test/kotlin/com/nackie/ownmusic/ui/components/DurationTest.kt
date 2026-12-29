package com.nackie.ownmusic.ui.components

import org.junit.Assert.assertEquals
import org.junit.Test

class DurationTest {
    @Test
    fun formatsMinutesAndHours() {
        assertEquals("0:00", formatDuration(0))
        assertEquals("0:09", formatDuration(9_999))
        assertEquals("3:42", formatDuration(222_000))
        assertEquals("1:02:03", formatDuration(3_723_000))
    }

    @Test
    fun treatsNegativeAsZero() {
        assertEquals("0:00", formatDuration(-1))
    }
}
