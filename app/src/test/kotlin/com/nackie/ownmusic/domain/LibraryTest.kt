package com.nackie.ownmusic.domain

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Locale

class LibraryTest {
    private fun build(
        vararg tracks: Track,
        rules: FolderRules = FolderRules(),
        minDuration: Int = 0,
        sort: TrackSort = TrackSort.NEWEST,
    ) = buildLibrary(tracks.toList(), rules, minDuration, sort, Locale.forLanguageTag("uk"))

    private fun track(
        id: Long,
        title: String = "Track $id",
        artist: String? = "Artist",
        albumId: Long = 1,
        number: Int = 0,
        seconds: Long = 200,
        folder: String = "/storage/emulated/0/Music",
    ) = Track(id, title, artist, "Album $albumId", seconds * 1000, albumId, folder, number, addedAtSeconds = id)

    @Test
    fun leavesOutShortFilesButKeepsUnknownLength() {
        val library = build(track(1, seconds = 29), track(2, seconds = 30), track(3, seconds = 0), minDuration = 30)

        assertEquals(listOf(3L, 2L), library.tracks.map { it.id })
    }

    @Test
    fun leavesOutHiddenFoldersAndCountsThem() {
        val recordings = "/storage/emulated/0/Recordings"
        val library = build(track(1), track(2, folder = recordings), track(3, folder = "$recordings/Call"))

        assertEquals(listOf(1L), library.tracks.map { it.id })
        assertEquals(listOf(HiddenFolder(recordings, 2)), library.hiddenFolders)
    }

    // Without "ґ": desktop Java, unlike Android, takes it for a kind of "г".
    @Test
    fun sortsTitlesByTheUkrainianAlphabet() {
        val titles = listOf("Яр", "їжак", "Іній", "Гора", "Иржа", "Єнот")
        val library =
            build(*titles.mapIndexed { i, title -> track(i + 1L, title) }.toTypedArray(), sort = TrackSort.TITLE)

        assertEquals(listOf("Гора", "Єнот", "Иржа", "Іній", "їжак", "Яр"), library.tracks.map { it.title })
    }

    @Test
    fun ordersAnAlbumByDiscAndTrack() {
        val library = build(track(1, number = 2001), track(2, number = 1002), track(3, number = 1001))

        assertEquals(
            listOf(3L, 2L, 1L),
            library.albums
                .single()
                .tracks
                .map { it.id },
        )
    }

    @Test
    fun putsTracksWithoutAnArtistLast() {
        val library = build(track(1, artist = null), track(2, artist = "Марта", albumId = 2), sort = TrackSort.ARTIST)

        assertEquals(listOf("Марта", null), library.artists.map { it.name })
        assertEquals(listOf(2L, 1L), library.tracks.map { it.id })
    }
}
