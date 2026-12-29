package com.nackie.ownmusic.domain

/** A music file on the phone. [artist] and [album] are null when the file has no such tag. */
data class Track(
    val id: Long,
    val title: String,
    val artist: String?,
    val album: String?,
    val durationMs: Long,
    val albumId: Long = 0,
    /** Absolute path of the folder with the file, without a slash at the end. */
    val folder: String = "",
    /** Disc and track as MediaStore keeps them: 2003 is track 3 of disc 2; 0 when there is no tag. */
    val number: Int = 0,
    val addedAtSeconds: Long = 0,
    /** Playlists refer to files by path: MediaStore may give a file a new id. */
    val path: String = "",
)
