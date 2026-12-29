package com.nackie.ownmusic.ui.trackmenu

import android.app.Activity
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.nackie.ownmusic.data.trackUri
import com.nackie.ownmusic.domain.Track
import org.koin.compose.viewmodel.koinViewModel

/**
 * Deletes a file for good. Android itself asks the user first and does the deleting, so the app needs
 * no right to change files. Null before Android 11, which has no such request.
 */
@Composable
fun rememberTrackDeleter(viewModel: TrackMenuViewModel = koinViewModel()): ((Track) -> Unit)? {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return null
    val resolver = LocalContext.current.contentResolver
    var asked by remember { mutableStateOf<Track?>(null) }
    val launcher =
        rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { result ->
            if (result.resultCode == Activity.RESULT_OK) asked?.let(viewModel::onDeleted)
            asked = null
        }
    return { track ->
        asked = track
        val request = MediaStore.createDeleteRequest(resolver, listOf(trackUri(track.id)))
        launcher.launch(IntentSenderRequest.Builder(request.intentSender).build())
    }
}
