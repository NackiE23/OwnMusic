package com.nackie.ownmusic.playback

import kotlin.random.Random

/** The current item first, then the rest at random. */
internal fun <T> shuffledAround(
    items: List<T>,
    currentIndex: Int,
    random: Random = Random,
): List<T> {
    val rest = items.filterIndexed { i, _ -> i != currentIndex }.shuffled(random)
    return listOfNotNull(items.getOrNull(currentIndex)) + rest
}

/**
 * Puts [shuffled] back into the [original] order. Items added since stay behind the ones they follow;
 * removed ones stay removed.
 */
internal fun <T> unshuffled(
    shuffled: List<T>,
    original: List<T>,
): List<T> {
    val present = shuffled.toSet()
    val known = original.toSet()
    val result = original.filterTo(mutableListOf()) { it in present }
    shuffled.forEachIndexed { i, item ->
        if (item !in known) result.add(if (i == 0) 0 else result.indexOf(shuffled[i - 1]) + 1, item)
    }
    return result
}
