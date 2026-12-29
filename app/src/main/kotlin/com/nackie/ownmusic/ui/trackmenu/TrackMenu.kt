package com.nackie.ownmusic.ui.trackmenu

import android.content.Context
import android.widget.Toast
import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nackie.ownmusic.R
import com.nackie.ownmusic.domain.Track
import com.nackie.ownmusic.ui.components.IconTile
import com.nackie.ownmusic.ui.components.ItemRow
import com.nackie.ownmusic.ui.components.SmallCover
import com.nackie.ownmusic.ui.playlists.PlaylistCover
import com.nackie.ownmusic.ui.playlists.PlaylistNameDialog
import org.koin.compose.viewmodel.koinViewModel

/** Actions with one track. [playlistId] is set in the user's playlist, which can then let the track go. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrackMenu(
    track: Track,
    playlistId: Long?,
    onAddToPlaylist: (List<Track>) -> Unit,
    onOpenAlbum: (Long) -> Unit,
    onOpenArtist: (String?) -> Unit,
    onDelete: ((Track) -> Unit)?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: TrackMenuViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val favorite = track.path in state.favorites

    @Composable
    fun Action(
        @StringRes label: Int,
        color: Color = MaterialTheme.colorScheme.onSurface,
        onClick: () -> Unit,
    ) {
        Text(
            text = stringResource(label),
            style = MaterialTheme.typography.bodyLarge,
            color = color,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .clickable {
                        onDismiss()
                        onClick()
                    }.padding(horizontal = 24.dp, vertical = 14.dp),
        )
    }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        modifier = modifier,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Column(Modifier.verticalScroll(rememberScrollState())) {
            ItemRow(
                title = track.title,
                subtitle = track.artist ?: stringResource(R.string.unknown_artist),
                leading = { SmallCover(track.id) },
                modifier = Modifier.padding(horizontal = 8.dp),
            )
            Action(R.string.track_play_next) {
                viewModel.playNext(track)
                context.toast(R.string.track_will_play_next)
            }
            Action(R.string.track_add_to_queue) {
                viewModel.addToQueue(track)
                context.toast(R.string.track_queued)
            }
            Action(if (favorite) R.string.favorite_remove else R.string.favorite_add) {
                viewModel.setFavorite(track, !favorite)
            }
            Action(R.string.track_add_to_playlist) { onAddToPlaylist(listOf(track)) }
            if (playlistId != null) {
                Action(R.string.track_remove_from_playlist) { viewModel.removeFromPlaylist(playlistId, track) }
            }
            if (track.albumId in state.albumIds) {
                Action(R.string.track_open_album) { onOpenAlbum(track.albumId) }
            }
            if (track.artist in state.artists) {
                Action(R.string.track_open_artist) { onOpenArtist(track.artist) }
            }
            if (onDelete != null) {
                Action(R.string.track_delete, color = MaterialTheme.colorScheme.error) { onDelete(track) }
            }
        }
    }
}

@Composable
fun AddToPlaylistDialog(
    tracks: List<Track>,
    onDismiss: () -> Unit,
    viewModel: TrackMenuViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val resources = LocalResources.current
    var creating by rememberSaveable { mutableStateOf(false) }

    fun done(name: String) {
        Toast.makeText(context, resources.getString(R.string.playlist_added, name), Toast.LENGTH_SHORT).show()
        onDismiss()
    }
    if (creating) {
        PlaylistNameDialog(
            title = stringResource(R.string.playlist_new),
            onSave = {
                viewModel.createPlaylist(it, tracks)
                done(it.trim())
            },
            onDismiss = onDismiss,
        )
        return
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.track_add_to_playlist)) },
        text = {
            LazyColumn {
                item(key = "new") {
                    PlaylistChoice(
                        name = stringResource(R.string.playlist_new),
                        onClick = { creating = true },
                    ) { IconTile(R.drawable.ic_add) }
                }
                items(state.playlists, key = { it.id }) { playlist ->
                    PlaylistChoice(
                        name = playlist.name,
                        onClick = {
                            viewModel.addToPlaylist(playlist.id, tracks)
                            done(playlist.name)
                        },
                    ) { PlaylistCover(playlist) }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
    )
}

@Composable
private fun PlaylistChoice(
    name: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    cover: @Composable () -> Unit,
) {
    Row(
        modifier = modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        cover()
        Text(
            text = name,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = 14.dp),
        )
    }
}

private fun Context.toast(
    @StringRes text: Int,
) = Toast.makeText(this, text, Toast.LENGTH_SHORT).show()
