package com.nackie.ownmusic.ui.playlists

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nackie.ownmusic.R
import com.nackie.ownmusic.domain.Playlist
import com.nackie.ownmusic.domain.PlaylistKind
import com.nackie.ownmusic.domain.Track
import com.nackie.ownmusic.ui.components.IconTile
import com.nackie.ownmusic.ui.components.ItemRow
import com.nackie.ownmusic.ui.components.ScreenHeader
import com.nackie.ownmusic.ui.components.SmallCover
import com.nackie.ownmusic.ui.components.formatTotal
import com.nackie.ownmusic.ui.library.CloseWhenGone
import com.nackie.ownmusic.ui.library.CollectionScreen
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun PlaylistsScreen(
    onOpen: (Long) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: PlaylistsViewModel = koinViewModel(),
) {
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    var creating by rememberSaveable { mutableStateOf(false) }

    Column(modifier.fillMaxSize()) {
        ScreenHeader(stringResource(R.string.tab_playlists)) {
            IconButton(onClick = { creating = true }) {
                Icon(painterResource(R.drawable.ic_add), stringResource(R.string.playlist_new))
            }
        }
        val (own, automatic) = playlists?.partition { it.kind == PlaylistKind.OWN } ?: return@Column
        LazyColumn(Modifier.fillMaxSize()) {
            item(key = "automatic") { SectionTitle(stringResource(R.string.playlists_automatic)) }
            items(automatic, key = { it.id }) { playlist ->
                ItemRow(
                    title = playlistName(playlist),
                    subtitle = trackCount(playlist),
                    leading = { IconTile(playlist.kind.icon, highlighted = playlist.kind == PlaylistKind.FAVORITES) },
                    modifier = Modifier.clickable { onOpen(playlist.id) },
                )
            }
            item(key = "own") { SectionTitle(stringResource(R.string.playlists_own)) }
            if (own.isEmpty()) {
                item(key = "none") {
                    Text(
                        text = stringResource(R.string.playlists_own_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    )
                }
            }
            items(own, key = { it.id }) { playlist ->
                OwnPlaylistRow(
                    playlist = playlist,
                    onOpen = { onOpen(playlist.id) },
                    onPlay = { playlist.tracks.firstOrNull()?.let { viewModel.play(playlist.tracks, it) } },
                    onShuffle = { viewModel.shuffle(playlist.tracks) },
                    onRename = { viewModel.rename(playlist.id, it) },
                    onDelete = { viewModel.delete(playlist.id) },
                )
            }
        }
    }
    if (creating) {
        PlaylistNameDialog(
            title = stringResource(R.string.playlist_new),
            onSave = {
                viewModel.create(it)
                creating = false
            },
            onDismiss = { creating = false },
        )
    }
}

@Composable
private fun SectionTitle(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.padding(horizontal = 16.dp, vertical = 8.dp).semantics { heading() },
    )
}

@Composable
private fun OwnPlaylistRow(
    playlist: Playlist,
    onOpen: () -> Unit,
    onPlay: () -> Unit,
    onShuffle: () -> Unit,
    onRename: (String) -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var menuOpen by remember { mutableStateOf(false) }
    var renaming by rememberSaveable { mutableStateOf(false) }
    var deleting by rememberSaveable { mutableStateOf(false) }
    ItemRow(
        title = playlist.name,
        subtitle =
            if (playlist.tracks.isEmpty()) {
                trackCount(playlist)
            } else {
                trackCount(playlist) + ", " + formatTotal(playlist.tracks)
            },
        leading = { PlaylistCover(playlist) },
        modifier = modifier.clickable(onClick = onOpen),
    ) {
        Box {
            IconButton(onClick = { menuOpen = true }) {
                Icon(
                    painter = painterResource(R.drawable.ic_more),
                    contentDescription = stringResource(R.string.playlist_actions),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                val play = listOf(R.string.player_play to onPlay, R.string.library_shuffle to onShuffle)
                val edit =
                    listOf(
                        R.string.playlist_rename to { renaming = true },
                        R.string.playlist_delete to { deleting = true },
                    )
                (if (playlist.tracks.isEmpty()) edit else play + edit).forEach { (label, action) ->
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
    if (renaming) {
        PlaylistNameDialog(
            title = stringResource(R.string.playlist_rename),
            initialName = playlist.name,
            onSave = {
                onRename(it)
                renaming = false
            },
            onDismiss = { renaming = false },
        )
    }
    if (deleting) {
        AlertDialog(
            onDismissRequest = { deleting = false },
            text = { Text(stringResource(R.string.playlist_delete_message, playlist.name)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        deleting = false
                        onDelete()
                    },
                ) { Text(stringResource(R.string.playlist_delete)) }
            },
            dismissButton = {
                TextButton(onClick = { deleting = false }) { Text(stringResource(R.string.action_cancel)) }
            },
        )
    }
}

@Composable
internal fun PlaylistCover(
    playlist: Playlist,
    modifier: Modifier = Modifier,
) {
    val first = playlist.tracks.firstOrNull()
    if (first != null) SmallCover(first.id, modifier) else IconTile(R.drawable.ic_tab_playlists, modifier)
}

@Composable
internal fun PlaylistNameDialog(
    title: String,
    onSave: (String) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    initialName: String = "",
) {
    var name by rememberSaveable { mutableStateOf(initialName) }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = modifier,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text(stringResource(R.string.playlist_name)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().focusRequester(focus),
            )
        },
        confirmButton = {
            TextButton(onClick = { onSave(name) }, enabled = name.isNotBlank()) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
    )
}

@Composable
fun PlaylistScreen(
    playlistId: Long,
    playingTrackId: Long?,
    onTrackMenu: (Track, playlistId: Long?) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: PlaylistsViewModel = koinViewModel(),
) {
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val playlist = playlists?.find { it.id == playlistId }
    CloseWhenGone(isGone = playlists != null && playlist == null, onBack = onBack)
    if (playlist != null) {
        CollectionScreen(
            title = playlistName(playlist),
            details = "",
            tracks = playlist.tracks,
            playingTrackId = playingTrackId,
            onPlay = viewModel::play,
            onShuffle = viewModel::shuffle,
            onTrackMenu = { onTrackMenu(it, playlist.id.takeIf { playlist.kind == PlaylistKind.OWN }) },
            onBack = onBack,
            emptyMessage = stringResource(playlist.kind.emptyMessage),
            modifier = modifier,
        )
    }
}

@Composable
private fun trackCount(playlist: Playlist): String =
    pluralStringResource(R.plurals.track_count, playlist.tracks.size, playlist.tracks.size)

@Composable
private fun playlistName(playlist: Playlist): String =
    when (playlist.kind) {
        PlaylistKind.FAVORITES -> stringResource(R.string.playlist_favorites)
        PlaylistKind.RECENT -> stringResource(R.string.playlist_recent)
        PlaylistKind.MOST_PLAYED -> stringResource(R.string.playlist_most_played)
        PlaylistKind.OWN -> playlist.name
    }

@get:StringRes
private val PlaylistKind.emptyMessage: Int
    get() =
        when (this) {
            PlaylistKind.FAVORITES -> R.string.playlist_favorites_empty
            PlaylistKind.RECENT -> R.string.playlist_recent_empty
            PlaylistKind.MOST_PLAYED -> R.string.playlist_most_played_empty
            PlaylistKind.OWN -> R.string.playlist_empty
        }

@get:DrawableRes
private val PlaylistKind.icon: Int
    get() =
        when (this) {
            PlaylistKind.FAVORITES -> R.drawable.ic_heart
            PlaylistKind.RECENT -> R.drawable.ic_recent
            PlaylistKind.MOST_PLAYED -> R.drawable.ic_most_played
            PlaylistKind.OWN -> R.drawable.ic_tab_playlists
        }
