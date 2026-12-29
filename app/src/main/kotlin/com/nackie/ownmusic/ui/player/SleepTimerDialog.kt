package com.nackie.ownmusic.ui.player

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.nackie.ownmusic.R
import com.nackie.ownmusic.domain.SleepTimerState
import kotlinx.coroutines.delay

/** [onSet] gets null to turn the timer off and 0 to stop after the current track. */
@Composable
fun SleepTimerDialog(
    timer: SleepTimerState?,
    onSet: (minutes: Int?, finishTrack: Boolean) -> Unit,
    onFinishTrackChange: (Boolean) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var finishTrack by rememberSaveable { mutableStateOf(timer?.finishTrack ?: true) }
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = modifier,
        title = { Text(stringResource(R.string.timer_title)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Column(Modifier.selectableGroup()) {
                    TIMER_OPTIONS.forEach { minutes ->
                        OptionRow(
                            text = timerOption(minutes),
                            modifier =
                                Modifier.selectable(
                                    selected = minutes == timer?.minutes,
                                    role = Role.RadioButton,
                                    onClick = {
                                        onSet(minutes, finishTrack)
                                        onDismiss()
                                    },
                                ),
                        ) { RadioButton(selected = minutes == timer?.minutes, onClick = null) }
                    }
                }
                HorizontalDivider(Modifier.padding(vertical = 8.dp))
                OptionRow(
                    text = stringResource(R.string.timer_finish_track),
                    modifier =
                        Modifier.toggleable(
                            value = finishTrack,
                            role = Role.Checkbox,
                            onValueChange = {
                                finishTrack = it
                                onFinishTrackChange(it)
                            },
                        ),
                ) { Checkbox(checked = finishTrack, onCheckedChange = null) }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_close)) } },
    )
}

@Composable
private fun OptionRow(
    text: String,
    modifier: Modifier = Modifier,
    control: @Composable () -> Unit,
) {
    Row(modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
        control()
        Text(text, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(start = 12.dp))
    }
}

@Composable
private fun timerOption(minutes: Int?): String =
    when (minutes) {
        null -> stringResource(R.string.timer_off)
        0 -> stringResource(R.string.timer_track_end)
        else -> stringResource(R.string.timer_minutes, minutes)
    }

/** Time left, or what the timer waits for. Null when it is off. */
@Composable
fun timerLabel(
    timer: SleepTimerState?,
    remainingMs: (SleepTimerState) -> Long,
): String? {
    if (timer == null) return null
    val currentRemainingMs by rememberUpdatedState(remainingMs)
    val left by produceState(remainingMs(timer), timer) {
        while (true) {
            value = currentRemainingMs(timer)
            delay(REFRESH_MS)
        }
    }
    return if (left > 0) {
        stringResource(R.string.timer_minutes, ((left + MS_PER_MINUTE - 1) / MS_PER_MINUTE).toInt())
    } else {
        stringResource(R.string.timer_track_end)
    }
}

private val TIMER_OPTIONS = listOf(null, 0, 15, 30, 45, 60)
private const val REFRESH_MS = 1_000L
private const val MS_PER_MINUTE = 60_000L
