package com.nackie.ownmusic.ui.library

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.nackie.ownmusic.R
import com.nackie.ownmusic.ui.components.EmptyScreen

@Composable
fun LibraryScreen(modifier: Modifier = Modifier) {
    EmptyScreen(
        title = stringResource(R.string.tab_library),
        message = stringResource(R.string.library_empty),
        modifier = modifier,
    )
}
