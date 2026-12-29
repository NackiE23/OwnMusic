package com.nackie.ownmusic.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nackie.ownmusic.R
import com.nackie.ownmusic.domain.PlayerState
import com.nackie.ownmusic.domain.RepeatMode
import com.nackie.ownmusic.domain.Track
import com.nackie.ownmusic.ui.components.Cover
import com.nackie.ownmusic.ui.components.formatDuration
import kotlinx.coroutines.flow.Flow

@Composable
fun NowPlayingScreen(
    state: PlayerState,
    positionMs: Flow<Long>,
    onAction: (PlayerAction) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxSize()) {
        TopBar(album = state.track?.album.orEmpty(), onClose = onClose)
        val track = state.track ?: return@Column
        BoxWithConstraints(Modifier.fillMaxSize()) {
            if (maxWidth > maxHeight) {
                Row(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 28.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(28.dp),
                ) {
                    BigCover(track.id, Modifier.fillMaxHeight().weight(1f))
                    Controls(
                        state = state,
                        track = track,
                        positionMs = positionMs,
                        onAction = onAction,
                        arrangement = Arrangement.SpaceEvenly,
                        modifier = Modifier.fillMaxHeight().weight(1f),
                    )
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxSize().padding(start = 28.dp, end = 28.dp, top = 12.dp, bottom = 32.dp),
                    verticalArrangement = Arrangement.spacedBy(28.dp),
                ) {
                    BigCover(track.id, Modifier.fillMaxWidth().weight(1f))
                    Controls(state, track, positionMs, onAction, Arrangement.spacedBy(28.dp))
                }
            }
        }
    }
}

@Composable
private fun TopBar(
    album: String,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onClose) {
            Icon(painterResource(R.drawable.ic_collapse), stringResource(R.string.player_collapse))
        }
        Text(
            text = album,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            // As wide as the button on the left, to keep the text centered.
            modifier = Modifier.weight(1f).padding(end = 48.dp),
        )
    }
}

@Composable
private fun BigCover(
    trackId: Long,
    modifier: Modifier = Modifier,
) {
    Box(modifier, contentAlignment = Alignment.Center) {
        Cover(
            trackId = trackId,
            sizePx = BIG_COVER_PX,
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier.aspectRatio(1f),
        )
    }
}

/** Title, position and buttons. */
@Composable
private fun Controls(
    state: PlayerState,
    track: Track,
    positionMs: Flow<Long>,
    onAction: (PlayerAction) -> Unit,
    arrangement: Arrangement.Vertical,
    modifier: Modifier = Modifier,
) {
    Column(modifier, verticalArrangement = arrangement) {
        TrackTitle(track, state.failed)
        SeekBar(track, positionMs, onSeek = { onAction(PlayerAction.SeekTo(it)) })
        Buttons(state, onAction)
    }
}

@Composable
private fun TrackTitle(
    track: Track,
    failed: Boolean,
    modifier: Modifier = Modifier,
) {
    Column(modifier) {
        Text(
            text = track.title,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text =
                if (failed) {
                    stringResource(R.string.player_failed)
                } else {
                    track.artist ?: stringResource(R.string.unknown_artist)
                },
            style = MaterialTheme.typography.bodyLarge,
            color =
                if (failed) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SeekBar(
    track: Track,
    positionMs: Flow<Long>,
    onSeek: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val position by positionMs.collectAsStateWithLifecycle(initialValue = 0L)
    // While the finger is down the thumb follows it, not the music.
    var dragged by remember(track.id) { mutableStateOf<Float?>(null) }
    val fraction = dragged ?: progressOf(position, track.durationMs)
    val shownMs = (fraction * track.durationMs).toLong()
    val label = stringResource(R.string.player_position)
    val spoken = "${formatDuration(shownMs)} / ${formatDuration(track.durationMs)}"

    Column(modifier) {
        Slider(
            value = fraction,
            onValueChange = { dragged = it },
            onValueChangeFinished = {
                dragged?.let { onSeek((it * track.durationMs).toLong()) }
                dragged = null
            },
            enabled = track.durationMs > 0,
            thumb = { Box(Modifier.size(16.dp).background(MaterialTheme.colorScheme.primary, CircleShape)) },
            track = { slider ->
                SliderDefaults.Track(
                    sliderState = slider,
                    modifier = Modifier.height(4.dp),
                    colors =
                        SliderDefaults.colors(inactiveTrackColor = MaterialTheme.colorScheme.surfaceContainerHighest),
                    drawStopIndicator = null,
                    thumbTrackGapSize = 0.dp,
                )
            },
            modifier =
                Modifier.semantics {
                    contentDescription = label
                    stateDescription = spoken
                },
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            TimeText(shownMs)
            TimeText(track.durationMs)
        }
    }
}

@Composable
private fun TimeText(
    ms: Long,
    modifier: Modifier = Modifier,
) {
    Text(
        text = formatDuration(ms),
        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier,
    )
}

@Composable
private fun Buttons(
    state: PlayerState,
    onAction: (PlayerAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconToggleButton(checked = state.shuffle, onCheckedChange = { onAction(PlayerAction.ToggleShuffle) }) {
            Icon(painterResource(R.drawable.ic_shuffle), stringResource(R.string.player_shuffle))
        }
        IconButton(onClick = { onAction(PlayerAction.Previous) }, modifier = Modifier.size(56.dp)) {
            Icon(
                painter = painterResource(R.drawable.ic_previous),
                contentDescription = stringResource(R.string.player_previous),
                modifier = Modifier.size(34.dp),
            )
        }
        FilledIconButton(
            onClick = { onAction(PlayerAction.TogglePlayPause) },
            shape = RoundedCornerShape(28.dp),
            modifier = Modifier.size(80.dp),
        ) {
            PlayPauseIcon(state.isPlaying, Modifier.size(36.dp))
        }
        IconButton(onClick = { onAction(PlayerAction.Next) }, modifier = Modifier.size(56.dp)) {
            Icon(
                painter = painterResource(R.drawable.ic_next),
                contentDescription = stringResource(R.string.player_next),
                modifier = Modifier.size(34.dp),
            )
        }
        RepeatButton(state.repeatMode, onClick = { onAction(PlayerAction.CycleRepeatMode) })
    }
}

@Composable
private fun RepeatButton(
    mode: RepeatMode,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    IconButton(onClick = onClick, modifier = modifier) {
        Icon(
            painter = painterResource(if (mode == RepeatMode.ONE) R.drawable.ic_repeat_one else R.drawable.ic_repeat),
            contentDescription =
                stringResource(
                    when (mode) {
                        RepeatMode.OFF -> R.string.player_repeat_off
                        RepeatMode.ALL -> R.string.player_repeat_all
                        RepeatMode.ONE -> R.string.player_repeat_one
                    },
                ),
            tint = if (mode == RepeatMode.OFF) LocalContentColor.current else MaterialTheme.colorScheme.primary,
        )
    }
}

private const val BIG_COVER_PX = 1024
