package com.nackie.ownmusic.domain

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.shareIn

/** The library, shared by all screens so that the files are read once. */
class LibrarySource(
    music: MusicRepository,
    settings: SettingsRepository,
    dispatcher: CoroutineDispatcher = Dispatchers.Default,
) {
    val library: Flow<Library> =
        combine(
            music.tracks,
            settings.folderRules,
            settings.minDurationSeconds,
            settings.trackSort,
        ) { tracks, rules, minDuration, sort -> buildLibrary(tracks, rules, minDuration, sort) }
            .shareIn(
                scope = CoroutineScope(SupervisorJob() + dispatcher),
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS, replayExpirationMillis = 0),
                replay = 1,
            )

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
