package com.nackie.ownmusic.domain

import java.text.Collator
import java.util.Locale

enum class TrackSort { NEWEST, TITLE, ARTIST }

/** [tracks] go in album order. */
data class Album(
    val id: Long,
    val title: String?,
    /** One item for an album by one artist; null stands for a missing tag. */
    val artists: List<String?>,
    val tracks: List<Track>,
)

/** [name] is null for tracks without an artist. [tracks] go album by album. */
data class Artist(
    val name: String?,
    val albumCount: Int,
    val tracks: List<Track>,
)

data class HiddenFolder(
    val path: String,
    val trackCount: Int,
)

/** Music that passed the folder and length filters, grouped for the library tabs. */
data class Library(
    /** In the order chosen by the user. */
    val tracks: List<Track>,
    val albums: List<Album>,
    val artists: List<Artist>,
    val hiddenFolders: List<HiddenFolder>,
    val sort: TrackSort,
)

fun buildLibrary(
    allTracks: List<Track>,
    rules: FolderRules,
    minDurationSeconds: Int,
    sort: TrackSort,
    locale: Locale = Locale.getDefault(),
): Library {
    // Alphabet of the user's language: "і" after "и", "ґ" after "г", and case does not matter.
    val byText = Collator.getInstance(locale).let { collator -> Comparator<String> { a, b -> collator.compare(a, b) } }
    val missingLast = nullsLast(byText)

    val hiddenBy = allTracks.map { it.folder }.distinct().associateWith(rules::hiddenBy)
    val (visible, hidden) = allTracks.partition { hiddenBy[it.folder] == null }
    // An unknown length (0) is not a short one.
    val tracks = visible.filter { it.durationMs <= 0 || it.durationMs >= minDurationSeconds * 1000L }

    val inAlbum = compareBy<Track> { it.number }.thenBy(byText) { it.title }
    val albums =
        tracks
            .groupBy { it.albumId }
            .map { (id, items) ->
                Album(id, items.first().album, items.map { it.artist }.distinct(), items.sortedWith(inAlbum))
            }.sortedWith(compareBy(missingLast) { it.title })
    val byAlbum = compareBy<Track, String?>(missingLast) { it.album }.thenBy { it.albumId }.then(inAlbum)
    val artists =
        tracks
            .groupBy { it.artist }
            .map { (name, items) -> Artist(name, items.distinctBy { it.albumId }.size, items.sortedWith(byAlbum)) }
            .sortedWith(compareBy(missingLast) { it.name })

    return Library(
        tracks =
            when (sort) {
                TrackSort.NEWEST -> {
                    tracks.sortedWith(compareByDescending<Track> { it.addedAtSeconds }.thenByDescending { it.id })
                }

                TrackSort.TITLE -> {
                    tracks.sortedWith(compareBy(byText) { it.title })
                }

                TrackSort.ARTIST -> {
                    artists.flatMap { it.tracks }
                }
            },
        albums = albums,
        artists = artists,
        hiddenFolders =
            hidden
                .groupingBy { hiddenBy.getValue(it.folder)!! }
                .eachCount()
                .map { (path, count) -> HiddenFolder(path, count) }
                .sortedWith(compareBy(byText) { it.path }),
        sort = sort,
    )
}
