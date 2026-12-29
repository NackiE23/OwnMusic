package com.nackie.ownmusic.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.nackie.ownmusic.R
import com.nackie.ownmusic.data.CoverLoader
import org.koin.compose.koinInject

/** Cover of a track, or a note on a plain tile when the file has none. Decorative for screen readers. */
@Composable
fun Cover(
    trackId: Long,
    sizePx: Int,
    shape: Shape,
    modifier: Modifier = Modifier,
    loader: CoverLoader = koinInject(),
) {
    var bitmap: Bitmap? by remember(trackId, sizePx) { mutableStateOf(loader.cached(trackId, sizePx)) }
    LaunchedEffect(trackId, sizePx) {
        if (bitmap == null) bitmap = loader.load(trackId, sizePx)
    }
    Box(
        modifier = modifier.clip(shape).background(MaterialTheme.colorScheme.surfaceContainerHigh),
        contentAlignment = Alignment.Center,
    ) {
        val image = bitmap
        if (image != null) {
            Image(
                bitmap = remember(image) { image.asImageBitmap() },
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Icon(
                painter = painterResource(R.drawable.ic_tab_library),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxSize(NOTE_FRACTION),
            )
        }
    }
}

private const val NOTE_FRACTION = 0.45f
