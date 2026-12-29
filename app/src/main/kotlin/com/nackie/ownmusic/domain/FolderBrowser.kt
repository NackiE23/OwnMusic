package com.nackie.ownmusic.domain

data class Folder(
    val path: String,
    /** With all folders inside. */
    val trackCount: Int,
)

data class FolderContent(
    /** Null for the list of storages: the phone and memory cards. */
    val path: String?,
    /** Where "up" leads; null at the top. */
    val parent: ParentFolder?,
    val folders: List<Folder>,
    val tracks: List<Track>,
)

/** [path] is null for the list of storages. */
data class ParentFolder(
    val path: String?,
)

private val STORAGE_ROOT = Regex("^/storage/(emulated/\\d+|[^/]+)")

/** "/storage/emulated/0/Music/Rock" → "/storage/emulated/0" */
fun storageRootOf(path: String): String = STORAGE_ROOT.find(path)?.value ?: ""

/**
 * Lists [path], or the top when it is null or holds no music any more. The top is the deepest folder
 * with all the music, so that nobody has to walk through single-folder levels.
 */
fun browseFolder(
    tracks: List<Track>,
    path: String?,
): FolderContent {
    val folders = tracks.map { it.folder }.distinct()
    val storages = folders.map(::storageRootOf).distinct()
    val top = if (storages.size > 1) null else folders.reduceOrNull(::commonFolder)
    val current = path?.takeIf { wanted -> folders.any { it == wanted || it.isInside(wanted) } } ?: top

    if (current == null) {
        return FolderContent(
            path = null,
            parent = null,
            folders = storages.sorted().map { root -> Folder(root, tracks.count { storageRootOf(it.folder) == root }) },
            tracks = emptyList(),
        )
    }
    return FolderContent(
        path = current,
        parent =
            when {
                current == top -> null
                current in storages -> ParentFolder(null)
                else -> ParentFolder(current.substringBeforeLast('/'))
            },
        folders =
            tracks
                .filter { it.folder.isInside(current) }
                .groupingBy { "$current/" + it.folder.removePrefix("$current/").substringBefore('/') }
                .eachCount()
                .map { (child, count) -> Folder(child, count) }
                .sortedBy { it.path.lowercase() },
        tracks = tracks.filter { it.folder == current }.sortedBy { it.title.lowercase() },
    )
}

private fun commonFolder(
    a: String,
    b: String,
): String =
    a
        .split('/')
        .zip(b.split('/'))
        .takeWhile { (x, y) -> x == y }
        .joinToString("/") { it.first }
