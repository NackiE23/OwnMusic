package com.nackie.ownmusic.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FolderBrowserTest {
    private val phone = "/storage/emulated/0"
    private val card = "/storage/1A2B-3C4D"
    private val rock = "$phone/Music/Rock"

    private fun tracksIn(vararg folders: String) =
        folders.mapIndexed { i, folder -> Track(i + 1L, "T$i", null, null, 1, folder = folder) }

    @Test
    fun startsAtTheDeepestCommonFolder() {
        val content = browseFolder(tracksIn(rock, "$rock/Live", "$phone/Music/Jazz"), null)

        assertEquals("$phone/Music", content.path)
        assertNull(content.parent)
        assertEquals(listOf(Folder("$phone/Music/Jazz", 1), Folder(rock, 2)), content.folders)
    }

    @Test
    fun opensAFolderAndLeadsBackUp() {
        val content = browseFolder(tracksIn(rock, "$rock/Live", "$phone/Music"), rock)

        assertEquals(ParentFolder("$phone/Music"), content.parent)
        assertEquals(listOf(1L), content.tracks.map { it.id })
        assertEquals(listOf(Folder("$rock/Live", 1)), content.folders)
    }

    @Test
    fun listsStoragesWhenThereIsAMemoryCard() {
        val tracks = tracksIn("$phone/Music", "$card/Music")

        assertEquals(listOf(card, phone), browseFolder(tracks, null).folders.map { it.path })
        assertEquals(ParentFolder(null), browseFolder(tracks, card).parent)
    }

    @Test
    fun returnsToTheTopWhenTheFolderIsGone() {
        assertEquals("$phone/Music", browseFolder(tracksIn("$phone/Music"), "$phone/Old").path)
    }

    @Test
    fun copesWithNoMusic() {
        assertEquals(emptyList<Folder>(), browseFolder(emptyList(), null).folders)
    }
}
