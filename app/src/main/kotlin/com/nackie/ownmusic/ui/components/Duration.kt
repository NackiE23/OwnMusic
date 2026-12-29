package com.nackie.ownmusic.ui.components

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
