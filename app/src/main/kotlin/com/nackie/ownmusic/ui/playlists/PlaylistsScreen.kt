package com.nackie.ownmusic.ui.playlists

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.nackie.ownmusic.R
import com.nackie.ownmusic.ui.components.EmptyScreen

@Composable
fun PlaylistsScreen(modifier: Modifier = Modifier) {
    EmptyScreen(
        title = stringResource(R.string.tab_playlists),
        message = stringResource(R.string.playlists_empty),
        modifier = modifier,
    )
}
