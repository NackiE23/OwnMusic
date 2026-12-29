package com.nackie.ownmusic.domain

/** The queue as it is kept between launches. */
data class SavedQueue(
    val trackIds: List<Long>,
    /** For every item, its place in the order before shuffling; empty when not shuffled. */
    val unshuffledPlaces: List<Int> = emptyList(),
    val index: Int = 0,
    val positionMs: Long = 0,
    val repeatMode: RepeatMode = RepeatMode.OFF,
    val shuffle: Boolean = false,
)

data class RestoredQueue(
    val tracks: List<Track>,
    /** Indexes in [tracks] in the order before shuffling; null when not shuffled. */
    val unshuffled: List<Int>?,
    val index: Int,
    val positionMs: Long,
)

interface QueueStorage {
    suspend fun load(): SavedQueue?

    suspend fun save(queue: SavedQueue)
}

/** Null when none of the files are left. If the current one is gone, the next one takes its place. */
fun SavedQueue.restore(allTracks: List<Track>): RestoredQueue? {
    val byId = allTracks.associateBy { it.id }
    val kept = trackIds.indices.filter { trackIds[it] in byId }
    if (kept.isEmpty()) return null
    val current = kept.indexOf(index)
    return RestoredQueue(
        tracks = kept.map { byId.getValue(trackIds[it]) },
        unshuffled =
            if (shuffle && unshuffledPlaces.size == trackIds.size) {
                kept.indices.sortedBy { unshuffledPlaces[kept[it]] }
            } else {
                null
            },
        index = if (current >= 0) current else kept.count { it < index }.coerceAtMost(kept.lastIndex),
        positionMs = if (current >= 0) positionMs else 0,
    )
}
