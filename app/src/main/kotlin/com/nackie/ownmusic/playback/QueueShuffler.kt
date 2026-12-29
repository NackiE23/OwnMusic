package com.nackie.ownmusic.playback

import android.os.Handler
import androidx.media3.common.MediaItem
import androidx.media3.common.Player

/**
 * Shuffles by moving the items themselves, so that the queue on screen is what will play, and can be
 * rearranged. The player's own shuffle order must be off.
 */
internal class QueueShuffler(
    private val player: Player,
) : Player.Listener {
    private val handler = Handler(player.applicationLooper)
    private var shuffled = false

    /** Media ids in the order before shuffling; empty when not shuffled. */
    var original: List<String> = emptyList()
        private set

    /** For a queue that comes shuffled: [original] is its order before that. */
    fun adopt(original: List<String>) {
        this.original = original
        shuffled = true
    }

    // Not right here: other listeners, the media session among them, would get the timeline of one step
    // with the position of another, and the session crashes on that.
    override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
        handler.post { setShuffled(shuffleModeEnabled) }
    }

    fun release() = handler.removeCallbacksAndMessages(null)

    private fun setShuffled(enabled: Boolean) {
        if (enabled == shuffled) return
        shuffled = enabled
        val items = player.items()
        if (enabled) {
            original = items.map { it.mediaId }
            reorder(shuffledAround(items, player.currentMediaItemIndex))
        } else {
            val byId = items.associateBy { it.mediaId }
            val order = unshuffled(items.map { it.mediaId }, original)
            original = emptyList()
            reorder(order.map(byId::getValue))
        }
    }

    /** Replaces everything around the current item, which plays on. */
    private fun reorder(items: List<MediaItem>) {
        val current = player.currentMediaItem ?: return
        val index = items.indexOfFirst { it.mediaId == current.mediaId }
        if (items.map { it.mediaId } == player.items().map { it.mediaId }) return
        player.removeMediaItems(player.currentMediaItemIndex + 1, player.mediaItemCount)
        player.removeMediaItems(0, player.currentMediaItemIndex)
        player.addMediaItems(items.drop(index + 1))
        player.addMediaItems(0, items.take(index))
    }
}

internal fun Player.items(): List<MediaItem> = List(mediaItemCount, ::getMediaItemAt)
