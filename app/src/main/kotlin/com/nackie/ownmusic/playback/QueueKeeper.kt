package com.nackie.ownmusic.playback

import androidx.media3.common.Player
import com.nackie.ownmusic.domain.LibrarySource
import com.nackie.ownmusic.domain.QueueStorage
import com.nackie.ownmusic.domain.SavedQueue
import com.nackie.ownmusic.domain.restore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** Keeps the queue and the position between launches. */
internal class QueueKeeper(
    private val player: Player,
    private val shuffler: QueueShuffler,
    private val storage: QueueStorage,
    private val library: LibrarySource,
    scope: CoroutineScope,
) : Player.Listener {
    private val latest = MutableStateFlow<SavedQueue?>(null)

    /** An empty player must not overwrite the saved queue before that is loaded. */
    private var started = false
    private var trackIds: List<Long> = emptyList()
    private var places: List<Int> = emptyList()

    init {
        scope.launch { latest.filterNotNull().collect(storage::save) }
    }

    /** Puts the saved queue into the player, paused, unless something is there already. */
    suspend fun restore() {
        val saved = storage.load()
        val queue = saved?.restore(library.allTracks.first())
        if (player.mediaItemCount > 0 || queue == null) return
        player.repeatMode = saved.repeatMode.toPlayerMode()
        val items = queue.tracks.map { it.toMediaItem() }
        // The items come shuffled as they were.
        queue.unshuffled?.let { order ->
            shuffler.adopt(order.map { items[it].mediaId })
            player.shuffleModeEnabled = true
        }
        player.setMediaItems(items, queue.index, queue.positionMs)
        player.prepare()
    }

    override fun onEvents(
        player: Player,
        events: Player.Events,
    ) {
        if (events.contains(Player.EVENT_TIMELINE_CHANGED)) {
            started = started || player.mediaItemCount > 0
            trackIds = player.items().mapNotNull { it.trackId }
            val place = shuffler.original.withIndex().associate { (i, id) -> id to i }
            places =
                if (place.isEmpty()) emptyList() else player.items().map { place[it.mediaId] ?: Int.MAX_VALUE }
        }
        if (events.containsAny(*SAVED_EVENTS)) save()
    }

    fun save() {
        if (!started) return
        latest.value =
            SavedQueue(
                trackIds = trackIds,
                unshuffledPlaces = places,
                index = player.currentMediaItemIndex,
                positionMs = player.currentPosition,
                repeatMode = player.repeatMode.toRepeatMode(),
                shuffle = player.shuffleModeEnabled,
            )
    }

    private companion object {
        val SAVED_EVENTS =
            intArrayOf(
                Player.EVENT_TIMELINE_CHANGED,
                Player.EVENT_MEDIA_ITEM_TRANSITION,
                Player.EVENT_IS_PLAYING_CHANGED,
                Player.EVENT_POSITION_DISCONTINUITY,
                Player.EVENT_REPEAT_MODE_CHANGED,
                Player.EVENT_SHUFFLE_MODE_ENABLED_CHANGED,
            )
    }
}
