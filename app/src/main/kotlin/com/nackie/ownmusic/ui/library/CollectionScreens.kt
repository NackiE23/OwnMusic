package com.nackie.ownmusic.ui.library

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nackie.ownmusic.R
import com.nackie.ownmusic.domain.Track
import com.nackie.ownmusic.ui.components.Cover
import com.nackie.ownmusic.ui.components.ScreenHeader
import com.nackie.ownmusic.ui.components.TrackRow
import com.nackie.ownmusic.ui.components.formatDuration
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun AlbumScreen(
    albumId: Long,
    playingTrackId: Long?,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: LibraryViewModel = koinViewModel(),
) {
    val library by viewModel.library.collectAsStateWithLifecycle()
    val album = library?.albums?.find { it.id == albumId }
    CloseWhenGone(isGone = library != null && album == null, onBack = onBack)
    if (album != null) {
        CollectionScreen(
            title = album.title ?: stringResource(R.string.unknown_album),
            details = albumArtist(album),
            tracks = album.tracks,
            playingTrackId = playingTrackId,
            onPlay = viewModel::play,
            onShuffle = viewModel::shuffle,
            onBack = onBack,
            modifier = modifier,
        )
    }
}

/** [name] is null for tracks without an artist. */
@Composable
fun ArtistScreen(
    name: String?,
    playingTrackId: Long?,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: LibraryViewModel = koinViewModel(),
) {
    val library by viewModel.library.collectAsStateWithLifecycle()
    val artist = library?.artists?.find { it.name == name }
    CloseWhenGone(isGone = library != null && artist == null, onBack = onBack)
    if (artist != null) {
        CollectionScreen(
            title = artist.name ?: stringResource(R.string.unknown_artist),
            details = pluralStringResource(R.plurals.album_count, artist.albumCount, artist.albumCount),
            tracks = artist.tracks,
            playingTrackId = playingTrackId,
            onPlay = viewModel::play,
            onShuffle = viewModel::shuffle,
            onBack = onBack,
            modifier = modifier,
        )
    }
}

/** The files may be deleted or hidden while the screen is open. */
@Composable
private fun CloseWhenGone(
    isGone: Boolean,
    onBack: () -> Unit,
) {
    val currentOnBack by rememberUpdatedState(onBack)
    LaunchedEffect(isGone) { if (isGone) currentOnBack() }
}

@Composable
private fun CollectionScreen(
    title: String,
    details: String,
    tracks: List<Track>,
    playingTrackId: Long?,
    onPlay: (List<Track>, Track) -> Unit,
    onShuffle: (List<Track>) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxSize()) {
        ScreenHeader(title = "", onBack = onBack)
        LazyColumn(Modifier.fillMaxSize()) {
            item(key = "header") {
                CollectionHeader(
                    title = title,
                    details = details,
                    tracks = tracks,
                    onPlay = { onPlay(tracks, tracks.first()) },
                    onShuffle = { onShuffle(tracks) },
                )
            }
            items(tracks, key = { it.id }) { track ->
                TrackRow(track = track, isCurrent = track.id == playingTrackId, onClick = { onPlay(tracks, track) })
            }
        }
    }
}

@Composable
private fun CollectionHeader(
    title: String,
    details: String,
    tracks: List<Track>,
    onPlay: () -> Unit,
    onShuffle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Cover(
                trackId = tracks.first().id,
                sizePx = HEADER_COVER_PX,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.size(120.dp),
            )
            Column(Modifier.weight(1f).padding(start = 16.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.semantics { heading() },
                )
                Text(
                    text = details,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text =
                        pluralStringResource(R.plurals.track_count, tracks.size, tracks.size) + " · " +
                            formatDuration(tracks.sumOf { it.durationMs }),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(onClick = onPlay, modifier = Modifier.weight(1f)) {
                Icon(painterResource(R.drawable.ic_play), contentDescription = null, modifier = Modifier.size(20.dp))
                Text(stringResource(R.string.player_play), modifier = Modifier.padding(start = 8.dp))
            }
            FilledTonalButton(onClick = onShuffle, modifier = Modifier.weight(1f)) { ShuffleLabel() }
        }
    }
}

private const val HEADER_COVER_PX = 512
