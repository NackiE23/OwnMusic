package com.nackie.ownmusic.ui.more

import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.nackie.ownmusic.BuildConfig
import com.nackie.ownmusic.R
import com.nackie.ownmusic.domain.ThemeMode
import com.nackie.ownmusic.ui.components.ChoiceDialog
import com.nackie.ownmusic.ui.components.ScreenTitle

@Composable
fun MoreScreen(
    themeMode: ThemeMode,
    onThemeModeChange: (ThemeMode) -> Unit,
    pauseOnDisconnect: Boolean,
    onPauseOnDisconnectChange: (Boolean) -> Unit,
    timerLabel: String?,
    onOpenTimer: () -> Unit,
    onOpenEqualizer: (() -> Unit)?,
    hiddenFolderCount: Int?,
    onOpenHiddenFolders: () -> Unit,
    minDurationSeconds: Int?,
    onMinDurationChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    var choosingTheme by rememberSaveable { mutableStateOf(false) }
    var choosingMinDuration by rememberSaveable { mutableStateOf(false) }

    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        ScreenTitle(stringResource(R.string.tab_more))
        SectionTitle(stringResource(R.string.more_section_playback))
        SettingRow(
            title = stringResource(R.string.timer_title),
            hint = stringResource(R.string.more_timer_hint),
            modifier = Modifier.clickable(onClick = onOpenTimer),
        ) {
            ValueText(timerLabel ?: stringResource(R.string.timer_off))
        }
        SettingRow(
            title = stringResource(R.string.more_pause_on_disconnect),
            hint = stringResource(R.string.more_pause_on_disconnect_hint),
            modifier =
                Modifier.toggleable(
                    value = pauseOnDisconnect,
                    role = Role.Switch,
                    onValueChange = onPauseOnDisconnectChange,
                ),
        ) {
            Switch(checked = pauseOnDisconnect, onCheckedChange = null)
        }
        SettingRow(
            title = stringResource(R.string.more_equalizer),
            hint =
                stringResource(
                    if (onOpenEqualizer != null) R.string.more_equalizer_hint else R.string.more_equalizer_missing,
                ),
            modifier = if (onOpenEqualizer != null) Modifier.clickable(onClick = onOpenEqualizer) else Modifier,
        )
        SectionTitle(stringResource(R.string.more_section_library))
        SettingRow(
            title = stringResource(R.string.more_hidden_folders),
            hint = stringResource(R.string.more_hidden_folders_hint),
            modifier = Modifier.clickable(onClick = onOpenHiddenFolders),
        ) {
            if (hiddenFolderCount != null) ValueText(hiddenFolderCount.toString())
        }
        SettingRow(
            title = stringResource(R.string.more_short_files),
            hint = stringResource(R.string.more_short_files_hint),
            modifier = Modifier.clickable { choosingMinDuration = true },
        ) {
            if (minDurationSeconds != null) ValueText(minDurationLabel(minDurationSeconds))
        }
        SectionTitle(stringResource(R.string.more_section_app))
        SettingRow(
            title = stringResource(R.string.more_theme),
            hint = stringResource(R.string.more_theme_hint),
            modifier = Modifier.clickable { choosingTheme = true },
        ) {
            ValueText(stringResource(themeMode.label))
        }
        SettingRow(
            title = stringResource(R.string.more_offline),
            hint = stringResource(R.string.more_offline_hint, BuildConfig.VERSION_NAME),
        )
    }

    if (choosingTheme) {
        ChoiceDialog(
            title = stringResource(R.string.more_theme),
            options = ThemeMode.entries,
            selected = themeMode,
            label = { stringResource(it.label) },
            onSelect = {
                onThemeModeChange(it)
                choosingTheme = false
            },
            onDismiss = { choosingTheme = false },
        )
    }
    if (choosingMinDuration) {
        ChoiceDialog(
            title = stringResource(R.string.more_short_files),
            options = MIN_DURATION_OPTIONS,
            selected = minDurationSeconds,
            label = { minDurationLabel(it) },
            onSelect = {
                onMinDurationChange(it)
                choosingMinDuration = false
            },
            onDismiss = { choosingMinDuration = false },
        )
    }
}

@Composable
private fun minDurationLabel(seconds: Int): String =
    if (seconds == 0) {
        stringResource(R.string.more_short_files_off)
    } else {
        stringResource(R.string.more_short_files_value, seconds)
    }

private val MIN_DURATION_OPTIONS = listOf(0, 15, 30, 60)

@Composable
private fun ValueText(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = modifier,
    )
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
private fun SettingRow(
    title: String,
    hint: String,
    modifier: Modifier = Modifier,
    trailing: @Composable () -> Unit = {},
) {
    Row(
        modifier = modifier.fillMaxWidth().heightIn(min = 60.dp).padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(
                text = hint,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.width(12.dp))
        trailing()
    }
}

@get:StringRes
private val ThemeMode.label: Int
    get() =
        when (this) {
            ThemeMode.SYSTEM -> R.string.theme_system
            ThemeMode.LIGHT -> R.string.theme_light
            ThemeMode.DARK -> R.string.theme_dark
        }
