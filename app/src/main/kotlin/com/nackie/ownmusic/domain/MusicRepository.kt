package com.nackie.ownmusic.domain

import kotlinx.coroutines.flow.Flow

interface MusicRepository {
    /** All music, newest first; emits again when files change. Empty without the audio permission. */
    val tracks: Flow<List<Track>>
}
