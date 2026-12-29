package com.nackie.ownmusic.playback

import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.random.Random

class QueueOrderTest {
    private val original = listOf("a", "b", "c", "d", "e")

    @Test
    fun shufflingStartsWithTheCurrentItem() {
        val shuffled = shuffledAround(original, currentIndex = 2, random = Random(1))

        assertEquals("c", shuffled.first())
        assertEquals(original, shuffled.sorted())
    }

    @Test
    fun turningShuffleOffRestoresTheOrder() {
        assertEquals(original, unshuffled(shuffledAround(original, 3), original))
    }

    @Test
    fun removedItemsStayRemoved() {
        assertEquals(listOf("a", "c"), unshuffled(listOf("c", "a"), original))
    }

    @Test
    fun addedItemsStayBehindTheOnesTheyFollow() {
        assertEquals(
            listOf("a", "x", "y", "b", "c", "d", "e"),
            unshuffled(listOf("d", "a", "x", "y", "c", "e", "b"), original),
        )
    }
}
