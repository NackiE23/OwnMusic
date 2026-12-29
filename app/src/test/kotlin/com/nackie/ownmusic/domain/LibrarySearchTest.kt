package com.nackie.ownmusic.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LibrarySearchTest {
    private val library =
        buildLibrary(
            listOf(
                Track(1, "Пам’ять", "Марта Лін", "Берег", 1, albumId = 1),
                Track(2, "Halo", "Beyoncé", "Best", 1, albumId = 2),
            ),
            FolderRules(),
            minDurationSeconds = 0,
            sort = TrackSort.NEWEST,
        )

    @Test
    fun ignoresCaseAccentsAndApostrophes() {
        assertEquals(listOf(1L), library.search("пам'ять").tracks.map { it.id })
        assertEquals(listOf("Beyoncé"), library.search("BEYONCE").artists.map { it.name })
    }

    @Test
    fun findsWordsAcrossTitleAndArtist() {
        assertEquals(listOf(1L), library.search("лін пам").tracks.map { it.id })
        assertTrue(library.search("лін halo").isEmpty)
    }

    @Test
    fun findsNothingForABlankQuery() {
        assertTrue(library.search("  ").isEmpty)
    }
}
