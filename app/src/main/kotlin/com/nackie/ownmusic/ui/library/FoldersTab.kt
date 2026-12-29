package com.nackie.ownmusic.ui.library

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nackie.ownmusic.R
import com.nackie.ownmusic.domain.Folder
import com.nackie.ownmusic.domain.HiddenFolder
import com.nackie.ownmusic.domain.Library
import com.nackie.ownmusic.domain.Track
import com.nackie.ownmusic.domain.browseFolder
import com.nackie.ownmusic.domain.storageRootOf
import com.nackie.ownmusic.ui.components.IconTile
import com.nackie.ownmusic.ui.components.ItemRow
import com.nackie.ownmusic.ui.components.TrackRow

/** [isActive] is false while the tab is off screen: it must not take the back gesture then. */
@Composable
internal fun FoldersTab(
    library: Library,
    playingTrackId: Long?,
    isActive: Boolean,
    onPlay: (List<Track>, Track) -> Unit,
    onShuffle: (List<Track>) -> Unit,
    onTrackMenu: (Track) -> Unit,
    onAddToPlaylist: (List<Track>) -> Unit,
    onHideFolder: (String) -> Unit,
    onShowFolder: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var path by rememberSaveable { mutableStateOf<String?>(null) }
    val content = remember(library.tracks, path) { browseFolder(library.tracks, path) }
    val parent = content.parent
    BackHandler(enabled = isActive && parent != null) { path = parent?.path }

    LazyColumn(modifier.fillMaxSize()) {
        item(key = "path") {
            PathRow(path = content.path, onUp = parent?.let { { path = it.path } })
        }
        items(content.folders, key = { it.path }) { folder ->
            FolderRow(
                folder = folder,
                onOpen = { path = folder.path },
                onPlay = {
                    val tracks = tracksUnder(library, folder.path)
                    tracks.firstOrNull()?.let { onPlay(tracks, it) }
                },
                onShuffle = { onShuffle(tracksUnder(library, folder.path)) },
                onAddToPlaylist = { onAddToPlaylist(tracksUnder(library, folder.path)) },
                onHide = { onHideFolder(folder.path) },
            )
        }
        items(content.tracks, key = { it.id }) { track ->
            TrackRow(
                track = track,
                isCurrent = track.id == playingTrackId,
                onClick = { onPlay(content.tracks, track) },
                onMenu = { onTrackMenu(track) },
            )
        }
        if (parent == null && library.hiddenFolders.isNotEmpty()) {
            item(key = "hidden") {
                Text(
                    text = stringResource(R.string.hidden_folders),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier =
                        Modifier
                            .padding(
                                start = 16.dp,
                                end = 16.dp,
                                top = 20.dp,
                                bottom = 4.dp,
                            ).semantics { heading() },
                )
            }
            items(library.hiddenFolders, key = { "hidden:" + it.path }) { folder ->
                HiddenFolderRow(folder, onShow = { onShowFolder(folder.path) })
            }
        }
    }
}

private fun tracksUnder(
    library: Library,
    path: String,
): List<Track> =
    library.tracks
        .filter { it.folder == path || it.folder.startsWith("$path/") }
        .sortedWith(compareBy({ it.folder.lowercase() }, { it.title.lowercase() }))

@Composable
private fun PathRow(
    path: String?,
    onUp: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    Row(modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
        if (onUp != null) {
            IconButton(onClick = onUp, modifier = Modifier.padding(start = 4.dp)) {
                Icon(painterResource(R.drawable.ic_back), stringResource(R.string.folder_up))
            }
        }
        Text(
            text = path?.let { folderPathLabel(it) }.orEmpty(),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            // The end of a long path matters more.
            overflow = TextOverflow.StartEllipsis,
            modifier = Modifier.weight(1f).padding(start = if (onUp == null) 16.dp else 4.dp, end = 16.dp),
        )
    }
}

@Composable
private fun FolderRow(
    folder: Folder,
    onOpen: () -> Unit,
    onPlay: () -> Unit,
    onShuffle: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onHide: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var menuOpen by remember { mutableStateOf(false) }
    ItemRow(
        title = folderName(folder.path),
        subtitle = pluralStringResource(R.plurals.track_count, folder.trackCount, folder.trackCount),
        leading = { IconTile(R.drawable.ic_folder) },
        modifier = modifier.clickable(onClick = onOpen),
    ) {
        Box {
            IconButton(onClick = { menuOpen = true }) {
                Icon(
                    painter = painterResource(R.drawable.ic_more),
                    contentDescription = stringResource(R.string.folder_actions),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                listOf(
                    R.string.player_play to onPlay,
                    R.string.library_shuffle to onShuffle,
                    R.string.track_add_to_playlist to onAddToPlaylist,
                    R.string.folder_hide to onHide,
                ).forEach { (label, action) ->
                    DropdownMenuItem(
                        text = { Text(stringResource(label)) },
                        onClick = {
                            menuOpen = false
                            action()
                        },
                    )
                }
            }
        }
    }
}

@Composable
internal fun HiddenFolderRow(
    folder: HiddenFolder,
    onShow: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ItemRow(
        title = folderName(folder.path),
        subtitle = pluralStringResource(R.plurals.track_count, folder.trackCount, folder.trackCount),
        leading = { IconTile(R.drawable.ic_hidden) },
        modifier = modifier,
    ) {
        TextButton(onClick = onShow) { Text(stringResource(R.string.folder_show)) }
    }
}

@Composable
private fun folderName(path: String): String =
    if (path == storageRootOf(path)) storageName(path) else path.substringAfterLast('/')

/** "/storage/emulated/0/Music/Rock" → "Phone storage / Music / Rock" */
@Composable
private fun folderPathLabel(path: String): String {
    val root = storageRootOf(path)
    val inside = path.removePrefix(root).split('/').filter { it.isNotEmpty() }
    return (listOf(storageName(root)) + inside).joinToString(" / ")
}

@Composable
private fun storageName(root: String): String =
    stringResource(if (root.startsWith("/storage/emulated/")) R.string.folder_phone else R.string.folder_card)
