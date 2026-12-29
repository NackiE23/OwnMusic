package com.nackie.ownmusic.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class PlaylistSourceTest {
    private val now = 100L * 24 * 60 * 60
    private val old = Track(1, "Old", null, null, 1, addedAtSeconds = 0, path = "/old")
    private val new = Track(2, "New", null, null, 1, addedAtSeconds = now - 10, path = "/new")
    private val hidden = Track(3, "Hidden", null, null, 1, addedAtSeconds = now, path = "/hidden")

    private fun build(
        saved: List<SavedPlaylist> = emptyList(),
        favorites: List<String> = emptyList(),
        mostPlayed: List<String> = emptyList(),
    ) = buildPlaylists(listOf(old, new, hidden), listOf(old, new), saved, favorites, mostPlayed, now)

    private fun List<Playlist>.of(kind: PlaylistKind) = single { it.kind == kind }.tracks

    @Test
    fun listsMusicAddedInTheLastMonth() {
        assertEquals(listOf(new), build().of(PlaylistKind.RECENT))
    }

    @Test
    fun keepsPickedTracksFromHiddenFoldersOnly() {
        val playlists = build(favorites = listOf("/hidden", "/old"), mostPlayed = listOf("/hidden", "/new", "/old"))

        assertEquals(listOf(hidden, old), playlists.of(PlaylistKind.FAVORITES))
        assertEquals(listOf(new, old), playlists.of(PlaylistKind.MOST_PLAYED))
    }

    @Test
    fun leavesOutFilesThatAreGone() {
        val own = build(saved = listOf(SavedPlaylist(7, "Mine", listOf("/gone", "/new")))).last()

        assertEquals(Playlist(7, PlaylistKind.OWN, "Mine", listOf(new)), own)
    }
}
