package com.nackie.ownmusic.domain

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class SleepTimerState(
    /** 0 stops at the end of the current track. */
    val minutes: Int,
    /** When the time is up, let the current track finish. */
    val finishTrack: Boolean,
    /** By the clock of [SleepTimer]. */
    val endsAtMs: Long,
)

/** Shared by the screens, which set it, and the playback service, which stops the music. */
class SleepTimer(
    private val nowMs: () -> Long,
) {
    private val mutableState = MutableStateFlow<SleepTimerState?>(null)

    /** Null when off. */
    val state: StateFlow<SleepTimerState?> = mutableState.asStateFlow()

    fun start(
        minutes: Int,
        finishTrack: Boolean,
    ) {
        mutableState.value =
            SleepTimerState(minutes, finishTrack || minutes == 0, nowMs() + minutes * MS_PER_MINUTE)
    }

    /** Changes a running timer; the time left stays. */
    fun setFinishTrack(finishTrack: Boolean) {
        mutableState.update { it?.copy(finishTrack = finishTrack || it.minutes == 0) }
    }

    fun cancel() {
        mutableState.value = null
    }

    fun remainingMs(state: SleepTimerState): Long = (state.endsAtMs - nowMs()).coerceAtLeast(0)

    private companion object {
        const val MS_PER_MINUTE = 60_000L
    }
}
