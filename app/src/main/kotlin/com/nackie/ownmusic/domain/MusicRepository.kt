package com.nackie.ownmusic.domain

import kotlinx.coroutines.flow.Flow

interface MusicRepository {
    /** All music files; emits again when files change. Empty without the audio permission. */
    val tracks: Flow<List<Track>>

    /** Reads the files again, for a permission that was just granted. */
    fun refresh()
}
