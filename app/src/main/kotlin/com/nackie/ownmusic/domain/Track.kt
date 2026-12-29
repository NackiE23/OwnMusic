package com.nackie.ownmusic.domain

/** A music file on the phone. [artist] and [album] are null when the file has no such tag. */
data class Track(
    val id: Long,
    val title: String,
    val artist: String?,
    val album: String?,
    val durationMs: Long,
)
