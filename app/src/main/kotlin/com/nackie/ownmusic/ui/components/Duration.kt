package com.nackie.ownmusic.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.nackie.ownmusic.R
import com.nackie.ownmusic.domain.Track
import java.util.Locale

/** 222000 → "3:42", 3723000 → "1:02:03". */
fun formatDuration(ms: Long): String {
    val seconds = ms.coerceAtLeast(0) / 1000
    val hours = seconds / 3600
    val minutes = seconds / 60 % 60
    return if (hours > 0) {
        String.format(Locale.ROOT, "%d:%02d:%02d", hours, minutes, seconds % 60)
    } else {
        String.format(Locale.ROOT, "%d:%02d", minutes, seconds % 60)
    }
}

/** "1 h 52 min", for lists. */
@Composable
fun formatTotal(tracks: List<Track>): String {
    val minutes = ((tracks.sumOf { it.durationMs } + MS_PER_MINUTE / 2) / MS_PER_MINUTE).toInt()
    return if (minutes < MINUTES_PER_HOUR) {
        stringResource(R.string.total_minutes, minutes)
    } else {
        stringResource(R.string.total_hours, minutes / MINUTES_PER_HOUR, minutes % MINUTES_PER_HOUR)
    }
}

private const val MS_PER_MINUTE = 60_000L
private const val MINUTES_PER_HOUR = 60
