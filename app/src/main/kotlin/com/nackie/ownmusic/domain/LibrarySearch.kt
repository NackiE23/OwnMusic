package com.nackie.ownmusic.domain

import java.text.Normalizer

data class SearchResults(
    val artists: List<Artist> = emptyList(),
    val albums: List<Album> = emptyList(),
    val tracks: List<Track> = emptyList(),
) {
    val isEmpty: Boolean get() = artists.isEmpty() && albums.isEmpty() && tracks.isEmpty()
}

/** Every word of [query] must be found; for a track, in its title, artist or album together. */
fun Library.search(query: String): SearchResults {
    val words = query.toSearchText().split(' ').filter { it.isNotEmpty() }
    if (words.isEmpty()) return SearchResults()

    fun matches(vararg texts: String?): Boolean {
        val text = texts.filterNotNull().joinToString(" ").toSearchText()
        return words.all { it in text }
    }
    return SearchResults(
        artists = artists.filter { it.name != null && matches(it.name) },
        albums = albums.filter { it.title != null && matches(it.title) },
        tracks = tracks.filter { matches(it.title, it.artist, it.album) },
    )
}

private val MARKS = Regex("\\p{Mn}+")
private val APOSTROPHES = Regex("['’ʼ`]")

/** Ignores case, accents ("Beyoncé") and the kind of apostrophe ("пам’ять"). */
private fun String.toSearchText(): String =
    Normalizer
        .normalize(lowercase(), Normalizer.Form.NFD)
        .replace(MARKS, "")
        .replace(APOSTROPHES, "'")
