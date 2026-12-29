package com.nackie.ownmusic.ui.more

import android.content.ActivityNotFoundException
import android.content.Intent
import android.media.audiofx.AudioEffect
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.nackie.ownmusic.playback.AudioSession
import kotlinx.coroutines.launch
import org.koin.compose.koinInject

/** Opens the equalizer that came with the phone; null when there is none. */
@Composable
fun rememberEqualizerOpener(session: AudioSession = koinInject()): (() -> Unit)? {
    val context = LocalContext.current
    // Equalizer apps look at who started them, which only works when a result is expected.
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {}
    val intent =
        remember(session) {
            Intent(AudioEffect.ACTION_DISPLAY_AUDIO_EFFECT_CONTROL_PANEL)
                .putExtra(AudioEffect.EXTRA_AUDIO_SESSION, session.id)
                .putExtra(AudioEffect.EXTRA_PACKAGE_NAME, context.packageName)
                .putExtra(AudioEffect.EXTRA_CONTENT_TYPE, AudioEffect.CONTENT_TYPE_MUSIC)
        }
    val exists = remember(intent) { intent.resolveActivity(context.packageManager) != null }
    if (!exists) return null
    return {
        try {
            launcher.launch(intent)
        } catch (_: ActivityNotFoundException) {
            // Removed or turned off while the screen was open.
        }
    }
}
