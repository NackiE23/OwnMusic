package com.nackie.ownmusic.ui.player

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nackie.ownmusic.domain.PlayerController
import com.nackie.ownmusic.domain.PlayerState
import com.nackie.ownmusic.domain.PlaylistRepository
import com.nackie.ownmusic.domain.QueueItem
import com.nackie.ownmusic.domain.SleepTimer
import com.nackie.ownmusic.domain.SleepTimerState
import com.nackie.ownmusic.domain.Track
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface PlayerAction {
    data object TogglePlayPause : PlayerAction

    data object Next : PlayerAction

    data object Previous : PlayerAction

    data object ToggleShuffle : PlayerAction

    data object CycleRepeatMode : PlayerAction

    data class SeekTo(
        val positionMs: Long,
    ) : PlayerAction
}

class PlayerViewModel(
    private val player: PlayerController,
    private val playlists: PlaylistRepository,
    private val sleepTimer: SleepTimer,
) : ViewModel() {
    val state: StateFlow<PlayerState> = player.state
    val positionMs: Flow<Long> = player.positionMs

    val queue: StateFlow<List<QueueItem>> = player.queue

    /** Paths. */
    val favorites: StateFlow<Set<String>> =
        playlists.favorites
            .map { it.toSet() }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptySet())

    val timer: StateFlow<SleepTimerState?> = sleepTimer.state

    fun timerRemainingMs(state: SleepTimerState): Long = sleepTimer.remainingMs(state)

    /** Null [minutes] turns the timer off, 0 stops after the current track. */
    fun setTimer(
        minutes: Int?,
        finishTrack: Boolean,
    ) = if (minutes == null) sleepTimer.cancel() else sleepTimer.start(minutes, finishTrack)

    fun setTimerFinishTrack(finishTrack: Boolean) = sleepTimer.setFinishTrack(finishTrack)

    fun toggleFavorite(track: Track) {
        viewModelScope.launch { playlists.setFavorite(track.path, track.path !in favorites.value) }
    }

    fun playQueueItem(key: String) = player.playQueueItem(key)

    fun removeFromQueue(key: String) = player.removeFromQueue(key)

    fun moveInQueue(
        key: String,
        afterKey: String,
    ) = player.moveInQueue(key, afterKey)

    fun clearUpcoming() = player.clearUpcoming()

    fun togglePlayPause() = player.togglePlayPause()

    fun next() = player.next()

    fun onAction(action: PlayerAction) {
        when (action) {
            PlayerAction.TogglePlayPause -> player.togglePlayPause()
            PlayerAction.Next -> player.next()
            PlayerAction.Previous -> player.previous()
            PlayerAction.ToggleShuffle -> player.toggleShuffle()
            PlayerAction.CycleRepeatMode -> player.cycleRepeatMode()
            is PlayerAction.SeekTo -> player.seekTo(action.positionMs)
        }
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
