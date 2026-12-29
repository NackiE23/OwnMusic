package com.nackie.ownmusic.ui.player

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nackie.ownmusic.R
import com.nackie.ownmusic.domain.Track
import com.nackie.ownmusic.ui.components.Cover
import kotlinx.coroutines.flow.Flow

@Composable
fun MiniPlayer(
    track: Track,
    isPlaying: Boolean,
    failed: Boolean,
    positionMs: Flow<Long>,
    onOpen: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth().padding(start = 8.dp, end = 8.dp, bottom = 8.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurface,
        shape = RoundedCornerShape(16.dp),
    ) {
        Column {
            Row(
                modifier =
                    Modifier
                        .clickable(
                            onClick = onOpen,
                        ).padding(start = 8.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Cover(
                    trackId = track.id,
                    sizePx = with(LocalDensity.current) { 48.dp.roundToPx() },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.size(46.dp),
                )
                Column(Modifier.weight(1f).padding(start = 12.dp)) {
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text =
                            if (failed) {
                                stringResource(R.string.player_failed)
                            } else {
                                track.artist ?: stringResource(R.string.unknown_artist)
                            },
                        style = MaterialTheme.typography.bodySmall,
                        color =
                            if (failed) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                IconButton(onClick = onTogglePlayPause) { PlayPauseIcon(isPlaying) }
                IconButton(onClick = onNext) {
                    Icon(painterResource(R.drawable.ic_next), stringResource(R.string.player_next))
                }
            }
            TrackProgress(track.durationMs, positionMs)
        }
    }
}

/** Apart from the row, so that only the line is redrawn twice a second. */
@Composable
private fun TrackProgress(
    durationMs: Long,
    positionMs: Flow<Long>,
    modifier: Modifier = Modifier,
) {
    val position by positionMs.collectAsStateWithLifecycle(initialValue = 0L)
    LinearProgressIndicator(
        progress = { progressOf(position, durationMs) },
        // The full player tells the position to screen readers.
        modifier = modifier.fillMaxWidth().height(2.dp).clearAndSetSemantics { },
        trackColor = MaterialTheme.colorScheme.outlineVariant,
        strokeCap = StrokeCap.Butt,
        gapSize = 0.dp,
        drawStopIndicator = {},
    )
}

@Composable
internal fun PlayPauseIcon(
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
) {
    Icon(
        painter = painterResource(if (isPlaying) R.drawable.ic_pause else R.drawable.ic_play),
        contentDescription = stringResource(if (isPlaying) R.string.player_pause else R.string.player_play),
        modifier = modifier,
    )
}

internal fun progressOf(
    positionMs: Long,
    durationMs: Long,
): Float = if (durationMs <= 0) 0f else (positionMs.toFloat() / durationMs).coerceIn(0f, 1f)
