package com.nackie.ownmusic.ui.library

import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.nackie.ownmusic.R
import com.nackie.ownmusic.domain.Album
import com.nackie.ownmusic.domain.Artist
import com.nackie.ownmusic.domain.Library
import com.nackie.ownmusic.domain.Track
import com.nackie.ownmusic.domain.TrackSort
import com.nackie.ownmusic.ui.components.ItemRow
import com.nackie.ownmusic.ui.components.SmallCover
import com.nackie.ownmusic.ui.components.TrackRow

@Composable
internal fun TracksTab(
    library: Library,
    playingTrackId: Long?,
    onPlay: (List<Track>, Track) -> Unit,
    onShuffle: (List<Track>) -> Unit,
    onSortChange: (TrackSort) -> Unit,
    onTrackMenu: (Track) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (library.tracks.isEmpty()) {
        Text(
            text = stringResource(R.string.library_all_hidden),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = modifier.fillMaxSize().padding(32.dp),
        )
        return
    }
    Column(modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp, top = 8.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Button(onClick = { onShuffle(library.tracks) }) { ShuffleLabel() }
            Spacer(Modifier.weight(1f))
            SortMenu(library.sort, onSortChange)
        }
        LazyColumn(Modifier.fillMaxSize()) {
            items(library.tracks, key = { it.id }) { track ->
                TrackRow(
                    track = track,
                    isCurrent = track.id == playingTrackId,
                    onClick = { onPlay(library.tracks, track) },
                    onMenu = { onTrackMenu(track) },
                )
            }
        }
    }
}

@Composable
internal fun RowScope.ShuffleLabel() {
    Icon(painterResource(R.drawable.ic_shuffle), contentDescription = null, modifier = Modifier.size(20.dp))
    Spacer(Modifier.width(8.dp))
    Text(stringResource(R.string.library_shuffle), maxLines = 1)
}

@Composable
private fun SortMenu(
    sort: TrackSort,
    onSortChange: (TrackSort) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    Box(modifier) {
        TextButton(onClick = { expanded = true }) {
            Text(stringResource(sort.label), color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.width(4.dp))
            Icon(
                painter = painterResource(R.drawable.ic_expand),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp),
            )
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            TrackSort.entries.forEach { option ->
                DropdownMenuItem(
                    text = {
                        Text(
                            text = stringResource(option.label),
                            color =
                                if (option == sort) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                        )
                    },
                    onClick = {
                        expanded = false
                        onSortChange(option)
                    },
                )
            }
        }
    }
}

@get:StringRes
private val TrackSort.label: Int
    get() =
        when (this) {
            TrackSort.NEWEST -> R.string.sort_newest
            TrackSort.TITLE -> R.string.sort_title
            TrackSort.ARTIST -> R.string.sort_artist
        }

@Composable
internal fun ArtistsTab(
    artists: List<Artist>,
    onOpen: (String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(modifier.fillMaxSize()) {
        items(artists, key = { it.name.orEmpty() }) { artist ->
            ArtistRow(artist, onClick = { onOpen(artist.name) })
        }
    }
}

@Composable
internal fun ArtistRow(
    artist: Artist,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ItemRow(
        title = artist.name ?: stringResource(R.string.unknown_artist),
        subtitle = artistSummary(artist),
        leading = { SmallCover(artist.tracks.first().id, shape = CircleShape) },
        modifier = modifier.clickable(onClick = onClick),
    )
}

@Composable
internal fun artistSummary(artist: Artist): String =
    pluralStringResource(R.plurals.album_count, artist.albumCount, artist.albumCount) + " · " +
        pluralStringResource(R.plurals.track_count, artist.tracks.size, artist.tracks.size)

@Composable
internal fun albumArtist(album: Album): String =
    if (album.artists.size > 1) {
        stringResource(R.string.various_artists)
    } else {
        album.artists.firstOrNull() ?: stringResource(R.string.unknown_artist)
    }
