package com.nackie.ownmusic.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SavedQueueTest {
    private fun tracks(vararg ids: Long) = ids.map { Track(it, "T$it", null, null, 1) }

    @Test
    fun goesOnFromTheSamePlace() {
        val queue = SavedQueue(listOf(3, 1, 2), index = 1, positionMs = 5_000).restore(tracks(1, 2, 3))!!

        assertEquals(listOf(3L, 1L, 2L), queue.tracks.map { it.id })
        assertEquals(1, queue.index)
        assertEquals(5_000, queue.positionMs)
        assertNull(queue.unshuffled)
    }

    @Test
    fun startsTheNextTrackWhenTheCurrentOneIsGone() {
        val queue = SavedQueue(listOf(1, 2, 3), index = 1, positionMs = 5_000).restore(tracks(1, 3))!!

        assertEquals(3L, queue.tracks[queue.index].id)
        assertEquals(0, queue.positionMs)
    }

    @Test
    fun staysInTheQueueWhenTheLastTrackIsGone() {
        assertEquals(1, SavedQueue(listOf(1, 2, 3), index = 2).restore(tracks(1, 2))!!.index)
    }

    @Test
    fun remembersTheOrderBeforeShuffling() {
        val saved = SavedQueue(listOf(3, 1, 4, 2), unshuffledPlaces = listOf(2, 0, 3, 1), shuffle = true)
        val queue = saved.restore(tracks(1, 2, 3))!!

        assertEquals(listOf(1L, 2L, 3L), queue.unshuffled!!.map { queue.tracks[it].id })
    }

    @Test
    fun isNothingWithoutFiles() {
        assertNull(SavedQueue(listOf(1, 2)).restore(emptyList()))
    }
}
