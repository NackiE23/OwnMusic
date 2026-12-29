package com.nackie.ownmusic.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColorScheme =
    lightColorScheme(
        primary = Color(0xFF7A5200),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFFFDEA6),
        onPrimaryContainer = Color(0xFF3D2900),
        secondary = Color(0xFF62646A),
        onSecondary = Color(0xFFFFFFFF),
        secondaryContainer = Color(0xFFFFDEA6),
        onSecondaryContainer = Color(0xFF3D2900),
        background = Color(0xFFFBF9F4),
        onBackground = Color(0xFF1B1C1E),
        surface = Color(0xFFFBF9F4),
        onSurface = Color(0xFF1B1C1E),
        surfaceVariant = Color(0xFFE4E1D8),
        onSurfaceVariant = Color(0xFF62646A),
        surfaceContainerLowest = Color(0xFFFFFFFF),
        surfaceContainerLow = Color(0xFFF5F3ED),
        surfaceContainer = Color(0xFFF0EEE7),
        surfaceContainerHigh = Color(0xFFE4E1D8),
        surfaceContainerHighest = Color(0xFFDDDAD0),
        outline = Color(0xFF76787E),
        outlineVariant = Color(0xFFDDDAD0),
    )

private val DarkColorScheme =
    darkColorScheme(
        primary = Color(0xFFFFC233),
        onPrimary = Color(0xFF261A00),
        primaryContainer = Color(0xFF43360F),
        onPrimaryContainer = Color(0xFFFFDE94),
        secondary = Color(0xFFC4C6CF),
        onSecondary = Color(0xFF1D2024),
        secondaryContainer = Color(0xFF43360F),
        onSecondaryContainer = Color(0xFFFFDE94),
        background = Color(0xFF111318),
        onBackground = Color(0xFFE2E2E9),
        surface = Color(0xFF111318),
        onSurface = Color(0xFFE2E2E9),
        surfaceVariant = Color(0xFF2A2D33),
        onSurfaceVariant = Color(0xFF9A9CA5),
        surfaceContainerLowest = Color(0xFF0C0E12),
        surfaceContainerLow = Color(0xFF181A1F),
        surfaceContainer = Color(0xFF1D2024),
        surfaceContainerHigh = Color(0xFF2A2D33),
        surfaceContainerHighest = Color(0xFF34373E),
        outline = Color(0xFF8E9099),
        outlineVariant = Color(0xFF2E3138),
    )

@Composable
fun OwnMusicTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
        content = content,
    )
}
