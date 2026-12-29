package com.nackie.ownmusic.ui.library

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nackie.ownmusic.R
import com.nackie.ownmusic.data.AUDIO_PERMISSION
import com.nackie.ownmusic.data.hasAudioPermission
import com.nackie.ownmusic.domain.Track
import com.nackie.ownmusic.ui.components.Cover
import com.nackie.ownmusic.ui.components.EmptyScreen
import com.nackie.ownmusic.ui.components.ScreenTitle
import com.nackie.ownmusic.ui.components.formatDuration
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun LibraryScreen(
    playingTrackId: Long?,
    modifier: Modifier = Modifier,
    viewModel: LibraryViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    // Also covers a permission changed in the system settings.
    LifecycleResumeEffect(viewModel) {
        viewModel.onPermissionChecked(context.hasAudioPermission())
        onPauseOrDispose { }
    }

    when (val current = state) {
        LibraryState.Loading -> {
            Column(modifier.fillMaxSize()) { ScreenTitle(stringResource(R.string.tab_library)) }
        }

        LibraryState.NeedsPermission -> {
            PermissionRequest(onResult = viewModel::onPermissionChecked, modifier = modifier)
        }

        is LibraryState.Ready -> {
            if (current.tracks.isEmpty()) {
                EmptyScreen(
                    title = stringResource(R.string.tab_library),
                    message = stringResource(R.string.library_empty),
                    modifier = modifier,
                )
            } else {
                TrackList(
                    tracks = current.tracks,
                    playingTrackId = playingTrackId,
                    onPlay = viewModel::play,
                    onShuffle = viewModel::shuffleAll,
                    modifier = modifier,
                )
            }
        }
    }
}

@Composable
private fun PermissionRequest(
    onResult: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val activity = LocalActivity.current
    // After a second refusal Android no longer shows the dialog; only the settings help then.
    var blocked by rememberSaveable { mutableStateOf(false) }
    val launcher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            blocked = !granted && activity != null &&
                !ActivityCompat.shouldShowRequestPermissionRationale(activity, AUDIO_PERMISSION)
            onResult(granted)
        }

    Column(modifier.fillMaxSize()) {
        ScreenTitle(stringResource(R.string.tab_library))
        Column(
            modifier = Modifier.fillMaxSize().padding(32.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = stringResource(R.string.library_permission),
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center,
            )
            if (blocked) {
                Button(
                    onClick = {
                        context.startActivity(
                            Intent(
                                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                Uri.fromParts("package", context.packageName, null),
                            ),
                        )
                    },
                ) { Text(stringResource(R.string.library_permission_settings)) }
            } else {
                Button(onClick = { launcher.launch(AUDIO_PERMISSION) }) {
                    Text(stringResource(R.string.library_permission_grant))
                }
            }
        }
    }
}

@Composable
private fun TrackList(
    tracks: List<Track>,
    playingTrackId: Long?,
    onPlay: (Track) -> Unit,
    onShuffle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxSize()) {
        ScreenTitle(stringResource(R.string.tab_library))
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Button(onClick = onShuffle) {
                Icon(painterResource(R.drawable.ic_shuffle), contentDescription = null, Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.library_shuffle))
            }
            Spacer(Modifier.weight(1f))
            Text(
                text = pluralStringResource(R.plurals.track_count, tracks.size, tracks.size),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        LazyColumn(Modifier.fillMaxSize()) {
            items(tracks, key = { it.id }) { track ->
                TrackRow(track = track, isCurrent = track.id == playingTrackId, onClick = { onPlay(track) })
            }
        }
    }
}

@Composable
private fun TrackRow(
    track: Track,
    isCurrent: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .heightIn(min = 64.dp)
                .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Cover(
            trackId = track.id,
            sizePx = with(LocalDensity.current) { 48.dp.roundToPx() },
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier.size(48.dp),
        )
        Column(Modifier.weight(1f).padding(start = 14.dp)) {
            Text(
                text = track.title,
                style = MaterialTheme.typography.titleMedium,
                color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "${track.artist ?: stringResource(
                    R.string.unknown_artist,
                )} · ${formatDuration(track.durationMs)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
