package com.nackie.ownmusic.ui.player

import androidx.lifecycle.ViewModel
import com.nackie.ownmusic.domain.PlayerController
import com.nackie.ownmusic.domain.PlayerState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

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
) : ViewModel() {
    val state: StateFlow<PlayerState> = player.state
    val positionMs: Flow<Long> = player.positionMs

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
}
